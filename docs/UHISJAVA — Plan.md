# UHISJAVA — URUGO Household Intelligence System (Java final-term project)

**Course brief:** distributed Java application with Java RMI, Swing (JFrame), MVC + DAO, Hibernate. 40 marks.
**Due:** Saturday 19 Dec 2026. Because of the Sabbath, **finish by Friday 18 Dec, 17:30**; Saturday evening is buffer only.
**Git:** own repo, https://github.com/sebatware/UHISJAVA (`C:\uhis\UHISJAVA`). **Since 8 Dec, GitHub holds this plan only**: both code projects (`UHISServer28321/`, `UHISClient28321/`) are git-ignored and stay on this PC (commits before 8 Dec still contain early code in the history; no force-push). Nothing from the PL/SQL project goes here. `server.properties` (passwords) is git-ignored.
**How it differs from the PL/SQL project:** PL/SQL imports the EICV survey and works at **district** level (forecasting, policy budgets). UHISJAVA works on **individual households registered by hand**, and its budget module estimates one household's needs and simulates one programme's budget.
**How we work:** you write most of the code; I explain the design, review, debug, and write the parts we agree on.

---

## 1. The problem and the users

Local government staff record households, their members and living conditions on paper or in loose spreadsheets. Records get duplicated, nobody checks them, and programme enrolment (e.g. support programmes) can't be traced. UHIS gives one place to register a household, have a supervisor verify it, enrol it in programmes and report on it, with every action checked and logged.

| Role | Can do | Cannot do |
| --- | --- | --- |
| **ADMIN** | Manage users, roles, locations, programmes; **configure budget parameters**; approve allocations; view everything; audit log | — |
| **REGISTRATION_OFFICER** | Register/update households, members, assessments, **income and monthly expenses**, **in own sector only**; search/view | Approve assessments, manage users, run simulations |
| **SUPERVISOR** | Approve / reject / return assessments; **review budget estimates; approve allocations**; statistics; reports | Manage users, change parameters |
| **ANALYST** | View **approved** data; **run allocation simulations**; reports and exports | Edit household data; approve anything |

Allocation approval is a **separate permission** (`APPROVE_ALLOCATION`), held by SUPERVISOR and ADMIN, and nobody may approve a simulation they created.

**Security rule:** hiding buttons in Swing is only cosmetic. **Every remote method checks the session's role and active status on the server.**

---

## 2. Architecture

**Setup decision (7 Dec): "hybrid".** Modern tools (Apache NetBeans 32, JDK 21, **Maven**, Hibernate 6) with the **same structure taught in class** (as in `TaxationManagementSystemRMIServerV9` / `...ClientV9`), so every part is familiar in the viva.

```
UHISClient28321  (Swing views built with the NetBeans GUI builder)   ← never touches the database
        │  Java RMI (registry on port 5050, one name per service)
        ▼
UHISServer28321  (controller/Server → service.implementation → dao → Hibernate)
        │                         │
        ▼                         ▼
PostgreSQL 18 (port 5432)     ActiveMQ (queue uhis.otp) → OTP consumer → Gmail SMTP
database: 28321_urugo_household_intelligence_system_db
```

**Like in class:**
- Two NetBeans projects only. The **client keeps its own copy** of the `model` and `service` packages, with **exactly the same package names and the same `serialVersionUID`**; otherwise RMI can't match the classes.
- The entities themselves (`implements Serializable`) travel over RMI; no separate DTO classes.
- `LocateRegistry.createRegistry(5050)` then `registry.rebind("household", new HouseholdServiceImpl())`, one name per service.
- Service implementations `extends UnicastRemoteObject implements XService`.

**What we do better than the class version (and why):**
1. **Maven instead of jars added by hand.** `pom.xml` lists the libraries and NetBeans downloads them. No more broken `file.reference` paths when a folder moves.
2. **Lazy loading.** Entities sent to the client must already contain what the screen needs. The DAO loads related data with `JOIN FETCH` before the session closes, otherwise the client gets `LazyInitializationException`. The client's `pom.xml` also includes `hibernate-core` (like the Hibernate library in the class client) so Hibernate's collection classes can be deserialised.
3. **No password hashes leave the server.** Before an `AppUser` is returned, the service sets `passwordHash = null` on the detached copy (the session is closed, so nothing is saved).
4. **Security inside every service method**, not in the view: `SecurityGuard.requireRole(token, "ADMIN", ...)` is the first line of each method (decision S1 A, 8 Dec). Login returns a random UUID **session token**; the server keeps `token -> user id` (SessionManager, 30 min sliding expiry) and **re-reads the user from the database on every call**, so a deactivation or role change applies at the next click. The client never sends its own role.
5. **`java.rmi.server.hostname`** is set as the first line of `Server.main` (default `127.0.0.1`, or the LAN IP passed as an argument for a client on another PC), before any object is exported, because the address is written into every stub.
6. **The client's model classes are plain serialisable POJOs**: the JPA annotations are removed on the client (serialisation compares only class name, fields and `serialVersionUID`). The client still needs `hibernate-core` because a loaded collection arrives as Hibernate's `PersistentSet`.

