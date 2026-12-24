package banking;

import banking.mutants.AccountMutants.AccountFactory;
import banking.mutants.AccountMutants.AccountUnderTest;
import banking.mutants.AccountMutants.MutantId;
import banking.mutants.AccountMutants.OriginalAccount;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tasks 3 & 4: Automated mutation analysis harness.
 *
 * <p>Executes both the baseline suite (MT-01..MT-09) and the strengthened suite
 * (MT-01..MT-11) against the original {@link Account} implementation and all 10
 * manual mutants (M1..M10), verifying every killed/survived/equivalent outcome
 * and computing the mutation score.</p>
 */
@DisplayName("Mutation Execution Harness & Score Verification (M1–M10)")
class MutationAnalysisTest {

    private static final double DELTA = 1e-6;

    @FunctionalInterface
    private interface TestCaseRunner {
        void run(AccountFactory factory);
    }

    private static Map<String, TestCaseRunner> baselineSuite() {
        Map<String, TestCaseRunner> tests = new LinkedHashMap<>();
        tests.put("MT-01", f -> {
            AccountUnderTest acc = f.create("ACC-3001", 100.0, "Verified");
            assertTrue(acc.deposit(50.0));
            assertEquals(150.0, acc.getBalance(), DELTA);
        });
        tests.put("MT-02", f -> {
            AccountUnderTest acc = f.create("ACC-3002", 100.0, "Verified");
            assertTrue(acc.withdraw(40.0));
            assertEquals(60.0, acc.getBalance(), DELTA);
        });
        tests.put("MT-03", f -> {
            AccountUnderTest acc = f.create("ACC-3003", 100.0, "Verified");
            assertFalse(acc.deposit(0.0));
            assertEquals(100.0, acc.getBalance(), DELTA);
        });
        tests.put("MT-04", f -> {
            AccountUnderTest acc = f.create("ACC-3004", 100.0, "Verified");
            assertFalse(acc.deposit(-50.0));
            assertEquals(100.0, acc.getBalance(), DELTA);
        });
        tests.put("MT-05", f -> {
            AccountUnderTest acc = f.create("ACC-3005", 100.0, "Verified");
            assertFalse(acc.withdraw(150.0));
            assertEquals(100.0, acc.getBalance(), DELTA);
        });
        tests.put("MT-06", f -> {
            AccountUnderTest acc = f.create("ACC-3006", 100.0, "Suspended");
            assertFalse(acc.withdraw(50.0));
            assertEquals(100.0, acc.getBalance(), DELTA);
        });
        tests.put("MT-07", f -> {
            AccountUnderTest acc = f.create("ACC-3007", 100.0, "Closed");
            assertFalse(acc.deposit(50.0));
            assertEquals(100.0, acc.getBalance(), DELTA);
        });
        tests.put("MT-08", f -> {
            AccountUnderTest acc = f.create("ACC-3008", 100.0, "Closed");
            assertFalse(acc.withdraw(50.0));
            assertEquals(100.0, acc.getBalance(), DELTA);
        });
        tests.put("MT-09", f -> {
            AccountUnderTest acc = f.create("ACC-3009", 100.0, "Verified");
            assertTrue(acc.withdraw(100.0));
            assertEquals(0.0, acc.getBalance(), DELTA);
        });
        return tests;
    }

    private static Map<String, TestCaseRunner> strengthenedSuite() {
        Map<String, TestCaseRunner> tests = baselineSuite();
        tests.put("MT-10", f -> {
            AccountUnderTest acc = f.create("ACC-3010", 100.0, "Verified");
            assertFalse(acc.withdraw(0.0));
            assertEquals(100.0, acc.getBalance(), DELTA);
        });
        tests.put("MT-11", f -> {
            AccountUnderTest acc = f.create("ACC-3011", 100.0, "Verified");
            assertFalse(acc.withdraw(-25.0));
            assertEquals(100.0, acc.getBalance(), DELTA);
        });
        return tests;
    }

    private static List<String> executeSuite(Map<String, TestCaseRunner> suite, AccountFactory factory) {
        List<String> killingTests = new ArrayList<>();
        for (Map.Entry<String, TestCaseRunner> entry : suite.entrySet()) {
            try {
                entry.getValue().run(factory);
            } catch (AssertionError e) {
                killingTests.add(entry.getKey());
            }
        }
        return killingTests;
    }

    @Test
    @DisplayName("Original Account passes all 11 mutation test cases")
    void originalProgramPassesEntireSuite() {
        List<String> failures = executeSuite(strengthenedSuite(), OriginalAccount::new);
        assertTrue(failures.isEmpty(), "Original Account should pass all tests, but failed: " + failures);
    }

