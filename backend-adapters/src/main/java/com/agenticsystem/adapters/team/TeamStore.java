package com.agenticsystem.adapters.team;

import com.agenticsystem.orchestration.model.RiskLevel;
import com.agenticsystem.orchestration.model.Role;
import com.agenticsystem.orchestration.model.TaskMode;

import java.util.List;
import java.util.UUID;

public interface TeamStore {
    TeamRecord create(UUID orgId, UUID projectId, String name, TaskMode defaultMode, RiskLevel riskLevel, String actor);

    TeamRecord update(UUID teamId, String name, TaskMode defaultMode, RiskLevel riskLevel, String actor);

    TeamRecord find(UUID teamId);

    List<TeamRecord> list(UUID orgId, UUID projectId);

    TeamRoleBindingRecord upsertRoleBinding(
            UUID orgId,
            UUID teamId,
            Role role,
            UUID primaryAgentId,
            UUID secondaryAgentId,
            String actor
    );

    List<TeamRoleBindingRecord> listRoleBindings(UUID teamId);
}
