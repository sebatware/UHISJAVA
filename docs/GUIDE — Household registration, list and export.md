# Guide: register a household, show the list in the Dashboard, export it

UHISJAVA. Started 14 Dec. You write the code; this guide says what and why. Tick each step when it runs.

## The whole flow

```
Dashboard menu "Households"  ->  showPanel(new HouseholdRegistered())        (client)
  [Register]        -> RegisterHouseholdDialog: choose a village -> Save
                       -> householdService.registerHousehold(token, villageId)   (RMI)
                       -> server: requireRole, requireSector, new code, DRAFT, save
  [View registered] -> householdService.listHouseholds(token) -> fill the JTable
  [Export CSV] [Export PDF] [Print]  -> TableExporter (client, from the JTable)
```

| Layer | Class | Project |
| --- | --- | --- |
| remote contract | `service.HouseholdService` | server AND client (identical copy) |
| business rules | `service.implementation.HouseholdServiceImpl` | server |
| database | `HouseholdDao` (exists), `LocationDao` (exists) | server |
| registry | `Server.java`: `registry.rebind("household", ...)` | server |
| screens | `HouseholdRegistered` (JPanel), `RegisterHouseholdDialog` (JDialog) | client |
| export | `util.TableExporter` | client |

---

## Step 0. Fix the Dashboard first (why VerifyOtp -> Dashboard fails)

In `Dashboard(AppUser user)` you wrote:
```java
user = this.user;        // WRONG: copies the empty field INTO the parameter
```
`this.user` (the field) stays `null`, so `loadProfile()` crashes with a `NullPointerException` on `user.getFullname()`. Turn it round:
```java
public Dashboard(AppUser user) {
    this.user = user;                 // keep the logged-in user in the field
    initComponents();
    setLocationRelativeTo(null);
    setExtendedState(MAXIMIZED_BOTH);
    loadProfile();
    applyRole();                      // you wrote it, but never called it
}
```
- `this.user` = the field of the object; `user` alone = the parameter. The assignment goes **right to left**: the value on the right is copied into the variable on the left.
- You don't strictly need to pass the user: `ClientSession.getUser()` already has it (you set it in `VerifyOtp`). Passing it is fine and easy to explain; just be consistent: `hasRole` should use the same `user`.
- The `main()` at the bottom of Dashboard (commented out) is only for testing the design. The real start is always `UHISHome`.

---

## Step 1. Test data: locations (the database has none yet)

A household lives in a **village**. The `locations` table is empty, so there is nothing to choose. Insert a small tree once, in pgAdmin or psql (database `28321_urugo_household_intelligence_system_db`):

```sql
-- District > Sector > Cell > Village. Replace the names with real ones you know (EICV 2024 work).
INSERT INTO locations (name, level, parent_id) VALUES ('Gasabo', 'DISTRICT', NULL);
INSERT INTO locations (name, level, parent_id)
  SELECT 'Kimironko', 'SECTOR', id FROM locations WHERE name = 'Gasabo' AND level = 'DISTRICT';
INSERT INTO locations (name, level, parent_id)
  SELECT c, 'CELL', (SELECT id FROM locations WHERE name = 'Kimironko' AND level = 'SECTOR')
  FROM (VALUES ('Bibare'), ('Kibagabaga'), ('Nyagatovu')) AS t(c);
INSERT INTO locations (name, level, parent_id)
  SELECT cell.name || ' Village ' || n, 'VILLAGE', cell.id
  FROM locations cell CROSS JOIN (VALUES (1), (2)) AS v(n)
  WHERE cell.level = 'CELL';

SELECT l.id, l.name, l.level, p.name AS parent FROM locations l LEFT JOIN locations p ON p.id = l.parent_id ORDER BY l.id;
```
To test a REGISTRATION_OFFICER later, give them the sector: `UPDATE appusers SET assigned_sector = <Kimironko id> WHERE username = '...';`

---

## Step 2. Server: the contract `HouseholdService`

