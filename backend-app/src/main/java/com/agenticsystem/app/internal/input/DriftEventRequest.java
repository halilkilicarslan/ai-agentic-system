package com.agenticsystem.app.internal.input;

import jakarta.validation.constraints.NotBlank;

public record DriftEventRequest(
        @NotBlank String runnerId,
        @NotBlank String eventType,
        String dedupKey,
        String payload
) {
}
