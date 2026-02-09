package com.agenticsystem.orchestration;

import com.agenticsystem.orchestration.model.PlannerSubtask;
import com.agenticsystem.orchestration.model.RiskLevel;
import com.agenticsystem.orchestration.model.Role;
import com.agenticsystem.orchestration.routing.PlannerOutputValidator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PlannerOutputValidatorTest {

    @Test
    void shouldRejectDisallowedTool() {
        PlannerOutputValidator validator = new PlannerOutputValidator();
        PlannerSubtask subtask = new PlannerSubtask(
                "Refactor service",
                Role.BACKEND_DEV,
                List.of("/backend"),
                List.of("git.read", "dangerous.tool"),
                RiskLevel.MEDIUM,
                100
        );

        assertThrows(IllegalArgumentException.class, () -> validator.validate(
                List.of(subtask),
                4,
                Set.of(Role.BACKEND_DEV, Role.QA),
                Set.of("git.read", "mvn.test"),
                500
        ));
    }

    @Test
    void shouldAcceptValidPlannerOutput() {
        PlannerOutputValidator validator = new PlannerOutputValidator();
        PlannerSubtask subtask = new PlannerSubtask(
                "Refactor service",
                Role.BACKEND_DEV,
                List.of("/backend"),
                List.of("git.read", "mvn.test"),
                RiskLevel.MEDIUM,
                100
        );

        assertDoesNotThrow(() -> validator.validate(
                List.of(subtask),
                4,
                Set.of(Role.BACKEND_DEV, Role.QA),
                Set.of("git.read", "mvn.test"),
                500
        ));
    }
}
