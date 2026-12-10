# UHIS live demo: step by step

**Total time:** about 10 minutes, plus questions.

**Order:** follows the lecturer's 8 points. For every step:
- **SAY** is what you tell the class.
- **DO** is what you type or click.
- **SEE** is what must appear on screen.
- **WHY** is the reason, if you are asked.

**Accounts used:**
- `admin`: ADMIN.
- `bonny`: ANALYST, creates scenarios.
- `chella`: the second ANALYST, approves.

You type every password yourself: no password is ever stored in a file.

---

## 0. Before the demo (the evening before, and 30 minutes before)

| Done | Check |
|---|---|
| ☐ | **Everything committed and pushed** to `28321_bonny_sebatware_finalproject` (before Fri 15:00). Never main, never a pull request. Run `git status`: it must say "nothing to commit". |
| ☐ | Oracle is running: `lsnrctl status` shows XEPDB1. |
| ☐ | Ollama is running, and the model is warmed up (see step 7). The first answer takes 20 to 45 s, so warm it up before you start. |
| ☐ | The new desktop app is installed from `C:\uhis\repo\desktop\dist\URUGO-HIS Setup 1.0.0.exe`. This version shows the error codes. |
| ☐ | The latest security package is installed, so the service account cannot log in. See the box below. |
| ☐ | Four windows are open and ready, all in `C:\uhis\repo\db`. See the second box below. |
| ☐ | The lines for step 8 are already typed in a Notepad file, ready to copy. |
| ☐ | Do one full dry run tonight, with a timer. |

**Install the latest security package** (PowerShell, in `C:\uhis\repo\db`):
```
sqlplus urugo@localhost:1521/XEPDB1 '@03_packages/05_pkg_security_body.sql'
```

**The four windows:**
1. **Browser:** GitHub, open on your branch.
2. **PowerShell A:** for `sqlplus urugo@...` (the owner, for checks).
3. **PowerShell B:** for `sqlplus urugo_api@... '@uhis.sql'` (the menu, Option B).
4. **The desktop app**, open on the login page.

---

## 1. Problem, users, data (30 seconds)

**SAY** (the cover slide and slide 4 of the presentation):

> "Rwanda collects rich household data in the EICV7 survey, but budgets are not shared by measured need. UHIS is a PL/SQL decision-support system that answers six questions:
> - which districts need most;
> - how to split a budget;
> - who cannot pay the Mutuelle;
> - where to connect water first;
> - whether support reaches the poor;
> - where poverty is stalling.
>
> There are five roles: analyst, district officer, budget officer, admin and auditor. The data is NISR EICV7 2023/24: 15,054 households, 62,110 persons and 225,810 service records, more than 2.7 million source rows. Example rule, R6: an approved scenario is locked, and a change needs a new version."

**WHY:** the lecturer marks the proposal parts. Name the problem, the users, the data source with its row counts, and one rule.

---

## 2. Branch, Git history, ER diagram, constraints (1.5 minutes)

**DO** in PowerShell, in `C:\uhis\repo`:
```
git branch --show-current
git log --format="%h  %ad  %s" --date=format:"%d %b %H:%M" --reverse
```

**SEE:**
- The branch name is `28321_bonny_sebatware_finalproject`.
- Commits run from 7 Dec (phase 0) to 11 Dec, one per phase. That shows the work was done over time, not in one push.

**SAY:** "I worked only on my own branch. There is no pull request and nothing on main."

**DO** in the browser:
1. Open `docs/erd.md` on your branch. GitHub draws the diagram.
2. Scroll to the data dictionary.

**SAY:** "The ER diagram is generated from Oracle's own dictionary by `db/10_docs/erd.sql`, so it always matches the installed schema. A NOT NULL foreign key gives exactly one parent; a unique foreign key gives a one-to-one link."

**DO** in PowerShell A: `sqlplus urugo@localhost:1521/XEPDB1`, then:
```sql
SET LINESIZE 200 PAGESIZE 100
COLUMN table_name FORMAT A26
COLUMN search_condition_vc FORMAT A80
SELECT table_name, num_rows FROM user_tables WHERE table_name NOT LIKE 'STG%' ORDER BY 1;
SELECT table_name, constraint_name, search_condition_vc
  FROM user_constraints
 WHERE constraint_type = 'C' AND constraint_name NOT LIKE 'SYS%'
 ORDER BY table_name;
SELECT constraint_type, COUNT(*) FROM user_constraints GROUP BY constraint_type;
```

**SEE:**
- The 26 tables.
- The named CHECK constraints, for example a status IN ('DRAFT', ...) or a share between 0 and 1.
- Counts of P (primary key), R (foreign key), U (unique) and C (check).

