# Mutation Testing

**Target Methods:** `Account.deposit(double)` and `Account.withdraw(double)` (`src/main/java/banking/Account.java`)  
**JUnit Test Suite:** `src/test/java/banking/AccountMutationTest.java`  
**Manual Mutants:** `src/test/java/banking/mutants/AccountMutants.java`  
**Execution Harness:** `src/test/java/banking/MutationAnalysisTest.java`

---

## Task 1: Original Test Suite

The baseline test suite (`MT-01`–`MT-09`) satisfies every requirement in the project specification for `deposit()` and `withdraw()`, verifying both the boolean return value and the resulting account balance after every operation. Two additional strengthened tests (`MT-10` and `MT-11`) were added after mutation execution exposed two surviving non-equivalent mutants (`M8` and `M9`).

| ID | Suite | Method | Precondition | Input | Expected Result | Actual Result | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| MT-01 | Baseline | `deposit` | `Verified`, `bal=100.0` | `50.0` | `true`, `bal=150.0` | `true`, `bal=150.0` | Pass |
| MT-02 | Baseline | `withdraw` | `Verified`, `bal=100.0` | `40.0` | `true`, `bal=60.0` | `true`, `bal=60.0` | Pass |
| MT-03 | Baseline | `deposit` | `Verified`, `bal=100.0` | `0.0` | `false`, `bal=100.0` | `false`, `bal=100.0` | Pass |
| MT-04 | Baseline | `deposit` | `Verified`, `bal=100.0` | `-50.0` | `false`, `bal=100.0` | `false`, `bal=100.0` | Pass |
| MT-05 | Baseline | `withdraw` | `Verified`, `bal=100.0` | `150.0` | `false`, `bal=100.0` | `false`, `bal=100.0` | Pass |
| MT-06 | Baseline | `withdraw` | `Suspended`, `bal=100.0` | `50.0` | `false`, `bal=100.0` | `false`, `bal=100.0` | Pass |
| MT-07 | Baseline | `deposit` | `Closed`, `bal=100.0` | `50.0` | `false`, `bal=100.0` | `false`, `bal=100.0` | Pass |
| MT-08 | Baseline | `withdraw` | `Closed`, `bal=100.0` | `50.0` | `false`, `bal=100.0` | `false`, `bal=100.0` | Pass |
| MT-09 | Baseline | `withdraw` | `Verified`, `bal=100.0` | `100.0` | `true`, `bal=0.0` | `true`, `bal=0.0` | Pass |
| MT-10 | Strengthened | `withdraw` | `Verified`, `bal=100.0` | `0.0` | `false`, `bal=100.0` | `false`, `bal=100.0` | Pass |
| MT-11 | Strengthened | `withdraw` | `Verified`, `bal=100.0` | `-25.0` | `false`, `bal=100.0` | `false`, `bal=100.0` | Pass |

### JaCoCo Coverage on Mutation Targets
- `Account.deposit(double)`: **19 / 19 instructions (100.0%)**, **4 / 4 branches (100.0%)**, **4 / 4 lines (100.0%)**
- `Account.withdraw(double)`: **31 / 31 instructions (100.0%)**, **8 / 8 branches (100.0%)**, **6 / 6 lines (100.0%)**

---

## Task 2: Manually Created Mutants (M1–M10)

Ten single-change mutants were manually created in `src/test/java/banking/mutants/AccountMutants.java`: the six core mutants (`M1`–`M6`) covering boundary, status-guard, and arithmetic operators, plus four extended mutants (`M7`–`M10`) covering the Closed-withdrawal check, zero/negative withdrawal guards, and a provably equivalent mutant.

*Operator legend: **ROR** = Relational Operator Replacement, **COR/SDL** = Conditional Operator / Clause Deletion, **AOR** = Arithmetic Operator Replacement, **UOI** = Unary Operator Insertion.*