`rw.uhis.service.HouseholdService` (then copy it **unchanged** to the client project, same package):
```java
public interface HouseholdService extends Remote {
    List<Location> listVillages(String token) throws RemoteException, ServiceException;
    Household registerHousehold(String token, int villageId) throws RemoteException, ServiceException;
    List<Household> listHouseholds(String token) throws RemoteException, ServiceException;
}
```
- Every method takes the **session token** first: the server finds out who is calling, and checks the role, from the token. It never trusts a role sent by the client.

## Step 3. Server: two small DAO additions

`LocationDao`:
```java
public List<Location> findByLevel(ELevel level) {
    try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
        return ss.createQuery("SELECT l FROM Location l WHERE l.level = :lv ORDER BY l.name", Location.class)
                 .setParameter("lv", level)
                 .list();
    }
}

public Location findById(int id) {
    try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
        return ss.get(Location.class, id);
    }
}
```
(Your existing `searchById(Location)` takes an object; `findById(int)` is the simple version.)

`HouseholdDao`, for the list, load the **members in the same query**:
```java
public List<Household> findAllWithMembers() {
    try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
        return ss.createQuery(
            "SELECT DISTINCT h FROM Household h LEFT JOIN FETCH h.householdMembers "
          + "ORDER BY h.householdCode", Household.class).list();
    }
}
```
And the same with `WHERE h.location.parent.parent.id = :sid` for `findBySectorWithMembers(int sectorId)`.

**Why `JOIN FETCH`:** `householdMembers` is LAZY (loaded only when used). After the session closes, a lazy list can't be loaded any more, and sending it over RMI fails (`LazyInitializationException`). `JOIN FETCH` loads the members in the same query, so the household travels complete.

## Step 4. Server: the rules in `HouseholdServiceImpl`

```java
public class HouseholdServiceImpl extends UnicastRemoteObject implements HouseholdService {

    private final HouseholdDao householdDao = new HouseholdDao();
    private final LocationDao locationDao = new LocationDao();

    public HouseholdServiceImpl() throws RemoteException {
        super();
    }

    @Override
    public List<Location> listVillages(String token) throws RemoteException, ServiceException {
        AppUser user = SecurityGuard.requireRole(token, "ADMIN", "REGISTRATION_OFFICER");
        List<Location> mine = new ArrayList<>();
        for (Location v : locationDao.findByLevel(ELevel.VILLAGE)) {
            try {
                SecurityGuard.requireSector(user, v);   // officers: only their sector
                mine.add(v);
            } catch (ServiceException outside) {
                // not in this officer's sector: leave it out
            }
        }
        return mine;
    }

    @Override
    public Household registerHousehold(String token, int villageId) throws RemoteException, ServiceException {
        AppUser user = SecurityGuard.requireRole(token, "ADMIN", "REGISTRATION_OFFICER");
        Location village = locationDao.findById(villageId);
        if (village == null || village.getLevel() != ELevel.VILLAGE) {
            throw new ServiceException("Please choose a village");
        }
        SecurityGuard.requireSector(user, village);

        Household h = new Household();
        h.setHouseholdCode(nextCode());
        h.setHouseholdStatus(EHouseholdStatus.DRAFT);   // members and assessment come next
        h.setRegisteredAt(LocalDateTime.now());
        h.setLocation(village);
        h.setRegisteredBy(user);
        Household saved = householdDao.createHousehold(h);
        if (saved == null) {
            throw new ServiceException("The household could not be saved");
        }
        return clean(saved);
    }

    @Override
    public List<Household> listHouseholds(String token) throws RemoteException, ServiceException {
        AppUser user = SecurityGuard.requireRole(token, "ADMIN", "REGISTRATION_OFFICER", "SUPERVISOR", "ANALYST");
        List<Household> list;
        if ("REGISTRATION_OFFICER".equals(user.getRole().getRole())) {
            list = householdDao.findBySectorWithMembers(user.getLocation().getId());
        } else {
            list = householdDao.findAllWithMembers();
        }
        for (Household h : list) {
            clean(h);
        }
        return list;
    }

    // "UHIS" + year + 5 digits. synchronized: two officers saving at the same moment
    // can't get the same number (one waits for the other).
    private synchronized String nextCode() {
        int year = LocalDate.now().getYear();
        String last = householdDao.findLastCodeOfYear(year);          // e.g. UHIS202600007 or null
        int next = (last == null) ? 1 : Integer.parseInt(last.substring(8)) + 1;
        return String.format("UHIS%d%05d", year, next);               // %05d = 5 digits, zeros in front
    }

    // Never send a password hash to the client, not even inside another object.
    private Household clean(Household h) {
        if (h.getRegisteredBy() != null) {
            h.getRegisteredBy().setPasswordHash(null);
        }
        return h;
    }
}
```
- `substring(8)`: `UHIS2026` is 8 characters, so the rest is the number.
- `clean`: a household carries `registeredBy` (an `AppUser`), and that object has the BCrypt hash. Removing it before sending is the same rule as in `login`. Say it in the viva.
- `registerHousehold` returns the saved household, so the client can show the new code.

