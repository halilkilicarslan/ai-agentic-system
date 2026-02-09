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
public class SecurityEventPublisher {
    private final KafkaTemplate<String, KafkaEnvelope> kafkaTemplate;
    private final ObjectProvider<OutboxStore> outboxStoreProvider;
    private final ObjectMapper objectMapper;
    private final EnvelopeSigner envelopeSigner;
    private final BackendProperties properties;
    private final ObservationRegistry observationRegistry;

    public SecurityEventPublisher(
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

    public void publish(String eventType, String runnerId, String details) {
        Map<String, Object> payload = Map.of(
                "event_type", eventType,
                "runner_id", runnerId,
                "details", details == null ? "" : details,
                "event_id", UUID.randomUUID().toString()
        );
        String canonicalPayload = canonicalPayload(payload);
        KafkaEnvelope envelope = new KafkaEnvelope(
                "1.0.0",
                "SECURITY_EVENT",
                Instant.now(),
                300_000,
                envelopeSigner.sign(canonicalPayload, properties.getKafka().getSigning().getSecret()),
                properties.getKafka().getSigning().getKid(),
                payload
        );

        Observation observation = Observation.start("security.event.publish", observationRegistry);
        try {
            OutboxStore store = outboxStoreProvider.getIfAvailable();
            if (store != null) {
                store.enqueue(
                        "security",
                        runnerId,
                        "SECURITY_EVENT",
                        KafkaTopics.SECURITY_EVENTS,
                        runnerId,
                        envelope
                );
            } else {
                kafkaTemplate.send(KafkaTopics.SECURITY_EVENTS, runnerId, envelope);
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
}