### Packages (same layout in both projects where shared)

```
UHISServer28321/src/main/java/rw/uhis/
  model/                    @Entity classes + enums (EHouseholdStatus, ERole, …)   ← copied to client
  service/                  remote interfaces (HouseholdService extends Remote)     ← copied to client
  exception/                custom exceptions (section 6)                           ← copied to client
  service/implementation/   HouseholdServiceImpl … (rules B1–B8, transactions)
  dao/                      HibernateUtil, one DAO per entity (HouseholdDao, …)
  security/                 SessionManager, SecurityGuard, PasswordHasher (BCrypt)
  messaging/                OtpProducer, OtpConsumer, MailSender
  controller/Server.java    hostname, first-start bootstrap (roles + first ADMIN typed in the console), registry on 5050 (static field), rebinds every service
  src/main/resources/META-INF/persistence.xml (unit UHISPU), server.properties (git-ignored)

UHISClient28321/src/main/java/rw/uhis/
  model/, service/, exception/   identical copies from the server
  view/        JFrames (.form + .java): LoginPage, OtpPage, Dashboard, HouseholdManagementPage, …
  util/        ClientSession (token + current user), RmiClient (registry lookup), TableHelper, InputValidator, ReportExporter
  Main.java
```

**Copying rule:** whenever a `model`, `service` or `exception` class changes on the server, copy it to the client straight away. A mismatch shows up as `InvalidClassException` or `ClassNotFoundException` at runtime, a classic viva question.

---

## 3. Database: entities and relationships

Database name (PostgreSQL needs quotes because it starts with a digit):
`CREATE DATABASE "28321_urugo_household_intelligence_system_db";`

| # | Entity | Key fields |
| --- | --- | --- |
| 1 | `Location` | id, name, level (DISTRICT/SECTOR/CELL/VILLAGE), parent → Location |
| 2 | `Role` | id, name |
| 3 | `AppUser` | id, username, passwordHash, fullName, email, phone, active, assignedSector → Location |
| 4 | `Household` | id, householdCode, village → Location, address, status (DRAFT/SUBMITTED/APPROVED/REJECTED/RETURNED), registeredBy, registeredAt |
| 5 | `HouseholdMember` | id, household, fullName, nationalId, gender, dateOfBirth, relationship (HEAD/SPOUSE/CHILD/…), education, inSchool, employment (FORMAL/INFORMAL/NONE), hasDisability, phone |
| 6 | `HouseholdAssessment` | id, household (unique), monthlyIncome, housingCondition (GOOD/MODERATE/POOR), roofMaterial, waterSource, electricity, foodSecurity (SECURE/MODERATE/SEVERE), landSizeHa, assessedBy, status, supervisorComment, reviewedBy, reviewedAt |
| 7 | `GovernmentProgram` | id, code, name, description, active |
| 8 | `HouseholdProgram` | id, household, program, eligibilityPeriod (e.g. 2026/27), enrolledOn, status, verifiedBy |
| 9 | `AuditLog` | id, username, action, entityName, entityId, details, timestamp |
| 10 | `OtpNotification` | id, user, otpHash, channel (EMAIL), createdAt, expiresAt, attempts, used, deliveryStatus |
| 11 | `HouseholdExpense` | id, household, month (YYYY-MM), category (FOOD/EDUCATION/HEALTH/HOUSING/OTHER), amount, recordedBy |
| 12 | `BudgetParameter` | id, version, foodPerPerson, educationPerChild, healthPerPerson, housingPerHousehold, elderlyExtra, disabilityExtra, active, createdBy, createdAt |
| 13 | `BudgetPrediction` | id, household, parameter → BudgetParameter, inputs used (members, children in school, elderly, disabled, income), estimatedNeeds, supportGap, calculatedAt, calculatedBy |
| 14 | `AllocationSimulation` | id, program → GovernmentProgram, availableBudget, totalAllocated, remaining, status (DRAFT/APPROVED/CANCELLED), createdBy, approvedBy, approvedAt |
| 15 | `BudgetAllocation` | id, simulation, prediction (unique within a simulation), recommendedAmount, fullyCovered |

`AppUser` is used instead of `User` because `user` is a reserved word in PostgreSQL.

**Relationships required by the brief:**

| Type | Where | Mapping |
| --- | --- | --- |
| One-to-one | Household ↔ HouseholdAssessment | `@OneToOne(mappedBy="household")` / `@OneToOne @JoinColumn(unique=true)` |
| One-to-many | Household → HouseholdMember; Location → Household; Location → Location (parent/children) | `@OneToMany(mappedBy=…)` + `@ManyToOne` |
| Many-to-many | AppUser ↔ Role | `@ManyToMany @JoinTable(name="user_role")` |
| Many-to-many with data | Household ↔ GovernmentProgram | through the `HouseholdProgram` entity (two `@ManyToOne`) |
| One-to-many (budget) | Household → HouseholdExpense; Household → BudgetPrediction; BudgetParameter → BudgetPrediction; AllocationSimulation → BudgetAllocation | `@OneToMany(mappedBy=…)` + `@ManyToOne` |

