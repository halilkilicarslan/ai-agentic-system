package com.agenticsystem.policy;

import java.util.Set;
import java.util.UUID;

public record PolicyLayer(
        UUID policyProfileId,
        UUID budgetProfileId,
        UUID modelProfileId,
        Set<String> allowedTools,
        long stepTokenBudget
) {
}