    @ParameterizedTest(name = "{0} is killed by {1} in strengthened suite")
    @CsvSource({
            "M1, MT-03",
            "M2, MT-07",
            "M3, MT-01",
            "M4, MT-09",
            "M5, MT-06",
            "M6, MT-02",
            "M7, MT-08",
            "M8, MT-10",
            "M9, MT-10"
    })
    void eachNonEquivalentMutantIsKilledByExpectedTest(MutantId mutantId, String expectedKillingTest) {
        List<String> killers = executeSuite(strengthenedSuite(), mutantId.factory());
        assertFalse(killers.isEmpty(), mutantId.label() + " should be killed");
        assertTrue(killers.contains(expectedKillingTest),
                mutantId.label() + " expected killer " + expectedKillingTest + ", actual killers: " + killers);
    }

    @Test
    @DisplayName("M8 and M9 survive baseline suite (MT-01..MT-09) — non-equivalent survivors")
    void m8AndM9SurviveBaselineSuiteBeforeStrengthening() {
        Map<String, TestCaseRunner> baseline = baselineSuite();

        assertTrue(executeSuite(baseline, MutantId.M8.factory()).isEmpty(),
                "M8 should survive baseline suite before MT-10 is added");
        assertTrue(executeSuite(baseline, MutantId.M9.factory()).isEmpty(),
                "M9 should survive baseline suite before MT-10/MT-11 are added");

        // Strengthened suite kills both M8 and M9
        assertEquals(List.of("MT-10"), executeSuite(strengthenedSuite(), MutantId.M8.factory()));
        assertEquals(List.of("MT-10", "MT-11"), executeSuite(strengthenedSuite(), MutantId.M9.factory()));
    }

    @Test
    @DisplayName("M10 is an equivalent mutant across full test suite and boundary double values")
    void m10IsEquivalentAcrossSuiteAndSpecialDoubles() {
        assertTrue(executeSuite(strengthenedSuite(), MutantId.M10.factory()).isEmpty(),
                "Equivalent mutant M10 must not be killed by any test");

        // Exhaustive IEEE-754 boundary check: +0.0, -0.0, smallest subnormals, +/-Infinity, NaN
        double[] probeValues = {
                -Double.MAX_VALUE, -100.0, -Double.MIN_VALUE, -0.0, +0.0,
                Double.MIN_VALUE, 0.01, 100.0, Double.MAX_VALUE,
                Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Double.NaN
        };
        String[] statuses = {"Unverified", "Verified", "Suspended", "Closed"};

        for (String status : statuses) {
            for (double amount : probeValues) {
                AccountUnderTest orig = new OriginalAccount("ACC-EQ", 100.0, status);
                AccountUnderTest mut = MutantId.M10.factory().create("ACC-EQ", 100.0, status);

                assertEquals(orig.deposit(amount), mut.deposit(amount),
                        "Return value differed for status=" + status + ", amount=" + amount);
                assertEquals(Double.doubleToLongBits(orig.getBalance()),
                        Double.doubleToLongBits(mut.getBalance()),
                        "Post-balance differed for status=" + status + ", amount=" + amount);
            }
        }
    }

    @Test
    @DisplayName("Task 4: Baseline mutation score is 77.78% (7/9) and strengthened score is 100.0% (9/9)")
    void mutationScoreMatchesExpectedFormula() {
        int total = MutantId.values().length;
        int equivalent = 0;
        int killedBaseline = 0;
        int killedStrengthened = 0;

        Map<String, TestCaseRunner> baseline = baselineSuite();
        Map<String, TestCaseRunner> strengthened = strengthenedSuite();

        for (MutantId mutant : MutantId.values()) {
            if (mutant.isEquivalent()) {
                equivalent++;
                continue;
            }
            if (!executeSuite(baseline, mutant.factory()).isEmpty()) {
                killedBaseline++;
            }
            if (!executeSuite(strengthened, mutant.factory()).isEmpty()) {
                killedStrengthened++;
            }
        }

        assertEquals(10, total);
        assertEquals(1, equivalent);
        assertEquals(7, killedBaseline);
        assertEquals(9, killedStrengthened);

        double baselineScore = 100.0 * killedBaseline / (total - equivalent);
        double strengthenedScore = 100.0 * killedStrengthened / (total - equivalent);

        assertEquals(77.777778, baselineScore, 1e-4, "Baseline mutation score = 100 * 7 / (10 - 1)");
        assertEquals(100.0, strengthenedScore, DELTA, "Strengthened mutation score = 100 * 9 / (10 - 1)");
    }

    @Test
    @DisplayName("Core six mutants (M1–M6) achieve 100.0% mutation score (6/6)")
    void coreSixMutantsAchieveFullScore() {
        MutantId[] coreSix = {MutantId.M1, MutantId.M2, MutantId.M3, MutantId.M4, MutantId.M5, MutantId.M6};
        Map<String, TestCaseRunner> baseline = baselineSuite();

        int killed = 0;
        for (MutantId mutant : coreSix) {
            if (!executeSuite(baseline, mutant.factory()).isEmpty()) {
                killed++;
            }
        }

        double coreScore = 100.0 * killed / coreSix.length;
        assertEquals(6, killed);
        assertEquals(100.0, coreScore, DELTA);
    }
}
