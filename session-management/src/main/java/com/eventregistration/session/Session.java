package com.eventregistration.session;

import java.util.LinkedHashSet;
import java.util.List;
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
     * <p>The duplicate check, the capacity check and the seat update form one critical
     * section, so two threads can never both take the last seat and a participant can
     * never hold two seats in the same session.</p>
     *
     * @param participantId the participant who wants a seat
     * @return {@link SeatReservation#ALREADY_REGISTERED} if the participant already has a
     *         seat, {@link SeatReservation#SESSION_FULL} if no seat is free, otherwise
     *         {@link SeatReservation#RESERVED}
     */
    public SeatReservation reserveSeat(String participantId) {
        if (participantId == null || participantId.isBlank()) {
            throw new IllegalArgumentException("participantId must not be blank");
        }
        lock.lock();
        try {
            if (attendees.contains(participantId)) {
                return SeatReservation.ALREADY_REGISTERED;
            }
            if (isFull()) {
                return SeatReservation.SESSION_FULL;
            }
            attendees.add(participantId);
            return SeatReservation.RESERVED;
        } finally {
            lock.unlock();
        }
    }

    /** Must be called while holding {@link #lock}. */
    private boolean isFull() {
        return attendees.size() >= capacity;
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

    /**
     * Returns the ids of the participants holding a seat, in reservation order.
     *
     * @return an unmodifiable snapshot of the attendee ids
     */
    public List<String> attendees() {
        lock.lock();
        try {
            return List.copyOf(attendees);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public String toString() {
        return id + " (" + title + ", capacity " + capacity + ")";
    }
}
