package com.agenticsystem.app.internal.input;

public record BudgetReconcileRequest(
        boolean rebuildFromDataLoss
) {
}
