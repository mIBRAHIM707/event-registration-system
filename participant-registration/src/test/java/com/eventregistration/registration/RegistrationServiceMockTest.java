package com.eventregistration.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eventregistration.records.RegistrationRecord;
import com.eventregistration.records.RegistrationRecordStore;
import com.eventregistration.session.SeatAllocator;
import com.eventregistration.session.SeatReservation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Tests {@link RegistrationService} in isolation, using test doubles for the session
 * and records modules: Mockito mocks to verify interactions and a lambda stub.
 */
@ExtendWith(MockitoExtension.class)
class RegistrationServiceMockTest {

    private static final Participant PARTICIPANT = new Participant("P01", "Ayesha Khan", "ayesha@giki.edu.pk");
    private static final RegistrationRequest REQUEST = new RegistrationRequest(PARTICIPANT, "S1");

    @Mock
    private SeatAllocator seatAllocator;

    @Mock
    private RegistrationRecordStore recordStore;

    @Test
    void shouldReserveSeatAndSaveRecordExactlyOnce() {
        when(seatAllocator.reserveSeat("S1", "P01")).thenReturn(SeatReservation.RESERVED);
        RegistrationService service = new RegistrationService(seatAllocator, recordStore);

        RegistrationResult result = service.register(REQUEST);

        assertEquals(RegistrationStatus.CONFIRMED, result.status());
        verify(seatAllocator, times(1)).reserveSeat("S1", "P01");
        verify(recordStore, times(1)).save(any(RegistrationRecord.class));
    }

    @Test
    void shouldNotSaveRecordForDuplicateRegistration() {
        when(seatAllocator.reserveSeat("S1", "P01")).thenReturn(SeatReservation.ALREADY_REGISTERED);
        RegistrationService service = new RegistrationService(seatAllocator, recordStore);

        RegistrationResult result = service.register(REQUEST);

        assertEquals(RegistrationStatus.DUPLICATE, result.status());
        verify(recordStore, never()).save(any());
    }

    @Test
    void shouldNotSaveRecordWhenSessionIsFull() {
        SeatAllocator fullSessionStub = (sessionId, participantId) -> SeatReservation.SESSION_FULL;
        RegistrationService service = new RegistrationService(fullSessionStub, recordStore);

        RegistrationResult result = service.register(REQUEST);

        assertEquals(RegistrationStatus.SESSION_FULL, result.status());
        verify(recordStore, never()).save(any());
    }
}
