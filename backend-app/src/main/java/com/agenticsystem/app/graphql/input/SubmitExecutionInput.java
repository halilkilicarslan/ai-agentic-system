package com.agenticsystem.app.graphql.input;

import java.util.UUID;

public record SubmitExecutionInput(
        UUID orgId,
        UUID projectId,
        String taskType,
        String payload
) {
}
