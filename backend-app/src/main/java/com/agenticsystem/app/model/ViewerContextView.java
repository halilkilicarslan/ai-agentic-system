package com.agenticsystem.app.model;

import java.util.List;

public record ViewerContextView(
        String userId,
        String orgId,
        List<String> roles,
        String locale
) {
}
