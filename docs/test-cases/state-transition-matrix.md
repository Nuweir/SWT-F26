# State-Based Testing

![Account Lifecycle and Feature Access](../diagrams/state-lifecycle-access.png)

Source diagrams: [state-lifecycle-access.drawio](../diagrams/state-lifecycle-access.drawio) | [state-diagram.mmd](../diagrams/state-diagram.mmd)

## State Transition Matrix

| ID | Current State | Trigger | Guard | Expected (Spec) | Actual (Code) | Type / Defect | Test Method |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| ST-01 | Initial | `Register` (constructor) | Valid data | `Unverified` | `Unverified` | Valid (Pass) | `constructorInitializesRequestedStatus` |
| ST-02 | `Unverified` | `Verify` | KYC approved | `Verified` | `Verified` | Valid (Pass) | `validTransitionUpdatesStatus` |
| ST-02g | `Unverified` | `AdminVerify` | KYC approved | `Verified` | `Unverified` | **DEF-02** (ignored) | `guidelineAdminTriggersAreCurrentlyIgnored` |
| ST-03 | `Unverified` | `AdminAction` | Invalid docs / timeout | `Closed` | `Closed` | Valid (Pass) | `validTransitionUpdatesStatus` |
| ST-03g | `Unverified` | `AdminReject` | Invalid docs / timeout | `Closed` | `Unverified` | **DEF-02** (ignored) | `guidelineAdminTriggersAreCurrentlyIgnored` |
| ST-04 | `Verified` | `Violation` | Fraud / policy breach | `Suspended` | `Suspended` | Valid (Pass) | `validTransitionUpdatesStatus` |
| ST-05 | `Verified` | `AdminAction` | Closure request | `Closed` | `Closed` | Valid (Pass) | `validTransitionUpdatesStatus` |
| ST-05g | `Verified` | `AdminClose` | Closure request | `Closed` | `Verified` | **DEF-02** (ignored) | `guidelineAdminTriggersAreCurrentlyIgnored` |
| ST-06 | `Suspended` | `Appeal` | Appeal approved & fee | `Verified` | `Verified` | Valid (Pass) | `validTransitionUpdatesStatus` |
| ST-07 | `Suspended` | `AdminAction` | Permanent ban | `Closed` | `Closed` | Valid (Pass) | `validTransitionUpdatesStatus` |
| ST-07g | `Suspended` | `AdminClose` | Permanent ban | `Closed` | `Suspended` | **DEF-02** (ignored) | `guidelineAdminTriggersAreCurrentlyIgnored` |
| ST-08 | `Closed` | `Appeal` | Terminal state | `Closed` | `Closed` | Illegal (Blocked) | `illegalOrUnknownTriggerLeavesStatusUnchanged` |
| ST-09 | `Closed` | `Verify` | Terminal state | `Closed` | `Closed` | Illegal (Blocked) | `illegalOrUnknownTriggerLeavesStatusUnchanged` |
| ST-10 | `Unverified` | `Violation` | Not verified | `Unverified` | `Unverified` | Illegal (Blocked) | `illegalOrUnknownTriggerLeavesStatusUnchanged` |
| ILL-01 | `Unverified` | `Appeal` | Not suspended | `Unverified` | `Unverified` | Illegal (Blocked) | `illegalOrUnknownTriggerLeavesStatusUnchanged` |
| ILL-02 | `Verified` | `Verify` | Already verified | `Verified` | `Verified` | Illegal (Blocked) | `illegalOrUnknownTriggerLeavesStatusUnchanged` |
| ILL-03 | `Verified` | `Appeal` | Not suspended | `Verified` | `Verified` | Illegal (Blocked) | `illegalOrUnknownTriggerLeavesStatusUnchanged` |
| ILL-04 | `Suspended` | `Verify` | Not unverified | `Suspended` | `Suspended` | Illegal (Blocked) | `illegalOrUnknownTriggerLeavesStatusUnchanged` |
| ILL-05 | `Suspended` | `Violation` | Already suspended | `Suspended` | `Suspended` | Illegal (Blocked) | `illegalOrUnknownTriggerLeavesStatusUnchanged` |
| ILL-06 | `Closed` | `Violation` | Terminal state | `Closed` | `Closed` | Illegal (Blocked) | `illegalOrUnknownTriggerLeavesStatusUnchanged` |
| ILL-07 | `Verified` | `UnknownTrigger` | Unrecognized event | `Verified` | `Verified` | No-op (Pass) | `illegalOrUnknownTriggerLeavesStatusUnchanged` |
| ILL-08 | `Verified` | `""` (empty) | Unrecognized event | `Verified` | `Verified` | No-op (Pass) | `illegalOrUnknownTriggerLeavesStatusUnchanged` |
| EDG-01 | `Closed` | `AdminAction` | Terminal state | `Closed` (guarded) | `Closed` (unguarded) | **DEF-03** (Low) | `adminActionOnClosedRemainsClosedWithoutGuard` |
| EDG-02 | `Verified` | `null` | Invalid input | Ignore / reject safely | `NullPointerException` | Robustness note | `nullTriggerThrowsNullPointerException` |
| EDG-03 | `Closed` | `setStatus("Verified")` | Encapsulation | Transition blocked | `Verified` | Design note | `setStatusBypassesTransitionGuards` |

## Feature Access Matrix (Spec vs. Actual)

