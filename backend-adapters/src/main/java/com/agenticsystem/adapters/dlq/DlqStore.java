package com.agenticsystem.adapters.dlq;

import com.agenticsystem.adapters.security.KafkaEnvelope;

import java.util.List;

public interface DlqStore {
    long enqueue(String reason, KafkaEnvelope envelope);

    List<DlqEventRecord> fetchPending(int limit);

    void markRedriven(long id);
}
