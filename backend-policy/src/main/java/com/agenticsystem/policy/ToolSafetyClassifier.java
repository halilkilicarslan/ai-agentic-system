package com.agenticsystem.policy;

import java.util.HashSet;
import java.util.Set;

public class ToolSafetyClassifier {
    private static final Set<String> UNSAFE_TOOLS = Set.of(
            "git.write",
            "deploy.run",
            "pr.create",
            "secrets.read",
            "kubectl.apply"
    );

    public Set<ToolSafety> classify(Set<String> tools) {
        Set<ToolSafety> safeties = new HashSet<>();
        for (String tool : tools) {
            if (UNSAFE_TOOLS.contains(tool)) {
                safeties.add(ToolSafety.UNSAFE);
            } else {
                safeties.add(ToolSafety.SAFE);
            }
        }
        return safeties;
    }
}
