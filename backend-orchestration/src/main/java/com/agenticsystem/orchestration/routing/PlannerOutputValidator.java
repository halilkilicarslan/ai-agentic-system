package com.agenticsystem.orchestration.routing;

import com.agenticsystem.orchestration.model.PlannerSubtask;
import com.agenticsystem.orchestration.model.Role;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class PlannerOutputValidator {
    public void validate(
            List<PlannerSubtask> subtasks,
            int maxSubtasks,
            Set<Role> allowedRoles,
            Set<String> allowedTools,
            long maxEstimatedTokens
    ) {
        Objects.requireNonNull(subtasks, "subtasks is required");
        if (subtasks.isEmpty()) {
            throw new IllegalArgumentException("planner output must include at least one subtask");
        }
        if (subtasks.size() > maxSubtasks) {
            throw new IllegalArgumentException("planner output exceeds max_subtasks");
        }

        Set<String> distinctTitles = new HashSet<>();
        long estimatedTotal = 0L;
        for (PlannerSubtask subtask : subtasks) {
            if (subtask.title() == null || subtask.title().isBlank()) {
                throw new IllegalArgumentException("planner subtask title is required");
            }
            if (!distinctTitles.add(subtask.title())) {
                throw new IllegalArgumentException("duplicate planner subtask title: " + subtask.title());
            }
            if (!allowedRoles.contains(subtask.role())) {
                throw new IllegalArgumentException("planner role not allowed: " + subtask.role());
            }
            estimatedTotal += Math.max(subtask.estimatedTokens(), 0L);

            for (String tool : subtask.toolsNeeded()) {
                if (!allowedTools.contains(tool)) {
                    throw new IllegalArgumentException("planner tool not allowed: " + tool);
                }
            }
        }

        if (estimatedTotal > maxEstimatedTokens) {
            throw new IllegalArgumentException("planner estimated tokens exceed task budget");
        }
    }
}
