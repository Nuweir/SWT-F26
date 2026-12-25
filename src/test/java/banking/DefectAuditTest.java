package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Defect Register Verification Suite (DEF-01 to DEF-12)")
class DefectAuditTest {

    private static final double DELTA = 1e-6;

    @Test
    @DisplayName("DEF-01 [High]: Unverified account is not blocked from deposit, withdraw, or transfer")
    void def01_unverifiedAccountPermitsTransactions() {
        Account unverified = new Account("ACC-4001", 200.0, "Unverified");
        Account target = new Account("ACC-4002", 100.0, "Verified");

        assertTrue(unverified.deposit(50.0), "DEF-01: deposit unexpectedly succeeds on Unverified");
        assertTrue(unverified.withdraw(30.0), "DEF-01: withdraw unexpectedly succeeds on Unverified");
        assertTrue(unverified.transfer(target, 20.0, 1000.0), "DEF-01: transfer unexpectedly succeeds on Unverified");
        assertEquals(200.0, unverified.getBalance(), DELTA);
        assertEquals(120.0, target.getBalance(), DELTA);
    }

    @Test
    @DisplayName("DEF-02 [Medium]: updateStatus ignores spec triggers AdminVerify, AdminReject, AdminClose")
    void def02_updateStatusIgnoresSpecTriggerNames() {
        Account unverified = new Account("ACC-4003", 100.0, "Unverified");
        Account verified = new Account("ACC-4004", 100.0, "Verified");

        unverified.updateStatus("AdminVerify");
        assertEquals("Unverified", unverified.getStatus(), "DEF-02: AdminVerify ignored");

        unverified.updateStatus("AdminReject");
        assertEquals("Unverified", unverified.getStatus(), "DEF-02: AdminReject ignored");

        verified.updateStatus("AdminClose");
        assertEquals("Verified", verified.getStatus(), "DEF-02: AdminClose ignored");
    }

    @Test
    @DisplayName("DEF-03 [Low]: AdminAction has no source-state guard and re-assigns Closed unconditionally")
    void def03_adminActionLacksTerminalOrSourceGuard() {
        Account closed = new Account("ACC-4005", 100.0, "Closed");
        Account unknownState = new Account("ACC-4006", 100.0, "ArbitraryInvalidState");

        closed.updateStatus("AdminAction");
        unknownState.updateStatus("AdminAction");

        assertEquals("Closed", closed.getStatus());
        assertEquals("Closed", unknownState.getStatus(), "DEF-03: even invalid state transitions to Closed");
    }

    @Test
    @DisplayName("DEF-04 [Medium]: TransactionProcessor.validateTransactionMetrics never uses balance parameter")
    void def04_validateTransactionMetricsIgnoresBalance() {
        boolean result = TransactionProcessor.validateTransactionMetrics(400.0, 10.0, "Verified", 700);
        assertTrue(result, "DEF-04: returns true even when amount (400.0) >> balance (10.0)");
    }

    @Test
    @DisplayName("DEF-05 [Medium]: Suspended account allows deposits despite view-only specification")
    void def05_suspendedAccountAllowsDeposit() {
        Account suspended = new Account("ACC-4007", 100.0, "Suspended");

        assertTrue(suspended.deposit(75.0), "DEF-05: deposit unexpectedly succeeds on Suspended");
        assertEquals(175.0, suspended.getBalance(), DELTA);
    }

    @Test
    @DisplayName("DEF-06 [High]: ClientController lacks cumulative daily transfer limit and formats limit as $1000.0")
    void def06_noCumulativeDailyTransferLimitAndMessageFormatMismatch() {
        AccountService service = new AccountService();
        Account source = new Account("ACC-4008", 2500.0, "Verified");
        Account target = new Account("ACC-4009", 0.0, "Verified");
        service.addAccount(source);
        service.addAccount(target);
        ClientController controller = new ClientController(service);

        assertEquals("Transfer successful", controller.handleTransfer("ACC-4008", "ACC-4009", 800.0));
        assertEquals("Transfer successful", controller.handleTransfer("ACC-4008", "ACC-4009", 800.0));
        assertEquals(1600.0, target.getBalance(), DELTA, "DEF-06: $1,600 transferred in one day");

        String overLimitMsg = controller.handleTransfer("ACC-4008", "ACC-4009", 1001.0);
        assertEquals("Transfer failed: Check status, balance, or transfer limit ($1000.0)", overLimitMsg);
    }

