package com.agenticsystem.app;

import com.agenticsystem.adapters.budget.BudgetStore;
import com.agenticsystem.app.config.BackendProperties;
import com.agenticsystem.app.model.BudgetStatusView;
import com.agenticsystem.app.service.BudgetService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.env.MockEnvironment;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BudgetServiceTest {

    @Test
    void shouldUseLocalFallbackWhenNoRedisOrStoreInLocalProfile() {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.profiles.active", "local");
        environment.setActiveProfiles("local");
        BudgetService service = new BudgetService(
                providerOf(null),
                providerOf((StringRedisTemplate) null),
                new BackendProperties(),
                environment,
                new SimpleMeterRegistry()
        );

        UUID orgId = UUID.randomUUID();
        UUID executionId = UUID.randomUUID();
        service.reserve(orgId, executionId);
        BudgetStatusView status = service.status(orgId);

        assertEquals("DEGRADED", status.mode());
        assertEquals(1, status.activeReservations());

        service.release(orgId, executionId);
        assertEquals(0, service.status(orgId).activeReservations());
    }

    @Test
    void shouldFailFastOnStrictProfileWhenStoreMissing() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("staging");

        assertThrows(IllegalStateException.class, () -> new BudgetService(
                providerOf((BudgetStore) null),
                providerOf((StringRedisTemplate) null),
                new BackendProperties(),
                environment,
                new SimpleMeterRegistry()
        ));
    }

    @Test
    void shouldUseDegradedModeWhenRedisUnavailableButStorePresent() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("staging");
        FakeBudgetStore store = new FakeBudgetStore();

        BudgetService service = new BudgetService(
                providerOf(store),
                providerOf((StringRedisTemplate) null),
                new BackendProperties(),
                environment,
                new SimpleMeterRegistry()
        );

        UUID orgId = UUID.randomUUID();
        UUID executionId = UUID.randomUUID();
        service.reserve(orgId, executionId);

        BudgetStatusView status = service.status(orgId);
        assertEquals("DEGRADED", status.mode());
        assertEquals(1, status.activeReservations());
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

    private static final class FakeBudgetStore implements BudgetStore {
        private final Map<UUID, UUID> reservations = new ConcurrentHashMap<>();
        private final Map<UUID, Long> reservedBudgets = new ConcurrentHashMap<>();

        @Override
        public void upsertReservation(UUID orgId, UUID executionId, long tokenBudget, Instant expiresAt) {
            reservations.put(executionId, orgId);
            reservedBudgets.put(executionId, tokenBudget);
        }

        @Override
        public void deleteReservation(UUID executionId) {
            reservations.remove(executionId);
            reservedBudgets.remove(executionId);
        }

        @Override
        public int countActiveReservations(UUID orgId) {
            return Math.toIntExact(reservations.values().stream().filter(orgId::equals).count());
        }

        @Override
        public int countGlobalActiveReservations() {
            return reservations.size();
        }

        @Override
        public long sumReservedBudget(UUID orgId) {
            return reservations.entrySet().stream()
                    .filter(entry -> orgId.equals(entry.getValue()))
                    .map(Map.Entry::getKey)
                    .mapToLong(executionId -> reservedBudgets.getOrDefault(executionId, 0L))
                    .sum();
        }

        @Override
        public long sumActualUsageMicros(UUID orgId) {
            return 0;
        }

        @Override
        public List<UUID> listOrgIdsWithBudgetData() {
            return reservations.values().stream().distinct().toList();
        }

        @Override
        public void insertAdjustment(UUID orgId, String adjustmentType, String reasonCode, long amountMicros) {
            // no-op for unit tests
        }

        @Override
        public boolean tryAdvisoryLock(long lockKey) {
            return true;
        }

        @Override
        public void releaseAdvisoryLock(long lockKey) {
            // no-op for unit tests
        }
    }
}
