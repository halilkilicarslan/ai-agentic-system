package com.agenticsystem.adapters.policybinding;

import java.util.List;
import java.util.UUID;

public interface PolicyBindingAuditStore {
    void append(UUID orgId, UUID taskId, int stepNo, String effectiveModel, long effectiveBudget, List<String> toolAllowlist);
}
