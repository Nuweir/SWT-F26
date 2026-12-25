# Black-Box Testing (EP & BVA)

Automated suite: `src/test/java/banking/BlackBoxTest.java` (22 test groups, 23 test methods, 284 test executions against the unmodified four core banking classes; `BankingWebServer` is outside this scope).

## Summary of Results

| Class | Cases | Passed | Failed |
| :--- | :---: | :---: | :---: |
| `Account` | 117 | 101 | 16 |
| `AccountService` | 23 | 20 | 3 |
| `ClientController` | 30 | 21 | 9 |
| `TransactionProcessor` | 114 | 84 | 30 |
| **Total** | **284** | **226 (79.58%)** | **58 (20.42%)** |

The 58 failures reflect specification-versus-code mismatches (for example `DEF-01`, `DEF-05`, `DEF-06`, `DEF-07`, and `DEF-08`), not broken assertions. Production code stayed unmodified.

## Equivalence Partitioning

| Input or Rule | Partitions and Expected Behavior |
| :--- | :--- |
| Deposit / withdrawal / transfer amount | Non-positive: reject. Positive: allow only when state, balance, and limit rules pass. |
| Available balance | Amount $\le$ balance: allow if otherwise valid. Amount $>$ balance: reject. |
| Transfer limit | Amount $\le \$1{,}000$: allow if otherwise valid; above $\$1{,}000$: reject. Daily total follows the same cap. |
| Account state | `Verified`: normal access. `Unverified`: no deposit or withdrawal (outgoing transfer restricted). `Suspended`: view-only interpretation. `Closed`: all operations blocked. |
| Target / account lookup | Existing vs. missing ID, `null` target, empty account list. Only `Verified` targets assumed eligible to receive funds. |
| Credit score range | Below 300 or above 850: `IllegalArgumentException`. 300--850 inclusive: valid score. |
| Credit score and amount | Valid score $< 600$: reject amounts $> \$500$. Score $\ge 600$: approve if otherwise eligible. Restricted states take priority. |

## Boundary Value Analysis

Monetary step is `$0.01`; credit-score step is `1` point. Initial balance is `$500.00` (chosen test baseline); limits come from the specification.

| Numerical Boundary | Test Values (Below / At / Above) |
| :--- | :--- |
| Zero amount | `-$0.01`, `$0.00`, `$0.01` |
| Available balance (`$500`) | `$499.99`, `$500.00`, `$500.01` |
| Single transfer (`$1,000`) | `$999.99`, `$1,000.00`, `$1,000.01` |
| Daily total (`$1,000`) | `$999.99`, `$1,000.00`, `$1,000.01` (after `$600` first transfer) |
| Suspended amount (`$100`)* | `$99.99`, `$100.00`, `$100.01` |
| High-value amount (`$500`) | `$499.99`, `$500.00`, `$500.01` |
| Minimum credit score (`300`) | `299`, `300`, `301` |
| Approval credit score (`600`) | `599`, `600`, `601` |
| Maximum credit score (`850`) | `849`, `850`, `851` |

*\*The `$100` cap exists in the original `TransactionProcessor` rather than the new credit-score requirement; it was included to expose that discrepancy.*

## Test Groups and Outcomes (22 Groups)

Default source balance is `$500` and transfer target balance is `$200` (`Verified`) unless noted.

