package banking;

public class ClientController {
    private AccountService accountService;
    private double dailyTransferLimit = 1000.0;

    public ClientController(AccountService accountService) {
        this.accountService = accountService;
    }

    public String handleDeposit(String accountNumber, double amount) {
        boolean success = accountService.processDeposit(accountNumber, amount);
        if (success) {
            return "Deposit successful";
        } else {
            return "Deposit failed: Invalid amount or account closed";
        }
    }

    public String handleWithdrawal(String accountNumber, double amount) {
        boolean success = accountService.processWithdrawal(accountNumber, amount);
        if (success) {
            return "Withdrawal successful";
        } else {
            return "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount";
        }
    }

    public String handleTransfer(String sourceAccNo, String targetAccNo, double amount) {
        Account source = accountService.findAccount(sourceAccNo);
        Account target = accountService.findAccount(targetAccNo);

        if (source == null || target == null) {
            return "Transfer failed: Account not found";
        }

        boolean success = source.transfer(target, amount, dailyTransferLimit);
        if (success) {
            return "Transfer successful";
        } else {
            return "Transfer failed: Check status, balance, or transfer limit ($" + dailyTransferLimit + ")";
        }
    }
}
