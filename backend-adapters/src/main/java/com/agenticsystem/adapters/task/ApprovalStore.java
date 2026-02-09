package com.agenticsystem.adapters.task;

import java.util.List;
import java.util.UUID;

public interface ApprovalStore {
    ApprovalDecisionRecord recordDecision(UUID orgId, UUID taskId, boolean approved, String reviewer, String reason);

    List<ApprovalDecisionRecord> listDecisions(UUID taskId);
}
