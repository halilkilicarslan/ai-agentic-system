package com.agenticsystem.app.service;

import com.agenticsystem.adapters.budget.BudgetStore;
import com.agenticsystem.app.config.BackendProperties;
import com.agenticsystem.app.model.BudgetMode;
import com.agenticsystem.app.model.BudgetStatusView;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class BudgetService {
    private static final String REDIS_ORG_KEY_PREFIX = "org:";
    private static final String REDIS_ORG_KEY_SUFFIX = ":active_reservations";
    private static final String REDIS_GLOBAL_KEY = "global:active_reservations";
    private static final long RECONCILE_LOCK_KEY = 3_221_337L;

    private final ObjectProvider<BudgetStore> budgetStoreProvider;
    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;
    private final BackendProperties properties;
    private final Environment environment;
    private final Counter budgetModeChangesCounter;
    private final Map<UUID, AtomicInteger> localFallbackReservations = new ConcurrentHashMap<>();
    private volatile BudgetMode currentMode = BudgetMode.NORMAL;
    private volatile boolean dataLossFlag = false;

    public BudgetService(
            ObjectProvider<BudgetStore> budgetStoreProvider,
            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            BackendProperties properties,
            Environment environment,
            MeterRegistry meterRegistry
    ) {
        this.budgetStoreProvider = budgetStoreProvider;
        this.redisTemplateProvider = redisTemplateProvider;
        this.properties = properties;
        this.environment = environment;
        this.budgetModeChangesCounter = Counter.builder("budget_mode_changes_total").register(meterRegistry);
        ensureStoreForStrictProfiles();
    }

    public BudgetStatusView status(UUID orgId) {
        BudgetMode mode = evaluateMode();
        int active = switch (mode) {
            case NORMAL -> readRedisCounter(orgIdKey(orgId));
            case DEGRADED, DATA_LOSS, UNAVAILABLE -> activeReservationsFromStoreOrFallback(orgId);
        };

        return new BudgetStatusView(
                orgId,
                mode.name(),
                properties.getBudget().getOrgHardLimit(),
                properties.getGraphql().getOrgRateLimitPerSecond(),
                active
        );
    }

    public void reserve(UUID orgId, UUID executionId) {
        BudgetMode mode = evaluateMode();
        if (mode == BudgetMode.UNAVAILABLE) {
            throw new IllegalStateException("Budget subsystem unavailable; execution intake paused");
        }

        int orgHardLimit = properties.getBudget().getOrgHardLimit();
        int globalHardLimit = properties.getBudget().getGlobalHardLimit();
        BudgetStore store = budgetStoreProvider.getIfAvailable();
        boolean useStoreFallback = store != null;

        if (mode == BudgetMode.NORMAL) {
            int orgCount = incrementRedis(orgIdKey(orgId));
            int globalCount = incrementRedis(REDIS_GLOBAL_KEY);
            if (orgCount > orgHardLimit || globalCount > globalHardLimit) {
                decrementRedis(orgIdKey(orgId));
                decrementRedis(REDIS_GLOBAL_KEY);
                throw new IllegalStateException("Budget hard limit exceeded for org " + orgId);
            }
        } else {
            int orgCount = useStoreFallback
                    ? store.countActiveReservations(orgId)
                    : activeReservationsFromStoreOrFallback(orgId);
            int globalCount = useStoreFallback
                    ? store.countGlobalActiveReservations()
                    : globalReservationsFromStoreOrFallback();
            if (orgCount + 1 > orgHardLimit || globalCount + 1 > globalHardLimit) {
                throw new IllegalStateException("Budget hard limit exceeded for org " + orgId);
            }
            if (!useStoreFallback) {
                localFallbackReservations.computeIfAbsent(orgId, key -> new AtomicInteger()).incrementAndGet();
            }
        }

        if (store != null) {
            store.upsertReservation(
                    orgId,
                    executionId,
                    properties.getBudget().getReservationTokenBudget(),
                    Instant.now().plus(Duration.ofMinutes(30))
            );
        }
    }

    public void release(UUID orgId, UUID executionId) {
        BudgetMode mode = evaluateMode();
        BudgetStore store = budgetStoreProvider.getIfAvailable();
        if (mode == BudgetMode.NORMAL) {
            decrementRedis(orgIdKey(orgId));
            decrementRedis(REDIS_GLOBAL_KEY);
        } else if (store == null) {
            localFallbackReservations.computeIfAbsent(orgId, key -> new AtomicInteger())
                    .updateAndGet(value -> Math.max(value - 1, 0));
        }

        if (store != null) {
            store.deleteReservation(executionId);
        }
    }

    public void reconcileAll() {
        BudgetStore store = budgetStoreProvider.getIfAvailable();
        if (store == null) {
            return;
        }
        if (!store.tryAdvisoryLock(RECONCILE_LOCK_KEY)) {
            return;
        }

        try {
            for (UUID orgId : store.listOrgIdsWithBudgetData()) {
                long reserved = store.sumReservedBudget(orgId);
                long actual = store.sumActualUsageMicros(orgId);
                long delta = reserved - actual;
                if (delta != 0L) {
                    store.insertAdjustment(orgId, "RECONCILIATION", "RESERVED_MINUS_ACTUAL", delta);
                }
            }
            dataLossFlag = false;
        } finally {
            store.releaseAdvisoryLock(RECONCILE_LOCK_KEY);
        }
    }

    public void rebuildFromLedger() {
        dataLossFlag = true;
        reconcileAll();
    }

    private void ensureStoreForStrictProfiles() {
        boolean strictProfile = !RuntimeProfileSupport.isLocalProfile(environment);
        if (strictProfile && budgetStoreProvider.getIfAvailable() == null) {
            throw new IllegalStateException("BudgetStore is required for staging/prod profiles");
        }
    }

    private BudgetMode evaluateMode() {
        BudgetStore store = budgetStoreProvider.getIfAvailable();
        BudgetMode nextMode;
        if (dataLossFlag) {
            nextMode = BudgetMode.DATA_LOSS;
        } else if (redisAvailable()) {
            nextMode = BudgetMode.NORMAL;
        } else if (store != null || RuntimeProfileSupport.isLocalProfile(environment)) {
            nextMode = BudgetMode.DEGRADED;
        } else {
            nextMode = BudgetMode.UNAVAILABLE;
        }

        if (nextMode != currentMode) {
            currentMode = nextMode;
            budgetModeChangesCounter.increment();
        }
        return nextMode;
    }

    private boolean redisAvailable() {
        StringRedisTemplate redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            return false;
        }
        try {
            String result = redis.getConnectionFactory().getConnection().ping();
            return "PONG".equalsIgnoreCase(result);
        } catch (Exception ex) {
            return false;
        }
    }

    private int activeReservationsFromStoreOrFallback(UUID orgId) {
        BudgetStore store = budgetStoreProvider.getIfAvailable();
        if (store != null) {
            return store.countActiveReservations(orgId);
        }
        return localFallbackReservations.computeIfAbsent(orgId, key -> new AtomicInteger()).get();
    }

    private int globalReservationsFromStoreOrFallback() {
        BudgetStore store = budgetStoreProvider.getIfAvailable();
        if (store != null) {
            return store.countGlobalActiveReservations();
        }
        return localFallbackReservations.values().stream().mapToInt(AtomicInteger::get).sum();
    }

    private int incrementRedis(String key) {
        StringRedisTemplate redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            return 0;
        }
        Long value = redis.opsForValue().increment(key);
        redis.expire(key, Duration.ofMinutes(30));
        return value == null ? 0 : value.intValue();
    }

    private void decrementRedis(String key) {
        StringRedisTemplate redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            return;
        }
        Long value = redis.opsForValue().decrement(key);
        if (value != null && value < 0) {
            redis.opsForValue().set(key, "0");
        }
    }

    private int readRedisCounter(String key) {
        StringRedisTemplate redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            return 0;
        }
        String raw = redis.opsForValue().get(key);
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static String orgIdKey(UUID orgId) {
        return REDIS_ORG_KEY_PREFIX + orgId + REDIS_ORG_KEY_SUFFIX;
    }
}
