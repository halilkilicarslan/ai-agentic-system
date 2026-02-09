package com.agenticsystem.adapters.provider;

import java.time.Instant;

public record ProviderPolicyRecord(
        String provider,
        boolean allowed,
        String status,
        Instant updatedAt
) {
}
