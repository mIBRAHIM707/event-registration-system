package com.eventregistration.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.eventregistration.records.InMemoryRegistrationRecordStore;
import com.eventregistration.session.SeatAllocator;
import com.eventregistration.session.SeatReservation;
import com.eventregistration.session.SessionManager;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Tests the asynchronous behaviour of the Producer-Consumer processor.
 */
@Timeout(value = 10, unit = TimeUnit.SECONDS)
class RegistrationProcessorTest {

    private static final Participant AYESHA = new Participant("P01", "Ayesha Khan", "ayesha@giki.edu.pk");
    private static final String WORKER_PREFIX = "registration-worker-";

    private SessionManager sessionManager;
    private InMemoryRegistrationRecordStore recordStore;
    private RegistrationProcessor processor;

    @BeforeEach
    void setUp() {
        sessionManager = new SessionManager();
        sessionManager.addSession("S1", "Opening Keynote", 100);
        recordStore = new InMemoryRegistrationRecordStore();
        processor = RegistrationProcessor.start(new RegistrationService(sessionManager, recordStore), 2, 5);
    }

    @AfterEach
    void tearDown() {
        processor.close();
    }

    @Test
    void shouldCompleteFutureOnWorkerThread() throws Exception {
        CompletableFuture<RegistrationResult> future = processor.submit(new RegistrationRequest(AYESHA, "S1"));

        RegistrationResult result = future.get(5, TimeUnit.SECONDS);

        assertEquals(RegistrationStatus.CONFIRMED, result.status());
        assertTrue(result.processedBy().startsWith(WORKER_PREFIX));
        assertNotEquals(Thread.currentThread().getName(), result.processedBy());
    }

    @Test
    void shouldAllowChainingOfDependentSteps() throws Exception {
        CompletableFuture<String> confirmation = processor.submit(new RegistrationRequest(AYESHA, "S1"))
                .thenApply(RegistrationResult::status)
                .thenApply(status -> "Registration " + status);

        assertEquals("Registration CONFIRMED", confirmation.get(5, TimeUnit.SECONDS));
    }

    @Test
    void shouldCompleteExceptionallyWhenProcessingFailsAndKeepWorking() throws Exception {
        SeatAllocator failingForBrokenSession = (sessionId, participantId) -> {
            if ("BROKEN".equals(sessionId)) {
                throw new IllegalStateException("Session service unavailable");
            }
            return SeatReservation.RESERVED;
        };
        try (RegistrationProcessor failingProcessor = RegistrationProcessor.start(
                new RegistrationService(failingForBrokenSession, recordStore), 1, 5)) {

            CompletableFuture<RegistrationResult> failed = failingProcessor.submit(new RegistrationRequest(AYESHA, "BROKEN"));
            CompletableFuture<RegistrationResult> next = failingProcessor.submit(new RegistrationRequest(AYESHA, "S1"));

            ExecutionException error = assertThrows(ExecutionException.class, () -> failed.get(5, TimeUnit.SECONDS));
            assertInstanceOf(IllegalStateException.class, error.getCause());
            String outcome = failed.thenApply(result -> "registered")
                    .exceptionally(e -> "failed: " + e.getCause().getMessage())
                    .get(5, TimeUnit.SECONDS);
            assertEquals("failed: Session service unavailable", outcome);
            assertEquals(RegistrationStatus.CONFIRMED, next.get(5, TimeUnit.SECONDS).status());
        }
    }

    @Test
    void shouldProcessEveryQueuedRequestBeforeShuttingDown() throws Exception {
        List<CompletableFuture<RegistrationResult>> futures = new ArrayList<>();
        for (int i = 1; i <= 50; i++) {
            Participant participant = new Participant("P" + i, "Participant " + i, "p" + i + "@giki.edu.pk");
            futures.add(processor.submit(new RegistrationRequest(participant, "S1")));
        }

        processor.shutdown();

        assertTrue(processor.isShutdown());
        assertTrue(futures.stream().allMatch(future -> future.isDone() && !future.isCompletedExceptionally()));
        assertEquals(50, recordStore.count());
    }

    @Test
    void shouldRejectRequestsAfterShutdown() {
        processor.close();
        RegistrationRequest request = new RegistrationRequest(AYESHA, "S1");

        assertThrows(RejectedExecutionException.class, () -> processor.submit(request));
    }

    @Test
    void shouldRejectInvalidConfiguration() {
        RegistrationService service = new RegistrationService(sessionManager, recordStore);

        assertThrows(IllegalArgumentException.class, () -> RegistrationProcessor.start(service, 0, 5));
        assertThrows(IllegalArgumentException.class, () -> RegistrationProcessor.start(service, 2, 0));
    }
}
