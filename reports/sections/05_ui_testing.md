# GUI Implementation & UI Testing

## 1. Overview & Specification Precedence

The web front-end lives in `src/main/resources/web/` and consists of three HTML/CSS/JavaScript pages connected via a thin `fetch()` wrapper (`js/app-state.js`) to a minimal built-in Java HTTP backend (`src/main/java/banking/BankingWebServer.java`).

The backend delegates directly to the **unmodified** reference classes:
- `Account.java`
- `AccountService.java`
- `ClientController.java`
- `TransactionProcessor.java`

Where the **Fall 2026 Guidelines (DOCX)** and **Term Project PDF** disagreed, the **DOCX** took precedence:
- **Client ID format:** `ACC-XXXX` (8 characters), overriding the numeric `123456789` mockup in the PDF.
- **State lifecycle:** Strictly follows the DOCX State Transition Matrix (`Unverified`, `Verified`, `Suspended`, terminal `Closed`), overriding conflicting PDF diagrams.
- **Transfer limit & Credit Score Check:** `$1,000.00` per transaction and per day with exact DOCX error text, plus high-value checks (`> $500.00` requires credit score `>= 600`).
- **View Statement:** Retained as a read-only modal from the PDF mockup where the DOCX was silent.

## 2. Implemented Pages

1. **`login.html` (Login & Role Selection):** Validates blank Client ID, `ACC-XXXX` format, blank/short/long/non-alphanumeric passwords (4–8 characters), and mandatory role selection (`Client` or `Administrator`) with exact error messages. Routes `Client` to `dashboard.html` and `Administrator` to `admin.html`. Unknown valid Client IDs register automatically in the `Unverified` state.
2. **`dashboard.html` (Client Dashboard):** Shows account summary (name, account number, balance, credit score, daily transfer usage, and status badge: **Green** `Verified`, **Orange** `Suspended`, **Red** `Closed`, **Neutral** `Unverified`), Deposit/Withdraw/Transfer controls, inline validation, toast notifications, and a read-only **View Statement** modal.
   - `Verified`: Deposit, Withdraw, and Transfer enabled.
   - `Suspended`: Withdraw and Transfer disabled (`disabled` attribute + backend blocked).
   - `Closed` / `Unverified`: All transaction buttons disabled.
3. **`admin.html` (Admin Approval & Account Management):** Displays status counters, searchable/filterable account table, per-row lifecycle buttons (`Verify`, `Suspend`, `Appeal`, `Close` / `Reject`) with illegal transitions disabled, and an Activity/Audit Log pane. Actions call `/api/transition` (which invokes `Account.updateStatus()`) and send a `localStorage` sync ping so open `dashboard.html` tabs refresh live.

## 3. Automated Selenium Test Suite

`src/test/java/banking/BankingWebUiTest.java` uses **Selenium Java 4.27.0** with **JUnit 5.11.4** running headless Firefox against `BankingWebServer` on `localhost`.

- **Result (`mvn -o test`):** **11 / 11 passed** (`BankingSmokeTest`: 1/1, `BankingWebUiTest`: 10/10, 0 failures/errors/skipped).

| Test ID | Scenario Verified | Result |
| :--- | :--- | :---: |
| `UI-LOGIN-01` | Blank Client ID, password, and role show exact validation messages | PASS |
| `UI-LOGIN-02` | Invalid Client ID format (`123456789`) rejected with exact error | PASS |
| `UI-LOGIN-03` | Password `< 4`, `> 8`, and non-alphanumeric errors verified | PASS |
| `UI-LOGIN-04` | Valid `Client` and `Administrator` logins route to correct pages | PASS |
| `UI-DASH-01` | Verified green badge, deposit, withdraw, toast, and statement modal | PASS |
| `UI-DASH-02` | Negative, zero, and non-numeric amounts trigger inline errors | PASS |
| `UI-DASH-03` | `$1,000.00` transfer limit and credit score check (`> $500`, score `< 600`) | PASS |
| `UI-DASH-04` | `Suspended` and `Closed` badge styles, `disabled` attributes, and blocked API calls | PASS |
| `UI-ADMIN-01` | Transition matrix disables illegal actions; legal transitions logged | PASS |
| `UI-ADMIN-02` | Cross-tab suspend in `admin.html` locks out `dashboard.html` live | PASS |

## 4. Screenshots

### Login Validation Errors
![Login validation errors](../screenshots/01_login_validation_errors.png)

### Client Dashboard — Verified vs. Suspended vs. Closed
![Dashboard Verified](../screenshots/02_dashboard_verified.png)
![Dashboard Suspended](../screenshots/03_dashboard_suspended.png)
![Dashboard Closed](../screenshots/04_dashboard_closed.png)

### Dashboard Validation Error & Statement Modal
![Dashboard validation error](../screenshots/05_dashboard_validation_error.png)
![Dashboard statement modal](../screenshots/06_dashboard_statement_modal.png)

### Admin Console & Suspend Flow
![Admin console](../screenshots/07_admin_console.png)
![Admin after suspend](../screenshots/08_admin_after_suspend.png)

## 5. UI Bug List Summary

Full details are in [`docs/ui-bug-list.md`](../../docs/ui-bug-list.md). Five items were recorded:
- **Fixed (`UI-01`):** Login demo box overflowed at `1366x900` when all three errors rendered simultaneously — fixed by tightening vertical padding.
- **Fixed (`UI-02`):** Admin row buttons wrapped onto two lines pushing `ACC-1005` below the fold — fixed with compact single-line rows.
- **Open (`UI-03` / `DEF-05`):** Deposit button ambiguity for `Suspended` accounts (DOCX p. 1 enables Deposit while p. 2 describes Suspended as view-only).
- **Open (`UI-04`):** Transfer error formatting mismatch (`$1,000.00` in DOCX vs. `$1000.0` in `ClientController.java`).
- **Open (`UI-05` / `DEF-02`, `DEF-03`):** Trigger naming and missing terminal-state guard in `Account.updateStatus()`.
