package com.agenticsystem.app.internal.input;

import jakarta.validation.constraints.NotBlank;

public record HeartbeatRequest(
        @NotBlank String runnerId,
        @NotBlank String schemaVersion,
        String status
) {
}