**Why `BudgetParameter` has versions:** when an admin changes an allowance, old estimates must still be reproducible. Each prediction points to the parameter version it used and stores its own input values, so changing the rates never silently changes a past result. Only one version is `active` at a time.

**Why a separate `AllocationSimulation`:** the same household estimate can appear in several "what if the budget were 5 M / 8 M?" simulations. The simulation is the header; `BudgetAllocation` rows are its lines (like an invoice and its items).

**Locations:** one table, four levels. Seed **one district** with 2–3 sectors and their real cells and villages. You collect the real names (from MINALOC/NISR lists); don't invent them. Officers get a sector; they may only register households in villages under that sector.

### 3a. Relationships as built (code state at end of 8 Dec 2026)

All 15 entities and 15 tables exist (Hibernate `update` mode). Every relationship written so far is a `@ManyToOne`, owned by the "many" side, with a `@JoinColumn`. Hibernate table names come from the entity names (PostgreSQL lowercases them), except `appusers`, `locations` and `roles` (set with `@Table`).

| # | Entity (table) | Field | → Points to | Join column (FK) | Meaning |
| --- | --- | --- | --- | --- | --- |
| 1 | Location (`locations`) | `parent` | Location | `parent_id` | Level above (null for a DISTRICT); self-reference |
| 2 | AppUser (`appusers`) | `role` | Role | `role_fk` | The user's role |
| 3 | AppUser | `location` | Location | `assigned_sector` | Sector an officer works in |
| 4 | Household | `location` | Location | `household_location` | Village the household lives in |
| 5 | Household | `registeredBy` | AppUser | `registeredBy` | Officer who registered it |
| 6 | HouseholdMember | `household` | Household | `household` | Household the person belongs to |
| 7 | HouseholdAssessment | `household` | Household | `household` (**UNIQUE**) | **`@OneToOne`** since 8 Dec: one assessment per household (J2) |
| 8 | HouseholdAssessment | `reviewedBy` | AppUser | `reviewedBy` | Supervisor who reviewed it |
| 9 | HouseholdProgram | `household` | Household | `household_id` | Join entity: the enrolled household |
| 10 | HouseholdProgram | `governmentProgram` | GovernmentProgram | `governmentprogram_id` | Join entity: the programme |
| 11 | HouseholdProgram | `verifiedBy` | AppUser | `verifiedBy` | Who verified the enrolment |
| 12 | AuditLog | `performedBy` | AppUser | `auditedUser` | Who did the action |
| 13 | OtpNotification | `user` | AppUser | `userreceivingOtp` | Whose OTP it is |
| 14 | HouseholdExpenses | `household` | Household | `household_fk` | Whose expense |
| 15 | HouseholdExpenses | `recordedBy` | AppUser | `recordedBy` | Who entered it |
| 16 | BudgetParameter | `createdBy` | AppUser | `createdBy` | Who created this rate version |
| 17 | BudgetPrediction | `budgetParameter` | BudgetParameter | `budgetParameter` | Rate version used |
| 18 | BudgetPrediction | `household` | Household | `household` | Whose prediction |
| 19 | BudgetPrediction | `calculatedBy` | AppUser | `calculatedBy` | Who ran it |
| 20 | AllocationSimulation | `governmentProgram` | GovernmentProgram | `governmentProgram` | Programme whose budget is split |
| 21 | AllocationSimulation | `createdBy` | AppUser | `createdBy` | Maker (four-eyes rule) |
| 22 | AllocationSimulation | `approvedBy` | AppUser | `approvedBy` | Checker; must differ from `createdBy` |
| 23 | BudgetAllocation | `allocationSimulation` | AllocationSimulation | `allocationSimulation` | Simulation this line belongs to |
| 24 | BudgetAllocation | `household` | Household | `household_id` | Household that receives the amount |

| 25 | Household | `householdMembers` | HouseholdMember (Set) | none: `mappedBy = "household"` | **`@OneToMany`** since 8 Dec (J1): the reverse view of row 6 |

`GovernmentProgram` and `Role` point to nothing; they are only pointed to.

**Delete rule (decided 7 Dec):** block and explain. Each DAO that holds a link to Household has `countByHousehold(int)` (returns -1 on error). The service refuses to delete when the count is not 0. Open question: should a DRAFT AllocationSimulation delete its own BudgetAllocation lines in one transaction?

**Household code (decided 7 Dec):** generated by the server as `UHIS` + year + 5 digits (`UHIS202600001`), in a `synchronized` service method, plus `@Column(unique = true, nullable = false, length = 13)`.

### Relationship types (decided and built 8 Dec): §10 asks for all 3

