# White-Box Testing (CFG, Branch & Data-Flow)

Automated suite: `src/test/java/banking/WhiteBoxTest.java` (39/39 passing).  
Diagrams: `docs/diagrams/whitebox-cfgs.drawio` / `docs/diagrams/whitebox-cfgs.png` and inline TikZ CFGs in `reports/sections/02_blackbox_whitebox.tex`.

## Control Flow Graphs & Cyclomatic Complexity

Each compound `if` statement is modeled as one decision node (`CC = E - N + 2`); additional test cases exercise individual short-circuit conditions.

| CFG | Method(s) | Nodes ($N$) | Edges ($E$) | $CC$ | Independent Paths |
| :---: | :--- | :---: | :---: | :---: | :--- |
| 1 | `Account.deposit()` | 8 | 8 | 2 | `P1`: `1->2->3->4->8`; `P2`: `1->2->5->6->7->8` |
| 2 | `Account.withdraw()` | 12 | 13 | 3 | `P1`: `1->2->3->4->12`; `P2`: `1->2->5->6->7->8->12`; `P3`: `1->2->5->6->9->10->11->12` |
| 3 | `Account.transfer()` | 15 | 17 | 4 | `P1`: `1->2->3->4->15`; `P2`: `...->6->7->8->15`; `P3`: `...->10->11->12->15`; `P4`: `...->10->13->14->15` |
| 4 | `AccountService.findAccount()` | 8 | 9 | 3 | `P1`: `1->2->7->8`; `P2`: `1->2->3->4->5->8`; `P3`: `1->2->3->6->2->7->8` (+ `P4` later match) |
| 5 | `processDeposit`, `processWithdrawal`, `handleDeposit`, `handleWithdrawal` | 8 | 8 | 2 | `P1`: `1->2->3->4->5->8` (true); `P2`: `1->2->3->6->7->8` (false) |
| 6 | `ClientController.handleTransfer()` | 13 | 14 | 3 | `P1`: `1->2->3->4->5->13`; `P2`: `...->8->9->10->13`; `P3`: `...->8->11->12->13` |
| 7 | `TransactionProcessor.validateTransactionMetrics()` | 19 | 22 | 5 | `P1`: closed (`->4->19`); `P2`: amount $\le 0$ (`->8->19`); `P3`: suspended $>100$ (`->12->19`); `P4`: low score $>500$ (`->16->19`); `P5`: valid (`->18->19`) |

## White-Box Test Cases (39 Cases)

Starting balance is `$500` (target `$200`) unless noted.

### `Account` (`A01`–`A16`)

| ID | Method | Inputs | Expected Outcome | Path / Condition |
| :--- | :--- | :--- | :--- | :--- |
| A01 | `deposit` | `Closed`, `$100` | `false`, bal `$500` | P1: closed |
| A02 | `deposit` | `Verified`, `$0` | `false`, bal `$500` | P1: invalid amount |
| A03 | `deposit` | `Verified`, `$100` | `true`, bal `$600` | P2: success |
| A04 | `withdraw` | `Closed`, `$100` | `false`, bal `$500` | P1: closed |
| A05 | `withdraw` | `Suspended`, `$100` | `false`, bal `$500` | P1: suspended |
| A06 | `withdraw` | `Verified`, `$0` | `false`, bal `$500` | P1: invalid amount |
| A07 | `withdraw` | `Verified`, `$600` | `false`, bal `$500` | P2: insufficient funds |
| A08 | `withdraw` | `Verified`, `$100` | `true`, bal `$400` | P3: success |
| A09 | `transfer` | `Closed -> Verified`, `$500`, `$100` | `false`, `$500 / $200` | P1: closed source |
| A10 | `transfer` | `Suspended -> Verified`, `$500`, `$100` | `false`, `$500 / $200` | P1: suspended source |
| A11 | `transfer` | `Verified -> Verified`, `$500`, `$0` | `false`, `$500 / $200` | P2: invalid amount |
| A12 | `transfer` | `Verified -> Verified`, `$1500`, `$1100` | `false`, `$1500 / $200` | P2: limit exceeded |
| A13 | `transfer` | `Verified -> Verified`, `$500`, `$600` | `false`, `$500 / $200` | P2: insufficient funds |
| A14 | `transfer` | `Verified -> null`, `$500`, `$100` | `false`, `$500 / N/A` | P3: null target |
| A15 | `transfer` | `Verified -> Closed`, `$500`, `$100` | `false`, `$500 / $200` | P3: closed target |
| A16 | `transfer` | `Verified -> Verified`, `$500`, `$100` | `true`, `$400 / $300` | P4: success |

### `AccountService` & `ClientController` (`S01`–`S08`, `C01`–`C08`)

