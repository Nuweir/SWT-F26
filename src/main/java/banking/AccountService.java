package banking;

import java.util.ArrayList;
import java.util.List;

public class AccountService {
    private List<Account> accounts = new ArrayList<>();

    public void addAccount(Account account) {
        accounts.add(account);
    }

    public Account findAccount(String accountNumber) {
        for (Account acc : accounts) {
            if (acc.getAccountNumber().equals(accountNumber)) {
                return acc;
            }
        }
        return null;
    }

    public boolean processDeposit(String accountNumber, double amount) {
        Account acc = findAccount(accountNumber);
        if (acc == null) return false;
        return acc.deposit(amount);
    }

    public boolean processWithdrawal(String accountNumber, double amount) {
        Account acc = findAccount(accountNumber);
        if (acc == null) return false;
        return acc.withdraw(amount);
    }
}