| ID | Operator | Target | Original Statement | Mutated Statement | Defect Represented | Killing Test Input |
| :--- | :---: | :--- | :--- | :--- | :--- | :--- |
| M1 | ROR | Deposit boundary | `if (status.equals("Closed") \|\| amount <= 0)` | `if (status.equals("Closed") \|\| amount < 0)` | Allows zero-amount deposits to return `true` | `MT-03`: Verified(100), `deposit(0.0)` |
| M2 | COR/SDL | Deposit status check | `if (status.equals("Closed") \|\| amount <= 0)` | `if (amount <= 0)` | Allows deposits into `Closed` accounts | `MT-07`: Closed(100), `deposit(50.0)` |
| M3 | AOR | Deposit calculation | `balance += amount;` | `balance -= amount;` | Subtracts deposited amount instead of crediting balance | `MT-01`: Verified(100), `deposit(50.0)` |
| M4 | ROR | Withdrawal boundary | `if (amount > balance)` | `if (amount >= balance)` | Blocks valid full-balance withdrawal (`amount == balance`) | `MT-09`: Verified(100), `withdraw(100.0)` |
| M5 | COR/SDL | Withdrawal Suspended check | `if (status.equals("Closed") \|\| status.equals("Suspended") \|\| amount <= 0)` | `if (status.equals("Closed") \|\| amount <= 0)` | Allows withdrawals from `Suspended` accounts | `MT-06`: Suspended(100), `withdraw(50.0)` |
| M6 | AOR | Withdrawal calculation | `balance -= amount;` | `balance += amount;` | Credits balance instead of debiting on withdrawal | `MT-02`: Verified(100), `withdraw(40.0)` (also `MT-09`) |
| M7 | COR/SDL | Withdrawal Closed check | `if (status.equals("Closed") \|\| status.equals("Suspended") \|\| amount <= 0)` | `if (status.equals("Suspended") \|\| amount <= 0)` | Allows withdrawals from `Closed` accounts | `MT-08`: Closed(100), `withdraw(50.0)` |
| M8 | ROR | Withdrawal zero boundary | `if (status.equals("Closed") \|\| status.equals("Suspended") \|\| amount <= 0)` | `if (status.equals("Closed") \|\| status.equals("Suspended") \|\| amount < 0)` | Allows zero-amount withdrawal (`withdraw(0.0)` returns `true`) | `MT-10`: Verified(100), `withdraw(0.0)` |
| M9 | COR/SDL | Withdrawal non-positive check | `if (status.equals("Closed") \|\| status.equals("Suspended") \|\| amount <= 0)` | `if (status.equals("Closed") \|\| status.equals("Suspended"))` | Allows zero and negative withdrawals (negative withdrawal inflates balance) | `MT-10`: `withdraw(0.0)` and `MT-11`: `withdraw(-25.0)` |
| M10 | UOI | Deposit zero constant | `if (status.equals("Closed") \|\| amount <= 0)` | `if (status.equals("Closed") \|\| amount <= -0.0)` | None — **Equivalent Mutant** (see justification below) | None (unreachable behavioral difference) |

---

## Task 3: Execution Results (Killing the Mutants)

All 10 mutants were executed automatically by `MutationAnalysisTest` against both the **Baseline Suite** (`MT-01`–`MT-09`) and the **Strengthened Suite** (`MT-01`–`MT-11`).

