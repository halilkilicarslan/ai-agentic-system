package com.agenticsystem.e2e;

import com.agenticsystem.adapters.execution.ExecutionJdbcStore;
import com.agenticsystem.adapters.outbox.OutboxEventRecord;
import com.agenticsystem.adapters.outbox.OutboxJdbcStore;
import com.agenticsystem.adapters.outbox.OutboxStore;
import com.agenticsystem.adapters.security.EnvelopeSigner;
import com.agenticsystem.adapters.security.KafkaEnvelope;
import com.agenticsystem.adapters.security.KafkaEnvelopeValidator;
import com.agenticsystem.adapters.security.SignatureVerifier;
import com.agenticsystem.app.config.BackendProperties;
import com.agenticsystem.app.graphql.input.SubmitExecutionInput;
import com.agenticsystem.app.model.ExecutionView;
import com.agenticsystem.app.service.DlqService;
import com.agenticsystem.app.service.ExecutionIntentPublisher;
import com.agenticsystem.app.service.ExecutionResultConsumer;
import com.agenticsystem.app.service.ExecutionService;
import com.agenticsystem.domain.execution.ExecutionState;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.kafka.support.Acknowledgment;
import org.testcontainers.containers.PostgreSQLContainer;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ExecutionFlowE2ETest {

    @Test
    void shouldCompleteExecutionFlowFromSubmitThroughOutboxAndResultConsume() throws Exception {
        Assumptions.assumeTrue(DockerEnvironment.isDockerAvailable(), "Docker is required for e2e tests");

        try (PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")) {
            postgres.start();
            Flyway.configure()
                    .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();

            JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource(postgres));
            ObjectMapper objectMapper = new ObjectMapper().configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);

            ExecutionJdbcStore executionStore = new ExecutionJdbcStore(jdbcTemplate);
            OutboxJdbcStore outboxStore = new OutboxJdbcStore(jdbcTemplate, objectMapper);

            BackendProperties properties = new BackendProperties();
            properties.getKafka().getSigning().setKid("test-kid");
            properties.getKafka().getSigning().setSecret("test-secret");
            properties.getKafka().getConsumer().setDlqEnabled(true);
            properties.getKafka().getConsumer().setMaxRetries(1);

            ExecutionIntentPublisher intentPublisher = new ExecutionIntentPublisher(
                    null,
                    providerOf((OutboxStore) outboxStore),
                    objectMapper,
                    new EnvelopeSigner(),
                    properties,
                    ObservationRegistry.create()
            );
            ExecutionService executionService = new ExecutionService(intentPublisher, providerOf(executionStore));

            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            ExecutionView execution = executionService.submit(new SubmitExecutionInput(orgId, projectId, "TEST_TASK", "{}"));
            assertEquals(ExecutionState.QUEUED, execution.state());

            List<OutboxEventRecord> outboxEvents = outboxStore.fetchUnpublished(10);
            assertEquals(1, outboxEvents.size());
            assertEquals("execution.intents.v1", outboxEvents.get(0).topic());

            Map<String, Object> resultPayload = Map.of(
                    "execution_id", execution.id().toString(),
                    "attempt_fence", 1L,
                    "state", "COMPLETED",
                    "runner_id", "runner-e2e"
            );
            String canonicalPayload = objectMapper.writeValueAsString(resultPayload);
            String signature = new EnvelopeSigner().sign(canonicalPayload, properties.getKafka().getSigning().getSecret());
            KafkaEnvelope resultEnvelope = new KafkaEnvelope(
                    "1.0.0",
                    "EXEC_RESULT",
                    Instant.now(),
                    300_000,
                    signature,
                    properties.getKafka().getSigning().getKid(),
                    resultPayload
            );

            DlqService dlqService = new DlqService(null, providerOf(null), new SimpleMeterRegistry());
            ExecutionResultConsumer consumer = new ExecutionResultConsumer(
                    new KafkaEnvelopeValidator(new SignatureVerifier(Map.of(
                            properties.getKafka().getSigning().getKid(),
                            properties.getKafka().getSigning().getSecret()
                    ))),
                    providerOf(executionStore),
                    dlqService,
                    properties,
                    objectMapper,
                    ObservationRegistry.create()
            );

            RecordingAck ack = new RecordingAck();
            consumer.consume(resultEnvelope, ack);
            assertEquals(1, ack.ackCount);

            ExecutionView completed = executionService.findById(execution.id());
            assertEquals(ExecutionState.COMPLETED, completed.state());

            List<OutboxEventRecord> stillUnpublished = outboxStore.fetchUnpublished(10);
            assertFalse(stillUnpublished.isEmpty());
        }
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

    private static final class RecordingAck implements Acknowledgment {
        private int ackCount;

        @Override
        public void acknowledge() {
            ackCount++;
        }
    }
}
