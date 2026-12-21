package com.eventregistration.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for the session capacity feature, written before the implementation (TDD).
 * The capacity tests use boundary-value analysis: capacity - 1, capacity and capacity + 1.
 */
class SessionSeatReservationTest {

    private static final int CAPACITY = 3;

    private Session session;

    @BeforeEach
    void setUp() {
        session = new Session("S2", "Concurrency in Java", CAPACITY);
    }

    @Test
    void shouldReserveSeatWhenSessionHasFreeSeats() {
        assertEquals(SeatReservation.RESERVED, session.reserveSeat("P01"));
        assertEquals(1, session.registeredCount());
        assertEquals(CAPACITY - 1, session.availableSeats());
    }

    @Test
    void shouldReserveTheLastFreeSeat() {
        reserveSeatsForDifferentParticipants(CAPACITY - 1);

        assertEquals(SeatReservation.RESERVED, session.reserveSeat("LAST"));
        assertEquals(0, session.availableSeats());
    }

    @Test
    void shouldRejectReservationWhenSessionIsFull() {
        reserveSeatsForDifferentParticipants(CAPACITY);

        assertEquals(SeatReservation.SESSION_FULL, session.reserveSeat("LATE"));
        assertEquals(CAPACITY, session.registeredCount());
        assertEquals(0, session.availableSeats());
    }

    @Test
    void shouldRejectDuplicateReservationBySameParticipant() {
        session.reserveSeat("P01");

        assertEquals(SeatReservation.ALREADY_REGISTERED, session.reserveSeat("P01"));
        assertEquals(1, session.registeredCount());
    }

    @Test
    void shouldReportDuplicateRatherThanFullWhenParticipantAlreadyHoldsSeat() {
        reserveSeatsForDifferentParticipants(CAPACITY);

        assertEquals(SeatReservation.ALREADY_REGISTERED, session.reserveSeat("P1"));
    }

    @Test
    void shouldListAttendeesInReservationOrder() {
        session.reserveSeat("P02");
        session.reserveSeat("P01");

        assertEquals(List.of("P02", "P01"), session.attendees());
    }

    @Test
    void shouldRejectBlankParticipantId() {
        assertThrows(IllegalArgumentException.class, () -> session.reserveSeat(" "));
    }

    private void reserveSeatsForDifferentParticipants(int count) {
        for (int i = 1; i <= count; i++) {
            session.reserveSeat("P" + i);
        }
    }
}
