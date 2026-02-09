package com.agenticsystem.adapters.task;

import java.util.UUID;

public interface RoutingRuleStore {
    void upsertRuleSet(UUID orgId, UUID teamId, String versionHash, String actor);

    String currentRuleVersion(UUID orgId, UUID teamId);
}
