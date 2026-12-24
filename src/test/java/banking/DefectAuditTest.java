package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Executable defect audit suite verifying DEF-01 through DEF-12 logged in
 * {@code docs/defect-register.md}.
 *
 * <p>Because production code must remain unmodified during testing, each test
 * asserts the <em>actual</em> defective behavior of the current codebase and
 * documents the <em>expected</em> specification behavior in its message and
 * Javadoc. All tests stay green so the CI/Maven build passes while providing
 * reproducible proof of every registered defect.</p>
 */
@DisplayName("Defect Register Verification Suite (DEF-01 to DEF-12)")
class DefectAuditTest {

    private static final double DELTA = 1e-6;

    @Test
    @DisplayName("DEF-01 [High]: Unverified account is not blocked from deposit, withdraw, or transfer")
    void def01_unverifiedAccountPermitsTransactions() {
        Account unverified = new Account("ACC-4001", 200.0, "Unverified");
        Account target = new Account("ACC-4002", 100.0, "Verified");

        // Spec: Unverified accounts must not permit deposits, withdrawals, or transfers.
        // Actual: All three succeed because none of them checks status.equals("Unverified").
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

        // Spec: Guidelines Section 3 uses AdminVerify, AdminReject, and AdminClose.
        // Actual: switch only recognizes "Verify" and "AdminAction"; guideline triggers are no-ops.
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

        // Spec: Closed is a terminal state where all transitions are guarded/blocked.
        // Actual: case "AdminAction" executes this.status = "Closed" with no state guard at all.
        closed.updateStatus("AdminAction");
        unknownState.updateStatus("AdminAction");

        assertEquals("Closed", closed.getStatus());
        assertEquals("Closed", unknownState.getStatus(), "DEF-03: even invalid state transitions to Closed");
    }

    @Test
    @DisplayName("DEF-04 [Medium]: TransactionProcessor.validateTransactionMetrics never uses balance parameter")
    void def04_validateTransactionMetricsIgnoresBalance() {
        // Spec: Transactions exceeding available balance should not validate as valid metrics.
        // Actual: balance parameter (10.0) is completely unused; amount (400.0) passes validation.
        boolean result = TransactionProcessor.validateTransactionMetrics(400.0, 10.0, "Verified", 700);
        assertTrue(result, "DEF-04: returns true even when amount (400.0) >> balance (10.0)");
    }

    @Test
    @DisplayName("DEF-05 [Medium]: Suspended account allows deposits despite view-only specification")
    void def05_suspendedAccountAllowsDeposit() {
        Account suspended = new Account("ACC-4007", 100.0, "Suspended");

        // Spec: Suspended accounts are view-only (PDF p. 8 & Guidelines Section 3).
        // Actual: deposit() only blocks "Closed", so deposit succeeds on "Suspended".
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

        // Spec: Max $1,000.00 per transaction AND per day; error must show "($1,000.00)".
        // Actual: Two $800 transfers ($1,600 cumulative in one day) both succeed.
        assertEquals("Transfer successful", controller.handleTransfer("ACC-4008", "ACC-4009", 800.0));
        assertEquals("Transfer successful", controller.handleTransfer("ACC-4008", "ACC-4009", 800.0));
        assertEquals(1600.0, target.getBalance(), DELTA, "DEF-06: $1,600 transferred in one day");

        // Error message formats 1000.0 as "$1000.0" instead of "$1,000.00"
        String overLimitMsg = controller.handleTransfer("ACC-4008", "ACC-4009", 1001.0);
        assertEquals("Transfer failed: Check status, balance, or transfer limit ($1000.0)", overLimitMsg);
    }

    @Test
    @DisplayName("DEF-07 [High]: transfer accepts Suspended/Unverified targets, self-transfer, and ignores deposit return")
    void def07_transferAllowsInvalidTargetsAndSelfTransfer() {
        Account verified = new Account("ACC-4010", 500.0, "Verified");
        Account suspendedTarget = new Account("ACC-4011", 50.0, "Suspended");
        Account unverifiedTarget = new Account("ACC-4012", 50.0, "Unverified");

        // Spec: Suspended/Unverified accounts should not accept incoming transfers; self-transfer should be blocked.
        // Actual: Only null and "Closed" targets are rejected; self-transfer returns true.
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
        // Spec (Guidelines Section 4 & 7):
        //  1) creditScore < 300 or > 850 must throw IllegalArgumentException.
        //  2) Suspended accounts must be rejected regardless of amount.
        //  3) Unverified accounts must not be approved.
        // Actual: All three silently return true.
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

        // Spec: Invalid/null inputs should be safely rejected, not crash with NPE.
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

        // Spec: Initial balance should not be negative; Closed is terminal and irreversible.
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

        // Spec: Non-numeric/invalid monetary amounts must be rejected.
        // Actual: IEEE-754 comparisons (NaN <= 0, NaN > balance) evaluate to false, corrupting balance.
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

        // Spec: Account numbers uniquely identify client accounts.
        // Actual: Both are stored; findAccount() always returns only the first one.
        Account found = service.findAccount("ACC-4019");
        assertSame(first, found);
        assertEquals(100.0, found.getBalance(), DELTA, "DEF-12: duplicate account silently shadowed");
    }
}
