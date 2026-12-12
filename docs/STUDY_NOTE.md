# UHIS: what I must know for the presentation

Every answer points to the exact file, so I can open it if the lecturer asks.
The repo is `C:\uhis\repo`; the database scripts are in `C:\uhis\repo\db`.

---

## 1. URUGO and URUGO_API: why two schemas

| | URUGO | URUGO_API |
|---|---|---|
| What it is | The **owner**: all tables, views, triggers and business packages | The **door**: only the interface packages |
| What it holds | 26 tables, 8 views, 10 triggers, 12 packages | 3 packages: `PKG_UHIS_API`, `PKG_UHIS_CLI`, `PKG_ASK` |
| Rights | Owns everything | **EXECUTE only** on the URUGO packages. **No SELECT, INSERT or UPDATE on any table** |
| Who connects | Me, for installing and checking (and the scheduler job) | Users: the CLI menu and the desktop app |

**Why (decisions D20 and D21):** URUGO_API has no table rights, so a user cannot read or change any table directly. Every action has to go through a URUGO package, and every package starts with the role check and applies the business rules. Nothing can bypass the rules.

**If asked "prove it":** connect as URUGO_API and run `SELECT * FROM urugo.household;`. You get **ORA-00942** (table or view does not exist), because there is no grant.

The grants are in `db/03_packages/99_api_grants.sql` and `db/01_tables/99_grants.sql`.

---

## 2. How login works

**Files:** `db/03_packages/05_pkg_security_body.sql` (procedure `login`, about line 103).

1. The user types a username and password. Scripts use `ACCEPT ... HIDE`, so the password is never shown or stored in a file.
2. `pkg_security.login(username, password)`:
   1. Finds the user in **SYSTEM_USER** (the username is lower-cased and trimmed).
   2. Checks the password: it computes **SHA-256(salt + password)** with `STANDARD_HASH` and compares it with the stored `password_hash`. The hash is stored as `salt$hash`; the random salt means two equal passwords give two different hashes. The password itself is **never stored**.
   3. **Unknown user and wrong password get the same error**, `-20010 Login failed`, so the error gives no hint which usernames exist. This is written to the audit log as `LOGIN_FAILED`.
   4. If the account is not ACTIVE: `-20013 Account is inactive`, audited as `LOGIN_REFUSED`.
   5. The service account `uhis_scheduler` can never log in with a password.
   6. On success, it saves the user in **package variables**: `g_user_id`, `g_username`, `g_role`, `g_district_id`. These belong to my database session only. It also calls `DBMS_SESSION.SET_IDENTIFIER` (so the DBA sees who it is in V$SESSION) and audits `LOGIN`.
3. **Every action afterwards** calls `pkg_security.require_role('ANALYST,ADMIN', ...)`. That procedure:
   1. Refuses if nobody is logged in: `-20011`.
   2. **Reads the status and role from the table again**, so a deactivation or a role change counts **at once**, even for someone already logged in.
   3. Refuses an inactive account (`-20013`) and ends the session.
   4. Refuses the wrong role (`-20012`) and audits `ACCESS_DENIED`.
4. `logout` audits `LOGOUT` and clears the variables.

**A district officer** has a `district_id`. The reports and Ask UHIS filter by it, so the officer only sees their own district.

---

## 3. How many packages, and how to see them

**15 packages: 12 in URUGO and 3 in URUGO_API.**

| Package | Job |
|---|---|
| `PKG_ERRORS` | All error codes and messages (named exceptions) |
| `PKG_AUDIT` | Writes AUDIT_LOG (who, what, when, old and new value) |
| `PKG_SECURITY` | Login, logout, role check, users, passwords |
| `PKG_IMPORT` | Loads staging into the real tables, cleans, rejects (BULK COLLECT + FORALL) |
| `PKG_ASSESSMENT` | Computes each household's need (VULNERABILITY_ASSESSMENT) |
| `PKG_SCENARIO` | Budget scenarios: create, allocate, submit, approve, versions (Q2) |
| `PKG_MUTUELLE` | Mutuelle affordability simulator (Q3, rule R4) |
| `PKG_INFRASTRUCTURE` | Water and electricity connection ranking (Q4) |
| `PKG_FORECAST` | Two forecast methods, backtest, the 2027 forecast (Q6) |
| `PKG_REPORTS` | Read-only reports (cursors) for Q1 to Q6, audit and load report |
| `PKG_ASK_DATA` | The facts for the AI, filtered by role |
| `PKG_PIPELINE` | One-call reload (import, assessment, forecast) and the automatic scheduler job |
| `PKG_UHIS_API` *(URUGO_API)* | Functions and cursors for any client (the desktop app uses it) |
| `PKG_UHIS_CLI` *(URUGO_API)* | Option B: one procedure per action, prints with DBMS_OUTPUT |
| `PKG_ASK` *(URUGO_API)* | Ask UHIS: calls Ollama with UTL_HTTP |

