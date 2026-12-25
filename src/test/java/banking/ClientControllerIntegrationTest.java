package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientControllerIntegrationTest {

    private static final double DELTA = 0.001;

    @Mock
    private AccountService mockAccountService;

    // -------------------------------------------------------------------------
    // Mocked Controller-Service Flows (INT-01, INT-02)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("INT-01: handleDeposit returns success message when service approves")
    void mockedDepositReturnsSuccessMessage() {
        when(mockAccountService.processDeposit("ACC-1001", 200.0)).thenReturn(true);
        ClientController controller = new ClientController(mockAccountService);

        String response = controller.handleDeposit("ACC-1001", 200.0);

        assertEquals("Deposit successful", response);
        verify(mockAccountService).processDeposit("ACC-1001", 200.0);
    }

    @Test
    @DisplayName("INT-01b: handleDeposit returns failure message when service rejects")
    void mockedDepositReturnsFailureMessage() {
        when(mockAccountService.processDeposit("ACC-1001", -50.0)).thenReturn(false);
        ClientController controller = new ClientController(mockAccountService);

        String response = controller.handleDeposit("ACC-1001", -50.0);

        assertEquals("Deposit failed: Invalid amount or account closed", response);
        verify(mockAccountService).processDeposit("ACC-1001", -50.0);
    }

    @Test
    @DisplayName("INT-02: handleWithdrawal returns failure message when service rejects")
    void mockedWithdrawalReturnsFailureMessage() {
        when(mockAccountService.processWithdrawal("ACC-1001", 9999.0)).thenReturn(false);
        ClientController controller = new ClientController(mockAccountService);

        String response = controller.handleWithdrawal("ACC-1001", 9999.0);

        assertEquals(
                "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount",
                response
        );
        verify(mockAccountService).processWithdrawal("ACC-1001", 9999.0);
    }

    @Test
    @DisplayName("INT-02b: handleWithdrawal returns success message when service approves")
    void mockedWithdrawalReturnsSuccessMessage() {
        when(mockAccountService.processWithdrawal("ACC-1001", 100.0)).thenReturn(true);
        ClientController controller = new ClientController(mockAccountService);

        String response = controller.handleWithdrawal("ACC-1001", 100.0);

        assertEquals("Withdrawal successful", response);
        verify(mockAccountService).processWithdrawal("ACC-1001", 100.0);
    }

    // -------------------------------------------------------------------------
    // Real Controller-Service-Account Flows (INT-03 to INT-05)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("INT-03: real transfer updates source and target account balances")
    void realTransferUpdatesBothAccountBalances() {
        AccountService service = new AccountService();
        Account source = new Account("ACC-1001", 1500.0, "Verified");
        Account target = new Account("ACC-1002", 200.0, "Verified");
        service.addAccount(source);
        service.addAccount(target);
        ClientController controller = new ClientController(service);

        String response = controller.handleTransfer("ACC-1001", "ACC-1002", 500.0);

        assertEquals("Transfer successful", response);
        assertEquals(1000.0, source.getBalance(), DELTA);
        assertEquals(700.0, target.getBalance(), DELTA);
    }

    @Test
    @DisplayName("INT-04: transfer above daily limit fails and preserves balances")
    void realTransferAboveLimitPreservesBalances() {
        AccountService service = new AccountService();
        Account source = new Account("ACC-1001", 2000.0, "Verified");
        Account target = new Account("ACC-1002", 200.0, "Verified");
        service.addAccount(source);
        service.addAccount(target);
        ClientController controller = new ClientController(service);

        String response = controller.handleTransfer("ACC-1001", "ACC-1002", 1500.0);

        assertEquals("Transfer failed: Check status, balance, or transfer limit ($1000.0)", response);
        assertEquals(2000.0, source.getBalance(), DELTA);
        assertEquals(200.0, target.getBalance(), DELTA);
    }

    @Test
    @DisplayName("INT-05: transfer with missing target account returns not-found error")
    void realTransferWithMissingAccountReturnsNotFound() {
        AccountService service = new AccountService();
        Account source = new Account("ACC-1001", 1000.0, "Verified");
        service.addAccount(source);
        ClientController controller = new ClientController(service);

        String response = controller.handleTransfer("ACC-1001", "ACC-9999", 100.0);

        assertEquals("Transfer failed: Account not found", response);
        assertEquals(1000.0, source.getBalance(), DELTA);
    }

    @Test
    @DisplayName("INT-06: real deposit, withdrawal, and suspension flow updates balances and blocks access")
    void realDepositWithdrawalAndLifecycleFlow() {
        AccountService service = new AccountService();
        Account account = new Account("ACC-1010", 300.0, "Verified");
        service.addAccount(account);
        ClientController controller = new ClientController(service);

        assertEquals("Deposit successful", controller.handleDeposit("ACC-1010", 200.0));
        assertEquals(500.0, account.getBalance(), DELTA);

        assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-1010", 150.0));
        assertEquals(350.0, account.getBalance(), DELTA);

        account.updateStatus("Violation");
        assertEquals(
                "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount",
                controller.handleWithdrawal("ACC-1010", 50.0)
        );
        assertEquals(350.0, account.getBalance(), DELTA);
    }

    // -------------------------------------------------------------------------
    // Credit Score Check Integration Flow (INT-07)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("INT-07: high-value transfer gated by CreditScoreChecker before controller execution")
    void highValueTransferGatedByCreditScoreChecker() {
        AccountService service = new AccountService();
        Account source = new Account("ACC-1020", 1500.0, "Verified");
        Account target = new Account("ACC-1021", 100.0, "Verified");
        service.addAccount(source);
        service.addAccount(target);
        ClientController controller = new ClientController(service);
        CreditScoreChecker checker = new CreditScoreChecker();

        CreditScoreChecker.Result denied = checker.evaluate(580, 600.0, source.getStatus());
        assertFalse(denied.approved());
        assertEquals(
                "Transaction denied: Credit score below 600 threshold for high-value requests.",
                denied.message()
        );
        assertEquals(1500.0, source.getBalance(), DELTA);

        CreditScoreChecker.Result approved = checker.evaluate(720, 600.0, source.getStatus());
        assertTrue(approved.approved());
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1020", "ACC-1021", 600.0));
        assertEquals(900.0, source.getBalance(), DELTA);
        assertEquals(700.0, target.getBalance(), DELTA);

        assertThrows(
                IllegalArgumentException.class,
                () -> checker.evaluate(900, 100.0, source.getStatus())
        );
    }
}
