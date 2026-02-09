package com.agenticsystem.adapters.budget;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BudgetStore {
    void upsertReservation(UUID orgId, UUID executionId, long tokenBudget, Instant expiresAt);

    void deleteReservation(UUID executionId);

    int countActiveReservations(UUID orgId);

    int countGlobalActiveReservations();

    long sumReservedBudget(UUID orgId);

    long sumActualUsageMicros(UUID orgId);

    List<UUID> listOrgIdsWithBudgetData();

    void insertAdjustment(UUID orgId, String adjustmentType, String reasonCode, long amountMicros);

    boolean tryAdvisoryLock(long lockKey);

    void releaseAdvisoryLock(long lockKey);
}
