package com.agenticsystem.app.service;

import com.agenticsystem.adapters.execution.ExecutionAttemptRecord;
import com.agenticsystem.adapters.execution.ExecutionPageResult;
import com.agenticsystem.adapters.execution.ExecutionRecord;
import com.agenticsystem.adapters.execution.ExecutionStore;
import com.agenticsystem.app.graphql.input.PageInput;
import com.agenticsystem.app.graphql.input.SubmitExecutionInput;
import com.agenticsystem.app.model.ExecutionAttemptView;
import com.agenticsystem.app.model.ExecutionFilter;
import com.agenticsystem.app.model.ExecutionView;
import com.agenticsystem.app.model.ExecutionsPageView;
import com.agenticsystem.app.model.PageInfoView;
import com.agenticsystem.domain.execution.ExecutionState;
import com.agenticsystem.domain.execution.ExecutionStateMachine;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ExecutionService {
    private static final String ACTOR_GRAPHQL = "graphql";

    private final ExecutionIntentPublisher executionIntentPublisher;
    private final ObjectProvider<ExecutionStore> executionStoreProvider;
    private final Map<UUID, ExecutionView> executions = new ConcurrentHashMap<>();
    private final Map<UUID, List<ExecutionAttemptView>> attempts = new ConcurrentHashMap<>();

    public ExecutionService(
            ExecutionIntentPublisher executionIntentPublisher,
            ObjectProvider<ExecutionStore> executionStoreProvider
    ) {
        this.executionIntentPublisher = executionIntentPublisher;
        this.executionStoreProvider = executionStoreProvider;
    }

    public ExecutionView submit(SubmitExecutionInput input) {
        UUID executionId = UUID.randomUUID();
        Instant now = Instant.now();

        ExecutionView created = new ExecutionView(
                executionId,
                input.orgId(),
                input.projectId(),
                ExecutionState.CREATED,
                1L,
                now,
                now
        );

        ExecutionView queued = transition(created, ExecutionState.QUEUED);
        ExecutionStore store = executionStoreProvider.getIfAvailable();
        if (store != null) {
            store.createQueuedExecution(executionId, input.orgId(), input.projectId(), queued.attemptFence(), ACTOR_GRAPHQL);
            queued = requireExecution(executionId);
        } else {
            executions.put(executionId, queued);
            attempts.put(executionId, List.of(new ExecutionAttemptView(
                    UUID.randomUUID(),
                    executionId,
                    1,
                    1,
                    ExecutionState.QUEUED,
                    now
            )));
        }

        executionIntentPublisher.publishIntent(executionId, 1L, input.orgId(), input.projectId(), input.taskType());

        return queued;
    }

    public ExecutionView cancel(UUID executionId) {
        ExecutionView current = requireExecution(executionId);
        ExecutionView canceled = transition(current, ExecutionState.CANCELED);
        return persistTransition(executionId, canceled, "cancel_execution");
    }

    public ExecutionView applyLegalHold(UUID executionId, String reason) {
        ExecutionView current = requireExecution(executionId);
        if (!ExecutionStateMachine.canTransition(current.state(), ExecutionState.HOLD_PENDING)) {
            return current;
        }
        ExecutionView holdPending = transition(current, ExecutionState.HOLD_PENDING);
        ExecutionStore store = executionStoreProvider.getIfAvailable();
        if (store != null) {
            String holdReason = reason == null || reason.isBlank() ? "unspecified" : reason;
            store.upsertLegalHold(executionId, holdReason, ACTOR_GRAPHQL);
        }
        return persistTransition(executionId, holdPending, "apply_legal_hold");
    }

    public ExecutionView releaseLegalHold(UUID executionId) {
        ExecutionView current = requireExecution(executionId);
        if (current.state() == ExecutionState.HOLD_PENDING) {
            ExecutionView updated = transition(current, ExecutionState.PRESERVED);
            ExecutionStore store = executionStoreProvider.getIfAvailable();
            if (store != null) {
                store.markLegalHoldReleased(executionId);
            }
            return persistTransition(executionId, updated, "release_legal_hold");
        }
        if (current.state() == ExecutionState.PRESERVED) {
            ExecutionStore store = executionStoreProvider.getIfAvailable();
            if (store != null && !store.canCleanupExecution(executionId)) {
                throw new IllegalStateException("Cleanup blocked by active legal hold for execution " + executionId);
            }
            ExecutionView updated = transition(current, ExecutionState.CLEANED);
            return persistTransition(executionId, updated, "cleanup_eligible");
        }
        return current;
    }

    public ExecutionView findById(UUID executionId) {
        ExecutionStore store = executionStoreProvider.getIfAvailable();
        if (store != null) {
            ExecutionRecord record = store.findById(executionId);
            return record == null ? null : toView(record);
        }
        return executions.get(executionId);
    }

    public List<ExecutionAttemptView> attempts(UUID executionId) {
        ExecutionStore store = executionStoreProvider.getIfAvailable();
        if (store != null) {
            return store.listAttempts(executionId).stream().map(this::toView).toList();
        }
        return attempts.getOrDefault(executionId, List.of());
    }

    public ExecutionsPageView list(ExecutionFilter filter, PageInput page) {
        int safePage = page == null ? 0 : Math.max(page.page(), 0);
        int safeSize = page == null ? 20 : Math.max(page.size(), 1);
        ExecutionStore store = executionStoreProvider.getIfAvailable();
        if (store != null) {
            UUID orgId = filter == null ? null : filter.orgId();
            UUID projectId = filter == null ? null : filter.projectId();
            List<ExecutionState> states = filter == null ? null : filter.states();
            ExecutionPageResult result = store.list(orgId, projectId, states, safePage, safeSize);
            return new ExecutionsPageView(
                    result.items().stream().map(this::toView).toList(),
                    new PageInfoView(safePage, safeSize, result.total())
            );
        }

        List<ExecutionView> all = new ArrayList<>(executions.values());
        all.sort(Comparator.comparing(ExecutionView::createdAt).reversed());

        List<ExecutionView> filtered = all.stream().filter(exec -> {
            if (filter == null) {
                return true;
            }
            if (filter.orgId() != null && !filter.orgId().equals(exec.orgId())) {
                return false;
            }
            if (filter.projectId() != null && !filter.projectId().equals(exec.projectId())) {
                return false;
            }
            return filter.states() == null || filter.states().isEmpty() || filter.states().contains(exec.state());
        }).toList();

        int from = Math.min(filtered.size(), safePage * safeSize);
        int to = Math.min(filtered.size(), from + safeSize);

        return new ExecutionsPageView(
                filtered.subList(from, to),
                new PageInfoView(safePage, safeSize, filtered.size())
        );
    }

    private ExecutionView requireExecution(UUID executionId) {
        ExecutionView view = findById(executionId);
        if (view == null) {
            throw new IllegalArgumentException("Execution not found: " + executionId);
        }
        return view;
    }

    private ExecutionView persistTransition(UUID executionId, ExecutionView candidate, String reason) {
        ExecutionStore store = executionStoreProvider.getIfAvailable();
        if (store != null) {
            return toView(store.updateState(executionId, candidate.state(), reason, ACTOR_GRAPHQL));
        }
        executions.put(executionId, candidate);
        return candidate;
    }

    private ExecutionView transition(ExecutionView current, ExecutionState next) {
        ExecutionStateMachine.requireTransition(current.state(), next);
        return new ExecutionView(
                current.id(),
                current.orgId(),
                current.projectId(),
                next,
                current.attemptFence(),
                current.createdAt(),
                Instant.now()
        );
    }

    private ExecutionView toView(ExecutionRecord record) {
        return new ExecutionView(
                record.id(),
                record.orgId(),
                record.projectId(),
                record.state(),
                record.attemptFence(),
                record.createdAt(),
                record.updatedAt()
        );
    }

    private ExecutionAttemptView toView(ExecutionAttemptRecord record) {
        return new ExecutionAttemptView(
                record.id(),
                record.executionId(),
                record.attemptNo(),
                record.attemptFence(),
                record.state(),
                record.createdAt()
        );
    }
}
