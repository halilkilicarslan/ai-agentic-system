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
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BudgetModeIntegrationTest {

    @Test
    void shouldEnterDataLossModeWhenRebuildCannotAcquireLock() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("staging");

        DynamicBudgetStore store = new DynamicBudgetStore();
        store.lockAvailable = false;

        BudgetService service = new BudgetService(
                providerOf(store),
                providerOf((StringRedisTemplate) null),
                new BackendProperties(),
                environment,
                new SimpleMeterRegistry()
        );

        UUID orgId = UUID.randomUUID();
        service.reserve(orgId, UUID.randomUUID());
        service.rebuildFromLedger();

        BudgetStatusView status = service.status(orgId);
        assertEquals("DATA_LOSS", status.mode());
        assertEquals(1, status.activeReservations());
    }

    @Test
    void shouldEnterUnavailableModeWhenStoreDisappearsAtRuntimeInStrictProfile() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("staging");

        DynamicBudgetStore initialStore = new DynamicBudgetStore();
        MutableProvider<BudgetStore> storeProvider = new MutableProvider<>(initialStore);

        BudgetService service = new BudgetService(
                storeProvider,
                providerOf((StringRedisTemplate) null),
                new BackendProperties(),
                environment,
                new SimpleMeterRegistry()
        );

        storeProvider.set(null);
        BudgetStatusView status = service.status(UUID.randomUUID());
        assertEquals("UNAVAILABLE", status.mode());
    }

    @Test
    void shouldReturnToDegradedAfterDataLossRecoveryWhenLockAvailable() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("staging");

        DynamicBudgetStore store = new DynamicBudgetStore();
        store.lockAvailable = true;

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

        service.rebuildFromLedger();

        BudgetStatusView status = service.status(orgId);
        assertEquals("DEGRADED", status.mode());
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

    private static final class MutableProvider<T> implements ObjectProvider<T> {
        private final AtomicReference<T> ref;

        private MutableProvider(T value) {
            this.ref = new AtomicReference<>(value);
        }

        void set(T value) {
            ref.set(value);
        }

        @Override
        public T getObject(Object... args) {
            return ref.get();
        }

        @Override
        public T getIfAvailable() {
            return ref.get();
        }

        @Override
        public T getIfUnique() {
            return ref.get();
        }

        @Override
        public T getObject() {
            return ref.get();
        }
    }

    private static final class DynamicBudgetStore implements BudgetStore {
        private final Map<UUID, UUID> reservations = new ConcurrentHashMap<>();
        private final Map<UUID, Long> reservedBudgets = new ConcurrentHashMap<>();
        private volatile boolean lockAvailable = true;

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
            // no-op
        }

        @Override
        public boolean tryAdvisoryLock(long lockKey) {
            return lockAvailable;
        }

        @Override
        public void releaseAdvisoryLock(long lockKey) {
            // no-op
        }
    }
}
