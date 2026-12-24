# GUI & UI Testing — TA Showcase Guide

Follow this 3-minute script to present Faris's part (`feat/gui-ui-testing`).

---

## 1. What We Built (30 seconds)
Show the 3 layers in one sentence:
> "The 3 HTML pages (`login.html`, `dashboard.html`, `admin.html`) talk through a tiny `fetch()` helper (`app-state.js`) to `BankingWebServer.java`, which calls the **unmodified** original Java classes (`Account`, `AccountService`, `ClientController`, `TransactionProcessor`)."

Key files to open if the TA asks:
- **Backend wrapper:** `src/main/java/banking/BankingWebServer.java`
- **Frontend pages:** `src/main/resources/web/login.html`, `dashboard.html`, `admin.html`
- **API helper:** `src/main/resources/web/js/app-state.js`
- **Automated tests:** `src/test/java/banking/BankingWebUiTest.java`
- **Docs:** `docs/test-cases/ui-checklist.md`, `docs/ui-bug-list.md`, `reports/sections/05_ui_testing.md`

---

## 2. Run the Automated Selenium Tests (1 minute)
Run in IntelliJ (Run `BankingWebUiTest`) or in terminal:

```bash
./mvnw test
```
*(On Windows PowerShell: `.\mvnw.cmd test`)*

Expected output:
```text
Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```
- **1** smoke test (`BankingSmokeTest`)
- **10** real-browser Selenium UI tests (`BankingWebUiTest`, headless Firefox)
- Automatically saves **8 screenshots** into `reports/screenshots/`

> Want the TA to **watch the browser click around live**? Run with `-Dheadless=false`!

---

## 3. Live Demo Walkthrough (1.5 minutes)
Start `BankingWebServer.main()` in IntelliJ, then open:
`http://127.0.0.1:8080/login.html`

Any 4–8 alphanumeric password works (e.g. `pass1234`).

1. **Login Validation (`login.html`):**
   - Click **Login** with empty fields → exact DOCX blank errors appear.
   - Try `123456789` → `Invalid format. Expected format: ACC-XXXX.`
   - Try password `ab1` / `pass@1` → length / alphanumeric errors.
2. **Client Dashboard (`ACC-1001`, Verified):**
   - Sign in as **Client** with `ACC-1001` → **Green** `Verified` badge, all buttons enabled.
   - Deposit `250`, withdraw `100` → balance updates live (`$1,150.00`).
   - Try `-50` → inline error, balance unchanged.
   - Click **View Statement** → history modal opens.
3. **Transfer Limit & Credit Score (`ACC-1002`, Score 550):**
   - Sign in as `ACC-1002` (Client).
   - Transfer `1200` to `ACC-1001` → rejected (`$1,000.00` limit message).
   - Transfer `600` to `ACC-1001` → rejected (credit score `< 600` for `> $500`).
   - Transfer `200` to `ACC-1001` → succeeds!
4. **Live Admin → Client Lockout (Two Tabs!):**
   - Keep `ACC-1001` open in **Tab 1** (`dashboard.html`).
   - Open `http://127.0.0.1:8080/login.html` in **Tab 2**, sign in as `ACC-9999` (**Administrator**).
   - Show that `ACC-1005` (`Closed`) has all action buttons disabled, and `ACC-1004` (`Unverified`) only allows **Verify** / **Reject**.
   - Click **Suspend** on `ACC-1001` → switch back to **Tab 1**: badge turns **Orange** `Suspended` and **Withdraw / Transfer** disable **without refreshing**.
   - Click **Reset Demo Data** when finished.

---

## 4. Point Out the Bug List & Spec Choices
Open `docs/ui-bug-list.md`:
- **Precedence:** DOCX Guidelines > Term Project PDF (that's why we use `ACC-XXXX`, DOCX state matrix, `$1,000.00`, and credit score rule).
- **Fixed bugs:** `UI-01` (login box overflow) and `UI-02` (admin button wrapping).
- **Open spec-vs-code items:** `UI-03` (`DEF-05`), `UI-04` (`$1,000.00` vs `$1000.0`), `UI-05` (`DEF-02`/`DEF-03`).
