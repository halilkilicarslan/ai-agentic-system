package com.agenticsystem.policy;

import com.agenticsystem.orchestration.model.RiskLevel;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApprovalGateEngineTest {

    @Test
    void shouldRequireApprovalForHighRisk() {
        ApprovalGateEngine engine = new ApprovalGateEngine();
        ApprovalGateDecision decision = engine.evaluate(RiskLevel.HIGH, Set.of(ToolSafety.SAFE), false, false);
        assertTrue(decision.required());
    }

    @Test
    void shouldNotRequireApprovalForSafeLowRiskFlow() {
        ApprovalGateEngine engine = new ApprovalGateEngine();
        ApprovalGateDecision decision = engine.evaluate(RiskLevel.LOW, Set.of(ToolSafety.SAFE), false, false);
        assertFalse(decision.required());
    }
}
