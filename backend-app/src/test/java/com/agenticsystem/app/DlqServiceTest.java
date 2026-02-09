package com.agenticsystem.app;

import com.agenticsystem.adapters.dlq.DlqEventRecord;
import com.agenticsystem.adapters.dlq.DlqStore;
import com.agenticsystem.adapters.security.KafkaEnvelope;
import com.agenticsystem.app.service.DlqService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DlqServiceTest {

    @Test
    void shouldRedriveBacklogWithinBatchSize() {
        DlqService service = new DlqService(null, providerOf(null), new SimpleMeterRegistry());
        service.publishToDlq(envelope("exec-1"), "first failure");
        service.publishToDlq(envelope("exec-2"), "second failure");

        assertEquals(1, service.redrive(1));
        assertEquals(1, service.redrive(10));
        assertEquals(0, service.redrive(10));
    }

    @Test
    void shouldRedrivePersistedEventsWhenStoreConfigured() {
        FakeDlqStore store = new FakeDlqStore();
        DlqService service = new DlqService(null, providerOf(store), new SimpleMeterRegistry());

        service.publishToDlq(envelope("exec-1"), "first failure");
        service.publishToDlq(envelope("exec-2"), "second failure");

        assertEquals(1, service.redrive(1));
        assertEquals(1, service.redrive(10));
        assertEquals(0, service.redrive(10));
        assertEquals(2, store.redrivenCount);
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

    private static KafkaEnvelope envelope(String executionId) {
        return new KafkaEnvelope(
                "1.0.0",
                "EXEC_RESULT",
                Instant.now(),
                30_000,
                "sig",
                "kid",
                Map.of(
                        "execution_id", executionId,
                        "attempt_fence", 1,
                        "state", "FAILED",
                        "runner_id", "runner-1"
                )
        );
    }

    private static final class FakeDlqStore implements DlqStore {
        private long idCounter = 1L;
        private int redrivenCount = 0;
        private final List<Entry> entries = new ArrayList<>();

        @Override
        public long enqueue(String reason, KafkaEnvelope envelope) {
            entries.add(new Entry(idCounter, reason, envelope, false));
            return idCounter++;
        }

        @Override
        public List<DlqEventRecord> fetchPending(int limit) {
            return entries.stream()
                    .filter(entry -> !entry.redriven)
                    .limit(limit)
                    .map(entry -> new DlqEventRecord(entry.id, entry.reason, entry.envelope))
                    .toList();
        }

        @Override
        public void markRedriven(long id) {
            for (int i = 0; i < entries.size(); i++) {
                Entry current = entries.get(i);
                if (current.id == id && !current.redriven) {
                    entries.set(i, new Entry(current.id, current.reason, current.envelope, true));
                    redrivenCount++;
                    return;
                }
            }
        }

        private record Entry(long id, String reason, KafkaEnvelope envelope, boolean redriven) {
        }
    }
}
