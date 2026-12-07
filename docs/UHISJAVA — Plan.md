# UHISJAVA — Unified Household Information System (Java final-term project)

**Course brief:** distributed Java application with Java RMI, Swing (JFrame), MVC + DAO, Hibernate. 40 marks.
**Due:** Saturday 19 Dec 2026. Because of the Sabbath, **finish by Friday 18 Dec, 17:30**; Saturday evening is buffer only.
**Git:** none. This project is **never pushed** and lives outside the PL/SQL repo, in `C:\uhis\UHISJAVA`.
**Not the PL/SQL project.** No dataset import, no forecasting, no budget allocation. Here, people register households **by hand** through the app.

---

## 1. The problem and the users

Local government staff record households, their members and living conditions on paper or in loose spreadsheets. Records get duplicated, nobody checks them, and programme enrolment (e.g. support programmes) can't be traced. UHIS gives one place to register a household, have a supervisor verify it, enrol it in programmes and report on it, with every action checked and logged.

| Role | Can do | Cannot do |
| --- | --- | --- |
| **ADMIN** | Manage users, roles, locations, programmes; view everything; audit log | — |
| **REGISTRATION_OFFICER** | Register/update households, members, assessments **in own sector only**; search/view | Approve assessments, manage users |
| **SUPERVISOR** | Approve / reject / return assessments; statistics; reports | Manage users |
| **ANALYST** | View **approved** data; reports and exports | Create, edit or delete anything |

**Security rule:** hiding buttons in Swing is only cosmetic. **Every remote method checks the session's role and active status on the server.**

---

## 2. Architecture

```
UHISClient28321  (Swing: views + controllers)      ← no database access, no Hibernate
        │  Java RMI (registry on port 5050)
        ▼
UHISServer28321  (remote → service → DAO → Hibernate)
        │                         │
        ▼                         ▼
PostgreSQL 18 (port 5432)     ActiveMQ (queue uhis.otp) → OTP consumer → Gmail SMTP
database: 28321_unified_household_information_system_db

UHISCommon28321  (small library used by BOTH apps: remote interfaces, DTOs, exceptions)
```

**Why a common library?** RMI needs the *same* interface and data classes on both sides. Keeping one copy avoids "class not found" and version mismatch errors. The brief's two apps are still the client and the server; the common jar is just shared code.

**Why DTOs instead of sending Hibernate entities over RMI?** Entities have lazy-loaded relationships that only work while the Hibernate session is open on the server. Sent to the client, they throw `LazyInitializationException` and can leak fields such as password hashes. The server converts entities to plain `Serializable` DTOs.

### Packages

```
UHISServer28321/src/main/java/rw/uhis/server/
  entity/      Hibernate @Entity classes
  dao/         GenericDao<T> + one DAO per entity (HouseholdDao, …)
  service/     business rules and transactions (HouseholdService, …)
  remote/      RMI implementations (HouseholdRemoteImpl extends UnicastRemoteObject)
  security/    SessionManager, PasswordHasher (BCrypt), Permission checks
  messaging/   OtpProducer (sends to ActiveMQ), OtpConsumer (listens, sends email)
  config/      HibernateUtil, AppConfig (reads server.properties)
  MainServer.java   starts the registry on 5050 and binds the services

UHISCommon28321/src/main/java/rw/uhis/common/
  remote/      HouseholdRemote, AuthRemote, … (extend java.rmi.Remote)
  dto/         HouseholdDTO, MemberDTO, …  (implements Serializable)
  exception/   custom exceptions (section 6)

UHISClient28321/src/main/java/rw/uhis/client/
  view/        JFrames: LoginFrame, OtpFrame, MainFrame, HouseholdFrame, …
  controller/  one per view; calls the remote services, shows JOptionPane messages
  util/        RmiClient (looks up services), TableModels, validators for input format
  MainClient.java
```

---

## 3. Database: entities and relationships

Database name (PostgreSQL needs quotes because it starts with a digit):
`CREATE DATABASE "28321_unified_household_information_system_db";`

