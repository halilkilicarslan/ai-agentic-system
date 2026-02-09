package com.agenticsystem.app.internal.input;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record PreserveCallbackRequest(
        @NotNull UUID executionId,
        @NotBlank String runnerId,
        @NotBlank String checksum,
        @NotBlank String wormPath
) {
}
