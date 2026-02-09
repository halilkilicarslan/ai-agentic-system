package com.agenticsystem.adapters;

import com.agenticsystem.adapters.security.EnvelopeValidationException;
import com.agenticsystem.adapters.security.KafkaEnvelope;
import com.agenticsystem.adapters.security.KafkaEnvelopeValidator;
import com.agenticsystem.adapters.security.SignatureVerifier;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KafkaEnvelopeValidatorTest {

    @Test
    void shouldRejectInvalidSignature() {
        KafkaEnvelopeValidator validator = new KafkaEnvelopeValidator(new SignatureVerifier(Map.of("kid-1", "secret-1")));
        KafkaEnvelope envelope = new KafkaEnvelope(
                "1.2.0",
                "EXEC_RESULT",
                Instant.now(),
                30_000,
                "bad-signature",
                "kid-1",
                Map.of("execution_id", "x")
        );

        assertThrows(EnvelopeValidationException.class, () -> validator.validate(envelope, "payload"));
    }

    @Test
    void shouldAcceptValidEnvelope() throws Exception {
        String payload = "canonical-payload";
        String signature = hmac(payload, "secret-1");

        KafkaEnvelopeValidator validator = new KafkaEnvelopeValidator(new SignatureVerifier(Map.of("kid-1", "secret-1")));
        KafkaEnvelope envelope = new KafkaEnvelope(
                "1.2.0",
                "EXEC_RESULT",
                Instant.now(),
                30_000,
                signature,
                "kid-1",
                Map.of("execution_id", "x")
        );

        assertDoesNotThrow(() -> validator.validate(envelope, payload));
    }

    private static String hmac(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return Base64.getEncoder().encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
