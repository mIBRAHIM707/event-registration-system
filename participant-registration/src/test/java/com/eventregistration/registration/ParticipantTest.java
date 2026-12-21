package com.eventregistration.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ParticipantTest {

    private static final String NAME = "Ayesha Khan";
    private static final String EMAIL = "ayesha@giki.edu.pk";

    @Test
    void shouldCreateParticipantWithValidDetails() {
        Participant participant = new Participant("P01", NAME, EMAIL);

        assertEquals("P01", participant.id());
        assertEquals(NAME, participant.name());
        assertEquals(EMAIL, participant.email());
    }

    @Test
    void shouldRejectBlankId() {
        assertThrows(IllegalArgumentException.class, () -> new Participant(" ", NAME, EMAIL));
    }

    @Test
    void shouldRejectMissingName() {
        assertThrows(IllegalArgumentException.class, () -> new Participant("P01", null, EMAIL));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ayesha", "@giki.edu.pk", "ayesha@"})
    void shouldRejectMalformedEmail(String email) {
        assertThrows(IllegalArgumentException.class, () -> new Participant("P01", NAME, email));
    }
}
