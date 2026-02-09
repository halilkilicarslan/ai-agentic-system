package com.agenticsystem.adapters.task;

import com.agenticsystem.orchestration.model.TaskStatus;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface TaskEventStore {
    TaskEventRecord appendTaskEvent(UUID orgId, UUID taskId, String eventType, TaskStatus status, Map<String, Object> payload);

    ExecutionEventRecord appendExecutionEvent(UUID orgId, UUID executionId, String eventType, Map<String, Object> payload);

    List<TaskEventRecord> listTaskEvents(UUID taskId);

    List<ExecutionEventRecord> listExecutionEvents(UUID executionId);
}
