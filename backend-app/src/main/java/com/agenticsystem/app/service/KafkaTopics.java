package com.agenticsystem.app.service;

public final class KafkaTopics {
    public static final String EXECUTION_INTENTS = "execution.intents.v1";
    public static final String EXECUTION_RESULTS = "execution.results.v1";
    public static final String EXECUTION_DLQ = "execution.dlq.v1";
    public static final String SECURITY_EVENTS = "security.events.v1";

    private KafkaTopics() {
    }
}