| # | Type | Where | Decision |
| --- | --- | --- | --- |
| J1 | **One-to-many** | `Household.householdMembers`: `@OneToMany(mappedBy = "household")`, `Set<HouseholdMember>` | A. No new column: the foreign key stays in `householdmember.household`; `mappedBy` names the owning field. LAZY: load with `LEFT JOIN FETCH` before sending over RMI |
| J2 | **One-to-one** | `HouseholdAssessment.household`: `@OneToOne @JoinColumn(name = "household", unique = true)` | A. One current assessment per household; a re-assessment updates it and the old values go to the AuditLog. `UNIQUE (household)` verified in PostgreSQL |
| J3 | **Many-to-many** | `HouseholdProgram` (join entity: Household <-> GovernmentProgram, with its own data) | B. A user keeps ONE role. In the report and viva: "the link carries data (dates, status, verifier), so it is mapped as a join entity with two `@ManyToOne`, the JPA best practice for a many-to-many with attributes" |

Verified 8 Dec after dropping and recreating the 15 (empty) tables: `UNIQUE (householdcode)`, `UNIQUE (householdassessment.household)`, 24 foreign keys, no members column in `household`. Learned: `mappedBy` together with `@JoinColumn` stops Hibernate at startup (`AnnotationException`).

### Progress log

- **7 Dec.** J0 installs and projects; 15 entities; HibernateUtil; one DAO per entity with `countByHousehold` (returns -1 on error).
- **8 Dec.** Relationships J1-J3 (above). `searchById(int)` everywhere. `HouseholdDao.findLastCodeOfYear` (fixed-width codes make `MAX` safe; errors propagate on purpose). Server side of login: `ServiceException`; `SessionManager`, `PasswordHasher` (jBCrypt, cost 12), `SecurityGuard` (`requireUser`, `requireRole`, `requireSector`); `AuthService` + `AuthServiceImpl` (login / logout / currentUser, hash set to null); `controller.Server` (hostname, bootstrap of 4 roles + first ADMIN, registry 5050, `"auth"`). Client project created with the copied `model` (annotations removed), `service`, `exception`; the first RMI login call reached the server. Bugs met: a missing `!` in the password check (would accept any wrong password); the registry garbage-collected when only a local variable held it (fix: static field); `exec.mainClass` still pointing to the deleted starter class.

- **13 Dec.** OTP by real email (step 3 before step 2), and the main window layout (both below).

### OTP by email (13 Dec): what was done and why

| What | Why |
| --- | --- |
| `rw.uhis.messaging.EmailSender.sendOtp(to, fullName, code)`: Jakarta Mail (`angus-mail` 2.0.3) to `smtp.gmail.com`, port 587, `mail.smtp.auth` and `mail.smtp.starttls.enable` | SMTP is the protocol for sending mail; STARTTLS encrypts the connection, and Gmail refuses unencrypted logins |
| Gmail **app password** (16 letters, needs 2-Step Verification), read from `UHISServer28321/server.properties` (`mail.username`, `mail.app.password`) | the real Gmail password is never used; the file is git-ignored and lives **only on the server**, because the client is handed out to users |
| `OtpManager.issue` sets `DELIVERED` only after `Transport.send` succeeds; on `MessagingException` it sets `NOT_DELIVERED` and prints the code in the server console | the status tells the truth, and the console fallback keeps the demo working without internet |
| Removed `PENDING.remove(pendingToken)` before the code check in `verify` | it threw the token away after the first try, so the 3 attempts could never happen |

**Problems met:**
- NetBeans auto-imported `org.hibernate.Session` instead of `jakarta.mail.Session`; an exact import beats `jakarta.mail.*`.
- No `setRecipients(TO)`.
- The `starttls` key was missing `.enable`.
- `server.properties` was in the client project, with the key `mail.password` instead of `mail.app.password`.

**Still to do:** the HTML template with the logo (multipart/related, `cid:logo`), and then ActiveMQ between `issue` and the email (§4).

### Main window `Dashboard` (13 Dec): layout and reasons

The first version used **Free Design** (GroupLayout) everywhere, with fixed pixel gaps. Nothing stretched when the window was maximised, and there was no proper place for the content area. It was rebuilt with **BorderLayout** and **GridLayout**. These are standard Swing layouts that resize by themselves, and they are still edited in the NetBeans Design tab (the `.form` file).

```
jPanel1 (BorderLayout)
├── headerPanel    NORTH   BorderLayout: logoLabel (WEST)  |  profilePanel (EAST: nameLabel, roleLabel)
├── menuPanel      WEST    BorderLayout: menuButtonsPanel (NORTH, GridLayout 0x1) | logoutBtn (SOUTH)
└── mainArea       CENTER  BorderLayout
    ├── statsPanel     NORTH   GridLayout 1x4, gap 16: households / members / pending / programmes cards
    └── contentPanel   CENTER  BorderLayout: the selected screen is shown here
```