**WHY:** this proves the tables really exist in Oracle, not only in a script.

---

## 3. Data load, load report, rejected rows (1.5 minutes)

**SAY:** "The files are read through external tables (staging), cleaned by PKG_IMPORT, and every refused value is kept in REJECTED_RECORD with a reason."

**DO**, live load with planted errors (PowerShell A, about 20 s):
```
sqlplus urugo@localhost:1521/XEPDB1 '@tests/phase2_error_test.sql'
```

**SEE:**
- The test rows load, then PASS lines for each planted error: unknown district 99, weight 0, a household of 45 members, the text "abc" in a number column, a duplicate key, a missing household id.
- At the end, the real data is reloaded.

**DO** in PowerShell B, the menu:
```
sqlplus urugo_api@localhost:1521/XEPDB1 '@uhis.sql'
```
Log in as `admin`, then choose **18 (Import load report)**.

**SEE:**
- 7 runs with read / loaded / corrected / rejected counts. For example:
  - households: 15,054 read, 15,054 loaded;
  - support: 2,049 read, 2,043 loaded, 6 rejected.

**Show the same in the desktop app:** Administration → Import runs.

**SAY** (how bad data is handled, and why):

| Bad data | What UHIS does | Why |
|---|---|---|
| Unknown district, weight 0, missing id | REJECTED: the row stays out; the raw value and reason are kept | It can't be assessed (R1); keeping it proves nothing was lost silently |
| Travel time above 10 h, distance above 50 km | CORRECTED: only that value becomes NULL | The rest of the row is good data |
| No travel time because the service is not used | NULL, never 0 | "Not used" is not "0 minutes" |
| Two support members in one household | The first row is kept, the second is rejected (DUP_HH) | Rule R2: one benefit per household per period |
| Consumption outliers (713 households) | Kept and flagged | They are real households; deleting them changes the poverty rate |

Validation: the weighted poverty rate after the load is **27.37 %**, the NISR figure.

---

## 4. Break a rule, show the valid action, wrong role, inactive account (2 minutes)

**In PowerShell B (the menu), or by typing `EXEC` lines after connecting as URUGO_API:**

**4a. Break rule R4 on purpose** (log in as `bonny`, the ANALYST):
```sql
EXEC pkg_uhis_cli.mutuelle(p_max_subsidy => 50000)
```
**SEE:** `ORA-20104: R4: the subsidy exceeds the maximum per household`.

**SAY:** "Rule R4: the subsidy cannot exceed MAX_SUBSIDY_PER_HH, which is 30,000 RWF. The error code and message come from PKG_ERRORS, the single place for all errors."

**4b. The valid action:**
```sql
EXEC pkg_uhis_cli.mutuelle(p_max_subsidy => 10000)
```
**SEE:** the table of households priced out, the subsidy cost and the revenue.

**4c. Second rule, four-eyes approval (R5):**
- Use menu **7** (create + allocate) and then **8** (submit).
- Then use **9** to approve your *own* scenario.
- **SEE:** `ORA-20023` (you cannot approve your own scenario).
- Log in as `chella` and approve it. **SEE:** APPROVED.
- Now try to change it: `ORA-20106 R6 ... locked`.
- Use menu **11** (new version) to get a DRAFT copy, which can be changed.

**4d. Wrong role:** log in as a district officer and choose **9 (Approve)**.
- **SEE:** `ORA-20012: Not authorised: your role cannot do this (needs ANALYST)`.
- **SAY:** "The check is in PL/SQL. Even from SQL Developer, calling `pkg_scenario.approve` directly is refused the same way."

**4e. Inactive account:**
1. In the desktop app, as `admin`, open **Users**.
2. Create a test district officer. The app shows a random password **once**: copy it.
3. Log out, log in as that officer: it works.
4. Log in as admin again, click **Deactivate** on that officer.
5. Try to log in as the officer.

**SEE:** `ORA-20013: Account is inactive: ask an administrator`. Since this rebuild, the desktop app shows the code on screen too.

**WHY:** every procedure starts with `pkg_security.require_role`. It reads the status and role again on *every* call, so a deactivation counts at once, even for a session that is already open.

Afterwards, delete the test officer (two clicks on Delete).

---

## 5. Fire the triggers, show the audit history (1.5 minutes)

**DO** in PowerShell A (about 10 s; all test changes are rolled back or purged at the end):
```
sqlplus urugo@localhost:1521/XEPDB1 '@tests/phase5_checks.sql'
```

**SEE:** a PASS line for every trigger. Explain the four kinds of trigger action:

