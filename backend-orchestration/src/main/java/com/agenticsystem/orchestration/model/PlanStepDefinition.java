package com.agenticsystem.orchestration.model;

import java.util.UUID;

public record PlanStepDefinition(
        UUID id,
        Role role,
        UUID agentId,
        String stepType,
        UUID policyProfileId,
        UUID budgetProfileId
) {
}
