package com.agenticsystem.app.service;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class StartupSyncService {
    private final PqRegistryService pqRegistryService;

    public StartupSyncService(PqRegistryService pqRegistryService) {
        this.pqRegistryService = pqRegistryService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seedPqRegistry() {
        pqRegistryService.seedFromDatabaseIfPresent();
    }
}