**To see them in SQL\*Plus**, connected as URUGO (or as URUGO_API for its 3):
```sql
SELECT object_name, object_type, status FROM user_objects
 WHERE object_type IN ('PACKAGE', 'PACKAGE BODY') ORDER BY 1, 2;
-- the code of one package:
SELECT text FROM user_source WHERE name = 'PKG_SECURITY' AND type = 'PACKAGE BODY' ORDER BY line;
-- what a package calls or reads:
SELECT referenced_name, referenced_type FROM user_dependencies WHERE name = 'PKG_SCENARIO';
```

**In SQL Developer:** open the connection, then the **Packages** folder; double-click a package to see its code. There are also folders for Tables, Views and Triggers.

**The other objects:**
- 8 views: `v_district_need`, `v_scenario_allocation`, `v_household_support`, `v_support_by_quintile`, `v_support_vs_need`, `v_infrastructure_gap`, `v_forecast_accuracy`, `v_district_forecast`.
- 10 triggers: T1 to T6, plus 4 history triggers.
- See them with: `SELECT trigger_name, table_name, status FROM user_triggers;`

---

## 4. If I change one thing: how to recompile

**The rule:** edit the `.sql` file in the repo, then run that file again as URUGO. Every file uses `CREATE OR REPLACE`, so running it again replaces the old version.

| What I changed | What I run (from `C:\uhis\repo\db`) |
|---|---|
| A package (e.g. `07_pkg_scenario.sql`) | `sqlplus urugo@localhost:1521/XEPDB1` then `@03_packages/07_pkg_scenario.sql` |
| A trigger | `@04_triggers/01_trg_alloc_budget.sql` |
| A view | `@05_views/01_v_district_need.sql` |
| A URUGO_API package | Connect as **URUGO_API**, then `@08_api/02_pkg_uhis_cli.sql` |
| A **limit** (subsidy, 90 % alert, 30 minutes...) | **No recompile.** It's a row: `UPDATE scenario_parameter SET param_value = ... WHERE param_name = '...'; COMMIT;` |

**After recompiling:**
```sql
SHOW ERRORS
EXEC DBMS_UTILITY.COMPILE_SCHEMA(schema => USER, compile_all => FALSE)   -- recompiles what became invalid
SELECT object_name, object_type FROM user_objects WHERE status = 'INVALID';   -- must return no rows
```
- `SHOW ERRORS` shows the line and the reason if it didn't compile.
- If a spec changes, the packages that depend on it become INVALID until they are recompiled. COMPILE_SCHEMA does that.
- `ORA-04068 existing state of packages has been discarded` after a recompile is normal: the session had the old version in memory. Run the command again, or log in again.
- The demo guide (step 8) has a full example: the minimum scenario budget changed in `pkg_scenario.validate`.

---

## 5. How I extracted and loaded the data

**Source:** NISR, EICV7 2023/24 microdata. It is licensed for academic use, so **no data file is in the repository**.

1. **Download** the `Microdata.zip` from the NISR catalogue (Stata `.dta` files).
2. **Convert the format only:** `python data_prep/convert_eicv.py "<Microdata.zip>" C:\uhis\data`.
   - Oracle cannot read `.dta`, so the script writes CSV files.
   - **It changes nothing else:** codes stay codes, missing stays missing, bad values stay bad, and no row is dropped. All cleaning happens in PL/SQL, as the brief requires.
   - It also writes a manifest (rows, columns, checksum of each file) and the code lists.
3. **Staging = external tables** (`db/02_staging/`), for example `STG_HOUSEHOLD` and `STG_POVERTY`. They read the CSV files directly from the directory `UHIS_DATA_DIR` (`C:\uhis\data`). Every column is VARCHAR2, so a bad value can't stop the read: it is checked in PL/SQL.
4. **Load and clean:** `PKG_IMPORT.load_all`.
   - Reads 1,000 rows at a time with **BULK COLLECT**.
   - Checks each row (district exists, weight above 0, size 1 to 30, codes valid...).
   - Inserts the good rows with **FORALL ... SAVE EXCEPTIONS**.
   - Writes each bad value to **REJECTED_RECORD** (file, line, column, raw value, reason, REJECTED or CORRECTED).
   - Writes one **IMPORT_RUN** row per file (read / loaded / corrected / rejected).
5. **Then the assessment** (`PKG_ASSESSMENT.assess_households`) computes the need of every household.
6. **All in one go:** `run_pipeline.sql`, or the desktop's **Data refresh → Run now**. The scheduler job `UHIS_AUTO_LOAD` does it by itself when the tables are empty and the files are present.

