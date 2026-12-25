# TDD Summary: Client Credit Score Check

Implementation: `src/main/java/banking/CreditScoreChecker.java`  
Unit tests: `src/test/java/banking/CreditScoreCheckerTest.java` (4/4 passing, 100% JaCoCo coverage)

## Business Rules

- Inputs: `creditScore` (`int`), `amount` (`double`), `accountStatus` (`String`).
- **Account State Check:** If `accountStatus` is `"Closed"` or `"Suspended"`, reject immediately (`approved = false`) regardless of credit score.
- **Credit Score Range:** Valid scores must satisfy `300 <= creditScore <= 850`. Any score outside that range throws `IllegalArgumentException("Invalid credit score. Score must be between 300 and 850.")`.
- **Threshold & Score Evaluation:** For `"Verified"` accounts, amounts `<= $500.00` pass for any valid credit score. Amounts `> $500.00` pass when `creditScore >= 600`; otherwise they return `approved = false` with `"Transaction denied: Credit score below 600 threshold for high-value requests."`.

## Red -> Green Workflow

| Phase | Commit | Action Performed |
| :--- | :---: | :--- |
| Red | `dee4646` / `15bb6fb` | Added `CreditScoreCheckerTest.java` covering state priority, range exceptions, threshold rejection, and approved transactions before implementing `CreditScoreChecker`. |
| Green | `a8f251c` / `47c15bd` | Implemented `CreditScoreChecker.java` with the `Result(boolean approved, String message)` record and guard conditions so all tests pass. |
| Integration | `15944ae` | Verified `CreditScoreChecker` alongside `ClientController.handleTransfer()` in `ClientControllerIntegrationTest` (`INT-07`). |

## Test Cases

| Credit Score | Amount | Status | Expected Outcome |
| :---: | :---: | :--- | :--- |
| 800 | 100 | `Suspended` | Rejected (`approved = false`) |
| 800 | 100 | `Closed` | Rejected (`approved = false`) |
| 299 | 100 | `Verified` | `IllegalArgumentException("Invalid credit score. Score must be between 300 and 850.")` |
| 851 | 100 | `Verified` | `IllegalArgumentException("Invalid credit score. Score must be between 300 and 850.")` |
| 599 | 501 | `Verified` | Rejected (`"Transaction denied: Credit score below 600 threshold for high-value requests."`) |
| 300 | 500 | `Verified` | Approved (`approved = true`) |
| 600 | 1000 | `Verified` | Approved (`approved = true`) |

## Summary Notes

Writing `CreditScoreCheckerTest` first pinned down the exact guard order before any production code existed: account status is checked before credit-score bounds, and bounds are checked before the `$500` / `600` threshold. Returning a small `Result(boolean approved, String message)` record kept the rejection message testable without coupling the checker to the UI or controller. Under `.\mvnw.cmd clean test -Dtest=CreditScoreCheckerTest`, `CreditScoreChecker` reaches 48/48 instructions (100%), 12/12 branches (100%), 8/8 lines (100%), and 2/2 methods (100%), with `CreditScoreChecker.Result` at 9/9 instructions (100%).
