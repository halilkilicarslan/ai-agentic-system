package com.agenticsystem.adapters.pq;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public record PqRegistrySnapshot(
        UUID activeSetId,
        long activeBuildId,
        Instant graceUntil,
        Set<String> activeHashes,
        Set<String> graceHashes
) {
    public boolean graceEnabled(Instant now) {
        return graceUntil != null && graceUntil.isAfter(now);
    }

    public Set<String> allowedHashes(Instant now) {
        Set<String> allowed = new HashSet<>(activeHashes == null ? Set.of() : activeHashes);
        if (graceEnabled(now) && graceHashes != null) {
            allowed.addAll(graceHashes);
        }
        return allowed;
    }
}