**Result:** 15,054 households, 62,110 persons, 225,810 service rows; support 2,049 read, 2,043 loaded, 6 rejected (DUP_HH). Weighted poverty is 27.37 %, the NISR figure, which proves the load is correct.

---

## 6. Which columns come from the data, and which UHIS added

**HOUSEHOLD**, from EICV7 (`pkg_import.sql`, about line 273):

| UHIS column | EICV7 column | File | Note |
|---|---|---|---|
| `eicv_hhid` | `hhid` | poverty file | The survey's household id |
| `location_id` | `district` | poverty | District code, checked against LOCATION (R1) |
| `urban_rural` | `ur` | poverty | 1 = URBAN, 2 = RURAL |
| `weight` | `weight` | poverty | How many real households this one represents |
| `hh_size` | `member` | poverty | Number of members |
| `adult_equiv` | `ae` | poverty | Adult equivalents |
| `consumption` | `cons1` | poverty | Consumption per year (RWF) |
| `consumption_ae` | `cons1ae` | poverty | Per adult equivalent |
| `real_cons_ae` | `sol_jan` | poverty | In January 2024 prices: what NISR compares to the poverty line |
| `quintile` | `quintile` | poverty | 1 = poorest fifth |
| `poverty_status` | `poverty` | poverty | 1 = EXTREME_POOR, 2 = POOR, 3 = NON_POOR |
| `water_source` | `s5cq1` | household file | Main drinking water source |
| `water_minutes` | `s5cq2b` | household | Round trip to fetch water |
| `grid_electricity` | `s5cq14` | household | Y for grid, or grid and solar |
| `has_internet` | `s5cq20a` | household | 1 = Y |
| `toilet_type` | `s5cq25` | household | Toilet type code |

**Other tables:**
- HOUSEHOLD_MEMBER: from the person file. `s1q1` = sex, `s1q3y` = age, `s3q2` = insurance, `s3q7` to `s3q12` = disability (Washington Group).
- SERVICE_ACCESS: `s5fq3a` hours × 60 + `s5fq3b` minutes = travel time; `s5fq4` metres / 1000 = km; `s5fq6` = satisfied.
- BENEFICIARY_SUPPORT: the VUP and NSDS files (s9d1 to s9d5).
- HOUSEHOLD_EXPENDITURE: health items from S8A1 and S8A2 (the 4-week amounts × 13 to get a year).
- The full code table is in `docs/data_quality.md`, section 3.

**Added or calculated by UHIS (not in the survey):**
- `household_id`: our own key.
- `is_outlier`: flagged by the import (consumption above Q3 + 3 × IQR, decision D4).
- **All of VULNERABILITY_ASSESSMENT** (next section).
- Scenarios, allocations, forecasts, alerts and the audit log.

---

## 7. The metrics used for the assessment (`docs/metrics.md`)

**Computed by `PKG_ASSESSMENT.assess_households`:** one row per household in VULNERABILITY_ASSESSMENT, in a single `INSERT ... SELECT`.

| Metric | Meaning | How it is calculated |
|---|---|---|
| `poor_flag` | Poor household | 1 if `poverty_status` is EXTREME_POOR or POOR |
| `water_gap` | No basic drinking water | 1 if the source is unimproved (unprotected spring or well, river, lake...) **or** the round trip is over **30 min** (WHO/UNICEF "basic" service, D8) |
| `sanitation_gap` | No improved toilet | 1 unless the toilet is flush, VIP, pit with slab or composting (D9) |
| WASH gap | Water or sanitation | the larger of the two |
| `health_gap` | Health care is far | 1 if the nearest hospital, health centre or health post is over **60 min** away (D10) |
| `health_spend_rwf` | Out-of-pocket health spending | Health items **without item 71** (insurance premiums are not out-of-pocket) |
| `is_catastrophic` | Catastrophic health spending | Health spending over **10 %** of consumption (WHO SDG 3.8.2) |
| `capacity_to_pay_rwf` | Money left after basic food | (`real_cons_ae` − food poverty line 356,432) × `adult_equiv` (D11) |
| `affordability_ratio` | Share the Mutuelle would take | 3,000 × `hh_size` / capacity to pay. Priced out if over **5 %** or capacity ≤ 0 |
| `need_score` | Need from 0 to 1 | (poor + health gap + WASH gap) / 3. Computed by **trigger T5** (D12, D16) |
| `needs_review` | A person should check it | No health time known, an outlier, or no consumption |

**District level (view `V_DISTRICT_NEED`, Q1):**
- Every rate is **population-weighted**: each household counts as `weight × hh_size` people, the same way NISR computes poverty.
- `need_index` = (poor share + health gap share + WASH gap share) / 3.
- `need_rank` 1 is the greatest need: Gisagara 0.4257.

