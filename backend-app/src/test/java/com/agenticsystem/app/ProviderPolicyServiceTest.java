package com.agenticsystem.app;

import com.agenticsystem.adapters.provider.ProviderHealthRecord;
import com.agenticsystem.adapters.provider.ProviderPolicyRecord;
import com.agenticsystem.adapters.provider.ProviderPolicyStore;
import com.agenticsystem.adapters.provider.ProviderPolicyUpdateResult;
import com.agenticsystem.app.graphql.input.SetProviderPolicyInput;
import com.agenticsystem.app.model.ProviderPolicyView;
import com.agenticsystem.app.model.ProviderStatus;
import com.agenticsystem.app.service.ProviderPolicyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.env.MockEnvironment;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ProviderPolicyServiceTest {

    @Test
    void shouldPersistAllowedFlagAndExposePolicyQuery() {
        FakeProviderPolicyStore store = new FakeProviderPolicyStore();
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("staging");

        ProviderPolicyService service = new ProviderPolicyService(providerOf(store), environment);
        service.setPolicy(new SetProviderPolicyInput("claude", false, ProviderStatus.DEGRADED));

        List<ProviderPolicyView> policies = service.listPolicies();
        assertEquals(1, policies.size());
        assertEquals("claude", policies.get(0).provider());
        assertFalse(policies.get(0).allowed());
        assertEquals(ProviderStatus.DEGRADED, policies.get(0).status());
    }

    private static <T> ObjectProvider<T> providerOf(T value) {
        return new ObjectProvider<>() {
            @Override
            public T getObject(Object... args) {
                return value;
            }

            @Override
            public T getIfAvailable() {
                return value;
            }

            @Override
            public T getIfUnique() {
                return value;
            }

            @Override
            public T getObject() {
                return value;
            }
        };
    }

    private static final class FakeProviderPolicyStore implements ProviderPolicyStore {
        private final List<ProviderPolicyRecord> policies = new ArrayList<>();
        private final List<ProviderHealthRecord> health = new ArrayList<>();

        @Override
        public ProviderPolicyUpdateResult upsertPolicyAndHealth(String provider, boolean allowed, String status, String updatedBy, String reason) {
            ProviderPolicyRecord record = new ProviderPolicyRecord(provider, allowed, status, Instant.now());
            policies.removeIf(policy -> policy.provider().equalsIgnoreCase(provider));
            policies.add(record);
            ProviderHealthRecord healthRecord = new ProviderHealthRecord(provider, status, reason, Instant.now());
            health.removeIf(item -> item.provider().equalsIgnoreCase(provider));
            health.add(healthRecord);
            return new ProviderPolicyUpdateResult(record, healthRecord);
        }

        @Override
        public List<ProviderPolicyRecord> listPolicies() {
            return List.copyOf(policies);
        }

        @Override
        public List<ProviderHealthRecord> listHealth() {
            return List.copyOf(health);
        }
    }
}
