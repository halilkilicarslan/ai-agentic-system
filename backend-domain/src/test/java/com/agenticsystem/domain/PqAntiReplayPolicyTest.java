package com.agenticsystem.domain;

import com.agenticsystem.domain.pq.PqAntiReplayPolicy;
import com.agenticsystem.domain.pq.PqQueryRef;
import com.agenticsystem.domain.pq.PqSwitchDecision;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PqAntiReplayPolicyTest {

    private final PqAntiReplayPolicy policy = new PqAntiReplayPolicy();

    @Test
    void shouldEnforceGraceWindowBoundaries() {
        assertEquals(Duration.ofHours(2), policy.validateGraceWindow(null));
        assertEquals(Duration.ofHours(12), policy.validateGraceWindow(Duration.ofHours(12)));
        assertThrows(IllegalArgumentException.class, () -> policy.validateGraceWindow(Duration.ofHours(25)));
    }

    @Test
    void shouldRequireAuthorizationForRollback() {
        PqSwitchDecision allowed = policy.evaluateSwitch(100, 90, true);
        PqSwitchDecision denied = policy.evaluateSwitch(100, 90, false);

        assertTrue(allowed.allowed());
        assertFalse(denied.allowed());
        assertEquals("rollback-not-authorized", denied.reason());
    }

    @Test
    void shouldMatchKnownHashOnly() {
        List<PqQueryRef> refs = List.of(new PqQueryRef("execution", "abc123", "query"));

        assertTrue(policy.isKnownHash("abc123", refs));
        assertFalse(policy.isKnownHash("zzz", refs));
    }
}
