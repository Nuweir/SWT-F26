package banking;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class WhiteBoxTest {

    private static final double BALANCE = 500.0;
    private static final double DELTA = 0.0001;


    // =========================================================
    // 1. DEPOSIT
    // =========================================================

    @ParameterizedTest(name = "Deposit: {0}, Amount = {1}")
    @CsvSource({
            "Closed,   100.0, false, 500.0",
            "Verified,   0.0, false, 500.0",
            "Verified, 100.0, true,  600.0"
    })
    void testDeposit(String status, double amount, boolean expected, double expectedBalance) {
        Account account = new Account("ACC-1001", BALANCE, status);

        boolean actual = account.deposit(amount);

        assertAll(
                () -> assertEquals(expected, actual),
                () -> assertEquals(expectedBalance, account.getBalance(), DELTA)
        );
    }

    // =========================================================
    // 2. WITHDRAWAL
    // =========================================================

    @ParameterizedTest(name = "Withdraw: {0}, Amount = {1}")
    @CsvSource({
            "Closed,    100.0, false, 500.0",
            "Suspended, 100.0, false, 500.0",
            "Verified,    0.0, false, 500.0",
            "Verified,  600.0, false, 500.0",
            "Verified,  100.0, true,  400.0"
    })
    void testWithdrawal(String status, double amount, boolean expected, double expectedBalance) {
        Account account = new Account("ACC-1001", BALANCE, status);

        boolean actual = account.withdraw(amount);

        assertAll(
                () -> assertEquals(expected, actual),
                () -> assertEquals(expectedBalance, account.getBalance(), DELTA)
        );
    }

    // =========================================================
    // 3. TRANSFER
    // =========================================================

    @ParameterizedTest(name = "Transfer: {0}, Target = {1}, Balance = {2}, Amount = {3}")
    @CsvSource(nullValues = "NULL", value = {
            "Closed,    Verified,  500.0,  100.0, false",
            "Suspended, Verified,  500.0,  100.0, false",
            "Verified,  Verified,  500.0,    0.0, false",
            "Verified,  Verified, 1500.0, 1100.0, false",
            "Verified,  Verified,  500.0,  600.0, false",
            "Verified,  NULL,      500.0,  100.0, false",
            "Verified,  Closed,    500.0,  100.0, false",
            "Verified,  Verified,  500.0,  100.0, true"
    })
    void testTransfer(String status, String targetStatus, double balance, double amount, boolean expected) {
        Account source = new Account("ACC-1001", balance, status);

        Account target = targetStatus == null ? null : new Account("ACC-1002", 200.0, targetStatus);

        double expectedSourceBalance = expected ? balance - amount : balance;

        double expectedTargetBalance = expected ? 200.0 + amount : 200.0;

        boolean actual = source.transfer(target, amount, 1000.0);

        assertAll(
                () -> assertEquals(expected, actual),
                () -> assertEquals(expectedSourceBalance, source.getBalance(), DELTA),
                () -> {
                    if (target != null) assertEquals(expectedTargetBalance, target.getBalance(), DELTA);
                }
        );
    }

    // =========================================================
    // 4. FIND ACCOUNT
    // =========================================================

    @Test
    void testFindAccountEmptyList() {
        AccountService service = new AccountService();

        assertNull(service.findAccount("ACC-1001"));
    }

    @Test
    void testFindFirstAccount() {
        AccountService service = new AccountService();

        Account first = new Account("ACC-1001", BALANCE, "Verified");

        service.addAccount(first);

        assertSame(first, service.findAccount("ACC-1001"));
    }

    @Test
    void testFindSecondAccount() {
        AccountService service = new AccountService();

        Account first = new Account("ACC-1001", BALANCE, "Verified");

        Account second = new Account("ACC-1002", BALANCE, "Verified");

        service.addAccount(first);
        service.addAccount(second);

        assertSame(second, service.findAccount("ACC-1002"));
    }

    @Test
    void testFindMissingAccount() {
        AccountService service = new AccountService();

        service.addAccount(new Account("ACC-1001", BALANCE, "Verified"));
        service.addAccount(new Account("ACC-1002", BALANCE, "Verified"));

        assertNull(service.findAccount("ACC-9999"));
    }

    // =========================================================
    // 5. PROCESS DEPOSIT
    // =========================================================

    @ParameterizedTest(name = "Process deposit: {0}")
    @CsvSource({
            "ACC-9999, false, 500.0",
            "ACC-1001, true,  600.0"
    })
    void testProcessDeposit(String accountNumber, boolean expected, double expectedBalance) {
        AccountService service = new AccountService();

        Account account = new Account("ACC-1001", BALANCE, "Verified");

        service.addAccount(account);

        boolean actual = service.processDeposit(accountNumber, 100.0);

        assertAll(
                () -> assertEquals(expected, actual),
                () -> assertEquals(expectedBalance, account.getBalance(), DELTA)
        );
    }

    // =========================================================
    // 6. PROCESS WITHDRAWAL
    // =========================================================

    @ParameterizedTest(name = "Process withdrawal: {0}")
    @CsvSource({
            "ACC-9999, false, 500.0",
            "ACC-1001, true,  400.0"
    })
    void testProcessWithdrawal(String accountNumber, boolean expected, double expectedBalance) {
        AccountService service = new AccountService();

        Account account = new Account("ACC-1001", BALANCE, "Verified");

        service.addAccount(account);

        boolean actual = service.processWithdrawal(accountNumber, 100.0);

        assertAll(
                () -> assertEquals(expected, actual),
                () -> assertEquals(expectedBalance, account.getBalance(), DELTA)
        );
    }

    // =========================================================
    // 7. HANDLE DEPOSIT
    // =========================================================

    @ParameterizedTest(name = "Controller deposit: Amount = {0}")
    @CsvSource({
            "100.0, true,  600.0",
            "0.0,   false, 500.0"
    })
    void testHandleDeposit(double amount, boolean expected, double expectedBalance) {
        AccountService service = new AccountService();

        Account account = new Account("ACC-1001", BALANCE, "Verified");

        service.addAccount(account);

        ClientController controller = new ClientController(service);

        String expectedMessage = expected ? "Deposit successful" : "Deposit failed: Invalid amount or account closed";

        String actual = controller.handleDeposit("ACC-1001", amount);

        assertAll(
                () -> assertEquals(expectedMessage, actual),
                () -> assertEquals(expectedBalance, account.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 8. HANDLE WITHDRAWAL
    // =========================================================

    @ParameterizedTest(name = "Controller withdrawal: Amount = {0}")
    @CsvSource({
            "100.0, true,  400.0",
            "0.0,   false, 500.0"
    })
    void testHandleWithdrawal(double amount, boolean expected, double expectedBalance) {
        AccountService service = new AccountService();

        Account account = new Account("ACC-1001", BALANCE, "Verified");

        service.addAccount(account);

        ClientController controller = new ClientController(service);

        String expectedMessage = expected ? "Withdrawal successful" : "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount";

        String actual = controller.handleWithdrawal("ACC-1001", amount);

        assertAll(
                () -> assertEquals(expectedMessage, actual),
                () -> assertEquals(expectedBalance, account.getBalance(), DELTA)
        );
    }

    // =========================================================
    // 9. HANDLE TRANSFER
    // =========================================================

    @ParameterizedTest(name = "Controller transfer: {0} to {1}, Amount = {2}")
    @CsvSource({
            "ACC-9999, ACC-1002, 100.0, 1",
            "ACC-1001, ACC-9999, 100.0, 1",
            "ACC-1001, ACC-1002, 100.0, 2",
            "ACC-1001, ACC-1002, 600.0, 3"
    })
    void testHandleTransfer(String sourceId, String targetId, double amount, int expectedPath) {
        AccountService service = new AccountService();

        Account source = new Account("ACC-1001", BALANCE, "Verified");

        Account target = new Account("ACC-1002", 200.0, "Verified");

        service.addAccount(source);
        service.addAccount(target);

        ClientController controller = new ClientController(service);

        String expectedMessage = switch (expectedPath) {
            case 1 -> "Transfer failed: Account not found";
            case 2 -> "Transfer successful";
            case 3 -> "Transfer failed: Check status, balance, or transfer limit ($1000.0)";
            default -> throw new IllegalArgumentException("Invalid path");
        };

        double expectedSourceBalance = expectedPath == 2 ? BALANCE - amount : BALANCE;

        double expectedTargetBalance = expectedPath == 2 ? 200.0 + amount : 200.0;

        String actual = controller.handleTransfer(sourceId, targetId, amount);

        assertAll(
                () -> assertEquals(expectedMessage, actual),
                () -> assertEquals(expectedSourceBalance, source.getBalance(), DELTA),
                () -> assertEquals(expectedTargetBalance, target.getBalance(), DELTA)
        );
    }

    // =========================================================
    // 10. VALIDATE TRANSACTION METRICS
    // =========================================================

    @ParameterizedTest(name = "Transaction: {0}, Amount = {1}, Score = {2}")
    @CsvSource({
            "Closed,    100.0, 650, false",
            "Verified,    0.0, 650, false",
            "Suspended, 200.0, 650, false",
            "Suspended, 100.0, 650, true",
            "Verified,  600.0, 550, false",
            "Verified,  500.0, 550, true",
            "Verified,  600.0, 650, true"
    })
    void testTransactionMetrics(String status, double amount, int creditScore, boolean expected) {
        double balance = 1000.0;

        boolean actual = TransactionProcessor.validateTransactionMetrics(amount, balance, status, creditScore);

        assertEquals(expected, actual);
    }
}