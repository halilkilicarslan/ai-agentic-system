package com.agenticsystem.app;

import com.agenticsystem.adapters.execution.ExecutionStore;
import com.agenticsystem.adapters.execution.ExecutionAttemptRecord;
import com.agenticsystem.adapters.execution.ExecutionPageResult;
import com.agenticsystem.adapters.execution.ExecutionRecord;
import com.agenticsystem.adapters.security.EnvelopeSigner;
import com.agenticsystem.adapters.security.KafkaEnvelope;
import com.agenticsystem.adapters.security.KafkaEnvelopeValidator;
import com.agenticsystem.adapters.security.SignatureVerifier;
import com.agenticsystem.app.config.BackendProperties;
import com.agenticsystem.app.service.DlqService;
import com.agenticsystem.app.service.ExecutionResultConsumer;
import com.agenticsystem.domain.execution.ExecutionState;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.kafka.support.Acknowledgment;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExecutionResultConsumerTest {

    @Test
    void shouldMoveToDlqAfterMaxRetriesAndAcknowledge() {
        BackendProperties properties = new BackendProperties();
        properties.getKafka().getConsumer().setMaxRetries(1);
        properties.getKafka().getConsumer().setDlqEnabled(true);

        RecordingDlqService dlqService = new RecordingDlqService();
        ExecutionResultConsumer consumer = new ExecutionResultConsumer(
                new KafkaEnvelopeValidator(new SignatureVerifier(Map.of("local-kid", "secret-a"))),
                providerOf((ExecutionStore) null),
                dlqService,
                properties,
                new ObjectMapper(),
                ObservationRegistry.create()
        );

        KafkaEnvelope envelope = new KafkaEnvelope(
                "1.0.0",
                "EXEC_RESULT",
                Instant.now(),
                1000,
                "bad-signature",
                "local-kid",
                Map.of(
                        "execution_id", "6ebf5ff4-6a07-4fb4-9f67-ae5bc8a04236",
                        "attempt_fence", 1,
                        "state", "COMPLETED",
                        "runner_id", "runner-1"
                )
        );
        RecordingAck ack = new RecordingAck();

        assertThrows(IllegalStateException.class, () -> consumer.consume(envelope, ack));
        consumer.consume(envelope, ack);

        assertEquals(1, dlqService.publishedCount);
        assertEquals(1, ack.ackCount);
    }

    @Test
    void shouldNotAcknowledgeWhenStateUpdateFails() throws Exception {
        BackendProperties properties = new BackendProperties();
        properties.getKafka().getConsumer().setMaxRetries(2);
        properties.getKafka().getConsumer().setDlqEnabled(false);

        ObjectMapper mapper = new ObjectMapper().configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
        Map<String, Object> payload = Map.of(
                "execution_id", UUID.randomUUID().toString(),
                "attempt_fence", 1,
                "state", "COMPLETED",
                "runner_id", "runner-1"
        );
        String signature = new EnvelopeSigner().sign(mapper.writeValueAsString(payload), "secret-a");
        KafkaEnvelope envelope = new KafkaEnvelope(
                "1.0.0",
                "EXEC_RESULT",
                Instant.now(),
                1000,
                signature,
                "local-kid",
                payload
        );

        ExecutionResultConsumer consumer = new ExecutionResultConsumer(
                new KafkaEnvelopeValidator(new SignatureVerifier(Map.of("local-kid", "secret-a"))),
                providerOf(new FailingExecutionStore()),
                new RecordingDlqService(),
                properties,
                new ObjectMapper(),
                ObservationRegistry.create()
        );
        RecordingAck ack = new RecordingAck();

        assertThrows(IllegalStateException.class, () -> consumer.consume(envelope, ack));
        assertEquals(0, ack.ackCount);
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

    private static final class RecordingDlqService extends DlqService {
        private int publishedCount;

        private RecordingDlqService() {
            super(null, providerOf(null), new SimpleMeterRegistry());
        }

        @Override
        public void publishToDlq(KafkaEnvelope envelope, String reason) {
            publishedCount++;
        }
    }

    private static final class FailingExecutionStore implements ExecutionStore {
        @Override
        public void createQueuedExecution(UUID executionId, UUID orgId, UUID projectId, long attemptFence, String actor) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ExecutionRecord updateState(UUID executionId, ExecutionState nextState, String reason, String actor) {
            throw new IllegalStateException("db write failed");
        }

        @Override
        public void upsertLegalHold(UUID executionId, String reason, String actor) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void markLegalHoldReleased(UUID executionId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean canCleanupExecution(UUID executionId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ExecutionRecord findById(UUID executionId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<ExecutionAttemptRecord> listAttempts(UUID executionId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ExecutionPageResult list(UUID orgId, UUID projectId, List<ExecutionState> states, int page, int size) {
            throw new UnsupportedOperationException();
        }
    }
}
