# Integration Tests

Automated suite: `src/test/java/banking/ClientControllerIntegrationTest.java` (JUnit 5.11.4 + Mockito 5.14.2).

| ID | Flow | Mode | Precondition | Input | Expected | Status | Test Method |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: | :--- |
| INT-01 | `ClientController` -> `AccountService` | Mockito | `processDeposit` returns `true` | `handleDeposit("ACC-1001", 200)` | `"Deposit successful"` | Pass | `mockedDepositReturnsSuccessMessage` |
| INT-01b | `ClientController` -> `AccountService` | Mockito | `processDeposit` returns `false` | `handleDeposit("ACC-1001", -50)` | `"Deposit failed: Invalid amount or account closed"` | Pass | `mockedDepositReturnsFailureMessage` |
| INT-02 | `ClientController` -> `AccountService` | Mockito | `processWithdrawal` returns `false` | `handleWithdrawal("ACC-1001", 9999)` | `"Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount"` | Pass | `mockedWithdrawalReturnsFailureMessage` |
| INT-02b | `ClientController` -> `AccountService` | Mockito | `processWithdrawal` returns `true` | `handleWithdrawal("ACC-1001", 100)` | `"Withdrawal successful"` | Pass | `mockedWithdrawalReturnsSuccessMessage` |
| INT-03 | `ClientController` -> `AccountService` -> `Account` | Real | Verified src(1500), dst(200) | `handleTransfer("ACC-1001", "ACC-1002", 500)` | `"Transfer successful"`, src=1000, dst=700 | Pass | `realTransferUpdatesBothAccountBalances` |
| INT-04 | `ClientController` -> `AccountService` -> `Account` | Real | Verified src(2000), dst(200) | `handleTransfer("ACC-1001", "ACC-1002", 1500)` | `"Transfer failed: Check status, balance, or transfer limit ($1000.0)"` | Pass | `realTransferAboveLimitPreservesBalances` |
| INT-05 | Missing account | Real | Only `ACC-1001` exists | `handleTransfer("ACC-1001", "ACC-9999", 100)` | `"Transfer failed: Account not found"` | Pass | `realTransferWithMissingAccountReturnsNotFound` |
| INT-06 | Real deposit, withdrawal & suspend | Real | Verified `ACC-1010` (300) | deposit 200, withdraw 150, `Violation`, withdraw 50 | Balance 500 -> 350, post-violation withdrawal rejected | Pass | `realDepositWithdrawalAndLifecycleFlow` |
| INT-07 | `CreditScoreChecker` -> `ClientController` | Real | Verified src(1500), dst(100) | score 580 vs 720 for `$600` transfer; invalid score `900` | 580 denied, 720 approved & transferred (src=900, dst=700), 900 throws `IllegalArgumentException` | Pass | `highValueTransferGatedByCreditScoreChecker` |
