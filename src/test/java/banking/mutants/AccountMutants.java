package banking.mutants;

import banking.Account;

/**
 * Task 2: Manual mutants (M1 through M10) of {@link Account#deposit(double)} and
 * {@link Account#withdraw(double)}.
 *
 * <p>Each mutant makes exactly one small syntactic change to the original
 * {@link Account} implementation so that the mutation testing harness can
 * execute the identical test suite against the original program and every
 * mutant without modifying production source files.</p>
 */
public final class AccountMutants {

    private AccountMutants() {
    }

    /**
     * Common interface allowing the same test cases to run against both the
     * unmodified {@link Account} class and every manual mutant.
     */
    public interface AccountUnderTest {
        boolean deposit(double amount);

        boolean withdraw(double amount);

        double getBalance();

        String getStatus();
    }

    /**
     * Adapter delegating directly to the unmodified production {@link Account}.
     */
    public static final class OriginalAccount implements AccountUnderTest {
        private final Account delegate;

        public OriginalAccount(String accountNumber, double initialBalance, String initialStatus) {
            this.delegate = new Account(accountNumber, initialBalance, initialStatus);
        }

        @Override
        public boolean deposit(double amount) {
            return delegate.deposit(amount);
        }

        @Override
        public boolean withdraw(double amount) {
            return delegate.withdraw(amount);
        }

        @Override
        public double getBalance() {
            return delegate.getBalance();
        }

        @Override
        public String getStatus() {
            return delegate.getStatus();
        }
    }

    /**
     * Base mirror of {@link Account#deposit(double)} and
     * {@link Account#withdraw(double)} so subclasses override only the single
     * mutated method.
     */
    abstract static class BaseMutant implements AccountUnderTest {
        protected final String accountNumber;
        protected double balance;
        protected String status;

        protected BaseMutant(String accountNumber, double initialBalance, String initialStatus) {
            this.accountNumber = accountNumber;
            this.balance = initialBalance;
            this.status = initialStatus;
        }

        @Override
        public boolean deposit(double amount) {
            if (status.equals("Closed") || amount <= 0) {
                return false;
            }
            balance += amount;
            return true;
        }

        @Override
        public boolean withdraw(double amount) {
            if (status.equals("Closed") || status.equals("Suspended") || amount <= 0) {
                return false;
            }
            if (amount > balance) {
                return false;
            }
            balance -= amount;
            return true;
        }

        @Override
        public double getBalance() {
            return balance;
        }

        @Override
        public String getStatus() {
            return status;
        }
    }

    /**
     * M1 (ROR — Deposit boundary):
     * Original: {@code if (status.equals("Closed") || amount <= 0)}
     * Mutated:  {@code if (status.equals("Closed") || amount < 0)}
     * Defect:   Allows zero-amount deposits to succeed.
     */
    public static final class MutantM1 extends BaseMutant {
        public MutantM1(String accountNumber, double initialBalance, String initialStatus) {
            super(accountNumber, initialBalance, initialStatus);
        }

        @Override
        public boolean deposit(double amount) {
            if (status.equals("Closed") || amount < 0) {
                return false;
            }
            balance += amount;
            return true;
        }
    }

    /**
     * M2 (COR/SDL — Deposit Closed-status check):
     * Original: {@code if (status.equals("Closed") || amount <= 0)}
     * Mutated:  {@code if (amount <= 0)}
     * Defect:   Allows deposits into Closed accounts.
     */
    public static final class MutantM2 extends BaseMutant {
        public MutantM2(String accountNumber, double initialBalance, String initialStatus) {
            super(accountNumber, initialBalance, initialStatus);
        }

        @Override
        public boolean deposit(double amount) {
            if (amount <= 0) {
                return false;
            }
            balance += amount;
            return true;
        }
    }

    /**
     * M3 (AOR — Deposit calculation):
     * Original: {@code balance += amount;}
     * Mutated:  {@code balance -= amount;}
     * Defect:   Subtracts deposited funds instead of adding them.
     */
    public static final class MutantM3 extends BaseMutant {
        public MutantM3(String accountNumber, double initialBalance, String initialStatus) {
            super(accountNumber, initialBalance, initialStatus);
        }

        @Override
        public boolean deposit(double amount) {
            if (status.equals("Closed") || amount <= 0) {
                return false;
            }
            balance -= amount;
            return true;
        }
    }

    /**
     * M4 (ROR — Withdrawal boundary):
     * Original: {@code if (amount > balance)}
     * Mutated:  {@code if (amount >= balance)}
     * Defect:   Blocks valid full-balance withdrawals (amount == balance).
     */
    public static final class MutantM4 extends BaseMutant {
        public MutantM4(String accountNumber, double initialBalance, String initialStatus) {
            super(accountNumber, initialBalance, initialStatus);
        }

        @Override
        public boolean withdraw(double amount) {
            if (status.equals("Closed") || status.equals("Suspended") || amount <= 0) {
                return false;
            }
            if (amount >= balance) {
                return false;
            }
            balance -= amount;
            return true;
        }
    }

    /**
     * M5 (COR/SDL — Withdrawal Suspended-status check):
     * Original: {@code if (status.equals("Closed") || status.equals("Suspended") || amount <= 0)}
     * Mutated:  {@code if (status.equals("Closed") || amount <= 0)}
     * Defect:   Allows withdrawals from Suspended accounts.
     */
    public static final class MutantM5 extends BaseMutant {
        public MutantM5(String accountNumber, double initialBalance, String initialStatus) {
            super(accountNumber, initialBalance, initialStatus);
        }