| Group (Cases) | Inputs and Expected Behavior | Observed Behavior | Pass / Fail |
| :--- | :--- | :--- | :---: |
| 1. Deposit (20) | 4 states $\times$ `{-100, -0.01, 0, 0.01, 100}`; only `Verified` positive deposits succeed | `Unverified` and `Suspended` accept `0.01` and `100` | 16 / 4 |
| 2. Withdrawal (36) | 4 states $\times$ `{-100, -0.01, 0, 0.01, 100, 499.99, 500, 500.01, 600}`; `Verified` and $\le 500$ allowed | `Unverified` accepts `0.01`, `100`, `499.99`, `500` | 32 / 4 |
| 3. Transfer (52) | 4 states; bal 500 (group 2 amounts) and bal 1500 (`999.99, 1000, 1000.01, 1200`) | `Unverified` accepts `0.01`, `100`, `499.99`, `500`, `999.99`, `1000` | 46 / 6 |
| 4. Target state (4) | `Verified` sends `100` to each state; only `Verified` targets expected | `Unverified` and `Suspended` targets receive funds | 2 / 2 |
| 5. Null target (1) | Transfer `100` to `null`; reject and keep balance | Rejected | 1 / 0 |
| 6. Empty balance (4) | 4 states at `$0`; withdraw and transfer `0.01`; reject all | Rejected across all states | 4 / 0 |
| 7. Add / find (1) | Register two accounts; lookup returns both | Both found | 1 / 0 |
| 8. Missing account (5) | Lookup unknown ID, invalid ID, `""`, `null`, empty service; expect `null` | All return `null` | 5 / 0 |
| 9. Service deposit (6) | `Verified`: `100, -100, 0`; other states: `100` | `Unverified` and `Suspended` accept `100` | 4 / 2 |
| 10. Service withdrawal (7) | `Verified`: `100, -100, 0, 600`; other states: `100` | `Unverified` accepts `100` | 6 / 1 |
| 11. Missing tx account (4) | Unknown, invalid, `""`, `null`; deposit and withdrawal rejected | All rejected | 4 / 0 |
| 12. Controller deposit (6) | Same inputs as group 9; verify messages and balances | `Unverified` and `Suspended` return success | 4 / 2 |
| 13. Controller withdrawal (7) | Same inputs as group 10; verify messages and balances | `Unverified` returns success | 6 / 1 |
| 14. Missing account (1) | Deposit and withdraw on missing ID; failure messages | Exact messages returned | 1 / 0 |
| 15. Transfer limits (7) | Bal 500 (`100, -100, 0, 600`), bal 1500 (`999.99, 1000, 1000.01`) | 4 rejections format limit as `$1000.0` instead of `$1,000.00` | 3 / 4 |
| 16. Restricted source (3) | Transfer `100` from `Unverified`, `Suspended`, `Closed`; reject | `Unverified` succeeds | 2 / 1 |
| 17. Missing transfer IDs (3) | Missing source, missing target, both missing | All rejected | 3 / 0 |
| 18. Daily limit (3) | First `$600`, then `399.99`, `400`, or `400.01`; reject totals $> 1000$ | `600 + 400.01` succeeds | 2 / 1 |
| 19. Amount / state (88) | 4 states $\times$ scores `550/650` $\times$ 11 amounts; `Verified`-only approval | `Unverified`: 14 unexpected approvals; `Suspended`: 6 approvals (`0.01`, `99.99`, `100`) | 68 / 20 |
| 20. Valid score (14) | `Verified`; `100/600` $\times$ scores `300, 301, 599, 600, 601, 849, 850` | All match `$500/600` rule | 14 / 0 |
| 21. Invalid score (8) | `Verified`; `100/600` $\times$ scores `200, 299, 851, 900`; expect `IllegalArgumentException` | No exception thrown | 0 / 8 |
| 22. State priority (4) | `Closed`/`Suspended` $\times$ scores `299/851`, amount `100`; reject before score check | `Suspended` returns `true`; `Closed` returns `false` | 2 / 2 |

## Defect Classification

| Finding | Classification |
| :--- | :--- |
| Unverified deposit and withdrawal (`DEF-01`) | Confirmed mismatch: guidelines forbid transactions before verification, but `Account` permits them. |
| Daily transfer limit (`DEF-06`) | Confirmed mismatch: `ClientController` checks `$1,000` per transfer without accumulating a daily total. |
| Transfer failure message (`DEF-06` / `UI-04`) | Confirmed mismatch: specification expects `($1,000.00)` while `ClientController` formats `($1000.0)`. |
| Suspended deposits / incoming transfers (`DEF-05`, `DEF-07`) | Spec ambiguity: `Suspended` is called view-only, while GUI rules explicitly disable only withdraw and transfer. |
| Credit score range and state priority (`DEF-08`) | New TDD gap: `TransactionProcessor` neither throws on out-of-range scores nor blocks all `Suspended` requests; handled in `CreditScoreChecker`. |