| Action | Trigger | What you show |
|---|---|---|
| **Block** a bad change | T1 `trg_alloc_budget` (compound): allocations above the budget, or on a non-DRAFT scenario | `ORA-20103` / `ORA-20106`, even with an INSERT typed directly into SQL |
| **Status update** | T3 `trg_household_review`: correcting a household marks its assessment `needs_review = 'Y'` | PASS line |
| **Calculated value** | T5 `trg_assessment_score`: computes `need_score` from the flags | PASS line: the score always matches |
| **Alert** | T4 `trg_program_funds`: an approval takes money from the programme, with an alert at 90 %. T6 `trg_forecast_alert`: forecast alerts | Alert rows written |
| **History (audit)** | History triggers on parameters, costs, programmes, users | Old and new values in AUDIT_LOG |

**SAY:** "T1 is a compound trigger. The row part notes each scenario and the statement part checks its total once, which avoids ORA-04091, the mutating-table error."

**DO**, the audit log (who, what, when). In the menu, log in as `admin` and choose **17 (Audit log)**. Or in the desktop app: Administration → Audit.

**SEE:** username, action, table, key, old and new value, and time. This includes the ACCESS_DENIED and refused attempts from step 4.

---

## 6. Charts, three findings, two prediction methods, where the forecast is used (1.5 minutes)

**DO:** open `docs/findings.md` on GitHub, which shows the charts. Or use slides 13 and 14 of the presentation.

**SAY the 3 findings as facts:**
1. **F1:** only **14.7 %** of poor households receive VUP or NSDS support. The exclusion error is 85.3 %.
2. **F2:** 16 under-served districts hold **64.4 %** of the poor but receive **38.2 %** of the support. Nyagatare's ratio is 0.23.
3. **F3:** **37.3 %** of people lack basic drinking water, more than the poverty rate (27.37 %). It is worst in Ngoma (65.7 %).

**DO** (the menu as any user, or `EXEC` lines):
```sql
EXEC pkg_uhis_cli.backtest
EXEC pkg_uhis_cli.forecast
EXEC pkg_uhis_cli.alerts
```

**SEE:** two methods tested on the same backtest (EICV3 and EICV4 predicting EICV5):

| Method | MAE (points) |
|---|---|
| LINEAR | 12.22 |
| RELATIVE_CHANGE (selected, lower error) | 10.94 |
| "No change" baseline | 5.07 |

**SAY:** "The system selects the method with the lower error. Honestly, the no-change baseline was better, so UHIS shows the forecast as a direction, not an exact number."

**Where the system uses it:**
- Trigger T6 writes the WARNING alerts for Nyanza, Ngoma, Burera, Kicukiro and Nyarugenge.
- Those alerts appear on the desktop **Home** page.
- Hovering on an alert explains it.
- Ask UHIS also answers forecast questions.

---

## 7. Ask UHIS, and running an action through the interface (1.5 minutes)

**Warm up first** (before the demo, so the model is loaded):
```sql
EXEC pkg_uhis_cli.warm_up
```

**DO**, menu **14 (Ask a question)**:
- **Answerable:** `Which district has the worst access to basic drinking water?`
  - **SEE:** Ngoma, 65.7 %, read live from the database.
- **Not answerable:** `What is the average salary of teachers in Huye?`
  - **SEE:** a refusal. UHIS has no such data, so it is refused without a second model call.
- Then menu **15 (Question log)**: each question with its area, the prompt version and the answer.

**SAY (be exact):**
> "The model (Ollama qwen2.5:3b, called from PL/SQL through UTL_HTTP) never writes SQL. It picks a data area. PKG_ASK_DATA then builds the facts from the district views (need, support, forecast, water and electricity gaps) and a few summary tables (alerts, the scenario list, import runs). It filters them by the user's role: a district officer only gets their own district. It never reads a household row. My prompts are versioned in AI_PROMPT."

**Run an action through the interface:**
- **CLI (Option B):** menu **1 (District need)**, or **7 (Create a scenario)**.
- **Desktop:** same thing with buttons. For example, Scenarios → New, then approve your own scenario to show `ORA-20023` on screen.

**SAY:** "The desktop app has no business logic. It calls the same packages through URUGO_API, which has only EXECUTE rights, so every rule and role check runs in the database."

---

## 8. Change a business rule live, recompile, show the new behaviour (1.5 minutes)

Prepare these lines in Notepad before the demo. Show both kinds of change, then put everything back.

### 8a. A rule held in a parameter (no recompile needed)

**SAY:** "The limits are rows in SCENARIO_PARAMETER, not constants in the code."

