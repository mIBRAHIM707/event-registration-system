package com.eventregistration.session;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Creates and looks up the conference sessions and allocates their seats. Thread-safe:
 * sessions are kept in a {@link ConcurrentHashMap} and each {@link Session} guards its
 * own seats, so registrations for different sessions never block each other.
 */
public final class SessionManager implements SeatAllocator {

    private final ConcurrentMap<String, Session> sessions = new ConcurrentHashMap<>();

    /**
     * Adds a new session.
     *
     * @param id       unique session id
     * @param title    session title
     * @param capacity number of seats
     * @return the new session
     * @throws IllegalArgumentException if a session with the same id already exists
     */
    public Session addSession(String id, String title, int capacity) {
        Session session = new Session(id, title, capacity);
        if (sessions.putIfAbsent(id, session) != null) {
            throw new IllegalArgumentException("Session already exists: " + id);
        }
        return session;
    }

    /**
     * Finds a session by id.
     *
     * @param id the session id
     * @return the session, or an empty optional if there is no such session
     */
    public Optional<Session> findSession(String id) {
        return Optional.ofNullable(sessions.get(id));
    }

    @Override
    public SeatReservation reserveSeat(String sessionId, String participantId) {
        return findSession(sessionId)
                .map(session -> session.reserveSeat(participantId))
                .orElse(SeatReservation.UNKNOWN_SESSION);
    }

    /**
     * Returns all sessions sorted by id.
     *
     * @return an unmodifiable list of sessions
     */
    public List<Session> sessions() {
        return sessions.values().stream()
                .sorted(Comparator.comparing(Session::id))
                .toList();
    }
}
