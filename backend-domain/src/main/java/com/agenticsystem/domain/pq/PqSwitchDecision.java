package com.agenticsystem.domain.pq;

public record PqSwitchDecision(boolean allowed, String reason) {
    public static PqSwitchDecision allow(String reason) {
        return new PqSwitchDecision(true, reason);
    }

    public static PqSwitchDecision deny(String reason) {
        return new PqSwitchDecision(false, reason);
    }
}