| Mutant | Killing Test & Input | Original Result | Mutant Result | Baseline Outcome (`MT-01`–`MT-09`) | Final Outcome (`MT-01`–`MT-11`) |
| :--- | :--- | :--- | :--- | :---: | :---: |
| M1 | `MT-03`: Verified(100), `deposit(0.0)` | `false`, `bal=100.0` | `true`, `bal=100.0` | **Killed** | **Killed** |
| M2 | `MT-07`: Closed(100), `deposit(50.0)` | `false`, `bal=100.0` | `true`, `bal=150.0` | **Killed** | **Killed** |
| M3 | `MT-01`: Verified(100), `deposit(50.0)` | `true`, `bal=150.0` | `true`, `bal=50.0` | **Killed** | **Killed** |
| M4 | `MT-09`: Verified(100), `withdraw(100.0)` | `true`, `bal=0.0` | `false`, `bal=100.0` | **Killed** | **Killed** |
| M5 | `MT-06`: Suspended(100), `withdraw(50.0)` | `false`, `bal=100.0` | `true`, `bal=50.0` | **Killed** | **Killed** |
| M6 | `MT-02`: Verified(100), `withdraw(40.0)` | `true`, `bal=60.0` | `true`, `bal=140.0` | **Killed** | **Killed** |
| M7 | `MT-08`: Closed(100), `withdraw(50.0)` | `false`, `bal=100.0` | `true`, `bal=50.0` | **Killed** | **Killed** |
| M8 | `MT-10`: Verified(100), `withdraw(0.0)` | `false`, `bal=100.0` | `true`, `bal=100.0` | **Survived** | **Killed** |
| M9 | `MT-11`: Verified(100), `withdraw(-25.0)` (also `MT-10`) | `false`, `bal=100.0` | `true`, `bal=125.0` | **Survived** | **Killed** |
| M10 | None (all inputs identical) | Identical for all inputs | Identical for all inputs | **Equivalent** | **Equivalent** |

### Surviving vs. Equivalent Mutant Analysis
- **Why M8 and M9 were Surviving (NOT Equivalent) in the Baseline Suite:**  
  In the baseline suite (`MT-01`–`MT-09`), all nine required cases passed against `M8` and `M9` because none of `MT-01`–`MT-09` invoked `withdraw()` with `0.0` or a negative amount. This directly illustrates that **a surviving mutant is not necessarily equivalent**: `M8` and `M9` represent genuine faults (accepting zero withdrawals and letting negative withdrawals inflate the balance from `100.0` to `125.0`). Adding `MT-10` and `MT-11` immediately killed both mutants.
- **Formal Equivalence Justification for M10 (`amount <= 0` -> `amount <= -0.0`):**  
  Under Java Language Specification §15.20.1 and IEEE-754 floating-point comparison semantics, `-0.0 == +0.0` is `true` and ordering comparisons treat `+0.0` and `-0.0` identically. Therefore, for every possible 64-bit `double` input `amount`—including `-Double.MAX_VALUE`, `-Double.MIN_VALUE`, `-0.0`, `+0.0`, `+Double.MIN_VALUE`, `±Infinity`, and `Double.NaN`—the predicate `amount <= -0.0` evaluates to the exact same boolean as `amount <= 0`, and `deposit()` produces the exact same return value and bit-level post-balance (verified across all boundary doubles and account statuses in `MutationAnalysisTest.m10IsEquivalentAcrossSuiteAndSpecialDoubles`). Hence `M10` is provably equivalent and excluded from the denominator.

---

## Task 4: Mutation Score Calculation

Formula:
$$\text{Mutation Score} = 100 \times \frac{\text{Killed Mutants}}{\text{Total Mutants} - \text{Equivalent Mutants}}$$

| Scope | Total Mutants | Equivalent Mutants | Killed Mutants | Survived Mutants | Mutation Score |
| :--- | :---: | :---: | :---: | :---: | :---: |
| Core 6 Mutants (`M1`–`M6`) — Baseline Suite (`MT-01`–`MT-09`) | 6 | 0 | 6 | 0 | **100.0%** (`100 * 6 / 6`) |
| Full Set (`M1`–`M10`) — Baseline Suite (`MT-01`–`MT-09`) | 10 | 1 (`M10`) | 7 (`M1`–`M7`) | 2 (`M8`, `M9`) | **77.78%** (`100 * 7 / (10 - 1)`) |
| Full Set (`M1`–`M10`) — Strengthened Suite (`MT-01`–`MT-11`) | 10 | 1 (`M10`) | 9 (`M1`–`M9`) | 0 | **100.0%** (`100 * 9 / (10 - 1)`) |
