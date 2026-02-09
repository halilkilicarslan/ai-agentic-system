package com.agenticsystem.app.model;

import java.time.Instant;

public record ProviderHealthView(
        String provider,
        ProviderStatus status,
        Instant updatedAt
) {
}
