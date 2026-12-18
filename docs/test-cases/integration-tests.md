# Integration Tests

| ID | Flow | Mode | Precondition | Input | Expected |
| :--- | :--- | :--- | :--- | :--- | :--- |
| INT-01 | `ClientController` -> `AccountService` | Mockito | `processDeposit` returns `true` | `handleDeposit("ACC-1001", 200)` | `"Deposit successful"` |
| INT-02 | `ClientController` -> `AccountService` | Mockito | `processWithdrawal` returns `false` | `handleWithdrawal("ACC-1001", 9999)` | `"Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount"` |
| INT-03 | `ClientController` -> `AccountService` -> `Account` | Real | Verified src(1500), dst(200) | `handleTransfer("ACC-1001", "ACC-1002", 500)` | `"Transfer successful"`, src=1000, dst=700 |
| INT-04 | `ClientController` -> `AccountService` -> `Account` | Real | Verified src(2000), dst(200) | `handleTransfer("ACC-1001", "ACC-1002", 1500)` | `"Transfer failed: Check status, balance, or transfer limit ($1000.0)"` |
| INT-05 | Missing account | Real | Only `ACC-1001` exists | `handleTransfer("ACC-1001", "ACC-9999", 100)` | `"Transfer failed: Account not found"` |
