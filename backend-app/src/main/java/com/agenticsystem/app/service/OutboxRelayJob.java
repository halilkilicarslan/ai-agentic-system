package com.agenticsystem.app.service;

import com.agenticsystem.adapters.outbox.OutboxEventRecord;
import com.agenticsystem.adapters.outbox.OutboxStore;
import com.agenticsystem.adapters.security.KafkaEnvelope;
import com.agenticsystem.app.config.BackendProperties;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxRelayJob {
    private static final Logger log = LoggerFactory.getLogger(OutboxRelayJob.class);

    private final ObjectProvider<OutboxStore> outboxStoreProvider;
    private final KafkaTemplate<String, KafkaEnvelope> kafkaTemplate;
    private final BackendProperties properties;
    private final ObservationRegistry observationRegistry;

    public OutboxRelayJob(
            ObjectProvider<OutboxStore> outboxStoreProvider,
            KafkaTemplate<String, KafkaEnvelope> kafkaTemplate,
            BackendProperties properties,
            ObservationRegistry observationRegistry
    ) {
        this.outboxStoreProvider = outboxStoreProvider;
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
        this.observationRegistry = observationRegistry;
    }

    @Scheduled(fixedDelayString = "${backend.outbox.poll-interval-ms:2000}")
    public void relay() {
        OutboxStore store = outboxStoreProvider.getIfAvailable();
        if (store == null) {
            return;
        }

        for (OutboxEventRecord event : store.fetchUnpublished(properties.getOutbox().getBatchSize())) {
            Observation observation = Observation.start("outbox.relay.publish", observationRegistry);
            try {
                kafkaTemplate.send(event.topic(), event.key(), event.envelope()).get();
                store.markPublished(event.id());
                observation.stop();
            } catch (Exception ex) {
                store.incrementPublishAttempts(event.id());
                observation.error(ex);
                observation.stop();
                log.warn("outbox_publish_failed outbox_id={} topic={} attempts={} reason={}",
                        event.id(), event.topic(), event.publishAttempts() + 1, ex.getMessage());
            }
        }
    }
}
