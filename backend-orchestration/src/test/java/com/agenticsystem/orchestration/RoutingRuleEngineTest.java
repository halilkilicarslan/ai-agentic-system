package com.agenticsystem.orchestration;

import com.agenticsystem.orchestration.model.ExecutionPlanDefinition;
import com.agenticsystem.orchestration.model.RiskLevel;
import com.agenticsystem.orchestration.model.Role;
import com.agenticsystem.orchestration.model.TaskDefinition;
import com.agenticsystem.orchestration.model.TaskMode;
import com.agenticsystem.orchestration.model.TaskStatus;
import com.agenticsystem.orchestration.model.TeamRoleBindingDefinition;
import com.agenticsystem.orchestration.routing.RoutingRuleEngine;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoutingRuleEngineTest {

    @Test
    void shouldGenerateDeterministicPlanVersionForSameInput() {
        RoutingRuleEngine engine = new RoutingRuleEngine();
        TaskDefinition task = sampleTask(TaskMode.STATIC, RiskLevel.MEDIUM, false);
        List<TeamRoleBindingDefinition> bindings = sampleBindings(task.teamId());

        ExecutionPlanDefinition first = engine.generatePlan(task, bindings, true);
        ExecutionPlanDefinition second = engine.generatePlan(task, bindings, true);

        assertEquals(first.planVersion(), second.planVersion());
        assertEquals(first.steps().size(), second.steps().size());
    }

    @Test
    void shouldFallbackToDelegatedWhenAutoAndHighRisk() {
        RoutingRuleEngine engine = new RoutingRuleEngine();
        TaskDefinition task = sampleTask(TaskMode.AUTO, RiskLevel.HIGH, true);
        List<TeamRoleBindingDefinition> bindings = sampleBindings(task.teamId());

        ExecutionPlanDefinition plan = engine.generatePlan(task, bindings, true);

        assertEquals("PLAN_TASK", plan.steps().get(0).stepType());
        assertTrue(plan.steps().stream().anyMatch(step -> "HUMAN_APPROVAL".equals(step.stepType())));
    }

    private static TaskDefinition sampleTask(TaskMode mode, RiskLevel risk, boolean requiresApproval) {
        UUID orgId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        Instant now = Instant.now();
        return new TaskDefinition(
                UUID.randomUUID(),
                orgId,
                projectId,
                teamId,
                "Task",
                "Task desc",
                mode,
                risk,
                TaskStatus.NEW,
                List.of("backend"),
                List.of("/backend/service"),
                requiresApproval,
                now,
                now
        );
    }

    private static List<TeamRoleBindingDefinition> sampleBindings(UUID teamId) {
        return List.of(
                new TeamRoleBindingDefinition(UUID.randomUUID(), teamId, Role.TEAM_LEAD, UUID.randomUUID(), 1, true, Map.of(), Instant.now()),
                new TeamRoleBindingDefinition(UUID.randomUUID(), teamId, Role.BACKEND_DEV, UUID.randomUUID(), 1, true, Map.of(), Instant.now()),
                new TeamRoleBindingDefinition(UUID.randomUUID(), teamId, Role.QA, UUID.randomUUID(), 1, true, Map.of(), Instant.now()),
                new TeamRoleBindingDefinition(UUID.randomUUID(), teamId, Role.SECURITY, UUID.randomUUID(), 1, true, Map.of(), Instant.now()),
                new TeamRoleBindingDefinition(UUID.randomUUID(), teamId, Role.RELEASE_MANAGER, UUID.randomUUID(), 1, true, Map.of(), Instant.now())
        );
    }
}