| Decision | Reason |
| --- | --- |
| BorderLayout for the frame: header NORTH, menu WEST, main area CENTER | CENTER takes all the space that is left, so the content grows with the window, and the header and menu keep their size |
| Menu = buttons in a GridLayout(0, 1) at NORTH, Log Out at SOUTH | `0` rows means "as many as needed", so a new button needs no layout work; Log Out always stays at the bottom |
| Stats = GridLayout(1, 4) | the 4 cards always have the same width, whatever the screen size |
| Each card = title label NORTH + value label CENTER | `householdsValue`, `membersValue`, ... are filled from the server later |
| `contentPanel` (BorderLayout, white, thin border) with a placeholder "Choose an item in the menu" | one place where every screen is shown; `showPanel(panel)` = `removeAll()`, `add(panel, CENTER)`, `revalidate()`, `repaint()` |
| Screens shown in `contentPanel` are **JPanel Forms**, not JFrames | a JFrame is a window and can't be placed inside a panel; a JPanel Form has the same Design tab |
| A new panel instance on each click, instead of CardLayout | the screen always shows fresh data from the server, and the code stays simple |
| Meaningful names (`headerPanel`, `menuPanel`, `statsPanel`, `contentPanel`, `usersBtn`) | easier to read and to explain in the viva than `jPanel3` or `jPanel12` |
| Constructor: `setLocationRelativeTo(null)` then `setExtendedState(MAXIMIZED_BOTH)` | a dashboard is used full screen |
| Colours: header blue `#105CAF` with white text, menu `#F4F7FC`, cards `#EEF4FB` | the same palette as `Theme` and the login screens |

**Role-based menu (next):** `applyRole()` hides the buttons a role can't use. Hiding is only for the user's comfort; the **server** still checks every remote call with `SecurityGuard.requireRole`, so a modified client gains nothing.

### `VerifyOtp` screen (15 Dec): layout and reasons

The first version was in Free Design with fixed positions, a "Message.." placeholder and no way back. It was rebuilt with the same BorderLayout and GridLayout approach as the Dashboard, so the code can be edited in the Design tab:

```
jPanel1 (BorderLayout, white, padding 28/40)
├── topPanel      NORTH   logoLabel | titleLabel "Verify it's you" | messageLabel (masked email, from the server)
├── codePanel     CENTER  codeHintLabel | otpTxt (big, centred) | expiryLabel "Works once, expires in 5 minutes"
└── buttonsPanel  SOUTH   GridLayout(2,1): verifyBtn (blue) | backBtn "Back to login" (link style)
```

| Decision | Reason |
| --- | --- |
| Big centred code field (Segoe UI 26) on a light-blue background | the one thing the user must do on this screen is obvious |
| Enter in the field = VERIFY (`otpTxtActionPerformed` calls `verifyBtn.doClick()`) | keyboard users don't need the mouse; one code path for both |
| "Back to login" link | a user who typed the wrong account isn't stuck (the pending OTP simply expires) |
| Window not resizable, sized by `pack()` | a small dialog-like screen has no reason to stretch |
| Masked address in two centred lines (HTML in the JLabel) | the user sees *which* mailbox to check, but never the full address |

### ⚠ RESUME HERE (Java)

**Next:**
1. Dashboard: `loadProfile()` and `applyRole()` in the constructor.
2. Logout calls `auth.logout(token)` on the server, then `ClientSession.clear()`.
3. `VerifyOtp` opens `Dashboard` after a correct code.
4. Step 3: `UsersPanel` (a JPanel Form made from `CreatingUsers`) shown with `showPanel`.

Then: the HTML email template, ActiveMQ, `UserService`, and the household screens.

