package com.agenticsystem.domain.fairness;

import java.util.Map;
import java.util.Optional;

public final class WeightedRoundRobinSelector {
    private WeightedRoundRobinSelector() {
    }

    public static <T> Optional<T> selectNext(Map<T, Integer> weights, Map<T, Long> servedCounts) {
        if (weights == null || weights.isEmpty()) {
            return Optional.empty();
        }

        T bestKey = null;
        double bestScore = Double.MAX_VALUE;
        for (Map.Entry<T, Integer> entry : weights.entrySet()) {
            int weight = Math.max(entry.getValue(), 1);
            long served = Math.max(servedCounts.getOrDefault(entry.getKey(), 0L), 0L);
            double score = (double) served / weight;
            if (bestKey == null || score < bestScore) {
                bestKey = entry.getKey();
                bestScore = score;
            }
        }
        return Optional.ofNullable(bestKey);
    }
}