**DO** in PowerShell A (URUGO):
```sql
UPDATE scenario_parameter SET param_value = 60000 WHERE param_name = 'MAX_SUBSIDY_PER_HH';
COMMIT;
```

**DO** in PowerShell B (logged in as an analyst):
```sql
EXEC pkg_uhis_cli.mutuelle(p_max_subsidy => 50000)
```
**SEE:** it is now accepted (before, it was refused with -20104).

**SEE** in the audit log (menu 17): the change, with the old value 30000, the new value 60000, who made it and when. A history trigger recorded it.

**Put it back:**
```sql
UPDATE scenario_parameter SET param_value = 30000 WHERE param_name = 'MAX_SUBSIDY_PER_HH';
COMMIT;
```

### 8b. A rule held in code (edit, recompile, test)

**SAY:** "Now a new rule in the code: a scenario budget must be at least 1,000,000 RWF."

**DO:** open `db/03_packages/07_pkg_scenario.sql` in VS Code, in the procedure `validate` (about line 115). Change:
```sql
    IF p_budget IS NULL OR p_budget <= 0 OR p_budget <> TRUNC(p_budget) OR p_budget >= 1E14 THEN
      pkg_errors.raise_error(pkg_errors.c_bad_scenario, 'budget must be whole francs above 0');
```
to:
```sql
    IF p_budget IS NULL OR p_budget < 1000000 OR p_budget <> TRUNC(p_budget) OR p_budget >= 1E14 THEN
      pkg_errors.raise_error(pkg_errors.c_bad_scenario, 'budget must be at least 1,000,000 RWF');
```
Save the file.

**Recompile** in PowerShell A (URUGO, from the `db` folder):
```sql
@03_packages/07_pkg_scenario.sql
SHOW ERRORS
EXEC DBMS_UTILITY.COMPILE_SCHEMA(schema => USER, compile_all => FALSE)
SELECT object_name, object_type, status FROM user_objects WHERE status = 'INVALID';
```
**SEE:** "Package body created", no errors, and **no rows** INVALID.

**Test** in PowerShell B (log in again as `bonny` if asked):
```sql
EXEC pkg_uhis_cli.create_scenario('Live rule test', 500000, 0.3, 0.3, 0.4)
```
**SEE:** `ORA-20021: Invalid scenario: budget must be at least 1,000,000 RWF`.

Then the valid action, with a budget of 2,000,000, which is created.

**Put it back:** undo the edit, then run `git checkout db/03_packages/07_pkg_scenario.sql` and recompile the same way. Do not commit the demo change.

**If you see `ORA-04068: existing state of packages has been discarded`:** the session had the old package loaded. Run the command again, or log in again. That is normal after a recompile.

---

## If the lecturer asks...

| Question | Short answer | Where |
|---|---|---|
| Where are BULK COLLECT and FORALL? | In PKG_IMPORT (loading staging rows) | `db/03_packages/pkg_import.sql` |
| Where are the custom exceptions? | PKG_ERRORS: named exceptions with PRAGMA EXCEPTION_INIT | `db/03_packages/01_pkg_errors.sql` |
| Cursors? | SYS_REFCURSOR in PKG_REPORTS / PKG_UHIS_API; explicit cursors in the CLI | `08_api/01_pkg_uhis_api.sql` |
| Why two schemas? | URUGO owns the data; URUGO_API can only EXECUTE packages, so nothing bypasses the rules | README section 7 |
| Is the automation real? | DBMS_SCHEDULER job UHIS_AUTO_LOAD loads the data by itself when the tables are empty and the files are present | `03_packages/13_pkg_pipeline.sql` |
| Why is the forecast weak? | Only 4 survey rounds, small district samples; it is tested honestly against "no change" | `docs/metrics.md` |
| Can a district officer see other districts? | No, filtered in PL/SQL (also in Ask UHIS) | `pkg_ask_data`, `pkg_reports` |
| Where are the passwords? | Salted hashes in SYSTEM_USER; scripts ask at run time (ACCEPT ... HIDE) | `05_pkg_security_body.sql` |

---

## Timing check

| Step | Minutes |
|---|---|
| 1 Problem, users, data | 0.5 |
| 2 Branch, history, ERD, constraints | 1.5 |
| 3 Load and rejected rows | 1.5 |
| 4 Rules, roles, inactive | 2 |
| 5 Triggers and audit | 1.5 |
| 6 Findings and prediction | 1.5 |
| 7 AI and interface | 1.5 |
| 8 Live change | 1.5 |
| **Total** | **about 11.5** |

If you are short of time, skip 4c (four-eyes) and the desktop half of step 3.
