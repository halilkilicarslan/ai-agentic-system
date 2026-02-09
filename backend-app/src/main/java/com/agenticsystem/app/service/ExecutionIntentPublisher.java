package com.agenticsystem.app.service;

import com.agenticsystem.adapters.outbox.OutboxStore;
import com.agenticsystem.adapters.security.EnvelopeSigner;
import com.agenticsystem.adapters.security.KafkaEnvelope;
import com.agenticsystem.app.config.BackendProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class ExecutionIntentPublisher {
    private final KafkaTemplate<String, KafkaEnvelope> kafkaTemplate;
    private final ObjectProvider<OutboxStore> outboxStoreProvider;
    private final ObjectMapper objectMapper;
    private final EnvelopeSigner envelopeSigner;
    private final BackendProperties properties;
    private final ObservationRegistry observationRegistry;

    public ExecutionIntentPublisher(
            KafkaTemplate<String, KafkaEnvelope> kafkaTemplate,
            ObjectProvider<OutboxStore> outboxStoreProvider,
            ObjectMapper objectMapper,
            EnvelopeSigner envelopeSigner,
            BackendProperties properties,
            ObservationRegistry observationRegistry
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.outboxStoreProvider = outboxStoreProvider;
        this.objectMapper = objectMapper;
        this.envelopeSigner = envelopeSigner;
        this.properties = properties;
        this.observationRegistry = observationRegistry;
    }

    protected ExecutionIntentPublisher() {
        this(
                null,
                emptyProvider(),
                new ObjectMapper(),
                new EnvelopeSigner(),
                new BackendProperties(),
                ObservationRegistry.create()
        );
    }

    public void publishIntent(UUID executionId, long attemptFence, UUID orgId, UUID projectId, String taskType) {
        Map<String, Object> payload = Map.of(
                "execution_id", executionId,
                "attempt_no", 1,
                "attempt_fence", attemptFence,
                "org_id", orgId,
                "project_id", projectId,
                "task_type", taskType
        );
        String canonicalPayload = canonicalPayload(payload);
        KafkaEnvelope envelope = new KafkaEnvelope(
                "1.0.0",
                "EXEC_INTENT",
                Instant.now(),
                300_000,
                envelopeSigner.sign(canonicalPayload, properties.getKafka().getSigning().getSecret()),
                properties.getKafka().getSigning().getKid(),
                payload
        );

        Observation observation = Observation.start("execution.intent.publish", observationRegistry);
        try {
            OutboxStore store = outboxStoreProvider.getIfAvailable();
            if (store != null) {
                store.enqueue(
                        "execution",
                        executionId.toString(),
                        "EXEC_INTENT",
                        KafkaTopics.EXECUTION_INTENTS,
                        executionId.toString(),
                        envelope
                );
            } else {
                kafkaTemplate.send(KafkaTopics.EXECUTION_INTENTS, executionId.toString(), envelope);
            }
            observation.stop();
        } catch (RuntimeException ex) {
            observation.error(ex);
            observation.stop();
            throw ex;
        }
    }

    private String canonicalPayload(Map<String, Object> payload) {
        try {
            return objectMapper.copy()
                    .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true)
                    .writeValueAsString(payload);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to build canonical payload", ex);
        }
    }

    private static <T> ObjectProvider<T> emptyProvider() {
        return new ObjectProvider<>() {
            @Override
            public T getObject(Object... args) {
                return null;
            }

            @Override
            public T getIfAvailable() {
                return null;
            }

            @Override
            public T getIfUnique() {
                return null;
            }

            @Override
            public T getObject() {
                return null;
            }
        };
    }
}
