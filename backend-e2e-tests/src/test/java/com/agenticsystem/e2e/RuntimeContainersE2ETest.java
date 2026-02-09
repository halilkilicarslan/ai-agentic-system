package com.agenticsystem.e2e;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RuntimeContainersE2ETest {

    @Test
    void shouldStartKafkaAndRedisContainers() {
        Assumptions.assumeTrue(DockerEnvironment.isDockerAvailable(), "Docker is required for e2e tests");

        try (KafkaContainer kafka = new KafkaContainer(
                DockerImageName.parse("apache/kafka:3.8.0").asCompatibleSubstituteFor("apache/kafka")
        );
             GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine")).withExposedPorts(6379)) {
            kafka.start();
            redis.start();

            assertTrue(kafka.isRunning());
            assertTrue(redis.isRunning());
            assertTrue(kafka.getBootstrapServers().contains(":"));
            assertTrue(redis.getMappedPort(6379) > 0);
        }
    }
}
