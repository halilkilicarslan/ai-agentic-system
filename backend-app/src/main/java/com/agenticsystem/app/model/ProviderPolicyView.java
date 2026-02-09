package com.agenticsystem.app.model;

import java.time.Instant;

public record ProviderPolicyView(
        String provider,
        boolean allowed,
        ProviderStatus status,
        Instant updatedAt
) {
}
