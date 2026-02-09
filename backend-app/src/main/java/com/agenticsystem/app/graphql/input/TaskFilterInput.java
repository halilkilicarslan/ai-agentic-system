package com.agenticsystem.app.graphql.input;

import com.agenticsystem.orchestration.model.TaskStatus;

import java.util.List;
import java.util.UUID;

public record TaskFilterInput(
        UUID orgId,
        UUID teamId,
        List<TaskStatus> statuses
) {
}
