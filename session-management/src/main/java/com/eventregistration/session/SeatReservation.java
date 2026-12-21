package com.eventregistration.session;

/**
 * Outcome of trying to reserve a seat in a session.
 */
public enum SeatReservation {

    /** A seat was reserved for the participant. */
    RESERVED,

    /** The participant already holds a seat in this session. */
    ALREADY_REGISTERED,

    /** Every seat is taken, so no seat was reserved. */
    SESSION_FULL,

    /** No session exists with the requested id. */
    UNKNOWN_SESSION
}
