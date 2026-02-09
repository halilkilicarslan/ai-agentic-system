package com.agenticsystem.policy;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PolicyBindingEngineTest {

    @Test
    void shouldOnlyRestrictToolsAcrossLayers() {
        PolicyBindingEngine engine = new PolicyBindingEngine();

        PolicyLayer baseline = new PolicyLayer(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                Set.of("git.read", "git.write", "mvn.test"), 1000);
        PolicyLayer restricted = new PolicyLayer(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                Set.of("git.read", "mvn.test"), 700);

        EffectivePolicyBinding binding = engine.bind(new PolicyBindingInput(
                List.of(baseline, restricted),
                Set.of("git.read"),
                500L
        ));

        assertEquals(Set.of("git.read", "mvn.test"), binding.allowedTools());
        assertEquals(500L, binding.stepTokenBudget());
        assertEquals(2, binding.reasonChain().size());
    }

    @Test
    void shouldRejectRequestedToolOutsideEffectivePolicy() {
        PolicyBindingEngine engine = new PolicyBindingEngine();

        PolicyLayer baseline = new PolicyLayer(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                Set.of("git.read"), 1000);

        assertThrows(IllegalArgumentException.class, () -> engine.bind(new PolicyBindingInput(
                List.of(baseline),
                Set.of("git.write"),
                null
        )));
    }
}
