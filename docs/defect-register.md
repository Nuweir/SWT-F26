# Defect Log

| ID | Location | Spec | Code Behavior | Severity | Test |
| :--- | :--- | :--- | :--- | :--- | :--- |
| DEF-01 | `Account.deposit` / `withdraw` / `transfer` | Unverified accounts cannot deposit or withdraw | Does not block `"Unverified"` status | High | `StateAccessControlTest` |
| DEF-02 | `Account.updateStatus` | Uses `AdminVerify`, `AdminReject`, `AdminClose` | Switches on `"Verify"` and `"AdminAction"`, missing `"AdminReject"` | Medium | `StateTransitionTest` |
| DEF-03 | `Account.updateStatus` | Closed is a terminal state | `"AdminAction"` has no guard on `"Closed"` | Low | `StateTransitionTest` |
| DEF-04 | `TransactionProcessor.validateTransactionMetrics` | `balance` parameter passed in | `balance` is never used | Medium | `TransactionProcessorWhiteBoxTest` |
| DEF-05 | `Account.deposit` | Suspended is view-only | Allows deposit when `"Suspended"` | Medium | `BlackBoxAccountTest` |
