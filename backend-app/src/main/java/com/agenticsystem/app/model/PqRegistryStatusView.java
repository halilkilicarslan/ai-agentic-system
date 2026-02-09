package com.agenticsystem.app.model;

import java.time.Instant;
import java.util.UUID;

public record PqRegistryStatusView(
        UUID activeSetId,
        Long activeBuildId,
        boolean graceEnabled,
        Instant graceUntil
) {
}