## Step 5. Server: publish it

In `Server.main`, next to `auth`:
```java
registry.rebind("household", new HouseholdServiceImpl());
```
Restart the server. The console should still say `UHIS server running on port: 5050`.

---

## Step 6. Client: the contract and a readable village name

- Copy `HouseholdService.java` into the client (`rw.uhis.service`), **identical**.
- In the **client's** `Location` model, add a `toString` so the combo box shows nice text:
  ```java
  @Override
  public String toString() {
      return (parent == null) ? name : name + "  (" + parent.getName() + ")";   // "Bibare Village 1  (Bibare)"
  }
  ```
  `toString` is only a method: it doesn't change what travels over RMI, so the two `Location` classes stay compatible (same fields, same `serialVersionUID`).

## Step 7. Client: the `HouseholdRegistered` panel (Design tab)

Layout of the panel: **Border Layout**.

- **NORTH:** a JPanel `toolbarPanel` with **Flow Layout (left)**, holding the buttons `registerBtn` "Register household", `viewBtn` "View registered", `exportCsvBtn` "Export CSV", `exportPdfBtn` "Export PDF", `printBtn` "Print".
- **CENTER:** your existing `jScrollPane1` with `householdSummaryTable`.
- Table columns (table → right-click → **Table Contents** → Columns): `Code`, `Village`, `Cell`, `Sector`, `Status`, `Registered on`, `Registered by`, `Members`. Untick **Editable** for each column: it's a list, not a spreadsheet.

In the Dashboard, add a menu button `householdsBtn` "Households":
```java
private void householdsBtnActionPerformed(java.awt.event.ActionEvent evt) {
    showPanel(new HouseholdRegistered());
}
```
and in `applyRole()`:
```java
householdsBtn.setVisible(hasRole("ADMIN", "REGISTRATION_OFFICER", "SUPERVISOR", "ANALYST"));
```
In the panel's constructor, hide **Register** for roles that can't register (the server refuses anyway):
```java
String role = ClientSession.getUser().getRole().getRole();
registerBtn.setVisible(role.equals("ADMIN") || role.equals("REGISTRATION_OFFICER"));
```

## Step 8. Client: View registered = fill the JTable

```java
private void loadHouseholds() {
    try {
        HouseholdService hs = (HouseholdService) LocateRegistry.getRegistry(5050).lookup("household");
        List<Household> list = hs.listHouseholds(ClientSession.getToken());

        DefaultTableModel model = (DefaultTableModel) householdSummaryTable.getModel();
        model.setRowCount(0);                                   // empty the table first
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        for (Household h : list) {
            Location village = h.getLocation();
            Location cell = village.getParent();
            Location sector = cell.getParent();
            model.addRow(new Object[]{
                h.getHouseholdCode(),
                village.getName(),
                cell.getName(),
                sector.getName(),
                h.getHouseholdStatus(),
                h.getRegisteredAt().format(fmt),
                h.getRegisteredBy().getFullname(),
                h.getHouseholdMembers() == null ? 0 : h.getHouseholdMembers().size()
            });
        }
        if (list.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No household registered yet.");
        }
    } catch (ServiceException e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Households", JOptionPane.WARNING_MESSAGE);
    } catch (RemoteException | NotBoundException e) {
        JOptionPane.showMessageDialog(this, "Server not reachable");
    }
}
```
`viewBtn` → `loadHouseholds();`
- `DefaultTableModel` holds the table's rows; `setRowCount(0)` clears them; `addRow` adds one row (an `Object[]`, one value per column, in column order).

