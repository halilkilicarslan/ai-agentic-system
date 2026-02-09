package com.agenticsystem.adapters.pq;

import com.agenticsystem.domain.pq.PqManifest;

import java.time.Instant;
import java.util.UUID;

public interface PqRegistryStore {
    UUID appendManifest(PqManifest manifest, String actor);

    void switchActive(UUID setId, Instant graceUntil, String actor, boolean rollbackAuthorized);

    PqRegistrySnapshot loadActiveSnapshot();

    PqManifestSet loadManifestSet(UUID setId);
}
