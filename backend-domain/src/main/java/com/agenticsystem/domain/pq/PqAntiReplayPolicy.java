package com.agenticsystem.domain.pq;

import java.time.Duration;
import java.util.Objects;

public final class PqAntiReplayPolicy {
    public static final Duration DEFAULT_GRACE = Duration.ofHours(2);
    public static final Duration MAX_GRACE = Duration.ofHours(24);

    public Duration validateGraceWindow(Duration requested) {
        if (requested == null) {
            return DEFAULT_GRACE;
        }
        if (requested.isNegative() || requested.isZero()) {
            throw new IllegalArgumentException("Grace window must be positive");
        }
        if (requested.compareTo(MAX_GRACE) > 0) {
            throw new IllegalArgumentException("Grace window cannot exceed 24 hours");
        }
        return requested;
    }

    public PqSwitchDecision evaluateSwitch(long currentBuildId, long candidateBuildId, boolean rollbackAuthorized) {
        if (candidateBuildId > currentBuildId) {
            return PqSwitchDecision.allow("monotonic-progress");
        }
        if (candidateBuildId == currentBuildId) {
            return PqSwitchDecision.allow("idempotent-noop");
        }
        if (rollbackAuthorized) {
            return PqSwitchDecision.allow("authorized-rollback");
        }
        return PqSwitchDecision.deny("rollback-not-authorized");
    }

    public boolean isKnownHash(String hash, Iterable<PqQueryRef> activeQueries) {
        Objects.requireNonNull(hash, "hash is required");
        for (PqQueryRef query : activeQueries) {
            if (hash.equals(query.hash())) {
                return true;
            }
        }
        return false;
    }
}
