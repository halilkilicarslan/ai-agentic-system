package com.agenticsystem.adapters.dlq;

import com.agenticsystem.adapters.security.KafkaEnvelope;

public record DlqEventRecord(
        long id,
        String reason,
        KafkaEnvelope envelope
) {
}
