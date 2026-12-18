# Mutation Testing

## Task 1: Test Suite
| ID | Method | Precondition | Input | Expected | Actual |
| :--- | :--- | :--- | :--- | :--- | :--- |
| MT-01 | `deposit` | Verified, bal=100 | `50.0` | `true`, bal=150.0 | TBD |
| MT-02 | `withdraw` | Verified, bal=100 | `40.0` | `true`, bal=60.0 | TBD |

## Task 2: Mutants
| ID | Target | Original | Mutated | Defect | Killing Input |
| :--- | :--- | :--- | :--- | :--- | :--- |
| M1 | Deposit boundary | `amount <= 0` | `amount < 0` | Allows 0 deposit | `deposit(0)` |
| M2 | Deposit status | `status.equals("Closed") \|\| amount <= 0` | `amount <= 0` | Allows Closed deposit | Closed, `deposit(50)` |
| M3 | Deposit math | `balance += amount;` | `balance -= amount;` | Wrong sign | Verified(100), `deposit(50)` |
| M4 | Withdraw boundary | `amount > balance` | `amount >= balance` | Blocks exact balance | Verified(100), `withdraw(100)` |
| M5 | Withdraw status | `status.equals("Closed") \|\| status.equals("Suspended") \|\| amount <= 0` | `status.equals("Closed") \|\| amount <= 0` | Allows Suspended withdraw | Suspended(100), `withdraw(50)` |
| M6 | Withdraw math | `balance -= amount;` | `balance += amount;` | Wrong sign | Verified(100), `withdraw(50)` |

## Task 3: Results
| Mutant | Input | Original | Mutant | Outcome |
| :--- | :--- | :--- | :--- | :--- |
| M1 | TBD | TBD | TBD | TBD |
| M2 | TBD | TBD | TBD | TBD |
| M3 | TBD | TBD | TBD | TBD |
| M4 | TBD | TBD | TBD | TBD |
| M5 | TBD | TBD | TBD | TBD |
| M6 | TBD | TBD | TBD | TBD |

## Task 4: Score
`Mutation Score = 100 * Killed / (Total - Equivalent)`