    @Test
    @DisplayName("DEF-07 [High]: transfer accepts Suspended/Unverified targets, self-transfer, and ignores deposit return")
    void def07_transferAllowsInvalidTargetsAndSelfTransfer() {
        Account verified = new Account("ACC-4010", 500.0, "Verified");
        Account suspendedTarget = new Account("ACC-4011", 50.0, "Suspended");
        Account unverifiedTarget = new Account("ACC-4012", 50.0, "Unverified");

        assertTrue(verified.transfer(suspendedTarget, 100.0, 1000.0), "DEF-07: transfer into Suspended target succeeds");
        assertTrue(verified.transfer(unverifiedTarget, 100.0, 1000.0), "DEF-07: transfer into Unverified target succeeds");
        assertTrue(verified.transfer(verified, 50.0, 1000.0), "DEF-07: self-transfer returns true");

        assertEquals(150.0, suspendedTarget.getBalance(), DELTA);
        assertEquals(150.0, unverifiedTarget.getBalance(), DELTA);
        assertEquals(300.0, verified.getBalance(), DELTA);
    }

    @Test
    @DisplayName("DEF-08 [High]: TransactionProcessor lacks credit score range validation [300..850] and allows Suspended <= 100")
    void def08_transactionProcessorCreditScoreAndStatusBugs() {
        assertTrue(TransactionProcessor.validateTransactionMetrics(200.0, 500.0, "Verified", -50),
                "DEF-08: out-of-range creditScore (-50) returns true instead of throwing IllegalArgumentException");
        assertTrue(TransactionProcessor.validateTransactionMetrics(600.0, 1000.0, "Verified", 9999),
                "DEF-08: out-of-range creditScore (9999) returns true instead of throwing IllegalArgumentException");
        assertTrue(TransactionProcessor.validateTransactionMetrics(100.0, 500.0, "Suspended", 700),
                "DEF-08: Suspended account with amount <= 100.0 returns true");
        assertTrue(TransactionProcessor.validateTransactionMetrics(100.0, 500.0, "Unverified", 700),
                "DEF-08: Unverified account returns true");
    }

    @Test
    @DisplayName("DEF-09 [Medium]: Null inputs trigger unhandled NullPointerException in Account and TransactionProcessor")
    void def09_nullSafetyMissingAcrossCoreClasses() {
        Account acc = new Account("ACC-4013", 100.0, "Verified");
        Account nullStatusAcc = new Account("ACC-4014", 100.0, null);

        assertThrows(NullPointerException.class, () -> acc.updateStatus(null));
        assertThrows(NullPointerException.class, () -> nullStatusAcc.deposit(50.0));
        assertThrows(NullPointerException.class, () -> nullStatusAcc.withdraw(50.0));
        assertThrows(NullPointerException.class,
                () -> TransactionProcessor.validateTransactionMetrics(50.0, 100.0, null, 700));
    }

    @Test
    @DisplayName("DEF-10 [Medium]: Public setStatus bypasses terminal Closed guard and constructor accepts negative balance")
    void def10_setStatusBypassesGuardsAndUnvalidatedConstructor() {
        Account closed = new Account("ACC-4015", -500.0, "Closed");

        assertEquals(-500.0, closed.getBalance(), DELTA, "DEF-10: negative initial balance accepted");

        closed.setStatus("Verified");
        assertEquals("Verified", closed.getStatus(), "DEF-10: Closed account resurrected via setStatus()");
    }

    @Test
    @DisplayName("DEF-11 [Medium]: Double.NaN and Double.POSITIVE_INFINITY bypass amount checks and corrupt balance")
    void def11_nanAndInfinityCorruptAccountBalance() {
        Account acc1 = new Account("ACC-4016", 100.0, "Verified");
        Account acc2 = new Account("ACC-4017", 100.0, "Verified");
        Account acc3 = new Account("ACC-4018", 100.0, "Verified");

        assertTrue(acc1.deposit(Double.NaN), "DEF-11: deposit(NaN) returns true");
        assertTrue(Double.isNaN(acc1.getBalance()), "DEF-11: balance corrupted to NaN");

        assertTrue(acc2.withdraw(Double.NaN), "DEF-11: withdraw(NaN) returns true");
        assertTrue(Double.isNaN(acc2.getBalance()), "DEF-11: balance corrupted to NaN");

        assertTrue(acc3.deposit(Double.POSITIVE_INFINITY), "DEF-11: deposit(+Infinity) returns true");
        assertTrue(Double.isInfinite(acc3.getBalance()), "DEF-11: balance becomes +Infinity");
    }

    @Test
    @DisplayName("DEF-12 [Low]: AccountService.addAccount allows duplicate account numbers and shadows later entries")
    void def12_accountServiceAllowsDuplicateAccountNumbers() {
        AccountService service = new AccountService();
        Account first = new Account("ACC-4019", 100.0, "Verified");
        Account duplicate = new Account("ACC-4019", 999.0, "Verified");

        service.addAccount(first);
        service.addAccount(duplicate);

        Account found = service.findAccount("ACC-4019");
        assertSame(first, found);
        assertEquals(100.0, found.getBalance(), DELTA, "DEF-12: duplicate account silently shadowed");
    }
}
