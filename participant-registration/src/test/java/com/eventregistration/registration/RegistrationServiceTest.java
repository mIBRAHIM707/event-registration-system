package com.eventregistration.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.eventregistration.records.InMemoryRegistrationRecordStore;
import com.eventregistration.records.RegistrationRecord;
import com.eventregistration.session.SessionManager;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests the registration rules with the real session and records modules.
 */
class RegistrationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-21T09:00:00Z");
    private static final String SESSION_ID = "S1";

    private final Participant ayesha = new Participant("P01", "Ayesha Khan", "ayesha@giki.edu.pk");
    private final Participant bilal = new Participant("P02", "Bilal Ahmed", "bilal@giki.edu.pk");
    private final Participant sana = new Participant("P03", "Sana Iqbal", "sana@giki.edu.pk");

    private InMemoryRegistrationRecordStore recordStore;
    private RegistrationService service;

    @BeforeEach
    void setUp() {
        SessionManager sessionManager = new SessionManager();
        sessionManager.addSession(SESSION_ID, "Opening Keynote", 2);
        recordStore = new InMemoryRegistrationRecordStore();
        service = new RegistrationService(sessionManager, recordStore, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldConfirmValidRegistrationAndCreateRecord() {
        RegistrationResult result = service.register(new RegistrationRequest(ayesha, SESSION_ID));

        assertTrue(result.isConfirmed());
        assertEquals(Thread.currentThread().getName(), result.processedBy());
        RegistrationRecord savedRecord = recordStore.findAll().get(0);
        assertEquals("P01", savedRecord.participantId());
        assertEquals("Ayesha Khan", savedRecord.participantName());
        assertEquals(SESSION_ID, savedRecord.sessionId());
        assertEquals(NOW, savedRecord.registeredAt());
    }

    @Test
    void shouldRejectDuplicateRegistration() {
        service.register(new RegistrationRequest(ayesha, SESSION_ID));

        RegistrationResult second = service.register(new RegistrationRequest(ayesha, SESSION_ID));

        assertEquals(RegistrationStatus.DUPLICATE, second.status());
        assertFalse(second.isConfirmed());
        assertEquals(1, recordStore.count());
    }

    @Test
    void shouldRejectRegistrationWhenSessionCapacityIsReached() {
        service.register(new RegistrationRequest(ayesha, SESSION_ID));
        service.register(new RegistrationRequest(bilal, SESSION_ID));

        RegistrationResult third = service.register(new RegistrationRequest(sana, SESSION_ID));

        assertEquals(RegistrationStatus.SESSION_FULL, third.status());
        assertEquals(2, recordStore.count());
    }

    @Test
    void shouldRejectRegistrationForUnknownSession() {
        RegistrationResult result = service.register(new RegistrationRequest(ayesha, "S9"));

        assertEquals(RegistrationStatus.UNKNOWN_SESSION, result.status());
        assertEquals(0, recordStore.count());
    }

    @Test
    void shouldRejectNullRequest() {
        assertThrows(NullPointerException.class, () -> service.register(null));
    }
}
