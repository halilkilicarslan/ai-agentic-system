package com.agenticsystem.adapters.execution;

import java.util.List;

public record ExecutionPageResult(
        List<ExecutionRecord> items,
        int total
) {
}