**Scenario money (Q2):**
- The budget is split by **service shares** (health + education + water = 1), then by each district's **need share** (using the need weights).
- Rounding uses the largest-remainder method, so the amounts add up to the budget **exactly**.

---

## 8. Where the constants are, and what each one is

**Rule limits live in a table, not in the code: SCENARIO_PARAMETER** (`db/07_seed/04_scenario_parameter.sql`). Changing one is an UPDATE, and the history trigger records who changed it, with the old and new values.

| Parameter | Value | Used for |
|---|---|---|
| `WATER_GAP_MINUTES` | 30 | Water gap (WHO/UNICEF) |
| `HEALTH_GAP_MINUTES` | 60 | Health gap (UHIS choice) |
| `CATASTROPHIC_HEALTH_SHARE` | 0.10 | Catastrophic spending (WHO) |
| `FOOD_POVERTY_LINE_AE` | 356,432 | Capacity to pay (NISR extreme line) |
| `MUTUELLE_CONTRIBUTION_PP` | 3,000 | Mutuelle per person (assumption) |
| `AFFORDABILITY_THRESHOLD` | 0.05 | Priced out above 5 % (assumption) |
| `MAX_SUBSIDY_PER_HH` | 30,000 | **Rule R4** cap (assumption) |
| `BUDGET_ALERT_SHARE` | 0.90 | T4 alert at 90 % committed |
| `FORECAST_STALL_PP_YEAR` | 0.5 | T6 WARNING if poverty falls more slowly than this |

**Constants in the code** (`CONSTANT` in the packages): things that are fixed, not policy.

| Where | Constant | What |
|---|---|---|
| `01_pkg_errors.sql` | `c_login_failed` -20010 ... `c_scenario_locked` -20106 | **All error codes** (named exceptions with `PRAGMA EXCEPTION_INIT`). Rules: R1 -20101, R2 -20102, R3 -20103, R4 -20104, R5 -20012, R6 -20106 |
| `05_pkg_security_body.sql` | `c_service_user = 'uhis_scheduler'` | The scheduler's account |
| `07_pkg_scenario.sql` | `c_program_code = 'DISTRICT_SERVICES'`, `c_groups = 3` | The programme scenarios take money from; 3 service groups |
| `10_pkg_forecast.sql` | `c_target_year = 2027`, `c_linear`, `c_relative` | The forecast year (D18) and the two method names |
| `pkg_import.sql` | `c_batch_size = 1000`, `c_eicv7_year = 2024` | Rows per BULK COLLECT; the support year |
| `11_pkg_reports.sql` | `c_all_roles`, `c_planners` | Which roles may read which report |
| `13_pkg_pipeline.sql` | `c_job = 'UHIS_AUTO_LOAD'` | The scheduler job's name |
| `08_api/03_pkg_ask.sql` | `c_url` (localhost:11434), `c_model = 'qwen2.5:3b'` | Where Ollama runs and which model |
| `08_api/02_pkg_uhis_cli.sql` | `c_max_width = 100` | Longest text in a CLI column |

**If asked why some values are parameters and others constants:** a policy value that a decision maker may change (a limit, a price, a threshold) is a parameter: changeable without code, and audited. A technical value (an error code, a batch size, a job name) is a constant.

---

## 9. Quick answers to other likely questions

| Question | Answer |
|---|---|
| How many tables? | 26: 24 main tables (`db/01_tables`) plus IMPORT_RUN and REJECTED_RECORD; the STG_* staging tables come on top |
| How many business rules? | 6, R1 to R6, all in PL/SQL. Each has a test that passes and one that fails on purpose (`db/tests`) |
| How many triggers? | 6 rule triggers (T1 to T6) and 4 history triggers |
| Where are BULK COLLECT and FORALL? | `PKG_IMPORT` (1,000 rows per batch, FORALL ... SAVE EXCEPTIONS) |
| Where are the cursors? | SYS_REFCURSOR functions in PKG_REPORTS and PKG_UHIS_API; explicit cursors in PKG_IMPORT (`c_src`) |
| Where are the custom exceptions? | PKG_ERRORS: `e_subsidy_too_high` etc., with PRAGMA EXCEPTION_INIT |
| What does the AI read? | District views (need, support, forecast, gaps) and summary tables (alerts, scenarios, import runs), **filtered by role**. Never a household row; the model never writes SQL |
| Why is the forecast weak? | Only 4 survey rounds and small district samples. "No change" (MAE 5.07) beat both methods (RELATIVE_CHANGE 10.94, LINEAR 12.22), so it is shown as a **direction** |
| Why does a reload clear the assessments? | They are computed from the household rows; new data means they are recomputed (`run_pipeline.sql` does it) |
| Where is the desktop's business logic? | Nowhere. It only calls `PKG_UHIS_API` as URUGO_API; every rule runs in the database |
