package com.eventregistration.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class RegistrationRequestTest {

    private static final Participant PARTICIPANT = new Participant("P01", "Ayesha Khan", "ayesha@giki.edu.pk");

    @Test
    void shouldDescribeParticipantAndSession() {
        assertEquals("P01 -> S1", new RegistrationRequest(PARTICIPANT, "S1").describe());
    }

    @Test
    void shouldRejectRequestWithoutParticipant() {
        assertThrows(NullPointerException.class, () -> new RegistrationRequest(null, "S1"));
    }

    @Test
    void shouldRejectRequestWithBlankSession() {
        assertThrows(IllegalArgumentException.class, () -> new RegistrationRequest(PARTICIPANT, ""));
    }
}
