package com.agenticsystem.e2e;

import com.agenticsystem.adapters.dlq.DlqEventRecord;
import com.agenticsystem.adapters.dlq.DlqJdbcStore;
import com.agenticsystem.adapters.dlq.DlqStore;
import com.agenticsystem.adapters.security.KafkaEnvelope;
import com.agenticsystem.app.service.DlqService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DlqRedriveE2ETest {

    @Test
    void shouldPersistAndRedriveDlqEventsWithDedupGuards() {
        Assumptions.assumeTrue(DockerEnvironment.isDockerAvailable(), "Docker is required for e2e tests");

        try (PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")) {
            postgres.start();
            Flyway.configure()
                    .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();

            JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource(postgres));
            DlqJdbcStore dlqStore = new DlqJdbcStore(jdbcTemplate, new ObjectMapper());

            DlqService dlqService = new DlqService(null, providerOf((DlqStore) dlqStore), new SimpleMeterRegistry());

            dlqService.publishToDlq(sampleEnvelope("exec-1"), "invalid_signature");
            dlqService.publishToDlq(sampleEnvelope("exec-2"), "ttl_expired");

            List<DlqEventRecord> pending = dlqStore.fetchPending(10);
            assertEquals(2, pending.size());

            assertTrue(dlqService.canRedrive("ops-redrive-1"));
            assertFalse(dlqService.canRedrive("ops-redrive-1"));

            int redrivenFirstBatch = dlqService.redrive(1);
            assertEquals(1, redrivenFirstBatch);
            assertEquals(1, dlqStore.fetchPending(10).size());

            int redrivenSecondBatch = dlqService.redrive(10);
            assertEquals(1, redrivenSecondBatch);
            assertEquals(0, dlqStore.fetchPending(10).size());
        }
    }

    private static KafkaEnvelope sampleEnvelope(String executionId) {
        return new KafkaEnvelope(
                "1.0.0",
                "EXEC_RESULT",
                Instant.now(),
                300_000,
                "sig",
                "kid",
                Map.of(
                        "execution_id", executionId,
                        "attempt_fence", 1,
                        "state", "FAILED"
                )
        );
    }

    private static DriverManagerDataSource dataSource(PostgreSQLContainer<?> postgres) {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.postgresql.Driver");
        dataSource.setUrl(postgres.getJdbcUrl());
        dataSource.setUsername(postgres.getUsername());
        dataSource.setPassword(postgres.getPassword());
        return dataSource;
    }

    private static <T> ObjectProvider<T> providerOf(T value) {
        return new ObjectProvider<>() {
            @Override
            public T getObject(Object... args) {
                return value;
            }

            @Override
            public T getIfAvailable() {
                return value;
            }

            @Override
            public T getIfUnique() {
                return value;
            }

            @Override
            public T getObject() {
                return value;
            }
        };
    }
}
