package com.agenticsystem.orchestration.routing;

import com.agenticsystem.orchestration.model.ExecutionPlanDefinition;
import com.agenticsystem.orchestration.model.PlanStepDefinition;
import com.agenticsystem.orchestration.model.RiskLevel;
import com.agenticsystem.orchestration.model.Role;
import com.agenticsystem.orchestration.model.TaskDefinition;
import com.agenticsystem.orchestration.model.TaskMode;
import com.agenticsystem.orchestration.model.TeamRoleBindingDefinition;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class RoutingRuleEngine {

    public ExecutionPlanDefinition generatePlan(
            TaskDefinition task,
            List<TeamRoleBindingDefinition> bindings,
            boolean delegatedFallbackEnabled
    ) {
        Objects.requireNonNull(task, "task is required");
        List<TeamRoleBindingDefinition> sortedBindings = new ArrayList<>(bindings == null ? List.of() : bindings);
        sortedBindings.sort(Comparator.comparingInt(TeamRoleBindingDefinition::priority)
                .thenComparing(TeamRoleBindingDefinition::isPrimary, Comparator.reverseOrder()));

        TaskMode mode = effectiveMode(task, delegatedFallbackEnabled);
        List<PlanStepDefinition> steps = switch (mode) {
            case STATIC -> staticPlan(task, sortedBindings);
            case DELEGATED -> delegatedPlan(task, sortedBindings);
            case AUTO -> throw new IllegalStateException("AUTO should not be active after effectiveMode");
        };

        return new ExecutionPlanDefinition(
                UUID.randomUUID(),
                task.id(),
                planVersion(task, mode, steps),
                steps
        );
    }

    private TaskMode effectiveMode(TaskDefinition task, boolean delegatedFallbackEnabled) {
        if (task.mode() == TaskMode.AUTO) {
            if (delegatedFallbackEnabled &&
                    (task.risk() == RiskLevel.HIGH || task.repoPathsHint().size() > 3 || task.labels().contains("delegated"))) {
                return TaskMode.DELEGATED;
            }
            return TaskMode.STATIC;
        }
        return task.mode();
    }

    private List<PlanStepDefinition> staticPlan(TaskDefinition task, List<TeamRoleBindingDefinition> bindings) {
        Role implementationRole = resolveRole(task);
        UUID implementationAgent = resolveAgent(bindings, implementationRole);
        UUID qaAgent = resolveAgent(bindings, Role.QA);
        UUID securityAgent = resolveAgent(bindings, Role.SECURITY);

        List<PlanStepDefinition> steps = new ArrayList<>();
        steps.add(new PlanStepDefinition(UUID.randomUUID(), implementationRole, implementationAgent, "IMPLEMENTATION", null, null));
        steps.add(new PlanStepDefinition(UUID.randomUUID(), Role.QA, qaAgent, "QA_REVIEW", null, null));
        if (task.risk() == RiskLevel.HIGH) {
            steps.add(new PlanStepDefinition(UUID.randomUUID(), Role.SECURITY, securityAgent, "SECURITY_REVIEW", null, null));
        }
        return steps;
    }

    private List<PlanStepDefinition> delegatedPlan(TaskDefinition task, List<TeamRoleBindingDefinition> bindings) {
        UUID plannerAgent = resolveAgent(bindings, Role.TEAM_LEAD);
        Role implementationRole = resolveRole(task);
        UUID implementationAgent = resolveAgent(bindings, implementationRole);

        List<PlanStepDefinition> steps = new ArrayList<>();
        steps.add(new PlanStepDefinition(UUID.randomUUID(), Role.TEAM_LEAD, plannerAgent, "PLAN_TASK", null, null));
        steps.add(new PlanStepDefinition(UUID.randomUUID(), implementationRole, implementationAgent, "IMPLEMENTATION", null, null));
        steps.add(new PlanStepDefinition(UUID.randomUUID(), Role.QA, resolveAgent(bindings, Role.QA), "QA_REVIEW", null, null));
        if (task.requiresApproval() || task.risk() == RiskLevel.HIGH) {
            steps.add(new PlanStepDefinition(UUID.randomUUID(), Role.RELEASE_MANAGER, resolveAgent(bindings, Role.RELEASE_MANAGER), "HUMAN_APPROVAL", null, null));
        }
        return steps;
    }

    private Role resolveRole(TaskDefinition task) {
        if (task.risk() == RiskLevel.HIGH || task.labels().contains("security")) {
            return Role.SECURITY;
        }

        for (String path : task.repoPathsHint()) {
            if (path.startsWith("/frontend")) {
                return Role.FRONTEND_DEV;
            }
            if (path.startsWith("/backend")) {
                return Role.BACKEND_DEV;
            }
        }

        if (task.labels().contains("qa")) {
            return Role.QA;
        }
        return Role.BACKEND_DEV;
    }

    private UUID resolveAgent(List<TeamRoleBindingDefinition> bindings, Role role) {
        return bindings.stream()
                .filter(binding -> binding.role() == role)
                .min(Comparator.comparingInt(TeamRoleBindingDefinition::priority)
                        .thenComparing(TeamRoleBindingDefinition::isPrimary, Comparator.reverseOrder()))
                .map(TeamRoleBindingDefinition::agentId)
                .orElseGet(() -> bindings.isEmpty() ? UUID.randomUUID() : bindings.get(0).agentId());
    }

    private String planVersion(TaskDefinition task, TaskMode mode, List<PlanStepDefinition> steps) {
        StringBuilder raw = new StringBuilder();
        raw.append(task.id()).append('|')
                .append(task.mode()).append('|')
                .append(mode).append('|')
                .append(task.risk()).append('|')
                .append(task.labels()).append('|')
                .append(task.repoPathsHint());

        for (PlanStepDefinition step : steps) {
            raw.append('|').append(step.role()).append(':').append(step.agentId()).append(':').append(step.stepType());
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(raw.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to calculate plan version", ex);
        }
    }
}
