package com.agenticsystem.app.internal.input;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record DlqRedriveRequest(
        @NotBlank String dedupKey,
        @Min(1) @Max(1000) int maxBatch
) {
}
