package com.agenticsystem.app.graphql.input;

import java.time.Instant;
import java.util.List;

public record PublishPqManifestInput(
        String schemaVersion,
        long buildId,
        Instant generatedAt,
        String signature,
        String kid,
        List<PqQueryInput> queries
) {
}
