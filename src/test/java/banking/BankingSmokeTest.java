package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BankingSmokeTest {

    @Test
    @DisplayName("Verified deposit updates balance")
    void verifiedDepositSmokeTest() {
        AccountService service = new AccountService();
        Account acc = new Account("ACC-1001", 500.0, "Verified");
        service.addAccount(acc);

        ClientController controller = new ClientController(service);
        assertEquals("Deposit successful", controller.handleDeposit("ACC-1001", 100.0));
        assertEquals(600.0, acc.getBalance(), 0.001);
    }
}
