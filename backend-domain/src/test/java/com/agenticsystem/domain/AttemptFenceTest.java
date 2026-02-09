package com.agenticsystem.domain;

import com.agenticsystem.domain.execution.AttemptFence;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttemptFenceTest {

    @Test
    void shouldAcceptStrictlyMonotonicFenceValues() {
        AttemptFence fence = new AttemptFence();

        assertTrue(fence.accept(1));
        assertFalse(fence.accept(1));
        assertFalse(fence.accept(0));
        assertFalse(fence.accept(-3));
        assertTrue(fence.accept(2));
        assertEquals(2, fence.latest());
    }
}
