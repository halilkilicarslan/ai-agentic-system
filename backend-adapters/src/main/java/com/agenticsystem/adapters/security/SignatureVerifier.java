package com.agenticsystem.adapters.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;

public class SignatureVerifier {
    private final Map<String, String> trustedKidToSecret;

    public SignatureVerifier(Map<String, String> trustedKidToSecret) {
        this.trustedKidToSecret = trustedKidToSecret;
    }

    public boolean verify(String kid, String canonicalPayload, String providedSignature) {
        Objects.requireNonNull(kid, "kid is required");
        String secret = trustedKidToSecret.get(kid);
        if (secret == null) {
            return false;
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(canonicalPayload.getBytes(StandardCharsets.UTF_8));
            String expected = Base64.getEncoder().encodeToString(digest);
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), providedSignature.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            return false;
        }
    }
}
