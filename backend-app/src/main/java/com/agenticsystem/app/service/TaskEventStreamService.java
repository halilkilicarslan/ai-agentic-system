package com.agenticsystem.app.service;

import com.agenticsystem.app.model.ExecutionEventView;
import com.agenticsystem.app.model.TaskEventView;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.UUID;

@Service
public class TaskEventStreamService {
    private final Sinks.Many<TaskEventView> taskSink = Sinks.many().multicast().onBackpressureBuffer();
    private final Sinks.Many<ExecutionEventView> executionSink = Sinks.many().multicast().onBackpressureBuffer();

    public void publishTaskEvent(TaskEventView event) {
        taskSink.tryEmitNext(event);
    }

    public void publishExecutionEvent(ExecutionEventView event) {
        executionSink.tryEmitNext(event);
    }

    public Flux<TaskEventView> taskEvents(UUID taskId) {
        return taskSink.asFlux().filter(event -> taskId.equals(event.taskId()));
    }

    public Flux<ExecutionEventView> executionEvents(UUID executionId) {
        return executionSink.asFlux().filter(event -> executionId.equals(event.executionId()));
    }
}
