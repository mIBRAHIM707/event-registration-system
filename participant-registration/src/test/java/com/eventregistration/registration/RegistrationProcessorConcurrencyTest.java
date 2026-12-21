package com.eventregistration.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.eventregistration.records.InMemoryRegistrationRecordStore;
import com.eventregistration.records.RegistrationRecord;
import com.eventregistration.session.Session;
import com.eventregistration.session.SessionManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Timeout;

/**
 * End-to-end stress test of the Producer-Consumer pipeline: 8 producer threads submit
 * 360 requests (every participant asks for every session three times) to 4 consumer
 * threads. Afterwards no session may be over capacity and nobody may hold two seats in
 * the same session.
 */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class RegistrationProcessorConcurrencyTest {

    private static final int PRODUCERS = 8;
    private static final int CONSUMERS = 4;
    private static final int QUEUE_CAPACITY = 16;
    private static final int PARTICIPANTS = 40;
    private static final int ATTEMPTS_PER_SESSION = 3;
    private static final Map<String, Integer> CAPACITIES = Map.of("S1", 5, "S2", 10, "S3", 3);

    @RepeatedTest(5)
    void shouldNeverExceedCapacityOrRegisterDuplicatesUnderLoad() throws Exception {
        SessionManager sessionManager = new SessionManager();
        CAPACITIES.forEach((id, capacity) -> sessionManager.addSession(id, "Session " + id, capacity));
        InMemoryRegistrationRecordStore recordStore = new InMemoryRegistrationRecordStore();
        RegistrationService service = new RegistrationService(sessionManager, recordStore);
        List<RegistrationRequest> requests = buildRequests();

        List<RegistrationResult> results = processConcurrently(service, requests);

        assertEquals(requests.size(), results.size());
        for (Session session : sessionManager.sessions()) {
            List<RegistrationRecord> sessionRecords = recordStore.findBySession(session.id());
            Set<String> distinctParticipants = sessionRecords.stream()
                    .map(RegistrationRecord::participantId)
                    .collect(Collectors.toSet());

            assertEquals(session.capacity(), sessionRecords.size(), "seats filled in " + session.id());
            assertEquals(session.capacity(), session.registeredCount(), "registered count in " + session.id());
            assertEquals(sessionRecords.size(), distinctParticipants.size(), "duplicate seat in " + session.id());
        }
        long confirmed = results.stream().filter(RegistrationResult::isConfirmed).count();
        int totalSeats = CAPACITIES.values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(totalSeats, confirmed);
        assertEquals(totalSeats, recordStore.count());
        assertTrue(results.stream().filter(result -> !result.isConfirmed())
                .allMatch(result -> result.status() == RegistrationStatus.DUPLICATE
                        || result.status() == RegistrationStatus.SESSION_FULL));
    }

    private static List<RegistrationRequest> buildRequests() {
        List<RegistrationRequest> requests = new ArrayList<>();
        for (int attempt = 0; attempt < ATTEMPTS_PER_SESSION; attempt++) {
            for (int p = 1; p <= PARTICIPANTS; p++) {
                Participant participant = new Participant("P" + p, "Participant " + p, "p" + p + "@giki.edu.pk");
                for (String sessionId : CAPACITIES.keySet()) {
                    requests.add(new RegistrationRequest(participant, sessionId));
                }
            }
        }
        return requests;
    }

    private static List<RegistrationResult> processConcurrently(RegistrationService service,
                                                                List<RegistrationRequest> requests)
            throws Exception {
        ExecutorService producerPool = Executors.newFixedThreadPool(PRODUCERS, new NamedThreadFactory("producer"));
        CountDownLatch startGate = new CountDownLatch(1);
        Queue<CompletableFuture<RegistrationResult>> futures = new ConcurrentLinkedQueue<>();
        try (RegistrationProcessor processor = RegistrationProcessor.start(service, CONSUMERS, QUEUE_CAPACITY)) {
            List<CompletableFuture<Void>> producers = new ArrayList<>();
            for (int p = 0; p < PRODUCERS; p++) {
                List<RegistrationRequest> slice = everyNth(requests, p, PRODUCERS);
                producers.add(CompletableFuture.runAsync(
                        () -> submitAll(processor, slice, startGate, futures), producerPool));
            }
            startGate.countDown();
            CompletableFuture.allOf(producers.toArray(CompletableFuture[]::new)).get(20, TimeUnit.SECONDS);
        } finally {
            producerPool.shutdown();
        }
        return futures.stream().map(CompletableFuture::join).toList();
    }

    private static void submitAll(RegistrationProcessor processor, List<RegistrationRequest> slice,
                                  CountDownLatch startGate, Queue<CompletableFuture<RegistrationResult>> futures) {
        try {
            startGate.await();
            for (RegistrationRequest request : slice) {
                futures.add(processor.submit(request));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CompletionException(e);
        }
    }

    private static List<RegistrationRequest> everyNth(List<RegistrationRequest> requests, int offset, int step) {
        List<RegistrationRequest> slice = new ArrayList<>();
        for (int i = offset; i < requests.size(); i += step) {
            slice.add(requests.get(i));
        }
        return slice;
    }
}