| # | Entity | Key fields |
| --- | --- | --- |
| 1 | `Location` | id, name, level (DISTRICT/SECTOR/CELL/VILLAGE), parent → Location |
| 2 | `Role` | id, name |
| 3 | `AppUser` | id, username, passwordHash, fullName, email, phone, active, assignedSector → Location |
| 4 | `Household` | id, householdCode, village → Location, address, status (DRAFT/SUBMITTED/APPROVED/REJECTED/RETURNED), registeredBy, registeredAt |
| 5 | `HouseholdMember` | id, household, fullName, nationalId, gender, dateOfBirth, relationship (HEAD/SPOUSE/CHILD/…), education, employment, phone |
| 6 | `HouseholdAssessment` | id, household (unique), monthlyIncome, housingType, roofMaterial, waterSource, electricity, landSizeHa, assessedBy, status, supervisorComment, reviewedBy, reviewedAt |
| 7 | `GovernmentProgram` | id, code, name, description, active |
| 8 | `HouseholdProgram` | id, household, program, eligibilityPeriod (e.g. 2026/27), enrolledOn, status, verifiedBy |
| 9 | `AuditLog` | id, username, action, entityName, entityId, details, timestamp |
| 10 | `OtpNotification` | id, user, otpHash, channel (EMAIL), createdAt, expiresAt, attempts, used, deliveryStatus |

`AppUser` is used instead of `User` because `user` is a reserved word in PostgreSQL.

**Relationships required by the brief:**

| Type | Where | Mapping |
| --- | --- | --- |
| One-to-one | Household ↔ HouseholdAssessment | `@OneToOne(mappedBy="household")` / `@OneToOne @JoinColumn(unique=true)` |
| One-to-many | Household → HouseholdMember; Location → Household; Location → Location (parent/children) | `@OneToMany(mappedBy=…)` + `@ManyToOne` |
| Many-to-many | AppUser ↔ Role | `@ManyToMany @JoinTable(name="user_role")` |
| Many-to-many with data | Household ↔ GovernmentProgram | through the `HouseholdProgram` entity (two `@ManyToOne`) |

**Locations:** one table, four levels. Seed **one district** with 2–3 sectors and their real cells and villages. You collect the real names (from MINALOC/NISR lists); don't invent them. Officers get a sector; they may only register households in villages under that sector.

---

## 4. Login, OTP and the message broker

1. **LoginFrame**: username + password → `AuthRemote.login()`.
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

**Technical rules:**

| # | Rule | Where |
| --- | --- | --- |
| T1 | Required fields not empty | client (fast message) **and** server |
| T2 | Phone matches `^07[2389]\d{7}$` (Rwanda mobile) | client + server |
| T3 | National ID: 16 digits; date of birth valid and not in the future | client + server |
| T4 | Password ≥ 8 chars with a letter, a digit and a symbol | server (when an admin creates a user) |
| T5 | OTP: 6 digits, unused, unexpired, < 3 attempts | server |
| T6 | Referenced IDs exist (location, household, programme); numbers ≥ 0 (income, land size) | server + database constraints |

The client checks are only for convenience; **the server always checks again**. Every violation is shown with `JOptionPane`.

---

## 6. Custom exceptions (in UHISCommon, so the client knows them)

`UhisException` (base, checked) → `UnauthorizedAccessException`, `UserNotActiveException`, `InvalidCredentialsException`, `InvalidOtpException`, `HouseholdAlreadyExistsException`, `InvalidHouseholdException`, `InvalidAssessmentException`, `DuplicateEnrolmentException`, `ValidationException` (carries a list of field errors).

Remote methods declare `throws RemoteException, UhisException`. The server **catches database errors** (e.g. `ConstraintViolationException`), logs them, and throws a friendly `UhisException`. The client never sees an SQL error or stack trace.

---

## 7. Reports and export (all three)

