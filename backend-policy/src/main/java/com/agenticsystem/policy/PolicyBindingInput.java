package com.agenticsystem.policy;

import java.util.List;
import java.util.Set;

public record PolicyBindingInput(
        List<PolicyLayer> layers,
        Set<String> stepRequestedTools,
        Long stepTokenBudgetOverride
) {
}
