package banking;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CreditScoreCheckerTest {

    private final CreditScoreChecker checker = new CreditScoreChecker();

    @Test
    void AccountStateCheck() {
        assertFalse(checker.evaluate(800, 100, "Suspended").approved());
        assertFalse(checker.evaluate(800, 100, "Closed").approved());
    }

    @Test
    void CreditScoreRangeValidation() {
        var low = assertThrows(
                IllegalArgumentException.class,
                () -> checker.evaluate(299, 100, "Verified")
        );
        var high = assertThrows(
                IllegalArgumentException.class,
                () -> checker.evaluate(851, 100, "Verified")
        );

        assertEquals("Invalid credit score. Score must be between 300 and 850.", low.getMessage());
        assertEquals("Invalid credit score. Score must be between 300 and 850.", high.getMessage());
    }

    @Test
    void ThresholdAndScoreEvaluation() {
        var result = checker.evaluate(599, 501, "Verified");

        assertFalse(result.approved());
        assertEquals(
                "Transaction denied: Credit score below 600 threshold for high-value requests.",
                result.message()
        );
    }

    @Test
    void ApprovedTransactions() {
        assertTrue(checker.evaluate(300, 500, "Verified").approved());
        assertTrue(checker.evaluate(600, 1000, "Verified").approved());
    }
}