| ID | Method | Inputs | Expected Outcome | Path / Condition |
| :--- | :--- | :--- | :--- | :--- |
| S01 | `findAccount` | `[]`, `ACC-1001` | `null` | P1: zero iterations |
| S02 | `findAccount` | `[ACC-1001]`, `ACC-1001` | First account | P2: first match |
| S03 | `findAccount` | `[ACC-1001, ACC-1002]`, `ACC-1002` | Second account | P4: later match |
| S04 | `findAccount` | `[ACC-1001, ACC-1002]`, `ACC-9999` | `null` | P3: no match |
| S05 | `processDeposit` | `ACC-9999`, `$100` | `false`, bal `$500` | P1: not found |
| S06 | `processDeposit` | `ACC-1001`, `$100` | `true`, bal `$600` | P2: found |
| S07 | `processWithdrawal` | `ACC-9999`, `$100` | `false`, bal `$500` | P1: not found |
| S08 | `processWithdrawal` | `ACC-1001`, `$100` | `true`, bal `$400` | P2: found |
| C01 | `handleDeposit` | `ACC-1001`, `$100` | `"Deposit successful"`, `$600` | P1: success |
| C02 | `handleDeposit` | `ACC-1001`, `$0` | Deposit failed message, `$500` | P2: failure |
| C03 | `handleWithdrawal` | `ACC-1001`, `$100` | `"Withdrawal successful"`, `$400` | P1: success |
| C04 | `handleWithdrawal` | `ACC-1001`, `$0` | Withdrawal failed message, `$500` | P2: failure |
| C05 | `handleTransfer` | `ACC-9999 -> ACC-1002`, `$100` | Account not found | P1: source absent |
| C06 | `handleTransfer` | `ACC-1001 -> ACC-9999`, `$100` | Account not found | P1: target absent |
| C07 | `handleTransfer` | `ACC-1001 -> ACC-1002`, `$100` | `"Transfer successful"`, `$400 / $300` | P2: success |
| C08 | `handleTransfer` | `ACC-1001 -> ACC-1002`, `$600` | Transfer failed message, `$500 / $200` | P3: failure |

### `TransactionProcessor` (`T01`–`T07`, balance `$1000`)

| ID | Status | Amount | Score | Expected | Path / Condition |
| :--- | :--- | :---: | :---: | :---: | :--- |
| T01 | `Closed` | `$100` | `650` | `false` | P1: closed |
| T02 | `Verified` | `$0` | `650` | `false` | P2: invalid amount |
| T03 | `Suspended` | `$200` | `650` | `false` | P3: suspended $> \$100$ |
| T04 | `Suspended` | `$100` | `650` | `true` | P5: permitted amount |
| T05 | `Verified` | `$600` | `550` | `false` | P4: low score, $> \$500$ |
| T06 | `Verified` | `$500` | `550` | `true` | P5: permitted amount |
| T07 | `Verified` | `$600` | `650` | `true` | P5: sufficient score |

## Def-Use Pairs (`TransactionProcessor.validateTransactionMetrics`)

| Variable | Def | P-Use(s) | Covering Tests |
| :--- | :--- | :--- | :--- |
| `status` | Parameter | `status.equals("Closed")`, `status.equals("Suspended")` | `T01`, `T03`, `T04`, `T05` |
| `amount` | Parameter | `amount <= 0`, `amount > 100.0`, `amount > 500.0` | `T02`, `T03`, `T04`, `T05`, `T06`, `T07` |
| `creditScore` | Parameter | `creditScore < 600` | `T05`, `T06`, `T07` |
| `balance` | Parameter | Unused (`DEF-04`) | N/A |

## Standalone JaCoCo Coverage (`.\mvnw.cmd clean test -Dtest=WhiteBoxTest`)

| Class | Instructions | Branches | Lines | Methods |
| :--- | :---: | :---: | :---: | :---: |
| `banking.Account` | 119 / 163 (73.0%) | 26 / 37 (70.3%) | 27 / 36 (75.0%) | 7 / 9 (77.8%) |
| `banking.AccountService` | 59 / 59 (100.0%) | 8 / 8 (100.0%) | 15 / 15 (100.0%) | 5 / 5 (100.0%) |
| `banking.ClientController` | 64 / 64 (100.0%) | 10 / 10 (100.0%) | 20 / 20 (100.0%) | 4 / 4 (100.0%) |
| `banking.TransactionProcessor` | 33 / 36 (91.7%) | 12 / 12 (100.0%) | 9 / 10 (90.0%) | 1 / 2 (50.0%)* |

*\*The single uncovered method and 3 missed instructions in `TransactionProcessor` belong to the implicit default constructor; `validateTransactionMetrics()` reaches 100% branch and line coverage. In `Account`, `updateStatus()` and `setStatus()` belong to state-based testing.*