## Step 9. Client: the Register dialog

**New → JDialog Form** `RegisterHouseholdDialog`:
- a JComboBox `villageCombo`; in its properties → **Type Parameters**: `<Location>`, Model: empty;
- a `saveBtn`;
- a `cancelBtn`.

```java
private final HouseholdService hs;
private boolean saved = false;

public RegisterHouseholdDialog(java.awt.Frame parent) throws Exception {
    super(parent, true);                                  // true = modal: the Dashboard waits
    initComponents();
    setLocationRelativeTo(parent);
    hs = (HouseholdService) LocateRegistry.getRegistry(5050).lookup("household");
    for (Location v : hs.listVillages(ClientSession.getToken())) {
        villageCombo.addItem(v);                          // shown with Location.toString()
    }
}

private void saveBtnActionPerformed(java.awt.event.ActionEvent evt) {
    Location village = (Location) villageCombo.getSelectedItem();
    if (village == null) {
        JOptionPane.showMessageDialog(this, "Choose a village");
        return;
    }
    try {
        Household h = hs.registerHousehold(ClientSession.getToken(), village.getId());
        JOptionPane.showMessageDialog(this, "Household registered: " + h.getHouseholdCode());
        saved = true;
        dispose();
    } catch (ServiceException e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Register", JOptionPane.WARNING_MESSAGE);
    } catch (RemoteException e) {
        JOptionPane.showMessageDialog(this, "Server not reachable");
    }
}

public boolean isSaved() { return saved; }
```
In the panel, `registerBtn`:
```java
try {
    java.awt.Frame owner = (java.awt.Frame) SwingUtilities.getWindowAncestor(this);
    RegisterHouseholdDialog d = new RegisterHouseholdDialog(owner);
    d.setVisible(true);                // modal: the next line runs only after the dialog closes
    if (d.isSaved()) {
        loadHouseholds();              // show the new row immediately
    }
} catch (Exception e) {
    JOptionPane.showMessageDialog(this, "Cannot open the form: " + e.getMessage());
}
```
- **Why a JDialog here:** registration is a short form *on top of* the list; **modal** means the user finishes or cancels before going back. Big screens go in `contentPanel` (JPanels); small pop-up forms are dialogs.
- `SwingUtilities.getWindowAncestor(this)` = "the window this panel is inside" (the Dashboard), so the dialog is centred on it.

---

## Step 10. Export: one reusable class `rw.uhis.util.TableExporter`

Export works **from the JTable**: the data is already on the screen, so there's no second server call, and the same class works for every future table (members, assessments, reports).

### CSV (plain Java, opens in Excel)
```java
public static void toCsv(JTable table, File file) throws IOException {
    TableModel m = table.getModel();
    try (PrintWriter out = new PrintWriter(file, StandardCharsets.UTF_8)) {
        out.print('﻿');                                  // BOM: Excel then reads accents correctly
        for (int c = 0; c < m.getColumnCount(); c++) {
            out.print((c > 0 ? "," : "") + quote(m.getColumnName(c)));
        }
        out.println();
        for (int r = 0; r < m.getRowCount(); r++) {
            for (int c = 0; c < m.getColumnCount(); c++) {
                out.print((c > 0 ? "," : "") + quote(String.valueOf(m.getValueAt(r, c))));
            }
            out.println();
        }
    }
}

private static String quote(String s) {                      // a comma inside a value must not split it
    return "\"" + s.replace("\"", "\"\"") + "\"";
}
```

