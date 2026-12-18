# White-Box Testing (CFG & Data-Flow)

CFG: `docs/diagrams/cfg-account.mmd`

## Def-Use Pairs (`TransactionProcessor.validateTransactionMetrics`)
| Variable | Def | Use | Test |
| :--- | :--- | :--- | :--- |
| `status` | Param | `status.equals("Closed")`, `status.equals("Suspended")` | TBD |
| `amount` | Param | `amount <= 0`, `amount > 100.0`, `amount > 500.0` | TBD |
| `creditScore` | Param | `creditScore < 600` | TBD |
| `balance` | Param | Unused (DEF-04) | N/A |
