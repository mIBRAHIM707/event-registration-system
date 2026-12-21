package com.eventregistration.session;

/**
 * A conference session with a fixed number of seats.
 */
public final class Session {

    private final String id;
    private final String title;
    private final int capacity;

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
        // Stub for the red phase: always claims success and never counts the seat.
        return SeatReservation.RESERVED;
    }

    /**
     * Returns the number of seats that are still free.
     *
     * @return the free seats
     */
    public int availableSeats() {
        return capacity;
    }

    /**
     * Returns the number of participants holding a seat.
     *
     * @return the registered participant count
     */
    public int registeredCount() {
        return 0;
    }

    @Override
    public String toString() {
        return id + " (" + title + ", capacity " + capacity + ")";
    }
}
