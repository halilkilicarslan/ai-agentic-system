package com.agenticsystem.app.service;

import com.agenticsystem.adapters.dlq.DlqEventRecord;
import com.agenticsystem.adapters.dlq.DlqStore;
import com.agenticsystem.adapters.security.KafkaEnvelope;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

@Service
public class DlqService {
    private static final Duration REDRIVE_DEDUP_WINDOW = Duration.ofMinutes(5);
    private static final int MAX_REDRIVE_BACKLOG = 10_000;

    private final KafkaTemplate<String, KafkaEnvelope> kafkaTemplate;
    private final ObjectProvider<DlqStore> dlqStoreProvider;
    private final Counter dlqRateCounter;
    private final Map<String, Instant> redriveDedup = new ConcurrentHashMap<>();
    private final Queue<KafkaEnvelope> redriveBacklog = new ConcurrentLinkedQueue<>();

    public DlqService(
            KafkaTemplate<String, KafkaEnvelope> kafkaTemplate,
            ObjectProvider<DlqStore> dlqStoreProvider,
            MeterRegistry meterRegistry
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.dlqStoreProvider = dlqStoreProvider;
        this.dlqRateCounter = Counter.builder("execution_dlq_rate").register(meterRegistry);
    }

    public void publishToDlq(KafkaEnvelope envelope, String reason) {
        KafkaEnvelope dlqEnvelope = new KafkaEnvelope(
                envelope.schemaVersion(),
                "EXEC_RESULT",
                Instant.now(),
                envelope.ttlMs(),
                envelope.signature(),
                envelope.kid(),
                Map.of(
                        "reason", reason,
                        "original_payload", envelope.payload()
                )
        );
        if (kafkaTemplate != null) {
            kafkaTemplate.send(KafkaTopics.EXECUTION_DLQ, "dlq", dlqEnvelope);
        }

        DlqStore store = dlqStoreProvider.getIfAvailable();
        if (store != null) {
            store.enqueue(reason, envelope);
        } else {
            redriveBacklog.offer(envelope);
            while (redriveBacklog.size() > MAX_REDRIVE_BACKLOG) {
                redriveBacklog.poll();
            }
        }
        dlqRateCounter.increment();
    }

    public boolean canRedrive(String dedupKey) {
        if (dedupKey == null || dedupKey.isBlank()) {
            return true;
        }
        Instant now = Instant.now();
        Instant previous = redriveDedup.put(dedupKey, now);
        return previous == null || previous.plus(REDRIVE_DEDUP_WINDOW).isBefore(now);
    }

    public int redrive(int maxBatch) {
        int safeBatch = Math.max(1, maxBatch);
        DlqStore store = dlqStoreProvider.getIfAvailable();
        if (store != null) {
            int redriven = 0;
            for (DlqEventRecord record : store.fetchPending(safeBatch)) {
                KafkaEnvelope envelope = record.envelope();
                if (kafkaTemplate != null) {
                    kafkaTemplate.send(KafkaTopics.EXECUTION_RESULTS, resolveExecutionKey(envelope), envelope);
                }
                store.markRedriven(record.id());
                redriven++;
            }
            return redriven;
        }

        int redriven = 0;
        while (redriven < safeBatch) {
            KafkaEnvelope envelope = redriveBacklog.poll();
            if (envelope == null) {
                break;
            }
            if (kafkaTemplate != null) {
                kafkaTemplate.send(KafkaTopics.EXECUTION_RESULTS, resolveExecutionKey(envelope), envelope);
            }
            redriven++;
        }
        return redriven;
    }

    private static String resolveExecutionKey(KafkaEnvelope envelope) {
        Object executionId = envelope.payload() == null ? null : envelope.payload().get("execution_id");
        return executionId == null ? "redrive" : String.valueOf(executionId);
    }
}
