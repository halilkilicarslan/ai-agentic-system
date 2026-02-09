package com.agenticsystem.adapters.provider;

import java.util.List;

public interface ProviderPolicyStore {
    ProviderPolicyUpdateResult upsertPolicyAndHealth(String provider, boolean allowed, String status, String updatedBy, String reason);

    List<ProviderPolicyRecord> listPolicies();

    List<ProviderHealthRecord> listHealth();
}
