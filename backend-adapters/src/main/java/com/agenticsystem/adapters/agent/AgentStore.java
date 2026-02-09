package com.agenticsystem.adapters.agent;

import com.agenticsystem.orchestration.model.AgentType;

import java.util.List;
import java.util.UUID;

public interface AgentStore {
    AgentRecord create(
            UUID orgId,
            UUID teamId,
            String name,
            AgentType agentType,
            String modelProfile,
            List<String> toolAllowlist,
            boolean active,
            String actor
    );

    AgentRecord update(
            UUID agentId,
            String name,
            String modelProfile,
            List<String> toolAllowlist,
            Boolean active,
            String actor
    );

    AgentRecord find(UUID agentId);

    List<AgentRecord> list(UUID orgId, UUID teamId);
}
