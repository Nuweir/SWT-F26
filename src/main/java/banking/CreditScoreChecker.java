package banking;

public class CreditScoreChecker {

    public record Result(boolean approved, String message) {}

    public Result evaluate(int creditScore, double amount, String accountStatus) {
        if (accountStatus.equals("Closed") || accountStatus.equals("Suspended"))
            return new Result(false, "Transaction rejected: Account Status is " + accountStatus);
        if (creditScore < 300 || creditScore > 850)
            throw new IllegalArgumentException("Invalid credit score. Score must be between 300 and 850.");
        if (amount > 500.0 && creditScore < 600)
            return new Result(false, "Transaction denied: Credit score below 600 threshold for high-value requests.");
        return new Result(true, "Approved");
    }
}

