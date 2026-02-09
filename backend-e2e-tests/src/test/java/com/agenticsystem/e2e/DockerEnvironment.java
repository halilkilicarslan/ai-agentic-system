package com.agenticsystem.e2e;

import org.testcontainers.DockerClientFactory;

import java.nio.file.Files;
import java.nio.file.Path;

final class DockerEnvironment {
    private DockerEnvironment() {
    }

    static boolean isDockerAvailable() {
        Path desktopSocket = Path.of(System.getProperty("user.home"), ".docker", "run", "docker.sock");
        if (Files.exists(desktopSocket) && System.getProperty("docker.host") == null) {
            System.setProperty("docker.host", "unix://" + desktopSocket);
        }
        return DockerClientFactory.instance().isDockerAvailable();
    }
}
