package banking;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class BlackBoxTest {

    private static final String[] STATES = {
            "Verified",
            "Unverified",
            "Suspended",
            "Closed"
    };

    private static final double BALANCE = 500.0;
    private static final double TRANSFER_LIMIT = 1000.0;
    private static final double DELTA = 0.0001;


    // =========================================================
    // 1. DEPOSIT
    // =========================================================

    static Stream<Arguments> depositCases() {
        return Stream.of(STATES).flatMap(status ->
                Stream.of(
                        -100.0,
                        -0.01,
                        0.0,
                        0.01,
                        100.0
                ).map(amount -> Arguments.of(status, amount))
        );
    }

    @ParameterizedTest(name = "Deposit: {0}, Amount = {1}")
    @MethodSource("depositCases")
    void testDeposit(String status, double amount) {
        Account account = new Account("ACC-1001", BALANCE, status);

        boolean expected = status.equals("Verified") && amount > 0;

        double expectedBalance = expected ? BALANCE + amount : BALANCE;

        boolean actual = account.deposit(amount);

        assertAll(
                () -> assertEquals(expected, actual),
                () -> assertEquals(expectedBalance, account.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 2. WITHDRAWAL
    // =========================================================

    static Stream<Arguments> withdrawalCases() {
        return Stream.of(STATES).flatMap(status ->
                Stream.of(
                        -100.0,
                        -0.01,
                        0.0,
                        0.01,
                        100.0,
                        499.99,
                        500.0,
                        500.01,
                        600.0
                ).map(amount -> Arguments.of(status, amount))
        );
    }

    @ParameterizedTest(name = "Withdraw: {0}, Amount = {1}")
    @MethodSource("withdrawalCases")
    void testWithdrawal(String status, double amount) {
        Account account = new Account("ACC-1001", BALANCE, status);

        boolean expected = status.equals("Verified") && amount > 0 && amount <= BALANCE;

        double expectedBalance = expected ? BALANCE - amount : BALANCE;

        boolean actual = account.withdraw(amount);

        assertAll(
                () -> assertEquals(expected, actual),
                () -> assertEquals(expectedBalance, account.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 3. TRANSFER - AMOUNT AND SOURCE STATE
    // =========================================================

    static Stream<Arguments> transferCases() {
        return Stream.of(STATES).flatMap(status ->
                Stream.of(
                        // Zero and balance boundaries
                        Arguments.of(status, 500.0, -100.0),
                        Arguments.of(status, 500.0, -0.01),
                        Arguments.of(status, 500.0, 0.0),
                        Arguments.of(status, 500.0, 0.01),
                        Arguments.of(status, 500.0, 100.0),
                        Arguments.of(status, 500.0, 499.99),
                        Arguments.of(status, 500.0, 500.0),
                        Arguments.of(status, 500.0, 500.01),
                        Arguments.of(status, 500.0, 600.0),
                        // Transfer limit boundaries
                        Arguments.of(status, 1500.0, 999.99),
                        Arguments.of(status, 1500.0, 1000.0),
                        Arguments.of(status, 1500.0, 1000.01),
                        Arguments.of(status, 1500.0, 1200.0)
                )
        );
    }

    @ParameterizedTest(name = "Transfer: {0}, Balance = {1}, Amount = {2}")
    @MethodSource("transferCases")
    void testTransfer(String status, double balance, double amount) {
        Account source = new Account("ACC-1001", balance, status);

        Account target = new Account("ACC-1002", 200.0, "Verified");

        boolean expected = status.equals("Verified") && amount > 0 && amount <= balance && amount <= TRANSFER_LIMIT;

        double expectedSourceBalance = expected ? balance - amount : balance;

        double expectedTargetBalance = expected ? 200.0 + amount : 200.0;

        boolean actual = source.transfer(target, amount, TRANSFER_LIMIT);

        assertAll(
                () -> assertEquals(expected, actual),
                () -> assertEquals(expectedSourceBalance, source.getBalance(), DELTA),
                () -> assertEquals(expectedTargetBalance, target.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 4. TRANSFER - TARGET ACCOUNT STATE
    // =========================================================

    @ParameterizedTest(name = "Transfer to {0} account")
    @ValueSource(strings = {
            "Verified",
            "Unverified",
            "Suspended",
            "Closed"
    })
    void testTransferTargetState(String targetStatus) {
        Account source = new Account("ACC-1001", BALANCE, "Verified");

        Account target = new Account("ACC-1002", 200.0, targetStatus);

        double amount = 100.0;

        // Assumption: only Verified accounts can receive funds.
        boolean expected = targetStatus.equals("Verified");

        double expectedSourceBalance = expected ? BALANCE - amount : BALANCE;

        double expectedTargetBalance = expected ? 200.0 + amount : 200.0;

        boolean actual = source.transfer(target, amount, TRANSFER_LIMIT);

        assertAll(
                () -> assertEquals(expected, actual),
                () -> assertEquals(expectedSourceBalance, source.getBalance(), DELTA),
                () -> assertEquals(expectedTargetBalance, target.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 5. TRANSFER - NULL TARGET ACCOUNT
    // =========================================================

    @Test
    void testTransferNullTarget() {
        Account source = new Account("ACC-1001", BALANCE, "Verified");

        boolean actual = source.transfer(null, 100.0, TRANSFER_LIMIT);

        assertAll(
                () -> assertFalse(actual),
                () -> assertEquals(BALANCE, source.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 6. EMPTY ACCOUNT
    // =========================================================

    @ParameterizedTest(name = "Empty account: {0}")
    @ValueSource(strings = {
            "Verified",
            "Unverified",
            "Suspended",
            "Closed"
    })
    void testEmptyAccount(String status) {
        Account source = new Account("ACC-1001", 0.0, status);

        Account target = new Account("ACC-1002", 200.0, "Verified");

        assertAll(
                () -> assertFalse(source.withdraw(0.01)),
                () -> assertFalse(source.transfer(target, 0.01, TRANSFER_LIMIT)),
                () -> assertEquals(0.0, source.getBalance(), DELTA),
                () -> assertEquals(200.0, target.getBalance(), DELTA)
        );
    }

    // =========================================================
    // 7. ACCOUNT SERVICE - ADD AND FIND ACCOUNTS
    // =========================================================

    @Test
    void testAddAndFindAccounts() {
        AccountService service = new AccountService();

        Account first = new Account("ACC-1001", BALANCE, "Verified");

        Account second = new Account("ACC-1002", 200.0, "Verified");

        service.addAccount(first);
        service.addAccount(second);

        assertAll(
                () -> assertSame(first, service.findAccount("ACC-1001")),
                () -> assertSame(second, service.findAccount("ACC-1002"))
        );
    }


    // =========================================================
    // 8. ACCOUNT SERVICE - ACCOUNT NOT FOUND
    // =========================================================

    static Stream<String> missingAccountCases() {
        return Stream.of(
                "ACC-9999",
                "INVALID",
                "",
                null
        );
    }

    @ParameterizedTest(name = "Find account: {0}")
    @MethodSource("missingAccountCases")
    void testFindMissingAccount(String accountNumber) {
        AccountService service = new AccountService();

        Account account = new Account("ACC-1001", BALANCE, "Verified");

        service.addAccount(account);

        assertNull(service.findAccount(accountNumber));
    }

    @Test
    void testFindAccountInEmptyService() {
        AccountService service = new AccountService();

        assertNull(service.findAccount("ACC-1001"));
    }


    // =========================================================
    // 9. ACCOUNT SERVICE - PROCESS DEPOSIT
    // =========================================================

    static Stream<Arguments> serviceDepositCases() {
        return Stream.of(
                Arguments.of("Verified", 100.0, true),
                Arguments.of("Verified", -100.0, false),
                Arguments.of("Verified", 0.0, false),
                Arguments.of("Unverified", 100.0, false),
                Arguments.of("Suspended", 100.0, false),
                Arguments.of("Closed", 100.0, false)
        );
    }

    @ParameterizedTest(name = "Service deposit: {0}, Amount = {1}")
    @MethodSource("serviceDepositCases")
    void testProcessDeposit(String status, double amount, boolean expected) {
        AccountService service = new AccountService();

        Account account = new Account("ACC-1001", BALANCE, status);

        service.addAccount(account);

        double expectedBalance = expected ? BALANCE + amount : BALANCE;

        boolean actual = service.processDeposit("ACC-1001", amount);

        assertAll(
                () -> assertEquals(expected, actual),
                () -> assertEquals(expectedBalance, account.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 10. ACCOUNT SERVICE - PROCESS WITHDRAWAL
    // =========================================================

    static Stream<Arguments> serviceWithdrawalCases() {
        return Stream.of(
                Arguments.of("Verified", 100.0, true),
                Arguments.of("Verified", -100.0, false),
                Arguments.of("Verified", 0.0, false),
                Arguments.of("Verified", 600.0, false),
                Arguments.of("Unverified", 100.0, false),
                Arguments.of("Suspended", 100.0, false),
                Arguments.of("Closed", 100.0, false)
        );
    }

    @ParameterizedTest(name = "Service withdrawal: {0}, Amount = {1}")
    @MethodSource("serviceWithdrawalCases")
    void testProcessWithdrawal(String status, double amount, boolean expected) {
        AccountService service = new AccountService();

        Account account = new Account("ACC-1001", BALANCE, status);

        service.addAccount(account);

        double expectedBalance = expected ? BALANCE - amount : BALANCE;

        boolean actual = service.processWithdrawal("ACC-1001", amount);

        assertAll(
                () -> assertEquals(expected, actual),
                () -> assertEquals(expectedBalance, account.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 11. ACCOUNT SERVICE - TRANSACTION WITH MISSING ACCOUNT
    // =========================================================

    @ParameterizedTest(name = "Transaction with missing account: {0}")
    @MethodSource("missingAccountCases")
    void testTransactionWithMissingAccount(String accountNumber) {
        AccountService service = new AccountService();

        Account account = new Account("ACC-1001", BALANCE, "Verified");

        service.addAccount(account);

        assertAll(
                () -> assertFalse(service.processDeposit(accountNumber, 100.0)),
                () -> assertFalse(service.processWithdrawal(accountNumber, 100.0)),
                () -> assertEquals(BALANCE, account.getBalance(), DELTA)
        );
    }

    // =========================================================
    // 12. CLIENT CONTROLLER - HANDLE DEPOSIT
    // =========================================================

    @ParameterizedTest(name = "Controller deposit: {0}, Amount = {1}")
    @MethodSource("serviceDepositCases")
    void testHandleDeposit(String status, double amount, boolean expected) {
        AccountService service = new AccountService();

        Account account = new Account("ACC-1001", BALANCE, status);

        service.addAccount(account);

        ClientController controller = new ClientController(service);

        String expectedMessage = expected ? "Deposit successful" : "Deposit failed: Invalid amount or account closed";

        double expectedBalance = expected ? BALANCE + amount : BALANCE;

        String actual = controller.handleDeposit("ACC-1001", amount);

        assertAll(
                () -> assertEquals(expectedMessage, actual),
                () -> assertEquals(expectedBalance, account.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 13. CLIENT CONTROLLER - HANDLE WITHDRAWAL
    // =========================================================

    @ParameterizedTest(name = "Controller withdrawal: {0}, Amount = {1}")
    @MethodSource("serviceWithdrawalCases")
    void testHandleWithdrawal(String status, double amount, boolean expected) {
        AccountService service = new AccountService();

        Account account = new Account("ACC-1001", BALANCE, status);

        service.addAccount(account);

        ClientController controller = new ClientController(service);

        String expectedMessage = expected ? "Withdrawal successful" : "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount";

        double expectedBalance = expected ? BALANCE - amount : BALANCE;

        String actual = controller.handleWithdrawal("ACC-1001", amount);

        assertAll(
                () -> assertEquals(expectedMessage, actual),
                () -> assertEquals(expectedBalance, account.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 14. CLIENT CONTROLLER - MISSING ACCOUNT
    // =========================================================

    @Test
    void testControllerMissingAccount() {
        AccountService service = new AccountService();

        Account account = new Account("ACC-1001", BALANCE, "Verified");

        service.addAccount(account);

        ClientController controller = new ClientController(service);

        assertAll(
                () -> assertEquals("Deposit failed: Invalid amount or account closed",controller.handleDeposit("ACC-9999", 100.0)),
                () -> assertEquals("Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount", controller.handleWithdrawal("ACC-9999", 100.0)),
                () -> assertEquals(BALANCE, account.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 15. CLIENT CONTROLLER - TRANSFER AMOUNT AND LIMIT
    // =========================================================

    static Stream<Arguments> controllerTransferCases() {
        return Stream.of(
                Arguments.of(500.0, 100.0, true),
                Arguments.of(500.0, -100.0, false),
                Arguments.of(500.0, 0.0, false),
                Arguments.of(500.0, 600.0, false),

                // Transfer limit boundaries
                Arguments.of(1500.0, 999.99, true),
                Arguments.of(1500.0, 1000.0, true),
                Arguments.of(1500.0, 1000.01, false)
        );
    }

    @ParameterizedTest(name = "Controller transfer: Balance = {0}, Amount = {1}")
    @MethodSource("controllerTransferCases")
    void testHandleTransfer(double balance, double amount, boolean expected) {
        AccountService service = new AccountService();

        Account source = new Account("ACC-1001", balance, "Verified");

        Account target = new Account("ACC-1002", 200.0, "Verified");

        service.addAccount(source);
        service.addAccount(target);

        ClientController controller = new ClientController(service);

        String expectedMessage = expected ? "Transfer successful" : "Transfer failed: Check status, balance, or transfer limit ($1,000.00)";

        double expectedSourceBalance = expected ? balance - amount : balance;

        double expectedTargetBalance = expected ? 200.0 + amount : 200.0;

        String actual = controller.handleTransfer("ACC-1001", "ACC-1002", amount);

        assertAll(
                () -> assertEquals(expectedMessage, actual),
                () -> assertEquals(expectedSourceBalance, source.getBalance(), DELTA),
                () -> assertEquals(expectedTargetBalance, target.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 16. CLIENT CONTROLLER - RESTRICTED SOURCE STATE
    // =========================================================

    @ParameterizedTest(name = "Controller transfer from {0}")
    @ValueSource(strings = {
            "Unverified",
            "Suspended",
            "Closed"
    })
    void testControllerTransferState(String status) {
        AccountService service = new AccountService();

        Account source = new Account("ACC-1001", BALANCE, status);

        Account target = new Account("ACC-1002", 200.0, "Verified");

        service.addAccount(source);
        service.addAccount(target);

        ClientController controller = new ClientController(service);

        String actual = controller.handleTransfer("ACC-1001", "ACC-1002", 100.0);

        assertAll(
                () -> assertTrue(actual.startsWith("Transfer failed:")),
                () -> assertEquals(BALANCE, source.getBalance(), DELTA),
                () -> assertEquals(200.0, target.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 17. CLIENT CONTROLLER - MISSING TRANSFER ACCOUNTS
    // =========================================================

    static Stream<Arguments> missingTransferAccountCases() {
        return Stream.of(
                Arguments.of("ACC-9999", "ACC-1002"),
                Arguments.of("ACC-1001", "ACC-9999"),
                Arguments.of("ACC-9998", "ACC-9999")
        );
    }

    @ParameterizedTest(name = "Missing transfer accounts: {0} to {1}")
    @MethodSource("missingTransferAccountCases")
    void testControllerMissingTransferAccounts(String sourceId, String targetId) {
        AccountService service = new AccountService();

        Account source = new Account("ACC-1001", BALANCE, "Verified");

        Account target = new Account("ACC-1002", 200.0, "Verified");

        service.addAccount(source);
        service.addAccount(target);

        ClientController controller = new ClientController(service);

        String actual = controller.handleTransfer(sourceId, targetId, 100.0);

        assertAll(
                () -> assertEquals("Transfer failed: Account not found", actual),
                () -> assertEquals(BALANCE, source.getBalance(), DELTA),
                () -> assertEquals(200.0, target.getBalance(), DELTA)
        );
    }


    // =========================================================
    // 18. CLIENT CONTROLLER - DAILY TRANSFER LIMIT
    // =========================================================

    static Stream<Arguments> dailyTransferCases() {
        return Stream.of(
                Arguments.of(399.99, true),
                Arguments.of(400.0, true),
                Arguments.of(400.01, false)
        );
    }

    @ParameterizedTest(name = "Daily limit: 600 + {0}")
    @MethodSource("dailyTransferCases")
    void testDailyTransferLimit(double amount, boolean expected) {
        AccountService service = new AccountService();

        Account source = new Account("ACC-1001", 1500.0, "Verified");

        Account target = new Account("ACC-1002", 200.0, "Verified");

        service.addAccount(source);
        service.addAccount(target);

        ClientController controller = new ClientController(service);

        // First transfer
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-1002", 600.0));

        // Second transfer on the same day
        String expectedMessage = expected ? "Transfer successful" : "Transfer failed: Check status, balance, or transfer limit ($1,000.00)";

        double expectedSourceBalance = expected ? 900.0 - amount : 900.0;

        double expectedTargetBalance = expected ? 800.0 + amount : 800.0;

        String actual = controller.handleTransfer("ACC-1001", "ACC-1002", amount);

        assertAll(
                () -> assertEquals(expectedMessage, actual),
                () -> assertEquals(expectedSourceBalance, source.getBalance(), DELTA),
                () -> assertEquals(expectedTargetBalance, target.getBalance(), DELTA)
        );
    }

    // =========================================================
    // 19. TRANSACTION PROCESSOR - AMOUNT AND ACCOUNT STATE
    // =========================================================

    static Stream<Arguments> transactionAmountCases() {
        return Stream.of(STATES).flatMap(status ->
                Stream.of(550, 650).flatMap(creditScore ->
                        Stream.of(
                                -100.0,
                                -0.01,
                                0.0,
                                0.01,
                                99.99,
                                100.0,
                                100.01,
                                499.99,
                                500.0,
                                500.01,
                                600.0
                        ).map(amount -> Arguments.of(status, amount, creditScore))
                )
        );
    }

    @ParameterizedTest(name = "Transaction: {0}, Amount = {1}, Score = {2}")
    @MethodSource("transactionAmountCases")
    void testTransactionAmount(String status, double amount, int creditScore) {
        double balance = 1000.0;

        boolean expected = status.equals("Verified") && amount > 0 && (amount <= 500.0 || creditScore >= 600);

        boolean actual = TransactionProcessor.validateTransactionMetrics(amount, balance, status, creditScore);

        assertEquals(expected, actual);
    }


    // =========================================================
    // 20. TRANSACTION PROCESSOR - VALID CREDIT SCORE BOUNDARIES
    // =========================================================

    static Stream<Arguments> validCreditScoreCases() {
        return Stream.of(100.0, 600.0).flatMap(amount ->
                Stream.of(
                        300,
                        301,
                        599,
                        600,
                        601,
                        849,
                        850
                ).map(creditScore -> Arguments.of(amount, creditScore))
        );
    }

    @ParameterizedTest(name = "Credit score: Amount = {0}, Score = {1}")
    @MethodSource("validCreditScoreCases")
    void testValidCreditScore(double amount, int creditScore) {
        double balance = 1000.0;

        String status = "Verified";

        boolean expected = amount <= 500.0 || creditScore >= 600;

        boolean actual = TransactionProcessor.validateTransactionMetrics(amount, balance, status, creditScore);

        assertEquals(expected, actual);
    }


    // =========================================================
    // 21. TRANSACTION PROCESSOR - INVALID CREDIT SCORES
    // =========================================================

    static Stream<Arguments> invalidCreditScoreCases() {
        return Stream.of(100.0, 600.0).flatMap(amount ->
                Stream.of(
                        200,
                        299,
                        851,
                        900
                ).map(creditScore -> Arguments.of(amount, creditScore))
        );
    }

    @ParameterizedTest(name = "Invalid credit score: Amount = {0}, Score = {1}")
    @MethodSource("invalidCreditScoreCases")
    void testInvalidCreditScore(double amount, int creditScore) {
        double balance = 1000.0;

        String status = "Verified";

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> TransactionProcessor.validateTransactionMetrics(amount, balance, status, creditScore)
        );

        assertEquals("Invalid credit score. Score must be between 300 and 850.", exception.getMessage());
    }


    // =========================================================
    // 22. TRANSACTION PROCESSOR - STATE VALIDATION PRIORITY
    // =========================================================

    static Stream<Arguments> restrictedStateCreditScoreCases() {
        return Stream.of("Suspended", "Closed").flatMap(status ->
                Stream.of(
                        299,
                        851
                ).map(creditScore -> Arguments.of(status, creditScore))
        );
    }

    @ParameterizedTest(name = "Restricted state: {0}, Score = {1}")
    @MethodSource("restrictedStateCreditScoreCases")
    void testRestrictedStateCreditScore(String status, int creditScore) {
        double balance = 1000.0;

        double amount = 100.0;

        boolean actual = TransactionProcessor.validateTransactionMetrics(amount, balance, status, creditScore);

        assertFalse(actual);
    }
}
