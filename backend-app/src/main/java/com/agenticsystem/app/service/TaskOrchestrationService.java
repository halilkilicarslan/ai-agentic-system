package com.agenticsystem.app.service;

import com.agenticsystem.adapters.policybinding.PolicyBindingAuditStore;
import com.agenticsystem.adapters.task.ApprovalStore;
import com.agenticsystem.adapters.task.ExecutionEventRecord;
import com.agenticsystem.adapters.task.ExecutionPlanRecord;
import com.agenticsystem.adapters.task.ExecutionPlanStore;
import com.agenticsystem.adapters.task.PlanStepRecord;
import com.agenticsystem.adapters.task.TaskEventRecord;
import com.agenticsystem.adapters.task.TaskEventStore;
import com.agenticsystem.adapters.task.TaskRecord;
import com.agenticsystem.adapters.task.TaskStore;
import com.agenticsystem.app.graphql.input.ApproveTaskInput;
import com.agenticsystem.app.graphql.input.AssignTaskInput;
import com.agenticsystem.app.graphql.input.CreateTaskInput;
import com.agenticsystem.app.graphql.input.TaskFilterInput;
import com.agenticsystem.app.model.AgentView;
import com.agenticsystem.app.model.ExecutionEventView;
import com.agenticsystem.app.model.ExecutionPlanView;
import com.agenticsystem.app.model.PlanStepView;
import com.agenticsystem.app.model.TaskEventView;
import com.agenticsystem.app.model.TaskView;
import com.agenticsystem.app.model.TeamRoleBindingView;
import com.agenticsystem.orchestration.model.ExecutionPlanDefinition;
import com.agenticsystem.orchestration.model.PlanStepDefinition;
import com.agenticsystem.orchestration.model.RiskLevel;
import com.agenticsystem.orchestration.model.Role;
import com.agenticsystem.orchestration.model.TaskDefinition;
import com.agenticsystem.orchestration.model.TaskMode;
import com.agenticsystem.orchestration.model.TaskStatus;
import com.agenticsystem.orchestration.model.TeamRoleBindingDefinition;
import com.agenticsystem.orchestration.routing.PlannerOutputValidator;
import com.agenticsystem.orchestration.routing.RoutingRuleEngine;
import com.agenticsystem.policy.ApprovalGateDecision;
import com.agenticsystem.policy.ApprovalGateEngine;
import com.agenticsystem.policy.EffectivePolicyBinding;
import com.agenticsystem.policy.PolicyBindingEngine;
import com.agenticsystem.policy.ToolSafetyClassifier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TaskOrchestrationService {
    private final ObjectProvider<TaskStore> taskStoreProvider;
    private final ObjectProvider<ExecutionPlanStore> planStoreProvider;
    private final ObjectProvider<ApprovalStore> approvalStoreProvider;
    private final ObjectProvider<TaskEventStore> taskEventStoreProvider;
    private final ObjectProvider<PolicyBindingAuditStore> policyBindingAuditStoreProvider;
    private final TeamAgentService teamAgentService;
    private final TaskEventStreamService eventStreamService;

    private final RoutingRuleEngine routingRuleEngine = new RoutingRuleEngine();
    private final PlannerOutputValidator plannerOutputValidator = new PlannerOutputValidator();
    private final PolicyBindingEngine policyBindingEngine = new PolicyBindingEngine();
    private final ApprovalGateEngine approvalGateEngine = new ApprovalGateEngine();
    private final ToolSafetyClassifier toolSafetyClassifier = new ToolSafetyClassifier();

    private final Map<UUID, TaskView> tasks = new ConcurrentHashMap<>();
    private final Map<UUID, ExecutionPlanView> plans = new ConcurrentHashMap<>();

    public TaskOrchestrationService(
            ObjectProvider<TaskStore> taskStoreProvider,
            ObjectProvider<ExecutionPlanStore> planStoreProvider,
            ObjectProvider<ApprovalStore> approvalStoreProvider,
            ObjectProvider<TaskEventStore> taskEventStoreProvider,
            ObjectProvider<PolicyBindingAuditStore> policyBindingAuditStoreProvider,
            TeamAgentService teamAgentService,
            TaskEventStreamService eventStreamService
    ) {
        this.taskStoreProvider = taskStoreProvider;
        this.planStoreProvider = planStoreProvider;
        this.approvalStoreProvider = approvalStoreProvider;
        this.taskEventStoreProvider = taskEventStoreProvider;
        this.policyBindingAuditStoreProvider = policyBindingAuditStoreProvider;
        this.teamAgentService = teamAgentService;
        this.eventStreamService = eventStreamService;
    }

    public TaskView createTask(CreateTaskInput input, String actor) {
        teamAgentService.requireTeam(input.teamId());

        TaskStore store = taskStoreProvider.getIfAvailable();
        TaskView task;
        if (store != null) {
            task = toView(store.create(
                    input.orgId(),
                    input.projectId(),
                    input.teamId(),
                    input.title(),
                    input.description(),
                    input.mode(),
                    input.riskLevel(),
                    input.requiresApproval() != null && input.requiresApproval(),
                    actor
            ));
        } else {
            Instant now = Instant.now();
            task = new TaskView(
                    UUID.randomUUID(),
                    input.orgId(),
                    input.projectId(),
                    input.teamId(),
                    input.title(),
                    input.description(),
                    input.mode(),
                    TaskStatus.NEW,
                    input.riskLevel(),
                    input.requiresApproval() != null && input.requiresApproval(),
                    null,
                    actor,
                    now,
                    now
            );
            tasks.put(task.id(), task);
        }

        emitTaskEvent(task.orgId(), task.id(), "TASK_CREATED", task.status(), Map.of(
                "title", task.title(),
                "mode", task.mode().name(),
                "riskLevel", task.riskLevel().name()
        ));
        return task;
    }

    public TaskView assignTask(AssignTaskInput input, String actor) {
        AgentView agent = teamAgentService.requireAgent(input.agentId());
        TaskView task = requireTask(input.taskId());
        if (!task.orgId().equals(agent.orgId())) {
            throw new IllegalArgumentException("Agent and task org mismatch");
        }

        TaskStore store = taskStoreProvider.getIfAvailable();
        TaskView assigned;
        if (store != null) {
            assigned = toView(store.assignAgent(task.id(), agent.id(), actor));
        } else {
            assigned = new TaskView(
                    task.id(),
                    task.orgId(),
                    task.projectId(),
                    task.teamId(),
                    task.title(),
                    task.description(),
                    task.mode(),
                    task.status(),
                    task.riskLevel(),
                    task.requiresApproval(),
                    agent.id(),
                    task.createdBy(),
                    task.createdAt(),
                    Instant.now()
            );
            tasks.put(assigned.id(), assigned);
        }

        emitTaskEvent(assigned.orgId(), assigned.id(), "TASK_ASSIGNED", assigned.status(), Map.of(
                "agentId", assigned.assigneeAgentId()
        ));
        return assigned;
    }

    public TaskView runTask(UUID taskId, String actor) {
        TaskView task = requireTask(taskId);
        TaskView planning = transition(task.id(), TaskStatus.PLANNING, actor);

        TaskDefinition taskDefinition = new TaskDefinition(
                planning.id(),
                planning.orgId(),
                planning.projectId(),
                planning.teamId(),
                planning.title(),
                planning.description(),
                planning.mode(),
                planning.riskLevel(),
                planning.status(),
                deriveLabels(planning),
                deriveRepoHints(planning),
                planning.requiresApproval(),
                planning.createdAt(),
                planning.updatedAt()
        );

        List<TeamRoleBindingDefinition> bindings = toBindingDefinitions(teamAgentService.roleBindings(planning.teamId()));
        ExecutionPlanDefinition generatedPlan = routingRuleEngine.generatePlan(taskDefinition, bindings, true);
        List<PlanStepRecord> steps = toPlanSteps(generatedPlan.steps());

        Set<Role> allowedRoles = new HashSet<>();
        allowedRoles.add(Role.TEAM_LEAD);
        allowedRoles.add(Role.BACKEND_DEV);
        allowedRoles.add(Role.FRONTEND_DEV);
        allowedRoles.add(Role.QA);
        allowedRoles.add(Role.SECURITY);
        allowedRoles.add(Role.RELEASE_MANAGER);

        plannerOutputValidator.validate(
                generatedPlan.steps().stream().map(step ->
                        new com.agenticsystem.orchestration.model.PlannerSubtask(
                                step.stepType(),
                                step.role(),
                                List.of("/backend"),
                                List.of("read.fs", "test.run"),
                                planning.riskLevel(),
                                150L
                        )
                ).toList(),
                12,
                allowedRoles,
                Set.of("read.fs", "search.code", "test.run", "git.write", "deploy.run"),
                10_000
        );

        EffectivePolicyBinding binding = policyBindingEngine.bind(
                new com.agenticsystem.policy.PolicyBindingInput(
                        List.of(
                                new com.agenticsystem.policy.PolicyLayer(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                                        Set.of("read.fs", "search.code", "test.run", "git.write"), 12_000),
                                new com.agenticsystem.policy.PolicyLayer(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                                        Set.of("read.fs", "search.code", "test.run"), 8_000)
                        ),
                        Set.of("read.fs", "test.run"),
                        6_000L
                )
        );

        PolicyBindingAuditStore policyAuditStore = policyBindingAuditStoreProvider.getIfAvailable();
        if (policyAuditStore != null) {
            int stepNo = 1;
            for (PlanStepRecord ignored : steps) {
                policyAuditStore.append(
                        planning.orgId(),
                        planning.id(),
                        stepNo,
                        String.valueOf(binding.effectiveModelProfileId()),
                        binding.stepTokenBudget(),
                        new ArrayList<>(binding.allowedTools())
                );
                stepNo++;
            }
        }

        ExecutionPlanView persistedPlan = persistPlan(planning.orgId(), planning.id(), generatedPlan.planVersion(), planning.mode(), steps);
        boolean approvalNeeded = isApprovalNeeded(planning, binding);

        TaskStatus nextStatus = approvalNeeded ? TaskStatus.WAITING_APPROVAL : TaskStatus.IN_PROGRESS;
        TaskView transitioned = transition(planning.id(), nextStatus, actor);

        if (!approvalNeeded) {
            transitioned = transition(transitioned.id(), TaskStatus.DONE, actor);
        }

        emitTaskEvent(transitioned.orgId(), transitioned.id(), "TASK_RUN", transitioned.status(), Map.of(
                "planId", persistedPlan.id(),
                "planVersion", persistedPlan.planVersion(),
                "approvalRequired", approvalNeeded
        ));
        emitExecutionEvent(transitioned.orgId(), transitioned.id(), "TASK_EXECUTION_SIGNAL", Map.of(
                "taskId", transitioned.id(),
                "status", transitioned.status().name()
        ));

        return transitioned;
    }

    public TaskView approveTask(ApproveTaskInput input, String actor) {
        TaskView task = requireTask(input.taskId());
        ApprovalStore approvalStore = approvalStoreProvider.getIfAvailable();
        if (approvalStore != null) {
            approvalStore.recordDecision(task.orgId(), task.id(), input.approved(), actor, input.reason());
        }

        TaskView next;
        if (input.approved()) {
            next = transition(task.id(), TaskStatus.QA_SECURITY, actor);
            next = transition(next.id(), TaskStatus.DONE, actor);
        } else {
            next = transition(task.id(), TaskStatus.FAILED, actor);
        }

        emitTaskEvent(next.orgId(), next.id(), "TASK_APPROVAL_RECORDED", next.status(), Map.of(
                "approved", input.approved(),
                "reason", input.reason() == null ? "" : input.reason(),
                "reviewer", actor
        ));
        emitExecutionEvent(next.orgId(), next.id(), "TASK_APPROVAL_SIGNAL", Map.of(
                "taskId", next.id(),
                "status", next.status().name(),
                "approved", input.approved()
        ));
        return next;
    }

    public List<TaskView> tasks(TaskFilterInput filter) {
        TaskStore store = taskStoreProvider.getIfAvailable();
        if (store != null) {
            UUID orgId = filter == null ? null : filter.orgId();
            if (orgId == null) {
                return List.of();
            }
            return store.list(orgId, filter.teamId(), filter.statuses()).stream().map(this::toView).toList();
        }

        return tasks.values().stream()
                .filter(task -> filter == null || filter.orgId() == null || filter.orgId().equals(task.orgId()))
                .filter(task -> filter == null || filter.teamId() == null || filter.teamId().equals(task.teamId()))
                .filter(task -> filter == null || filter.statuses() == null || filter.statuses().isEmpty() || filter.statuses().contains(task.status()))
                .sorted(Comparator.comparing(TaskView::createdAt).reversed())
                .toList();
    }

    public TaskView task(UUID id) {
        return requireTask(id);
    }

    public ExecutionPlanView executionPlan(UUID taskId) {
        ExecutionPlanStore store = planStoreProvider.getIfAvailable();
        if (store != null) {
            ExecutionPlanRecord record = store.findByTaskId(taskId);
            return record == null ? null : toView(record);
        }
        return plans.get(taskId);
    }

    public List<TaskEventView> taskEventHistory(UUID taskId) {
        TaskEventStore store = taskEventStoreProvider.getIfAvailable();
        if (store == null) {
            return List.of();
        }
        return store.listTaskEvents(taskId).stream().map(this::toView).toList();
    }

    public List<ExecutionEventView> executionEventHistory(UUID executionId) {
        TaskEventStore store = taskEventStoreProvider.getIfAvailable();
        if (store == null) {
            return List.of();
        }
        return store.listExecutionEvents(executionId).stream().map(this::toView).toList();
    }

    private TaskView requireTask(UUID taskId) {
        TaskStore store = taskStoreProvider.getIfAvailable();
        if (store != null) {
            TaskRecord record = store.find(taskId);
            if (record == null) {
                throw new IllegalArgumentException("Task not found: " + taskId);
            }
            return toView(record);
        }

        TaskView view = tasks.get(taskId);
        if (view == null) {
            throw new IllegalArgumentException("Task not found: " + taskId);
        }
        return view;
    }

    private TaskView transition(UUID taskId, TaskStatus status, String actor) {
        TaskStore store = taskStoreProvider.getIfAvailable();
        TaskView next;
        if (store != null) {
            next = toView(store.updateStatus(taskId, status, actor));
        } else {
            TaskView current = requireTask(taskId);
            next = new TaskView(
                    current.id(),
                    current.orgId(),
                    current.projectId(),
                    current.teamId(),
                    current.title(),
                    current.description(),
                    current.mode(),
                    status,
                    current.riskLevel(),
                    current.requiresApproval(),
                    current.assigneeAgentId(),
                    current.createdBy(),
                    current.createdAt(),
                    Instant.now()
            );
            tasks.put(next.id(), next);
        }

        emitTaskEvent(next.orgId(), next.id(), "TASK_STATUS_CHANGED", status, Map.of("status", status.name()));
        return next;
    }

    private void emitTaskEvent(UUID orgId, UUID taskId, String type, TaskStatus status, Map<String, Object> payload) {
        TaskEventStore store = taskEventStoreProvider.getIfAvailable();
        TaskEventView event;
        if (store != null) {
            TaskEventRecord record = store.appendTaskEvent(orgId, taskId, type, status, payload);
            event = toView(record);
        } else {
            event = new TaskEventView(UUID.randomUUID(), taskId, type, status, payload, Instant.now());
        }
        eventStreamService.publishTaskEvent(event);
    }

    private void emitExecutionEvent(UUID orgId, UUID executionId, String type, Map<String, Object> payload) {
        TaskEventStore store = taskEventStoreProvider.getIfAvailable();
        ExecutionEventView event;
        if (store != null) {
            ExecutionEventRecord record = store.appendExecutionEvent(orgId, executionId, type, payload);
            event = toView(record);
        } else {
            event = new ExecutionEventView(UUID.randomUUID(), executionId, type, payload, Instant.now());
        }
        eventStreamService.publishExecutionEvent(event);
    }

    private ExecutionPlanView persistPlan(UUID orgId, UUID taskId, String planVersionHash, TaskMode mode, List<PlanStepRecord> steps) {
        long planVersion = Math.abs((long) planVersionHash.hashCode());
        ExecutionPlanStore store = planStoreProvider.getIfAvailable();
        if (store != null) {
            return toView(store.upsertPlan(orgId, taskId, planVersion, mode, steps));
        }

        ExecutionPlanView view = new ExecutionPlanView(
                UUID.randomUUID(),
                taskId,
                planVersion,
                mode,
                Instant.now(),
                steps.stream().map(this::toView).toList()
        );
        plans.put(taskId, view);
        return view;
    }

    private boolean isApprovalNeeded(TaskView task, EffectivePolicyBinding binding) {
        Set<com.agenticsystem.policy.ToolSafety> safety = toolSafetyClassifier.classify(binding.allowedTools());
        ApprovalGateDecision decision = approvalGateEngine.evaluate(
                task.riskLevel(),
                safety,
                false,
                false
        );
        return task.requiresApproval() || decision.required();
    }

    private List<String> deriveLabels(TaskView task) {
        List<String> labels = new ArrayList<>();
        String title = task.title().toLowerCase();
        if (title.contains("security")) {
            labels.add("security");
        }
        if (title.contains("qa")) {
            labels.add("qa");
        }
        if (task.riskLevel() == RiskLevel.HIGH) {
            labels.add("high-risk");
        }
        return labels;
    }

    private List<String> deriveRepoHints(TaskView task) {
        String description = task.description() == null ? "" : task.description().toLowerCase();
        List<String> hints = new ArrayList<>();
        if (description.contains("frontend")) {
            hints.add("/frontend");
        }
        if (description.contains("backend")) {
            hints.add("/backend");
        }
        if (hints.isEmpty()) {
            hints.add("/backend");
        }
        return hints;
    }

    private List<PlanStepRecord> toPlanSteps(List<PlanStepDefinition> definitions) {
        List<PlanStepRecord> records = new ArrayList<>();
        int stepNo = 1;
        for (PlanStepDefinition definition : definitions) {
            records.add(new PlanStepRecord(
                    definition.id(),
                    stepNo,
                    definition.stepType(),
                    definition.role(),
                    definition.agentId(),
                    TaskStatus.PLANNING,
                    Map.of("policyProfileId", definition.policyProfileId(), "budgetProfileId", definition.budgetProfileId()),
                    Instant.now()
            ));
            stepNo++;
        }
        return records;
    }

    private List<TeamRoleBindingDefinition> toBindingDefinitions(List<TeamRoleBindingView> bindings) {
        List<TeamRoleBindingDefinition> definitions = new ArrayList<>();
        for (TeamRoleBindingView binding : bindings) {
            if (binding.primaryAgentId() != null) {
                definitions.add(new TeamRoleBindingDefinition(
                        UUID.randomUUID(),
                        binding.teamId(),
                        binding.role(),
                        binding.primaryAgentId(),
                        0,
                        true,
                        Map.of(),
                        binding.updatedAt()
                ));
            }
            if (binding.secondaryAgentId() != null) {
                definitions.add(new TeamRoleBindingDefinition(
                        UUID.randomUUID(),
                        binding.teamId(),
                        binding.role(),
                        binding.secondaryAgentId(),
                        1,
                        false,
                        Map.of(),
                        binding.updatedAt()
                ));
            }
        }
        return definitions;
    }

    private TaskView toView(TaskRecord record) {
        return new TaskView(
                record.id(),
                record.orgId(),
                record.projectId(),
                record.teamId(),
                record.title(),
                record.description(),
                record.mode(),
                record.status(),
                record.riskLevel(),
                record.requiresApproval(),
                record.assigneeAgentId(),
                record.createdBy(),
                record.createdAt(),
                record.updatedAt()
        );
    }

    private ExecutionPlanView toView(ExecutionPlanRecord record) {
        return new ExecutionPlanView(
                record.id(),
                record.taskId(),
                record.planVersion(),
                record.routingMode(),
                record.createdAt(),
                record.steps().stream().map(this::toView).toList()
        );
    }

    private PlanStepView toView(PlanStepRecord record) {
        return new PlanStepView(
                record.id(),
                record.stepNo(),
                record.title(),
                record.role(),
                record.assignedAgentId(),
                record.status(),
                record.metadata()
        );
    }

    private TaskEventView toView(TaskEventRecord record) {
        return new TaskEventView(
                record.id(),
                record.taskId(),
                record.eventType(),
                record.status(),
                record.payload(),
                record.createdAt()
        );
    }

    private ExecutionEventView toView(ExecutionEventRecord record) {
        return new ExecutionEventView(
                record.id(),
                record.executionId(),
                record.eventType(),
                record.payload(),
                record.createdAt()
        );
    }
}
