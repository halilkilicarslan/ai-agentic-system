package com.agenticsystem.app.graphql.input;

import com.agenticsystem.app.model.ProviderStatus;

public record SetProviderPolicyInput(
        String provider,
        boolean allowed,
        ProviderStatus status
) {
}
