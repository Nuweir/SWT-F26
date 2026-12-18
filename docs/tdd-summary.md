# TDD Summary: Client Credit Score Check

## Rules
- Inputs: `creditScore` (`int`), `amount` (`double`), `accountStatus` (`String`).
- Closed or Suspended account: return `false`.
- `creditScore < 300` or `creditScore > 850`: throw `IllegalArgumentException("Invalid credit score. Score must be between 300 and 850.")`.
- `amount <= 500.0` (Verified): return `true`.
- `amount > 500.0` (Verified): return `true` if `creditScore >= 600`, else return `false` (`"Transaction denied: Credit score below 600 threshold for high-value requests."`).

## Commits
| Step | Commit | Notes |
| :--- | :--- | :--- |
| Red | TBD | Stub + failing tests |
| Green | TBD | Minimal implementation passing tests |
| Refactor | TBD | Cleanup + controller wiring |

## Notes
TODO.
