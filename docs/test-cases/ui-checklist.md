# UI Checklist

## `login.html`
- [ ] Blank Client ID: `Client ID cannot be blank.`
- [ ] Bad Client ID format: `Invalid format. Expected format: ACC-XXXX.`
- [ ] Password < 4 chars: `Password must be at least 4 characters long.`
- [ ] Password > 8 chars: `Password cannot exceed 8 characters.`
- [ ] Non-alphanumeric password: `Password must contain alphanumeric characters only.`
- [ ] No role selected: `Please select a user role.`
- [ ] Role redirect works (Client -> `dashboard.html`, Admin -> `admin.html`)

## `dashboard.html`
- [ ] Status badge colors: Green (Verified), Orange (Suspended), Red (Closed)
- [ ] Verified: all buttons enabled
- [ ] Suspended: Withdraw and Transfer disabled
- [ ] Closed: all transaction buttons disabled
- [ ] Negative, zero, or non-numeric input shows error
- [ ] Balance updates and toast shows on success

## `admin.html`
- [ ] Account table shows account number, name, status
- [ ] Illegal transitions disabled per row
- [ ] Audit log records actions
- [ ] Suspending an account disables client actions on `dashboard.html`
