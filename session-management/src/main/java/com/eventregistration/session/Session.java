package com.eventregistration.session;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/**
 * A conference session with a fixed number of seats.
 *
 * <p>Seat reservations are guarded by a {@link ReentrantLock}, so the number of
 * registered participants can never go above the capacity, even when many threads
 * reserve seats at the same time.</p>
 */
public final class Session {

    private final String id;
    private final String title;
    private final int capacity;
    private final ReentrantLock lock = new ReentrantLock();
    private final Set<String> attendees = new LinkedHashSet<>();

    /**
     * Creates a session.
     *
     * @param id       unique session id, for example {@code S1}
     * @param title    session title shown to participants
     * @param capacity maximum number of participants, must be positive
     */
    public Session(String id, String title, int capacity) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Session id must not be blank");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Session title must not be blank");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Session capacity must be positive but was " + capacity);
        }
        this.id = id;
        this.title = title;
        this.capacity = capacity;
    }

    public String id() {
        return id;
    }

    public String title() {
        return title;
    }

    public int capacity() {
        return capacity;
    }

    /**
     * Tries to reserve a seat for a participant.
     *
     * @param participantId the participant who wants a seat
     * @return the outcome of the reservation
     */
    public SeatReservation reserveSeat(String participantId) {
        lock.lock();
        try {
            if (!attendees.contains(participantId)) {
                if (attendees.size() < capacity) {
                    attendees.add(participantId);
                    return SeatReservation.RESERVED;
                } else {
                    return SeatReservation.SESSION_FULL;
                }
            } else {
                return SeatReservation.ALREADY_REGISTERED;
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns the number of seats that are still free.
     *
     * @return the free seats
     */
    public int availableSeats() {
        lock.lock();
        try {
            return capacity - attendees.size();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns the number of participants holding a seat.
     *
     * @return the registered participant count
     */
    public int registeredCount() {
        lock.lock();
        try {
            return attendees.size();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public String toString() {
        return id + " (" + title + ", capacity " + capacity + ")";
    }
}
