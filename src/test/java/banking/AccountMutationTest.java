package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Task 1: Original JUnit 5 test suite for {@link Account#deposit(double)} and
 * {@link Account#withdraw(double)}, designed for mutation testing.
 *
 * <p>Baseline tests (MT-01 through MT-09) cover every scenario required by the
 * project specification, asserting both the boolean return value and the
 * post-operation account balance. Strengthened tests (MT-10 and MT-11) were
 * added after mutation analysis revealed surviving non-equivalent mutants
 * targeting zero and negative withdrawals (M8 and M9).</p>
 */
@DisplayName("Account Mutation Testing Suite (deposit & withdraw)")
class AccountMutationTest {

    private static final double DELTA = 1e-6;

    // -------------------------------------------------------------------------
    // Baseline Test Suite (MT-01 to MT-09)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("MT-01: Valid deposit on Verified account increases balance")
    void mt01_validDepositIncreasesBalance() {
        Account account = new Account("ACC-3001", 100.0, "Verified");

        boolean result = account.deposit(50.0);

        assertTrue(result, "Valid deposit on Verified account should return true");
        assertEquals(150.0, account.getBalance(), DELTA, "Balance should increase from 100.0 to 150.0");
    }

    @Test
    @DisplayName("MT-02: Valid withdrawal on Verified account decreases balance")
    void mt02_validWithdrawalDecreasesBalance() {
        Account account = new Account("ACC-3002", 100.0, "Verified");

        boolean result = account.withdraw(40.0);

        assertTrue(result, "Valid withdrawal on Verified account should return true");
        assertEquals(60.0, account.getBalance(), DELTA, "Balance should decrease from 100.0 to 60.0");
    }

    @Test
    @DisplayName("MT-03: Zero deposit is rejected and balance stays unchanged")
    void mt03_zeroDepositRejected() {
        Account account = new Account("ACC-3003", 100.0, "Verified");

        boolean result = account.deposit(0.0);

        assertFalse(result, "Zero deposit should return false");
        assertEquals(100.0, account.getBalance(), DELTA, "Balance must remain 100.0 after rejected zero deposit");
    }

    @Test
    @DisplayName("MT-04: Negative deposit is rejected and balance stays unchanged")
    void mt04_negativeDepositRejected() {
        Account account = new Account("ACC-3004", 100.0, "Verified");

        boolean result = account.deposit(-50.0);

        assertFalse(result, "Negative deposit should return false");
        assertEquals(100.0, account.getBalance(), DELTA, "Balance must remain 100.0 after rejected negative deposit");
    }

    @Test
    @DisplayName("MT-05: Withdrawal exceeding available balance is rejected")
    void mt05_withdrawalExceedingBalanceRejected() {
        Account account = new Account("ACC-3005", 100.0, "Verified");

        boolean result = account.withdraw(150.0);

        assertFalse(result, "Withdrawal greater than balance should return false");
        assertEquals(100.0, account.getBalance(), DELTA, "Balance must remain 100.0 after overdraft rejection");
    }

    @Test
    @DisplayName("MT-06: Withdrawal from Suspended account is rejected")
    void mt06_withdrawalFromSuspendedAccountRejected() {
        Account account = new Account("ACC-3006", 100.0, "Suspended");

        boolean result = account.withdraw(50.0);

        assertFalse(result, "Withdrawal from Suspended account should return false");
        assertEquals(100.0, account.getBalance(), DELTA, "Balance must remain 100.0 for Suspended account");
    }

    @Test
    @DisplayName("MT-07: Deposit into Closed account is rejected")
    void mt07_depositIntoClosedAccountRejected() {
        Account account = new Account("ACC-3007", 100.0, "Closed");

        boolean result = account.deposit(50.0);

        assertFalse(result, "Deposit into Closed account should return false");
        assertEquals(100.0, account.getBalance(), DELTA, "Balance must remain 100.0 for Closed account");
    }

    @Test
    @DisplayName("MT-08: Withdrawal from Closed account is rejected")
    void mt08_withdrawalFromClosedAccountRejected() {
        Account account = new Account("ACC-3008", 100.0, "Closed");

        boolean result = account.withdraw(50.0);

        assertFalse(result, "Withdrawal from Closed account should return false");
        assertEquals(100.0, account.getBalance(), DELTA, "Balance must remain 100.0 for Closed account");
    }

    @Test
    @DisplayName("MT-09: Withdrawal equal to available balance succeeds and zeroes balance")
    void mt09_withdrawalEqualToBalanceSucceeds() {
        Account account = new Account("ACC-3009", 100.0, "Verified");

        boolean result = account.withdraw(100.0);

        assertTrue(result, "Withdrawal equal to full balance should return true");
        assertEquals(0.0, account.getBalance(), DELTA, "Balance should become 0.0 after full withdrawal");
    }

    // -------------------------------------------------------------------------
    // Strengthened Tests (MT-10 to MT-11) — Added to kill surviving M8 & M9
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("MT-10: Zero withdrawal is rejected and balance stays unchanged")
    void mt10_zeroWithdrawalRejected() {
        Account account = new Account("ACC-3010", 100.0, "Verified");

        boolean result = account.withdraw(0.0);

        assertFalse(result, "Zero withdrawal should return false");
        assertEquals(100.0, account.getBalance(), DELTA, "Balance must remain 100.0 after rejected zero withdrawal");
    }

    @Test
    @DisplayName("MT-11: Negative withdrawal is rejected and balance stays unchanged")
    void mt11_negativeWithdrawalRejected() {
        Account account = new Account("ACC-3011", 100.0, "Verified");

        boolean result = account.withdraw(-25.0);

        assertFalse(result, "Negative withdrawal should return false");
        assertEquals(100.0, account.getBalance(), DELTA, "Balance must remain 100.0 after rejected negative withdrawal");
    }
}
