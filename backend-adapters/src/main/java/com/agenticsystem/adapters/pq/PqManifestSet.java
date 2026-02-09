package com.agenticsystem.adapters.pq;

import java.util.Set;
import java.util.UUID;

public record PqManifestSet(
        UUID setId,
        long buildId,
        Set<String> hashes
) {
}
