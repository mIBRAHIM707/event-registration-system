package com.eventregistration.session;

/**
 * The only session operation the registration module needs. Depending on this small
 * interface, rather than on {@link SessionManager}, keeps the modules loosely coupled
 * and lets tests replace the session module with a stub or a mock.
 */
public interface SeatAllocator {

    /**
     * Tries to reserve a seat in a session. Must be safe to call from many threads.
     *
     * @param sessionId     the session id
     * @param participantId the participant who wants a seat
     * @return the outcome of the reservation
     */
    SeatReservation reserveSeat(String sessionId, String participantId);
}
