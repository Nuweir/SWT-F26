package banking.mutants;

import banking.Account;

public final class AccountMutants {

    private AccountMutants() {
    }

    public interface AccountUnderTest {
        boolean deposit(double amount);

        boolean withdraw(double amount);

        double getBalance();

        String getStatus();
    }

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
