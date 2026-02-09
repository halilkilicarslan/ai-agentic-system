package com.agenticsystem.policy;

public record ApprovalGateDecision(
        boolean required,
        String reason
) {
    public static ApprovalGateDecision notRequired() {
        return new ApprovalGateDecision(false, "not_required");
    }

    public static ApprovalGateDecision required(String reason) {
        return new ApprovalGateDecision(true, reason);
    }
}
