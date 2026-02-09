package com.agenticsystem.policy;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class PolicyBindingEngine {
    public EffectivePolicyBinding bind(PolicyBindingInput input) {
        Objects.requireNonNull(input, "input is required");
        if (input.layers() == null || input.layers().isEmpty()) {
            throw new IllegalArgumentException("at least one policy layer is required");
        }

        PolicyLayer baseline = input.layers().get(0);
        Set<String> effectiveTools = new LinkedHashSet<>(baseline.allowedTools());
        long effectiveBudget = Math.max(1L, baseline.stepTokenBudget());
        UUID effectivePolicy = baseline.policyProfileId();
        UUID effectiveBudgetProfile = baseline.budgetProfileId();
        UUID effectiveModel = baseline.modelProfileId();

        List<UUID> reasonChain = new ArrayList<>();
        reasonChain.add(baseline.policyProfileId());

        for (int index = 1; index < input.layers().size(); index++) {
            PolicyLayer layer = input.layers().get(index);
            reasonChain.add(layer.policyProfileId());

            if (!layer.allowedTools().isEmpty()) {
                effectiveTools.retainAll(layer.allowedTools());
            }

            if (layer.stepTokenBudget() > 0) {
                effectiveBudget = Math.min(effectiveBudget, layer.stepTokenBudget());
            }
            if (layer.policyProfileId() != null) {
                effectivePolicy = layer.policyProfileId();
            }
            if (layer.budgetProfileId() != null) {
                effectiveBudgetProfile = layer.budgetProfileId();
            }
            if (layer.modelProfileId() != null) {
                effectiveModel = layer.modelProfileId();
            }
        }

        if (input.stepTokenBudgetOverride() != null && input.stepTokenBudgetOverride() > 0) {
            effectiveBudget = Math.min(effectiveBudget, input.stepTokenBudgetOverride());
        }

        for (String requestedTool : input.stepRequestedTools()) {
            if (!effectiveTools.contains(requestedTool)) {
                throw new IllegalArgumentException("requested tool is not allowed by effective policy: " + requestedTool);
            }
        }

        return new EffectivePolicyBinding(
                effectivePolicy,
                effectiveBudgetProfile,
                effectiveModel,
                Set.copyOf(effectiveTools),
                effectiveBudget,
                List.copyOf(reasonChain)
        );
    }
}
