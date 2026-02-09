package com.agenticsystem.app.model;

import java.util.UUID;

public record BudgetStatusView(
        UUID orgId,
        String mode,
        int maxConcurrentExecutions,
        int maxReservationRps,
        int activeReservations
) {
}
