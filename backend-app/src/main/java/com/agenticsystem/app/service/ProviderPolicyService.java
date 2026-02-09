package com.agenticsystem.app.service;

import com.agenticsystem.adapters.provider.ProviderHealthRecord;
import com.agenticsystem.adapters.provider.ProviderPolicyRecord;
import com.agenticsystem.adapters.provider.ProviderPolicyStore;
import com.agenticsystem.adapters.provider.ProviderPolicyUpdateResult;
import com.agenticsystem.app.graphql.input.SetProviderPolicyInput;
import com.agenticsystem.app.model.ProviderHealthView;
import com.agenticsystem.app.model.ProviderPolicyView;
import com.agenticsystem.app.model.ProviderStatus;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ProviderPolicyService {
    private final ObjectProvider<ProviderPolicyStore> providerPolicyStoreProvider;
    private final Environment environment;
    private final Map<String, ProviderPolicyView> localPolicies = new ConcurrentHashMap<>();
    private final Map<String, ProviderHealthView> localHealth = new ConcurrentHashMap<>();

    public ProviderPolicyService(ObjectProvider<ProviderPolicyStore> providerPolicyStoreProvider, Environment environment) {
        this.providerPolicyStoreProvider = providerPolicyStoreProvider;
        this.environment = environment;

        localPolicies.put("claude", new ProviderPolicyView("claude", true, ProviderStatus.HEALTHY, Instant.now()));
        localHealth.put("claude", new ProviderHealthView("claude", ProviderStatus.HEALTHY, Instant.now()));
        ensureStoreForStrictProfiles();
    }

    public ProviderHealthView setPolicy(SetProviderPolicyInput input) {
        ProviderPolicyStore store = providerPolicyStoreProvider.getIfAvailable();
        if (store != null) {
            ProviderPolicyUpdateResult updated = store.upsertPolicyAndHealth(
                    input.provider(),
                    input.allowed(),
                    input.status().name(),
                    "graphql",
                    "policy_update"
            );
            return toView(updated.health());
        }

        ProviderPolicyView policy = new ProviderPolicyView(input.provider(), input.allowed(), input.status(), Instant.now());
        localPolicies.put(input.provider(), policy);
        ProviderHealthView health = new ProviderHealthView(input.provider(), input.status(), Instant.now());
        localHealth.put(input.provider(), health);
        return health;
    }

    public List<ProviderHealthView> listHealth() {
        ProviderPolicyStore store = providerPolicyStoreProvider.getIfAvailable();
        if (store != null) {
            return store.listHealth().stream().map(this::toView).toList();
        }
        return localHealth.values().stream().sorted((a, b) -> a.provider().compareToIgnoreCase(b.provider())).toList();
    }

    public List<ProviderPolicyView> listPolicies() {
        ProviderPolicyStore store = providerPolicyStoreProvider.getIfAvailable();
        if (store != null) {
            return store.listPolicies().stream().map(this::toView).toList();
        }
        return localPolicies.values().stream().sorted((a, b) -> a.provider().compareToIgnoreCase(b.provider())).toList();
    }

    private void ensureStoreForStrictProfiles() {
        boolean strictProfile = !RuntimeProfileSupport.isLocalProfile(environment);
        if (strictProfile && providerPolicyStoreProvider.getIfAvailable() == null) {
            throw new IllegalStateException("ProviderPolicyStore is required for staging/prod profiles");
        }
    }

    private ProviderHealthView toView(ProviderHealthRecord health) {
        return new ProviderHealthView(health.provider(), ProviderStatus.valueOf(health.status()), health.updatedAt());
    }

    private ProviderPolicyView toView(ProviderPolicyRecord policy) {
        return new ProviderPolicyView(policy.provider(), policy.allowed(), ProviderStatus.valueOf(policy.status()), policy.updatedAt());
    }
}
