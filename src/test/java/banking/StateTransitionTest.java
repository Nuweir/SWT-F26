package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StateTransitionTest {

    // -------------------------------------------------------------------------
    // Initial State (ST-01)
    // -------------------------------------------------------------------------

    @ParameterizedTest(name = "ST-01: constructor preserves initial status {0}")
    @CsvSource({
            "Unverified",
            "Verified",
            "Suspended",
            "Closed"
    })
    void constructorInitializesRequestedStatus(String initialStatus) {
        Account account = new Account("ACC-2001", 500.0, initialStatus);
        assertEquals(initialStatus, account.getStatus());
        assertEquals(500.0, account.getBalance(), 0.001);
    }

    // -------------------------------------------------------------------------
    // Valid Transitions (ST-02 to ST-07)
    // -------------------------------------------------------------------------

    @ParameterizedTest(name = "{0}: {1} --({2})--> {3}")
    @CsvSource({
            "ST-02, Unverified, Verify,      Verified",
            "ST-03, Unverified, AdminAction, Closed",
            "ST-04, Verified,   Violation,   Suspended",
            "ST-05, Verified,   AdminAction, Closed",
            "ST-06, Suspended,  Appeal,      Verified",
            "ST-07, Suspended,  AdminAction, Closed"
    })
    void validTransitionUpdatesStatus(String caseId, String initial, String trigger, String expected) {
        Account account = new Account("ACC-2002", 500.0, initial);
        account.updateStatus(trigger);
        assertEquals(expected, account.getStatus(), caseId + " failed");
    }

    // -------------------------------------------------------------------------
    // Illegal and No-Op Transitions (ST-08 to ST-10)
    // -------------------------------------------------------------------------

    @ParameterizedTest(name = "{0}: {1} --({2})--> remains {1}")
    @CsvSource({
            "ST-08,   Closed,     Appeal",
            "ST-09,   Closed,     Verify",
            "ST-10,   Unverified, Violation",
            "ILL-01,  Unverified, Appeal",
            "ILL-02,  Verified,   Verify",
            "ILL-03,  Verified,   Appeal",
            "ILL-04,  Suspended,  Verify",
            "ILL-05,  Suspended,  Violation",
            "ILL-06,  Closed,     Violation",
            "ILL-07,  Verified,   UnknownTrigger",
            "ILL-08,  Verified,   ''"
    })
    void illegalOrUnknownTriggerLeavesStatusUnchanged(String caseId, String initial, String trigger) {
        Account account = new Account("ACC-2003", 500.0, initial);
        account.updateStatus(trigger);
        assertEquals(initial, account.getStatus(), caseId + " should remain in " + initial);
    }

    // -------------------------------------------------------------------------
    // Known Defects and Edge Cases (DEF-02, DEF-03)
    // -------------------------------------------------------------------------

    @ParameterizedTest(name = "DEF-02: {0} ignores guideline trigger {1}")
    @CsvSource({
            "Unverified, AdminVerify",
            "Unverified, AdminReject",
            "Verified,   AdminClose",
            "Suspended,  AdminClose"
    })
    void guidelineAdminTriggersAreCurrentlyIgnored(String initial, String trigger) {
        Account account = new Account("ACC-2004", 500.0, initial);
        account.updateStatus(trigger);
        // DEF-02: Spec uses AdminVerify / AdminReject / AdminClose, which switch() omits
        assertEquals(initial, account.getStatus());
    }

    @Test
    @DisplayName("DEF-03: AdminAction on Closed leaves status Closed without explicit guard")
    void adminActionOnClosedRemainsClosedWithoutGuard() {
        Account account = new Account("ACC-2005", 500.0, "Closed");
        account.updateStatus("AdminAction");
        // DEF-03: Case unconditionally assigns "Closed" with no terminal-state guard
        assertEquals("Closed", account.getStatus());
    }

    @Test
    @DisplayName("Null trigger throws NullPointerException in updateStatus")
    void nullTriggerThrowsNullPointerException() {
        Account account = new Account("ACC-2006", 500.0, "Verified");
        assertThrows(NullPointerException.class, () -> account.updateStatus(null));
    }

    @Test
    @DisplayName("setStatus directly bypasses updateStatus transition guards")
    void setStatusBypassesTransitionGuards() {
        Account account = new Account("ACC-2007", 500.0, "Closed");
        account.setStatus("Verified");
        assertEquals("Verified", account.getStatus());
    }

    // -------------------------------------------------------------------------
    // Full Lifecycle Sequence
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Full lifecycle: Unverified -> Verified -> Suspended -> Verified -> Closed")
    void fullAccountLifecycleSequence() {
        Account account = new Account("ACC-2008", 1000.0, "Unverified");

        account.updateStatus("Verify");
        assertEquals("Verified", account.getStatus());

        account.updateStatus("Violation");
        assertEquals("Suspended", account.getStatus());

        account.updateStatus("Appeal");
        assertEquals("Verified", account.getStatus());

        account.updateStatus("AdminAction");
        assertEquals("Closed", account.getStatus());

        account.updateStatus("Appeal");
        assertEquals("Closed", account.getStatus());

        account.updateStatus("Verify");
        assertEquals("Closed", account.getStatus());
    }
}
