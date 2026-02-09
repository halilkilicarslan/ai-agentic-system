package com.agenticsystem.app.graphql.input;

import java.util.UUID;

public record ApproveTaskInput(
        UUID taskId,
        boolean approved,
        String reason
) {
}
