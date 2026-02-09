package com.agenticsystem.app;

import com.agenticsystem.adapters.execution.ExecutionAttemptRecord;
import com.agenticsystem.adapters.execution.ExecutionPageResult;
import com.agenticsystem.adapters.execution.ExecutionRecord;
import com.agenticsystem.adapters.execution.ExecutionStore;
import com.agenticsystem.app.graphql.input.PageInput;
import com.agenticsystem.app.graphql.input.SubmitExecutionInput;
import com.agenticsystem.app.model.ExecutionView;
import com.agenticsystem.app.model.ExecutionsPageView;
import com.agenticsystem.app.service.ExecutionIntentPublisher;
import com.agenticsystem.app.service.ExecutionService;
import com.agenticsystem.domain.execution.ExecutionState;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ExecutionServiceTest {

    @Test
    void shouldPersistSubmitToStoreWhenAvailable() {
        UUID orgId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        FakeExecutionIntentPublisher intentPublisher = new FakeExecutionIntentPublisher();
        FakeExecutionStore store = new FakeExecutionStore();

        ExecutionService service = new ExecutionService(intentPublisher, providerOf(store));
        ExecutionView view = service.submit(new SubmitExecutionInput(orgId, projectId, "plan", "{}"));

        assertNotNull(view.id());
        assertEquals(ExecutionState.QUEUED, view.state());
        assertEquals(view.id(), store.lastCreatedExecutionId);
        assertEquals(view.id(), intentPublisher.lastExecutionId);
        assertEquals(orgId, intentPublisher.lastOrgId);
        assertEquals(projectId, intentPublisher.lastProjectId);
        assertEquals("plan", intentPublisher.lastTaskType);
    }

    @Test
    void shouldPersistLegalHoldReasonWhenApplyingHold() {
        UUID executionId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        Instant now = Instant.now();

        FakeExecutionIntentPublisher intentPublisher = new FakeExecutionIntentPublisher();
        FakeExecutionStore store = new FakeExecutionStore();
        store.seed(new ExecutionRecord(executionId, orgId, projectId, ExecutionState.COMPLETED, 1L, now.minusSeconds(10), now.minusSeconds(5)));

        ExecutionService service = new ExecutionService(intentPublisher, providerOf(store));
        ExecutionView view = service.applyLegalHold(executionId, "forensics investigation");

        assertEquals(ExecutionState.HOLD_PENDING, view.state());
        assertEquals(executionId, store.lastLegalHoldExecutionId);
        assertEquals("forensics investigation", store.lastLegalHoldReason);
    }

    @Test
    void shouldMarkLegalHoldReleasedOnReleaseTransition() {
        UUID executionId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        Instant now = Instant.now();

        FakeExecutionIntentPublisher intentPublisher = new FakeExecutionIntentPublisher();
        FakeExecutionStore store = new FakeExecutionStore();
        store.seed(new ExecutionRecord(executionId, orgId, projectId, ExecutionState.HOLD_PENDING, 1L, now.minusSeconds(20), now.minusSeconds(10)));

        ExecutionService service = new ExecutionService(intentPublisher, providerOf(store));
        ExecutionView view = service.releaseLegalHold(executionId);

        assertEquals(ExecutionState.PRESERVED, view.state());
        assertEquals(executionId, store.lastReleasedLegalHoldExecutionId);
    }

    @Test
    void shouldUseStorePaginationWhenAvailable() {
        UUID orgId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        Instant now = Instant.now();

        FakeExecutionIntentPublisher intentPublisher = new FakeExecutionIntentPublisher();
        FakeExecutionStore store = new FakeExecutionStore();
        store.seed(new ExecutionRecord(UUID.randomUUID(), orgId, projectId, ExecutionState.QUEUED, 1L, now.minusSeconds(1), now.minusSeconds(1)));
        store.seed(new ExecutionRecord(UUID.randomUUID(), orgId, projectId, ExecutionState.RUNNING, 2L, now.minusSeconds(2), now.minusSeconds(2)));

        ExecutionService service = new ExecutionService(intentPublisher, providerOf(store));
        ExecutionsPageView page = service.list(null, new PageInput(0, 1));

        assertEquals(1, page.items().size());
        assertEquals(2, page.pageInfo().total());
    }

    private static <T> ObjectProvider<T> providerOf(T value) {
        return new ObjectProvider<>() {
            @Override
            public T getObject(Object... args) {
                return value;
            }

            @Override
            public T getIfAvailable() {
                return value;
            }

            @Override
            public T getIfUnique() {
                return value;
            }

            @Override
            public T getObject() {
                return value;
            }
        };
    }

    private static final class FakeExecutionIntentPublisher extends ExecutionIntentPublisher {
        private UUID lastExecutionId;
        private long lastAttemptFence;
        private UUID lastOrgId;
        private UUID lastProjectId;
        private String lastTaskType;

        private FakeExecutionIntentPublisher() {
            super();
        }

        @Override
        public void publishIntent(UUID executionId, long attemptFence, UUID orgId, UUID projectId, String taskType) {
            this.lastExecutionId = executionId;
            this.lastAttemptFence = attemptFence;
            this.lastOrgId = orgId;
            this.lastProjectId = projectId;
            this.lastTaskType = taskType;
        }
    }

    private static final class FakeExecutionStore implements ExecutionStore {
        private final Map<UUID, ExecutionRecord> executions = new HashMap<>();
        private final Map<UUID, List<ExecutionAttemptRecord>> attempts = new HashMap<>();
        private UUID lastCreatedExecutionId;
        private UUID lastLegalHoldExecutionId;
        private String lastLegalHoldReason;
        private UUID lastReleasedLegalHoldExecutionId;

        @Override
        public void createQueuedExecution(UUID executionId, UUID orgId, UUID projectId, long attemptFence, String actor) {
            Instant now = Instant.now();
            executions.put(executionId, new ExecutionRecord(
                    executionId,
                    orgId,
                    projectId,
                    ExecutionState.QUEUED,
                    attemptFence,
                    now,
                    now
            ));
            attempts.put(executionId, List.of(new ExecutionAttemptRecord(
                    UUID.randomUUID(),
                    executionId,
                    1,
                    attemptFence,
                    ExecutionState.QUEUED,
                    now
            )));
            lastCreatedExecutionId = executionId;
        }

        @Override
        public ExecutionRecord updateState(UUID executionId, ExecutionState nextState, String reason, String actor) {
            ExecutionRecord current = executions.get(executionId);
            if (current == null) {
                throw new IllegalArgumentException("Execution not found: " + executionId);
            }
            ExecutionRecord updated = new ExecutionRecord(
                    current.id(),
                    current.orgId(),
                    current.projectId(),
                    nextState,
                    current.attemptFence(),
                    current.createdAt(),
                    Instant.now()
            );
            executions.put(executionId, updated);
            return updated;
        }

        @Override
        public void upsertLegalHold(UUID executionId, String reason, String actor) {
            this.lastLegalHoldExecutionId = executionId;
            this.lastLegalHoldReason = reason;
        }

        @Override
        public void markLegalHoldReleased(UUID executionId) {
            this.lastReleasedLegalHoldExecutionId = executionId;
        }

        @Override
        public boolean canCleanupExecution(UUID executionId) {
            return true;
        }

        @Override
        public ExecutionRecord findById(UUID executionId) {
            return executions.get(executionId);
        }

        @Override
        public List<ExecutionAttemptRecord> listAttempts(UUID executionId) {
            return attempts.getOrDefault(executionId, List.of());
        }

        @Override
        public ExecutionPageResult list(UUID orgId, UUID projectId, List<ExecutionState> states, int page, int size) {
            List<ExecutionRecord> filtered = new ArrayList<>(executions.values()).stream()
                    .filter(record -> orgId == null || orgId.equals(record.orgId()))
                    .filter(record -> projectId == null || projectId.equals(record.projectId()))
                    .filter(record -> states == null || states.isEmpty() || states.contains(record.state()))
                    .sorted(Comparator.comparing(ExecutionRecord::createdAt).reversed())
                    .collect(Collectors.toList());

            int safePage = Math.max(page, 0);
            int safeSize = Math.max(size, 1);
            int from = Math.min(filtered.size(), safePage * safeSize);
            int to = Math.min(filtered.size(), from + safeSize);
            return new ExecutionPageResult(filtered.subList(from, to), filtered.size());
        }

        private void seed(ExecutionRecord record) {
            executions.put(record.id(), record);
            attempts.putIfAbsent(record.id(), List.of());
        }
    }
}
