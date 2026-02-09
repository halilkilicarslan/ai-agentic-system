package com.agenticsystem.domain.pq;

import java.time.Instant;
import java.util.List;

public record PqManifest(
        long buildId,
        String schemaVersion,
        Instant generatedAt,
        String signature,
        String kid,
        List<PqQueryRef> queries
) {
}
