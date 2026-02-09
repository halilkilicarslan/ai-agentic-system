package com.agenticsystem.adapters;

import com.agenticsystem.adapters.security.EnvelopeSigner;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class EnvelopeSignerTest {

    @Test
    void shouldProduceDeterministicSignatureForSameInput() {
        EnvelopeSigner signer = new EnvelopeSigner();

        String s1 = signer.sign("{\"a\":1}", "secret");
        String s2 = signer.sign("{\"a\":1}", "secret");

        assertEquals(s1, s2);
    }

    @Test
    void shouldProduceDifferentSignatureForDifferentInput() {
        EnvelopeSigner signer = new EnvelopeSigner();

        String s1 = signer.sign("{\"a\":1}", "secret");
        String s2 = signer.sign("{\"a\":2}", "secret");

        assertNotEquals(s1, s2);
    }
}