        @Override
        public boolean withdraw(double amount) {
            if (status.equals("Closed") || amount <= 0) {
                return false;
            }
            if (amount > balance) {
                return false;
            }
            balance -= amount;
            return true;
        }
    }

    /**
     * M6 (AOR — Withdrawal calculation):
     * Original: {@code balance -= amount;}
     * Mutated:  {@code balance += amount;}
     * Defect:   Credits balance instead of debiting it on withdrawal.
     */
    public static final class MutantM6 extends BaseMutant {
        public MutantM6(String accountNumber, double initialBalance, String initialStatus) {
            super(accountNumber, initialBalance, initialStatus);
        }

        @Override
        public boolean withdraw(double amount) {
            if (status.equals("Closed") || status.equals("Suspended") || amount <= 0) {
                return false;
            }
            if (amount > balance) {
                return false;
            }
            balance += amount;
            return true;
        }
    }

    /**
     * M7 (COR/SDL — Withdrawal Closed-status check):
     * Original: {@code if (status.equals("Closed") || status.equals("Suspended") || amount <= 0)}
     * Mutated:  {@code if (status.equals("Suspended") || amount <= 0)}
     * Defect:   Allows withdrawals from Closed accounts.
     */
    public static final class MutantM7 extends BaseMutant {
        public MutantM7(String accountNumber, double initialBalance, String initialStatus) {
            super(accountNumber, initialBalance, initialStatus);
        }

        @Override
        public boolean withdraw(double amount) {
            if (status.equals("Suspended") || amount <= 0) {
                return false;
            }
            if (amount > balance) {
                return false;
            }
            balance -= amount;
            return true;
        }
    }

    /**
     * M8 (ROR — Withdrawal zero-amount boundary):
     * Original: {@code if (status.equals("Closed") || status.equals("Suspended") || amount <= 0)}
     * Mutated:  {@code if (status.equals("Closed") || status.equals("Suspended") || amount < 0)}
     * Defect:   Allows zero-amount withdrawals to return true.
     * Note:     Survives the baseline MT-01..MT-09 suite; killed by MT-10.
     */
    public static final class MutantM8 extends BaseMutant {
        public MutantM8(String accountNumber, double initialBalance, String initialStatus) {
            super(accountNumber, initialBalance, initialStatus);
        }

        @Override
        public boolean withdraw(double amount) {
            if (status.equals("Closed") || status.equals("Suspended") || amount < 0) {
                return false;
            }
            if (amount > balance) {
                return false;
            }
            balance -= amount;
            return true;
        }
    }

    /**
     * M9 (COR/SDL — Withdrawal non-positive amount check removal):
     * Original: {@code if (status.equals("Closed") || status.equals("Suspended") || amount <= 0)}
     * Mutated:  {@code if (status.equals("Closed") || status.equals("Suspended"))}
     * Defect:   Allows zero and negative withdrawals (negative withdrawal increases balance).
     * Note:     Survives the baseline MT-01..MT-09 suite; killed by MT-10 and MT-11.
     */
    public static final class MutantM9 extends BaseMutant {
        public MutantM9(String accountNumber, double initialBalance, String initialStatus) {
            super(accountNumber, initialBalance, initialStatus);
        }

        @Override
        public boolean withdraw(double amount) {
            if (status.equals("Closed") || status.equals("Suspended")) {
                return false;
            }
            if (amount > balance) {
                return false;
            }
            balance -= amount;
            return true;
        }
    }

    /**
     * M10 (UOI — Equivalent Mutant: unary minus on zero constant in deposit):
     * Original: {@code if (status.equals("Closed") || amount <= 0)}
     * Mutated:  {@code if (status.equals("Closed") || amount <= -0.0)}
     * Analysis: Equivalent mutant. Under IEEE-754 floating-point semantics in
     *           Java, {@code -0.0 == 0.0} is always {@code true}, so
     *           {@code amount <= -0.0} yields the exact same boolean result as
     *           {@code amount <= 0} for every {@code double} value (including
     *           {@code +0.0}, {@code -0.0}, {@code NaN}, and {@code ±Infinity}).
     */
    public static final class MutantM10 extends BaseMutant {
        public MutantM10(String accountNumber, double initialBalance, String initialStatus) {
            super(accountNumber, initialBalance, initialStatus);
        }

        @Override
        public boolean deposit(double amount) {
            if (status.equals("Closed") || amount <= -0.0) {
                return false;
            }
            balance += amount;
            return true;
        }
    }

    @FunctionalInterface
    public interface AccountFactory {
        AccountUnderTest create(String accountNumber, double initialBalance, String initialStatus);
    }

    public enum MutantId {
        M1("M1", MutantM1::new, false),
        M2("M2", MutantM2::new, false),
        M3("M3", MutantM3::new, false),
        M4("M4", MutantM4::new, false),
        M5("M5", MutantM5::new, false),
        M6("M6", MutantM6::new, false),
        M7("M7", MutantM7::new, false),
        M8("M8", MutantM8::new, false),
        M9("M9", MutantM9::new, false),
        M10("M10", MutantM10::new, true);

        private final String label;
        private final AccountFactory factory;
        private final boolean equivalent;

        MutantId(String label, AccountFactory factory, boolean equivalent) {
            this.label = label;
            this.factory = factory;
            this.equivalent = equivalent;
        }

        public String label() {
            return label;
        }

        public AccountFactory factory() {
            return factory;
        }

        public boolean isEquivalent() {
            return equivalent;
        }
    }
}