| State | `deposit()` | `withdraw()` | `transfer()` (source) | `getBalance()` | Defect Ref |
| :--- | :---: | :---: | :---: | :---: | :--- |
| `Unverified` | Spec: No / **Actual: Yes** | Spec: No / **Actual: Yes** | Spec: No / **Actual: Yes** | Yes / Yes | **DEF-01** (High) |
| `Verified` | Yes / Yes | Yes / Yes | Yes / Yes | Yes / Yes | Match |
| `Suspended` | Spec: No / **Actual: Yes** | No / No | No / No | Yes / Yes | **DEF-05** (Medium) |
| `Closed` | No / No | No / No | No / No | Yes / Yes | Match |

### Transfer Target State Checks

| Target State | Source State | Expected | Actual | Test Method |
| :--- | :--- | :--- | :--- | :--- |
| `Closed` | `Verified` | `false` | `false` | `transferToClosedTargetIsBlocked` |
| `Suspended` | `Verified` | Policy check recommended | `true` | `transferToNonClosedNonVerifiedTargetCurrentlySucceeds` |
| `Unverified` | `Verified` | Policy check recommended | `true` | `transferToNonClosedNonVerifiedTargetCurrentlySucceeds` |

### `ClientController` State-Dependent Responses

| State | Action | Returned Message |
| :--- | :--- | :--- |
| `Verified` | `handleDeposit(100)` | `"Deposit successful"` |
| `Verified` | `handleWithdrawal(100)` | `"Withdrawal successful"` |
| `Verified` | `handleTransfer(100)` | `"Transfer successful"` |
| `Suspended` | `handleWithdrawal(50)` | `"Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount"` |
| `Suspended` | `handleTransfer(50)` | `"Transfer failed: Check status, balance, or transfer limit ($1000.0)"` |
| `Closed` | `handleDeposit(50)` | `"Deposit failed: Invalid amount or account closed"` |
| `Closed` | `handleWithdrawal(50)` | `"Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount"` |
| `Closed` | `handleTransfer(50)` | `"Transfer failed: Check status, balance, or transfer limit ($1000.0)"` |

## Transition Coverage (0-Switch & 1-Switch)

### 0-Switch Coverage (All Implemented Valid Transitions)

| Transition ID | Path | Covered |
| :--- | :--- | :---: |
| T1 (ST-02) | `Unverified --Verify--> Verified` | Yes |
| T2 (ST-03) | `Unverified --AdminAction--> Closed` | Yes |
| T3 (ST-04) | `Verified --Violation--> Suspended` | Yes |
| T4 (ST-05) | `Verified --AdminAction--> Closed` | Yes |
| T5 (ST-06) | `Suspended --Appeal--> Verified` | Yes |
| T6 (ST-07) | `Suspended --AdminAction--> Closed` | Yes |

**0-Switch coverage:** `6 / 6` (**100%**) of implemented `Account.updateStatus()` transitions.

### 1-Switch Coverage (Valid Length-2 Transition Pairs)

| Pair | Sequence | Covered in Sequence |
| :--- | :--- | :---: |
| (T1, T3) | `Unverified -> Verified -> Suspended` | Yes (`fullAccountLifecycleSequence`) |
| (T1, T4) | `Unverified -> Verified -> Closed` | No |
| (T3, T5) | `Verified -> Suspended -> Verified` | Yes (`fullAccountLifecycleSequence`) |
| (T3, T6) | `Verified -> Suspended -> Closed` | No |
| (T5, T3) | `Suspended -> Verified -> Suspended` | No |
| (T5, T4) | `Suspended -> Verified -> Closed` | Yes (`fullAccountLifecycleSequence`) |

**1-Switch coverage:** `3 / 6` (**50%**) of valid length-2 transition pairs chained in `fullAccountLifecycleSequence` (`Closed` has no valid outgoing transitions; illegal follow-ups `ST-08` and `ST-09` are also executed at the end of the sequence).

## Observed Defects & Notes

- **DEF-01 (High):** `Account.deposit()`, `withdraw()`, and `transfer()` do not check `"Unverified"`, allowing full transaction access before verification.
- **DEF-02 (Medium):** `Account.updateStatus()` switches on `"Verify"` / `"AdminAction"` and ignores guideline trigger names `"AdminVerify"`, `"AdminReject"`, and `"AdminClose"`.
- **DEF-03 (Low):** The `"AdminAction"` branch unconditionally sets `this.status = "Closed"` with no explicit terminal-state guard.
- **DEF-05 (Medium):** `Account.deposit()` omits a `"Suspended"` check despite the view-only specification.
- **Additional observations:** `transfer()` only blocks `"Closed"` target accounts (not `"Suspended"` or `"Unverified"`); `updateStatus(null)` throws `NullPointerException`; public `setStatus()` bypasses lifecycle transition guards.

## Test Execution & Coverage Summary

Command: `.\mvnw.cmd clean test` (production code unmodified)

| Test Suite | Tests Run | Failures | Errors | Skipped |
| :--- | :---: | :---: | :---: | :---: |
| `banking.StateTransitionTest` | 29 | 0 | 0 | 0 |
| `banking.StateAccessControlTest` | 12 | 0 | 0 | 0 |
| `banking.BankingSmokeTest` | 1 | 0 | 0 | 0 |
| **Total** | **42** | **0** | **0** | **0** |

JaCoCo coverage (`target/site/jacoco/jacoco.csv`):

| Class | Instructions | Branches | Lines | Methods |
| :--- | :---: | :---: | :---: | :---: |
| `banking.Account` | 159 / 163 (97.5%) | 30 / 37 (81.1%) | 34 / 36 (94.4%) | 9 / 9 (100.0%) |
| `banking.AccountService` | 53 / 59 (89.8%) | 5 / 8 (62.5%) | 14 / 15 (93.3%) | 5 / 5 (100.0%) |
| `banking.ClientController` | 62 / 64 (96.9%) | 8 / 10 (80.0%) | 19 / 20 (95.0%) | 4 / 4 (100.0%) |
