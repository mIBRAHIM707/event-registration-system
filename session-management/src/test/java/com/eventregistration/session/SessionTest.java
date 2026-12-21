package com.eventregistration.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SessionTest {

    private static final String TITLE = "Opening Keynote";

    @Test
    void shouldCreateSessionWithValidDetails() {
        Session session = new Session("S1", TITLE, 5);

        assertEquals("S1", session.id());
        assertEquals(TITLE, session.title());
        assertEquals(5, session.capacity());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void shouldRejectNonPositiveCapacity(int capacity) {
        assertThrows(IllegalArgumentException.class, () -> new Session("S1", TITLE, capacity));
    }

    @Test
    void shouldRejectBlankId() {
        assertThrows(IllegalArgumentException.class, () -> new Session("", TITLE, 5));
    }

    @Test
    void shouldRejectBlankTitle() {
        assertThrows(IllegalArgumentException.class, () -> new Session("S1", " ", 5));
    }
}
