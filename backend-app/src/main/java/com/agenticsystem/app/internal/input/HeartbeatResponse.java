package com.agenticsystem.app.internal.input;

public record HeartbeatResponse(String status, String runnerId, String schemaVersion, String receivedAt) {
}
