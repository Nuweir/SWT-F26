package banking;

public class TransactionProcessor {
    public static boolean validateTransactionMetrics(double amount, double balance, String status, int creditScore) {
        if (status.equals("Closed")) {
            return false;
        }
        if (amount <= 0) {
            return false;
        }
        if (status.equals("Suspended") && amount > 100.0) {
            return false;
        }
        if (creditScore < 600 && amount > 500.0) {
            return false;
        }
        return true;
    }
}