### PDF (library OpenPDF, client `pom.xml`)
```xml
<dependency>
    <groupId>com.github.librepdf</groupId>
    <artifactId>openpdf</artifactId>
    <version>2.0.3</version>
</dependency>
```
```java
public static void toPdf(JTable table, File file, String title) throws Exception {
    TableModel m = table.getModel();
    Document doc = new Document(PageSize.A4.rotate());          // landscape: 8 columns fit
    PdfWriter.getInstance(doc, new FileOutputStream(file));
    doc.open();
    doc.add(new Paragraph(title, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16)));
    doc.add(new Paragraph("Exported " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                          + " by " + ClientSession.getUser().getFullname() + "\n\n"));
    PdfPTable pdf = new PdfPTable(m.getColumnCount());
    pdf.setWidthPercentage(100);
    for (int c = 0; c < m.getColumnCount(); c++) {
        PdfPCell head = new PdfPCell(new Phrase(m.getColumnName(c), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10)));
        head.setBackgroundColor(new java.awt.Color(0xEE, 0xF4, 0xFB));
        pdf.addCell(head);
    }
    for (int r = 0; r < m.getRowCount(); r++) {
        for (int c = 0; c < m.getColumnCount(); c++) {
            pdf.addCell(new Phrase(String.valueOf(m.getValueAt(r, c)), FontFactory.getFont(FontFactory.HELVETICA, 9)));
        }
    }
    doc.add(pdf);
    doc.close();
}
```
Imports come from `com.lowagie.text.*` and `com.lowagie.text.pdf.*` (OpenPDF 2.x). Pick those when NetBeans asks, not `java.awt.Font` / `Document` from another package.

### Print (built into Swing, nothing to add)
```java
householdSummaryTable.print(JTable.PrintMode.FIT_WIDTH,
        new MessageFormat("UHIS - Registered households"),
        new MessageFormat("Page {0}"));
```

### The buttons: let the user choose where to save
```java
private void exportCsvBtnActionPerformed(java.awt.event.ActionEvent evt) {
    if (householdSummaryTable.getRowCount() == 0) {
        JOptionPane.showMessageDialog(this, "Load the list first (View registered).");
        return;
    }
    JFileChooser fc = new JFileChooser();
    fc.setSelectedFile(new File("households.csv"));
    if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
        try {
            TableExporter.toCsv(householdSummaryTable, fc.getSelectedFile());
            JOptionPane.showMessageDialog(this, "Saved: " + fc.getSelectedFile().getName());
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Export failed: " + e.getMessage());
        }
    }
}
```
PDF: the same with `households.pdf` and `TableExporter.toPdf(table, file, "UHIS - Registered households")`.

Excel (`.xlsx`, Apache POI) comes with the reports step (§7 of the plan); CSV already opens in Excel.

---

## Test checklist

- [ ] Log in as ADMIN → Dashboard shows name + role (Step 0).
- [ ] Households → Register → village list shows the 6 villages → Save → "Household registered: UHIS202600001".
- [ ] Register again → `UHIS202600002` (the code increases).
- [ ] View registered → 2 rows with village, cell, sector, DRAFT, date, your name, 0 members.
- [ ] Export CSV → open in Excel: 2 rows, accents fine. Export PDF → landscape table. Print → print dialog.
- [ ] As a REGISTRATION_OFFICER of Kimironko: sees only Kimironko villages; as an ANALYST: no Register button, list visible.
- [ ] Server stopped → "Server not reachable", no crash.

## Viva sentences

- "The client only shows; every rule is on the server: the role check with `requireRole`, the sector check with `requireSector`, and the code generation in a `synchronized` method so two officers can't get the same number."
- "The list is loaded with `JOIN FETCH` because members are lazy, and I remove password hashes before any user object leaves the server."
- "Export works from the JTable model through one reusable `TableExporter`: CSV in plain Java, PDF with OpenPDF, printing with `JTable.print`."
