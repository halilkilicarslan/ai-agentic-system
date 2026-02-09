package com.agenticsystem.policy;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record EffectivePolicyBinding(
        UUID effectivePolicyProfileId,
        UUID effectiveBudgetProfileId,
        UUID effectiveModelProfileId,
        Set<String> allowedTools,
        long stepTokenBudget,
        List<UUID> reasonChain
) {
}
