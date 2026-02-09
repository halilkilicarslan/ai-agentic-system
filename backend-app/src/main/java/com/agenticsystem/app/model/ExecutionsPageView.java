package com.agenticsystem.app.model;

import java.util.List;

public record ExecutionsPageView(List<ExecutionView> items, PageInfoView pageInfo) {
}