**Older notes.** Done 9-10 Dec: logo (`icons/urugo_login.png`, `urugo_icon_*.png`), `Theme` (white Nimbus, blue #105CAF, Segoe UI), `UHISHome` -> `LoadingDialog` (SwingWorker checks the RMI server) -> `LoginToUHIS` -> `VerifyOtp` (JFrame). **OTP step 1 works** (CONSOLE delivery): `OtpManager.issue` (SecureRandom 6 digits, BCrypt hash, 5 min, pending token, code never returned to the client) and `verify` (3 attempts, expiry, used); `AuthService.verifyOtp` returns the session token.

1. Polish `OtpManager`: remove the pending token and say "Please log in again" in the 3 dead-code checks; `channel = "EMAIL"`.
2. OTP step 2: ActiveMQ 6.4.0 (`C:ctivemq`), queue `uhis.otp`: `OtpProducer` (in `issue`) + `OtpConsumer` (MessageListener) with `otp.delivery=CONSOLE|EMAIL` in `server.properties` (git-ignored).
3. OTP step 3: Gmail SMTP with Jakarta Mail (angus-mail), app password in `server.properties`; consumer sets DELIVERED / NOT_DELIVERED.
4. Then: main window by role, `UserService` + Users screen, `HouseholdService` + household screens.

---

## 3b. Budget Intelligence module (household needs, support gap, allocation)

**What it estimates:** both. (1) The household's **estimated monthly living needs**, and (2) its **support gap** = needs − income (never below 0). The result is labelled *"Indicative estimate — not an approved benefit"* everywhere it's shown.

**Inputs** come from data already entered: members (count, age from date of birth, `inSchool`, `hasDisability`), the assessment (`monthlyIncome`, housing, food security) and the active `BudgetParameter`.

**Formula (deterministic, transparent):**
```
needs = members        × foodPerPerson
      + childrenInSchool × educationPerChild
      + members        × healthPerPerson
      + housingPerHousehold
      + elderly (60+)  × elderlyExtra
      + disabled       × disabilityExtra
gap   = max(0, needs − monthlyIncome)
```
Example with demo rates (25,000 / 15,000 / 5,000 / 30,000): 5 members, 2 in school, income 120,000 → needs 200,000, gap **80,000 RWF**. These rates are **demonstration assumptions, not official Rwandan rates**, and the admin can change them.

**Using real expenses:** when `HouseholdExpense` rows exist for a month, the screen shows *estimated vs actual* side by side, so the parameters can be checked and adjusted. This is a comparison only; it doesn't change the formula.

**Allocation simulator** (ANALYST runs it, SUPERVISOR/ADMIN approves):
1. Choose a programme and an available budget, e.g. 5,000,000 RWF.
2. Eligible households = APPROVED assessment, gap > 0, using each one's latest prediction.
3. If total gaps ≤ budget: everyone gets their full gap.
   Otherwise **proportional**: `allocation = budget × gap / totalGaps`, rounded **down** to the nearest 100 RWF.
4. Show: each household's needs, gap, recommended amount, *fully covered* yes/no, the total, and the remaining budget (including rounding leftovers).
5. Saved as DRAFT. Approval changes the status only; it **never pays anything automatically**.

Why proportional: it's easy to explain in the viva, treats everyone by the same rule, and can never exceed the budget. A possible extension is priority-first (largest gap or disability first); mention it as future work.

**Service (server):** `HouseholdBudgetService`
- `BudgetPrediction calculateEstimate(token, householdId)` — checks permission, loads data via DAOs, applies the formula, saves a `BudgetPrediction`, returns it.
- `AllocationSimulation simulateAllocation(token, programId, availableBudget)` (returned with its allocation lines already loaded)
- `void approveSimulation(token, simulationId)`
- `BudgetParameter activateParameters(token, newValues)` — creates a new version, deactivates the old one.
- `List<EstimateVsActualRow> compareWithExpenses(token, householdId)` (`EstimateVsActualRow` is a small `Serializable` report class in `model.report`, not an entity)

All calculations run on the **server**. Swing only sends the request through RMI and shows the result.

---

## 4. Login, OTP and the message broker

(Built 8 Dec: steps 1-2 and 6-7 with `AuthService`; until the OTP exists, `login` returns the session token directly and refusals are `ServiceException`.)

1. **LoginFrame**: username + password → `AuthService.login()`.
2. **Server**: find the user, check `active` (else `UserNotActiveException`), check the BCrypt hash (else `InvalidCredentialsException`, same message for wrong user or password).
3. **Server** creates a 6-digit OTP with `SecureRandom`, stores only its **hash**, expiry **5 min**, attempts 0, and puts a message `{otpId, email, code}` on the ActiveMQ queue `uhis.otp`. Login returns a *pending* token.
4. **OtpConsumer** (a JMS `MessageListener`, running separately from the request) sends the email via Gmail SMTP with Jakarta Mail and sets `deliveryStatus = SENT` (or `FAILED`).
5. **OtpFrame**: user types the code → `AuthRemote.verifyOtp(pendingToken, code)`. Wrong → attempts + 1; after **3** wrong attempts or after expiry, it's dead (`InvalidOtpException`). Correct → marked used, and the server returns a **session token** + the user's roles.
6. **MainFrame** shows only the permitted modules. Every later call sends the session token, and the server re-checks the role.
7. **Logout** → `AuthRemote.logout(token)`: the server removes the session; the client returns to LoginFrame.

**Real email setup:** turn on 2-step verification on the Gmail account and create an **app password**. Store it in `server.properties` (outside the source code). **Demo-day fallback:** a setting `otp.delivery=EMAIL|CONSOLE`. If the network fails, switch to CONSOLE and the consumer prints the OTP in the server window; the broker part is unchanged.

---

## 5. Validation rules

**Business rules (server side, in services):**

| # | Rule | Exception |
| --- | --- | --- |
| B1 | A household must have exactly one member with relationship HEAD before it can be submitted | `InvalidHouseholdException` |
| B2 | No duplicate: a national ID can belong to only one active household member | `HouseholdAlreadyExistsException` |
| B3 | A household must be in a valid VILLAGE, and an officer may only register in villages of their own sector | `UnauthorizedAccessException` |
| B4 | Only a SUPERVISOR can approve/reject/return an assessment, and not one they entered themselves | `UnauthorizedAccessException` |
| B5 | A household cannot be enrolled twice in the same programme for the same eligibility period, and only if its assessment is APPROVED | `DuplicateEnrolmentException` |
| B6 | Only APPROVED assessments appear in official reports; an approved assessment can't be edited | `InvalidAssessmentException` |
| B7 | A budget estimate needs an APPROVED assessment and an active parameter version | `InvalidAssessmentException` |
| B8 | A simulation can't allocate more than the available budget, and a simulation can't be approved by the user who created it | `BudgetRuleException` |

**Technical rules:**

| # | Rule | Where |
| --- | --- | --- |
| T1 | Required fields not empty | client (fast message) **and** server |
| T2 | Phone matches `^07[2389]\d{7}$` (Rwanda mobile) | client + server |
| T3 | National ID: 16 digits; date of birth valid and not in the future | client + server |
| T4 | Password ≥ 8 chars with a letter, a digit and a symbol | server (when an admin creates a user) |
| T5 | OTP: 6 digits, unused, unexpired, < 3 attempts | server |
| T6 | Referenced IDs exist (location, household, programme); numbers ≥ 0 (income, land size, expenses, budget, parameter amounts) | server + database constraints |

The client checks are only for convenience; **the server always checks again**. Every violation is shown with `JOptionPane`.

---

## 6. Custom exceptions (package `rw.uhis.exception`, copied to the client so it knows them)

`UhisException` (base, checked) → `UnauthorizedAccessException`, `UserNotActiveException`, `InvalidCredentialsException`, `InvalidOtpException`, `HouseholdAlreadyExistsException`, `InvalidHouseholdException`, `InvalidAssessmentException`, `DuplicateEnrolmentException`, `BudgetRuleException`, `ValidationException` (carries a list of field errors).

**As built (8 Dec):** one checked `ServiceException` (message written for the user). Subclasses are added only where the client must react differently (e.g. `InvalidOtpException` to return to the OTP screen). `RemoteException` = the system failed (server unreachable); `ServiceException` = a rule said no.

Remote methods declare `throws RemoteException, ServiceException`. The server **catches database errors** (e.g. `ConstraintViolationException`), logs them, and throws a friendly `UhisException`. The client never sees an SQL error or stack trace.

---

## 7. Reports and export (all three)

| Report | PDF | Excel/CSV | Print |
| --- | --- | --- | --- |
| Households by district and sector | ✓ | ✓ | ✓ |
| Household profile (members + assessment) | ✓ | | ✓ |
| Members by age group and gender | ✓ | ✓ | |
| Assessments: pending / approved / rejected | ✓ | ✓ | ✓ |
| Programme participation by location | ✓ | ✓ | |
| Household budget estimate (needs, gap, inputs, parameter version) | ✓ | | ✓ |
| Allocation simulation (per household, total, remaining, not fully covered) | ✓ | ✓ | ✓ |

The **server** builds the report data (lists of entities or small `model.report` row classes). The **client** renders it: PDF with OpenPDF, Excel with Apache POI, printing with `JTable.print()`. The data comes from the server, so the client still has no database access.

---

## 8. Libraries (Maven) — check the latest versions on Maven Central when creating the projects

| Library | Used for | Project |
| --- | --- | --- |
| `org.hibernate.orm:hibernate-core` (6.x) | persistence | server |
| `org.postgresql:postgresql` (42.7.x) | JDBC driver | server |
| `org.mindrot:jbcrypt` (0.4) | password hashing | server |
| `org.apache.activemq:activemq-client` (6.x, Jakarta JMS) | message broker client | server |
| `org.eclipse.angus:angus-mail` (Jakarta Mail) | sending the OTP email | server |
| `com.github.librepdf:openpdf` | PDF export | client |
| `org.apache.poi:poi-ooxml` | Excel export | client |
| `com.formdev:flatlaf` | modern Swing look (the brief marks UI/UX) | client |
| `com.toedter:jcalendar` | date picker for dates of birth | client |
| `org.junit.jupiter:junit-jupiter` (5.x, test scope) | unit tests for the budget formula and allocation | server |

---

## 9. Installs needed

1. **JDK 21** (Adoptium): https://adoptium.net/temurin/releases/?version=21
2. **Apache NetBeans** (current release; the installed 8.2 can't run modern Hibernate): https://netbeans.apache.org/front/main/download/
3. **ActiveMQ Classic** (6.x): https://activemq.apache.org/components/classic/download/. Unzip to `C:\activemq`, run `bin\activemq start`, console at http://localhost:8161 (admin/admin).
4. PostgreSQL 18 and pgAdmin 4: **already installed and running on port 5432**.
5. A Gmail account with 2-step verification and an **app password**.

---

## 10. Marks → where they're earned

| Requirement | Marks | Delivered by |
| --- | --- | --- |
| Client app named correctly | 1 | `UHISClient28321` |
| Server app named correctly | 1 | `UHISServer28321` |
| RMI registry on 5000–5500, remote methods | 1 | `MainServer` on port 5050 |
| Persistence, DAO, relationships | 10 | 15 entities, all 3 relationship types, GenericDao, CRUD |
| (real-world value, viva) | — | Budget Intelligence module: needs estimate, support gap, allocation simulator |
| Swing GUI + RMI | 8 | JFrames, JTable lists, JOptionPane, create/update/delete/search/view |
| Validation | 2 | B1–B6, T1–T6 |
| Reporting / export | 4 | PDF + Excel/CSV + print |
| Authentication / authorization | 2 | 4 roles, BCrypt, logout, server-side checks |
| OTP + message broker | 4 | ActiveMQ queue + email consumer |
| Custom exceptions | 2 | 9 exceptions, friendly messages |
| Viva | 5 | demo script below |

---

## 11. Build order (each step runs before the next starts)

Status 8 Dec: **J0 done; J1 done** (seed: roles + first admin so far); **J2 done for DAOs** (services start with J3); **J3 half done** (AuthService, SessionManager, SecurityGuard, Server on 5050; other services to do).

| Step | What | Done when |
| --- | --- | --- |
| J0 | Installs; create the 2 Maven projects (Java with Maven → Java Application) in NetBeans 32; create the database | Both build; pgAdmin shows the database |
| J1 | Entities + `hibernate.cfg.xml` (`hbm2ddl.auto=update` while developing) + seed roles, admin user, locations, programmes | Tables appear in pgAdmin with the right FKs |
| J2 | GenericDao + DAOs; services with rules B1–B6, T4–T6; AuditLog writes | A small `main` test creates a household with members |
| J3 | Remote service interfaces + implementations; `controller/Server` on 5050; copy model/service/exception to the client; SessionManager + permission checks | Client stub can call `ping()` and get an `UnauthorizedAccessException` without a token |
| J4 | Login → OTP via ActiveMQ → email → verify → session; logout | Code arrives by email; 3 wrong codes block; expired code refused |
| J5 | Swing: Login, OTP, Main (role-based menu), Households, Members, Assessment, Verification, Programmes, Users, Locations, Audit | Full CRUD + search through JTable; all messages via JOptionPane |
| J5b | Budget module: `HouseholdBudgetService` (+ unit tests of the formula and the proportional split), Parameters screen, Estimate screen, Expenses screen, Simulator screen | Example household gives 80,000; a 5 M simulation never exceeds 5 M; creator can't approve |
| J6 | Reports: PDF, Excel, print | Each report opens/prints correctly |
| J7 | Polish UI (FlatLaf, icons, consistent layout), test every rule, rehearse the viva | Viva script runs top to bottom |

**Viva script:** start ActiveMQ → server → client; log in, OTP arrives by email; officer registers a household outside their sector → refused; registers inside it with a head → OK; duplicate national ID → refused; supervisor approves; analyst tries to edit → refused; enrol in a programme twice → refused; **calculate the household's budget estimate; analyst simulates a budget allocation; the same analyst tries to approve → refused; supervisor approves**; reports to PDF/Excel/print; deactivated user can't log in; audit log; logout. Be ready to explain any class and change a rule live (e.g. a parameter rate or the rounding rule).

**Career note:** the formula and the allocation split are pure functions, so they are the best place to write your first **JUnit 5** tests. Interviewers like seeing tests, and they will catch rounding mistakes before the viva.

---

## 12. Schedule: both projects in parallel (Sabbath respected: Friday stop 17:30, Saturday start 17:30)

**Revised 9 Dec.** The PL/SQL deadline moved to **Sat 12 Dec** (finished Fri 11 before 17:30), so PL/SQL gets all the time until then and Java restarts **Sat 12 at 17:30**. Java was already ahead (J3 half done on 8 Dec).

| Day | UHISJAVA (due Sat 19; finished Fri 18 before 17:30) |
| --- | --- |
| Mon 7 - Tue 8 | J0, J1, J2 (DAOs), J3 half: login server side, Server on 5050, client project (done) |
| Wed 9 - Fri 11 | PL/SQL only (final push Fri 11 by 15:00) |
| Sat 12 (**from 17:30**) | Login fixes + 3 tests; main window by role; `UserService` + Users screen |
| Sun 13 | `HouseholdService` (code, sector rule B3, block-delete, members B1/B2) + Households and Members screens |
| Mon 14 | Assessment + supervisor verification (B4, B6); Locations screen; AuditLog writes |
| Tue 15 | Programmes + enrolment (B5); J4: OTP through ActiveMQ + Gmail (console fallback) |
| Wed 16 | J5b budget module: parameters, estimate (B7), expenses, allocation simulator (B8) + JUnit tests |
| Thu 17 | J6 reports: PDF, Excel, print; J7 polish (FlatLaf) |
| Fri 18 (**stop 17:30**) | Test every rule, viva rehearsal. **Finished.** |
| Sat 19 (**from 17:30**) | Buffer only; submit |

**Optional items (only if ahead of schedule):** PL/SQL Electron app (phase 10) and Excel card import (phase 2b); Java priority-first allocation and estimate-vs-actual charts.