| Report | PDF | Excel/CSV | Print |
| --- | --- | --- | --- |
| Households by district and sector | ✓ | ✓ | ✓ |
| Household profile (members + assessment) | ✓ | | ✓ |
| Members by age group and gender | ✓ | ✓ | |
| Assessments: pending / approved / rejected | ✓ | ✓ | ✓ |
| Programme participation by location | ✓ | ✓ | |

The **server** builds the report data (DTO lists). The **client** renders it: PDF with OpenPDF, Excel with Apache POI, printing with `JTable.print()`. The data comes from the server, so the client still has no database access.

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
| Persistence, DAO, relationships | 10 | 10 entities, all 3 relationship types, GenericDao, CRUD |
| Swing GUI + RMI | 8 | JFrames, JTable lists, JOptionPane, create/update/delete/search/view |
| Validation | 2 | B1–B6, T1–T6 |
| Reporting / export | 4 | PDF + Excel/CSV + print |
| Authentication / authorization | 2 | 4 roles, BCrypt, logout, server-side checks |
| OTP + message broker | 4 | ActiveMQ queue + email consumer |
| Custom exceptions | 2 | 9 exceptions, friendly messages |
| Viva | 5 | demo script below |

---

## 11. Build order (each step runs before the next starts)

| Step | What | Done when |
| --- | --- | --- |
| J0 | Installs; create the 3 Maven projects in NetBeans; create the database | All 3 build; pgAdmin shows the database |
| J1 | Entities + `hibernate.cfg.xml` (`hbm2ddl.auto=update` while developing) + seed roles, admin user, locations, programmes | Tables appear in pgAdmin with the right FKs |
| J2 | GenericDao + DAOs; services with rules B1–B6, T4–T6; AuditLog writes | A small `main` test creates a household with members |
| J3 | Remote interfaces + DTOs + implementations; `MainServer` on 5050; SessionManager + permission checks | Client stub can call `ping()` and get an `UnauthorizedAccessException` without a token |
| J4 | Login → OTP via ActiveMQ → email → verify → session; logout | Code arrives by email; 3 wrong codes block; expired code refused |
| J5 | Swing: Login, OTP, Main (role-based menu), Households, Members, Assessment, Verification, Programmes, Users, Locations, Audit | Full CRUD + search through JTable; all messages via JOptionPane |
| J6 | Reports: PDF, Excel, print | Each report opens/prints correctly |
| J7 | Polish UI (FlatLaf, icons, consistent layout), test every rule, rehearse the viva | Viva script runs top to bottom |

**Viva script:** start ActiveMQ → server → client; log in, OTP arrives by email; officer registers a household outside their sector → refused; registers inside it with a head → OK; duplicate national ID → refused; supervisor approves; analyst tries to edit → refused; enrol in a programme twice → refused; reports to PDF/Excel/print; deactivated user can't log in; audit log; logout. Be ready to explain any class and change a rule live.

---

## 12. Schedule for both projects (Sabbath respected: Friday stop 17:30, Saturday start 17:30)

| Day | PL/SQL UHIS (due Wed 16, 23:59) | UHISJAVA (due Sat 19) |
| --- | --- | --- |
| Mon 7 | Phase 0 + phase 1 | Evening: installs (J0) |
| Tue 8 | Phase 2 import + load report | — |
| Wed 9 | Phase 3 security, errors, audit | — |
| Thu 10 | Phase 4 core calculations | — |
| Fri 11 (until 17:30) | Phases 5 + 6 triggers, rules, forecast | — |
| Sat 12 (from 17:30) | Phase 7 Option B (start) | — |
| Sun 13 | Phase 7 finish (**safe point**) + phase 8 AI | — |
| Mon 14 | Phase 9 findings, README, screenshots, PDF report | Evening: J1 entities |
| Tue 15 | Phase 10 Electron **only if time** | J2 DAOs + services, J3 RMI |
| Wed 16 | Final checks, **push by noon** | Afternoon: J4 OTP + broker |
| Thu 17 | — | J5 Swing screens |
| Fri 18 (until 17:30) | — | J6 reports, J7 polish + rehearsal. **Finished.** |
| Sat 19 (from 17:30) | — | Buffer only |
