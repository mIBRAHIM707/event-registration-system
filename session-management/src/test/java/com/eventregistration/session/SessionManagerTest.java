package com.eventregistration.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SessionManagerTest {

    private SessionManager manager;

    @BeforeEach
    void setUp() {
        manager = new SessionManager();
    }

    @Test
    void shouldAddAndFindSession() {
        Session keynote = manager.addSession("S1", "Opening Keynote", 5);

        assertSame(keynote, manager.findSession("S1").orElseThrow());
    }

    @Test
    void shouldReturnEmptyForUnknownSession() {
        assertTrue(manager.findSession("S9").isEmpty());
    }

    @Test
    void shouldRejectDuplicateSessionId() {
        manager.addSession("S1", "Opening Keynote", 5);

        assertThrows(IllegalArgumentException.class, () -> manager.addSession("S1", "Another Talk", 3));
    }

    @Test
    void shouldReserveSeatInExistingSession() {
        Session keynote = manager.addSession("S1", "Opening Keynote", 1);

        assertEquals(SeatReservation.RESERVED, manager.reserveSeat("S1", "P01"));
        assertEquals(SeatReservation.SESSION_FULL, manager.reserveSeat("S1", "P02"));
        assertEquals(List.of("P01"), keynote.attendees());
    }

    @Test
    void shouldReportUnknownSessionWhenReservingSeat() {
        assertEquals(SeatReservation.UNKNOWN_SESSION, manager.reserveSeat("S9", "P01"));
    }

    @Test
    void shouldListSessionsSortedById() {
        manager.addSession("S2", "Concurrency in Java", 4);
        manager.addSession("S1", "Opening Keynote", 5);

        List<String> ids = manager.sessions().stream().map(Session::id).toList();

        assertEquals(List.of("S1", "S2"), ids);
    }
}
