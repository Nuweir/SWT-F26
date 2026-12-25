# UI Checklist

Automated verification: `BankingWebUiTest` (Selenium 4.27.0, headless Firefox 162.0.2, backed by `BankingWebServer` calling `Account`, `AccountService`, `ClientController`, and `TransactionProcessor`) — **10 / 10 passed**.

## `login.html`
- [x] Blank Client ID: `Client ID cannot be blank.` (`UI-LOGIN-01`, [01_login_validation_errors.png](../../reports/screenshots/01_login_validation_errors.png))
- [x] Bad Client ID format: `Invalid format. Expected format: ACC-XXXX.` (`UI-LOGIN-02`)
- [x] Blank password: `Password cannot be blank.` (`UI-LOGIN-01`)
- [x] Password < 4 chars: `Password must be at least 4 characters long.` (`UI-LOGIN-03`)
- [x] Password > 8 chars: `Password cannot exceed 8 characters.` (`UI-LOGIN-03`)
- [x] Non-alphanumeric password: `Password must contain alphanumeric characters only.` (`UI-LOGIN-03`)
- [x] No role selected: `Please select a user role.` (`UI-LOGIN-01`)
- [x] Role redirect works (Client -> `dashboard.html`, Admin -> `admin.html`) (`UI-LOGIN-04`)

## `dashboard.html`
- [x] Status badge colors: Green (`Verified`), Orange (`Suspended`), Red (`Closed`), Neutral (`Unverified`) (`UI-DASH-01`, `UI-DASH-04`)
- [x] Verified: all buttons enabled (`UI-DASH-01`, [02_dashboard_verified.png](../../reports/screenshots/02_dashboard_verified.png))
- [x] Suspended: Withdraw and Transfer disabled (`disabled` attribute + programmatic block) (`UI-DASH-04`, [03_dashboard_suspended.png](../../reports/screenshots/03_dashboard_suspended.png))
- [x] Closed: all transaction buttons disabled (`UI-DASH-04`, [04_dashboard_closed.png](../../reports/screenshots/04_dashboard_closed.png))
- [x] Negative, zero, or non-numeric input shows inline error (`UI-DASH-02`, [05_dashboard_validation_error.png](../../reports/screenshots/05_dashboard_validation_error.png))
- [x] Balance updates and toast shows on success (`UI-DASH-01`, `UI-DASH-03`)
- [x] Transfer limit (`$1,000.00`) and Credit Score Check (`> $500.00` requires score >= 600) enforced with exact DOCX error messages (`UI-DASH-03`)
- [x] View Statement modal displays transaction history (PDF mockup enhancement) (`UI-DASH-01`, [06_dashboard_statement_modal.png](../../reports/screenshots/06_dashboard_statement_modal.png))

## `admin.html`
- [x] Account table shows account number, owner name, balance, and current status (`UI-ADMIN-01`, [07_admin_console.png](../../reports/screenshots/07_admin_console.png))
- [x] Illegal transitions disabled per row and blocked programmatically (`UI-ADMIN-01`)
- [x] Audit log records legal and blocked actions with timestamps and actor (`UI-ADMIN-01`)
- [x] Suspending an account immediately updates the table and disables client actions on `dashboard.html` across tabs without refresh (`UI-ADMIN-02`, [08_admin_after_suspend.png](../../reports/screenshots/08_admin_after_suspend.png))
