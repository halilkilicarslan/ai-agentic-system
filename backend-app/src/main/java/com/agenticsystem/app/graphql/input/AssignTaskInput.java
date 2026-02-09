package com.agenticsystem.app.graphql.input;

import java.util.UUID;

public record AssignTaskInput(
        UUID taskId,
        UUID agentId
) {
}
