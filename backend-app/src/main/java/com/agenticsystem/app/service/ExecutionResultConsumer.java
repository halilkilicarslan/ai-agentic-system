package com.agenticsystem.app.service;

import com.agenticsystem.adapters.execution.ExecutionStore;
import com.agenticsystem.adapters.security.EnvelopeValidationException;
import com.agenticsystem.adapters.security.KafkaEnvelope;
import com.agenticsystem.adapters.security.KafkaEnvelopeValidator;
import com.agenticsystem.app.config.BackendProperties;
import com.agenticsystem.domain.execution.AttemptFence;
import com.agenticsystem.domain.execution.ExecutionState;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ExecutionResultConsumer {
    private static final Logger log = LoggerFactory.getLogger(ExecutionResultConsumer.class);

    private final KafkaEnvelopeValidator envelopeValidator;
    private final ObjectProvider<ExecutionStore> executionStoreProvider;
    private final DlqService dlqService;
    private final BackendProperties properties;
    private final ObjectMapper objectMapper;
    private final ObservationRegistry observationRegistry;
    private final Map<UUID, AttemptFence> fences = new ConcurrentHashMap<>();
    private final Map<String, Integer> retryCounters = new ConcurrentHashMap<>();

    public ExecutionResultConsumer(
            KafkaEnvelopeValidator envelopeValidator,
            ObjectProvider<ExecutionStore> executionStoreProvider,
            DlqService dlqService,
            BackendProperties properties,
            ObjectMapper objectMapper,
            ObservationRegistry observationRegistry
    ) {
        this.envelopeValidator = envelopeValidator;
        this.executionStoreProvider = executionStoreProvider;
        this.dlqService = dlqService;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.observationRegistry = observationRegistry;
    }

    @KafkaListener(topics = KafkaTopics.EXECUTION_RESULTS, groupId = "backend-results", containerFactory = "kafkaListenerContainerFactory")
    public void consume(KafkaEnvelope envelope, Acknowledgment acknowledgment) {
        Observation observation = Observation.start("execution.result.consume", observationRegistry);
        try {
            String canonicalPayload = canonicalPayload(envelope.payload());
            envelopeValidator.validate(envelope, canonicalPayload);

            UUID executionId = requiredUuid(envelope.payload().get("execution_id"), "execution_id");
            long attemptFence = requiredLong(envelope.payload().get("attempt_fence"), "attempt_fence");
            String runnerId = String.valueOf(envelope.payload().getOrDefault("runner_id", "unknown-runner"));

            AttemptFence fence = fences.computeIfAbsent(executionId, key -> new AttemptFence());
            if (!fence.accept(attemptFence)) {
                log.warn("stale_execution_result_rejected execution_id={} attempt_fence={} latest_fence={}",
                        executionId, attemptFence, fence.latest());
                acknowledgment.acknowledge();
                observation.stop();
                return;
            }

            Object stateRaw = envelope.payload().get("state");
            if (stateRaw == null) {
                throw new EnvelopeValidationException("state missing in execution result payload");
            }
            ExecutionState state = ExecutionState.valueOf(String.valueOf(stateRaw));

            ExecutionStore store = executionStoreProvider.getIfAvailable();
            if (store != null) {
                store.updateState(executionId, state, "runner_result", runnerId);
            }

            retryCounters.remove(retryKey(executionId, attemptFence));
            acknowledgment.acknowledge();
            observation.stop();
            log.info("execution_result_accepted execution_id={} attempt_fence={} state={} runner_id={}",
                    executionId, attemptFence, state, runnerId);
        } catch (Exception ex) {
            observation.error(ex);
            observation.stop();
            handleFailure(envelope, acknowledgment, ex);
        }
    }

    private void handleFailure(KafkaEnvelope envelope, Acknowledgment acknowledgment, Exception ex) {
        UUID executionId = optionalUuid(envelope.payload().get("execution_id"));
        long attemptFence = optionalLong(envelope.payload().get("attempt_fence"));
        String key = retryKey(executionId, attemptFence);
        int attempts = retryCounters.merge(key, 1, Integer::sum);

        if (attempts > properties.getKafka().getConsumer().getMaxRetries()) {
            if (properties.getKafka().getConsumer().isDlqEnabled()) {
                dlqService.publishToDlq(envelope, ex.getMessage());
            }
            acknowledgment.acknowledge();
            retryCounters.remove(key);
            log.warn("execution_result_moved_to_dlq execution_id={} attempt_fence={} attempts={} reason={}",
                    executionId, attemptFence, attempts, ex.getMessage());
            return;
        }

        log.warn("execution_result_retry_pending execution_id={} attempt_fence={} attempts={} reason={}",
                executionId, attemptFence, attempts, ex.getMessage());
        throw new IllegalStateException("Execution result processing failed; retrying", ex);
    }

    private String canonicalPayload(Map<String, Object> payload) {
        try {
            return objectMapper.copy()
                    .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true)
                    .writeValueAsString(payload);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to canonicalize result payload", ex);
        }
    }

    private static UUID requiredUuid(Object value, String field) {
        UUID parsed = optionalUuid(value);
        if (parsed == null) {
            throw new EnvelopeValidationException(field + " missing");
        }
        return parsed;
    }

    private static UUID optionalUuid(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(String.valueOf(value));
        } catch (Exception ex) {
            return null;
        }
    }

    private static long requiredLong(Object value, String field) {
        long parsed = optionalLong(value);
        if (parsed <= 0) {
            throw new EnvelopeValidationException(field + " missing");
        }
        return parsed;
    }

    private static long optionalLong(Object value) {
        if (value == null) {
            return 0L;
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception ex) {
            return 0L;
        }
    }

    private static String retryKey(UUID executionId, long attemptFence) {
        return (executionId == null ? "missing" : executionId.toString()) + ":" + attemptFence;
    }
}
