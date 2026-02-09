package com.agenticsystem.app.service;

import org.springframework.core.env.Environment;

import java.util.Arrays;

final class RuntimeProfileSupport {
    private RuntimeProfileSupport() {
    }

    static boolean isLocalProfile(Environment environment) {
        return Arrays.stream(environment.getActiveProfiles())
                .anyMatch(profile -> "local".equalsIgnoreCase(profile));
    }
}
