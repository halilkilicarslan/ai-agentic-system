package com.agenticsystem.domain;

import com.agenticsystem.domain.fairness.WeightedRoundRobinSelector;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeightedRoundRobinSelectorTest {

    @Test
    void shouldPickLeastServedRelativeToWeight() {
        Map<String, Integer> weights = Map.of("org-a", 1, "org-b", 2);
        Map<String, Long> served = Map.of("org-a", 10L, "org-b", 10L);

        Optional<String> selected = WeightedRoundRobinSelector.selectNext(weights, served);

        assertTrue(selected.isPresent());
        assertEquals("org-b", selected.get());
    }

    @Test
    void shouldReturnEmptyWhenNoWeightsPresent() {
        Optional<String> selected = WeightedRoundRobinSelector.selectNext(Map.of(), Map.of());
        assertTrue(selected.isEmpty());
    }
}
