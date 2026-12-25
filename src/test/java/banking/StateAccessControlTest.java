package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StateAccessControlTest {

    // -------------------------------------------------------------------------
    // Verified State Access
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Verified account allows deposit, withdraw, transfer, and getBalance")
    void verifiedAccountAllowsAllOperations() {
        Account source = new Account("ACC-3001", 500.0, "Verified");
        Account target = new Account("ACC-3002", 100.0, "Verified");

        assertTrue(source.deposit(200.0));
        assertEquals(700.0, source.getBalance(), 0.001);

        assertTrue(source.withdraw(150.0));
        assertEquals(550.0, source.getBalance(), 0.001);

        assertTrue(source.transfer(target, 250.0, 1000.0));
        assertEquals(300.0, source.getBalance(), 0.001);
        assertEquals(350.0, target.getBalance(), 0.001);
    }

    // -------------------------------------------------------------------------
    // Unverified State Access (DEF-01)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("DEF-01: Unverified currently allows deposit despite spec prohibiting it")
    void unverifiedAccountDepositCurrentlySucceeds() {
        Account account = new Account("ACC-3010", 500.0, "Unverified");
        // DEF-01: Spec forbids deposit while Unverified; code only blocks Closed
        assertTrue(account.deposit(100.0));
        assertEquals(600.0, account.getBalance(), 0.001);
    }

    @Test
    @DisplayName("DEF-01: Unverified currently allows withdraw despite spec prohibiting it")
    void unverifiedAccountWithdrawCurrentlySucceeds() {
        Account account = new Account("ACC-3011", 500.0, "Unverified");
        // DEF-01: Spec forbids withdraw while Unverified; code only blocks Closed/Suspended
        assertTrue(account.withdraw(100.0));
        assertEquals(400.0, account.getBalance(), 0.001);
    }

    @Test
    @DisplayName("DEF-01: Unverified currently allows transfer despite spec prohibiting it")
    void unverifiedAccountTransferCurrentlySucceeds() {
        Account source = new Account("ACC-3012", 500.0, "Unverified");
        Account target = new Account("ACC-3013", 100.0, "Verified");
        // DEF-01: Spec forbids transfer while Unverified; code only blocks Closed/Suspended
        assertTrue(source.transfer(target, 150.0, 1000.0));
        assertEquals(350.0, source.getBalance(), 0.001);
        assertEquals(250.0, target.getBalance(), 0.001);
    }

    @Test
    @DisplayName("Unverified account permits getBalance")
    void unverifiedAccountAllowsGetBalance() {
        Account account = new Account("ACC-3014", 250.0, "Unverified");
        assertEquals(250.0, account.getBalance(), 0.001);
    }

    // -------------------------------------------------------------------------
    // Suspended State Access (DEF-05)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("DEF-05: Suspended currently allows deposit despite view-only spec")
    void suspendedAccountDepositCurrentlySucceeds() {
        Account account = new Account("ACC-3020", 500.0, "Suspended");
        // DEF-05: Spec states Suspended is view-only; deposit() omits Suspended check
        assertTrue(account.deposit(100.0));
        assertEquals(600.0, account.getBalance(), 0.001);
    }

    @Test
    @DisplayName("Suspended account blocks withdraw and transfer while preserving balance")
    void suspendedAccountBlocksWithdrawAndTransfer() {
        Account source = new Account("ACC-3021", 500.0, "Suspended");
        Account target = new Account("ACC-3022", 100.0, "Verified");

        assertFalse(source.withdraw(50.0));
        assertFalse(source.transfer(target, 50.0, 1000.0));
        assertEquals(500.0, source.getBalance(), 0.001);
        assertEquals(100.0, target.getBalance(), 0.001);
    }

    // -------------------------------------------------------------------------
    // Closed State Access
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Closed account blocks deposit, withdraw, and transfer while allowing getBalance")
    void closedAccountBlocksAllTransactions() {
        Account source = new Account("ACC-3030", 500.0, "Closed");
        Account target = new Account("ACC-3031", 100.0, "Verified");

        assertFalse(source.deposit(100.0));
        assertFalse(source.withdraw(50.0));
        assertFalse(source.transfer(target, 50.0, 1000.0));
        assertEquals(500.0, source.getBalance(), 0.001);
        assertEquals(100.0, target.getBalance(), 0.001);
    }

    // -------------------------------------------------------------------------
    // Transfer Target State Checks
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Transfer to Closed target account is rejected")
    void transferToClosedTargetIsBlocked() {
        Account source = new Account("ACC-3040", 500.0, "Verified");
        Account target = new Account("ACC-3041", 100.0, "Closed");

        assertFalse(source.transfer(target, 100.0, 1000.0));
        assertEquals(500.0, source.getBalance(), 0.001);
        assertEquals(100.0, target.getBalance(), 0.001);
    }

    @ParameterizedTest(name = "Transfer to {0} target currently succeeds")
    @CsvSource({
            "Suspended",
            "Unverified"
    })
    void transferToNonClosedNonVerifiedTargetCurrentlySucceeds(String targetStatus) {
        Account source = new Account("ACC-3042", 500.0, "Verified");
        Account target = new Account("ACC-3043", 100.0, targetStatus);

        assertTrue(source.transfer(target, 100.0, 1000.0));
        assertEquals(400.0, source.getBalance(), 0.001);
        assertEquals(200.0, target.getBalance(), 0.001);
    }

    // -------------------------------------------------------------------------
    // ClientController State Responses
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Controller returns expected messages across Verified, Suspended, and Closed states")
    void controllerReturnsStateDependentMessages() {
        AccountService service = new AccountService();
        service.addAccount(new Account("ACC-3050", 500.0, "Verified"));
        service.addAccount(new Account("ACC-3051", 500.0, "Suspended"));
        service.addAccount(new Account("ACC-3052", 500.0, "Closed"));
        service.addAccount(new Account("ACC-3053", 100.0, "Verified"));
        ClientController controller = new ClientController(service);

        assertEquals("Deposit successful", controller.handleDeposit("ACC-3050", 100.0));
        assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-3050", 100.0));
        assertEquals("Transfer successful", controller.handleTransfer("ACC-3050", "ACC-3053", 100.0));

        assertEquals(
                "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount",
                controller.handleWithdrawal("ACC-3051", 50.0)
        );
        assertEquals(
                "Transfer failed: Check status, balance, or transfer limit ($1000.0)",
                controller.handleTransfer("ACC-3051", "ACC-3050", 50.0)
        );

        assertEquals(
                "Deposit failed: Invalid amount or account closed",
                controller.handleDeposit("ACC-3052", 50.0)
        );
        assertEquals(
                "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount",
                controller.handleWithdrawal("ACC-3052", 50.0)
        );
        assertEquals(
                "Transfer failed: Check status, balance, or transfer limit ($1000.0)",
                controller.handleTransfer("ACC-3052", "ACC-3050", 50.0)
        );
    }
}
