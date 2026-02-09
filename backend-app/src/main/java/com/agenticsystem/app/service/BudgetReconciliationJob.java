package com.agenticsystem.app.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BudgetReconciliationJob {
    private static final Logger log = LoggerFactory.getLogger(BudgetReconciliationJob.class);

    private final BudgetService budgetService;
    private final Counter reconcileFailureCounter;

    public BudgetReconciliationJob(BudgetService budgetService, MeterRegistry meterRegistry) {
        this.budgetService = budgetService;
        this.reconcileFailureCounter = Counter.builder("budget_reconcile_failures_total").register(meterRegistry);
    }

    @Scheduled(cron = "${backend.reconcile.cron:0 5 * * * *}")
    public void reconcileScheduled() {
        reconcileNow();
    }

    public void reconcileNow() {
        try {
            budgetService.reconcileAll();
        } catch (Exception ex) {
            reconcileFailureCounter.increment();
            log.error("budget_reconcile_failed reason={}", ex.getMessage(), ex);
            throw ex;
        }
    }
}
