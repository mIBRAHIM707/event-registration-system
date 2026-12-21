package com.eventregistration.records;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class RegistrationRecordTest {

    private static final Instant REGISTERED_AT = Instant.parse("2026-12-21T09:00:00Z");

    @Test
    void shouldKeepAllRegistrationDetails() {
        RegistrationRecord registrationRecord =
                new RegistrationRecord("P01", "Ayesha Khan", "S1", REGISTERED_AT, "worker-1");

        assertEquals("P01", registrationRecord.participantId());
        assertEquals("Ayesha Khan", registrationRecord.participantName());
        assertEquals("S1", registrationRecord.sessionId());
        assertEquals(REGISTERED_AT, registrationRecord.registeredAt());
        assertEquals("worker-1", registrationRecord.processedBy());
    }

    @Test
    void shouldRejectBlankParticipantId() {
        assertThrows(IllegalArgumentException.class,
                () -> new RegistrationRecord(" ", "Ayesha Khan", "S1", REGISTERED_AT, "worker-1"));
    }

    @Test
    void shouldRejectMissingSessionId() {
        assertThrows(IllegalArgumentException.class,
                () -> new RegistrationRecord("P01", "Ayesha Khan", null, REGISTERED_AT, "worker-1"));
    }

    @Test
    void shouldRejectMissingTimestamp() {
        assertThrows(NullPointerException.class,
                () -> new RegistrationRecord("P01", "Ayesha Khan", "S1", null, "worker-1"));
    }
}
