package com.agenticsystem.app.graphql.input;

import java.util.UUID;

public record SwitchPqActiveSetInput(
        UUID activeSetId,
        long candidateBuildId,
        boolean rollbackAuthorized,
        Integer requestedGraceSeconds
) {
}
