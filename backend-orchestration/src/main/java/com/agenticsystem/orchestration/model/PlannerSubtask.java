package com.agenticsystem.orchestration.model;

import java.util.List;

public record PlannerSubtask(
        String title,
        Role role,
        List<String> filesHint,
        List<String> toolsNeeded,
        RiskLevel risk,
        long estimatedTokens
) {
}
