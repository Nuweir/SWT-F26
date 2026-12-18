# Black-Box Testing (EP & BVA)

## Equivalence Partitioning
| ID | Method | Condition | Class | Input | Expected |
| :--- | :--- | :--- | :--- | :--- | :--- |
| EP-D1 | `deposit` | `amount < 0`, Verified | Invalid | `-100.0` | `false` |
| EP-D2 | `deposit` | `amount == 0`, Verified | Invalid | `0.0` | `false` |
| EP-D3 | `deposit` | `amount > 0`, Verified | Valid | `250.0` | `true` |
| EP-D4 | `deposit` | `amount > 0`, Closed | Invalid | `100.0` | `false` |

## Boundary Value Analysis
| ID | Method | Boundary | Precondition | Input | Expected | Actual | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| BVA-01 | `deposit` | Below 0 | Verified, bal=100 | `-0.01` | `false` | TBD | Pending |
| BVA-02 | `deposit` | 0 | Verified, bal=100 | `0.00` | `false` | TBD | Pending |
| BVA-03 | `deposit` | Above 0 | Verified, bal=100 | `0.01` | `true` | TBD | Pending |
| BVA-04 | `transfer` | Limit | Verified, bal=2000 | `1000.00` | `true` | TBD | Pending |
| BVA-05 | `transfer` | Above limit | Verified, bal=2000 | `1000.01` | `false` | TBD | Pending |
