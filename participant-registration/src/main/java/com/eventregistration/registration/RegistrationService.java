package com.eventregistration.registration;

import com.eventregistration.records.RegistrationRecord;
import com.eventregistration.records.RegistrationRecordStore;
import com.eventregistration.session.SeatAllocator;
import com.eventregistration.session.SeatReservation;
import java.time.Clock;
import java.util.Objects;

/**
 * Registers one participant for one session: reserves a seat through the
 * {@link SeatAllocator} and, when a seat was reserved, saves a registration record.
 *
 * <p>The service holds no mutable state of its own, so one instance can be shared by
 * all worker threads. Thread safety of the seat count comes from the session module.</p>
 */
public final class RegistrationService {

    private final SeatAllocator seatAllocator;
    private final RegistrationRecordStore recordStore;
    private final Clock clock;

    public RegistrationService(SeatAllocator seatAllocator, RegistrationRecordStore recordStore) {
        this(seatAllocator, recordStore, Clock.systemUTC());
    }

    public RegistrationService(SeatAllocator seatAllocator, RegistrationRecordStore recordStore, Clock clock) {
        this.seatAllocator = Objects.requireNonNull(seatAllocator, "seatAllocator must not be null");
        this.recordStore = Objects.requireNonNull(recordStore, "recordStore must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    /**
     * Processes a registration request on the calling thread.
     *
     * @param request the request to process
     * @return the result, including the name of the thread that processed it
     */
    public RegistrationResult register(RegistrationRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        String workerName = Thread.currentThread().getName();
        Participant participant = request.participant();

        SeatReservation reservation = seatAllocator.reserveSeat(request.sessionId(), participant.id());
        RegistrationStatus status = toStatus(reservation);

        if (status == RegistrationStatus.CONFIRMED) {
            recordStore.save(new RegistrationRecord(
                    participant.id(), participant.name(), request.sessionId(), clock.instant(), workerName));
        }
        return new RegistrationResult(request, status, workerName);
    }

    private static RegistrationStatus toStatus(SeatReservation reservation) {
        return switch (reservation) {
            case RESERVED -> RegistrationStatus.CONFIRMED;
            case ALREADY_REGISTERED -> RegistrationStatus.DUPLICATE;
            case SESSION_FULL -> RegistrationStatus.SESSION_FULL;
            case UNKNOWN_SESSION -> RegistrationStatus.UNKNOWN_SESSION;
        };
    }
}
