# State-Based Testing

## State Transition Matrix
| ID | Current State | Trigger | Guard | Target State | Type |
| :--- | :--- | :--- | :--- | :--- | :--- |
| ST-01 | Initial | `Register` | Valid data | `Unverified` | Valid |
| ST-02 | `Unverified` | `Verify` / `AdminVerify` | KYC approved | `Verified` | Valid |
| ST-03 | `Unverified` | `AdminReject` / `AdminAction` | Invalid docs / timeout | `Closed` | Valid |
| ST-04 | `Verified` | `Violation` | Fraud / policy breach | `Suspended` | Valid |
| ST-05 | `Verified` | `AdminClose` / `AdminAction` | Closure request | `Closed` | Valid |
| ST-06 | `Suspended` | `Appeal` | Appeal approved | `Verified` | Valid |
| ST-07 | `Suspended` | `AdminClose` / `AdminAction` | Permanent ban | `Closed` | Valid |
| ST-08 | `Closed` | `Appeal` | Terminal state | `Closed` | Illegal |
| ST-09 | `Closed` | `Verify` | Terminal state | `Closed` | Illegal |
| ST-10 | `Unverified` | `Violation` | Not verified | `Unverified` | Illegal |

## Feature Access
| State | `deposit` | `withdraw` | `transfer` | `getBalance` |
| :--- | :---: | :---: | :---: | :---: |
| Unverified | No | No | No | Yes |
| Verified | Yes | Yes | Yes | Yes |
| Suspended | Check DEF-05 | No | No | Yes |
| Closed | No | No | No | Yes |
