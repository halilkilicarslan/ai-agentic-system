package com.agenticsystem.adapters.provider;

public record ProviderPolicyUpdateResult(
        ProviderPolicyRecord policy,
        ProviderHealthRecord health
) {
}
