package com.eventregistration.session;

/**
 * Outcome of trying to reserve a seat in a session.
 */
public enum SeatReservation {

    /** A seat was reserved for the participant. */
    RESERVED,

    /** Every seat is taken, so no seat was reserved. */
    SESSION_FULL
}
