package com.agenticsystem.policy;

import com.agenticsystem.orchestration.model.RiskLevel;

import java.util.Set;

public class ApprovalGateEngine {

    public ApprovalGateDecision evaluate(
            RiskLevel risk,
            Set<ToolSafety> toolSafeties,
            boolean crossRepoWrite,
            boolean secretsAccess
    ) {
        if (risk == RiskLevel.HIGH) {
            return ApprovalGateDecision.required("risk_high");
        }
        if (toolSafeties.contains(ToolSafety.UNSAFE)) {
            return ApprovalGateDecision.required("unsafe_tool_requested");
        }
        if (crossRepoWrite) {
            return ApprovalGateDecision.required("cross_repo_write");
        }
        if (secretsAccess) {
            return ApprovalGateDecision.required("secrets_access");
        }
        return ApprovalGateDecision.notRequired();
    }
}
