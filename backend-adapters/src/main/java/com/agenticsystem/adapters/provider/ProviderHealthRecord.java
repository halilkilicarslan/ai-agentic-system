package com.agenticsystem.adapters.provider;

import java.time.Instant;

public record ProviderHealthRecord(
        String provider,
        String status,
        String reason,
        Instant updatedAt
) {
}
