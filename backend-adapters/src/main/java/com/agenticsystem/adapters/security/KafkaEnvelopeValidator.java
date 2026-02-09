package com.agenticsystem.adapters.security;

import java.time.Instant;

public class KafkaEnvelopeValidator {
    private final SignatureVerifier signatureVerifier;

    public KafkaEnvelopeValidator(SignatureVerifier signatureVerifier) {
        this.signatureVerifier = signatureVerifier;
    }

    public void validate(KafkaEnvelope envelope, String canonicalPayload) {
        require(envelope.schemaVersion() != null && !envelope.schemaVersion().isBlank(), "schema_version missing");
        require(envelope.messageType() != null && !envelope.messageType().isBlank(), "message_type missing");
        require(envelope.producedAt() != null, "produced_at missing");
        require(envelope.ttlMs() > 0, "ttl_ms must be positive");
        require(envelope.signature() != null && !envelope.signature().isBlank(), "signature missing");
        require(envelope.kid() != null && !envelope.kid().isBlank(), "kid missing");
        require(envelope.payload() != null, "payload missing");

        Instant expiresAt = envelope.producedAt().plusMillis(envelope.ttlMs());
        if (expiresAt.isBefore(Instant.now())) {
            throw new EnvelopeValidationException("message TTL expired");
        }

        if (!signatureVerifier.verify(envelope.kid(), canonicalPayload, envelope.signature())) {
            throw new EnvelopeValidationException("signature verification failed");
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new EnvelopeValidationException(message);
        }
    }
}
