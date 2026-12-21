package com.eventregistration.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.IntStream;
import org.junit.jupiter.api.RepeatedTest;

/**
 * Stress tests: many threads reserve seats at the same moment. A start gate
 * ({@link CountDownLatch}) releases all threads together to maximise contention.
 */
class SessionConcurrencyTest {

    private static final int THREADS = 16;

    @RepeatedTest(10)
    void shouldNeverExceedCapacityUnderConcurrentReservations() throws Exception {
        int capacity = 10;
        int participants = 200;
        Session session = new Session("S1", "Opening Keynote", capacity);
        List<String> participantIds = IntStream.rangeClosed(1, participants).mapToObj(i -> "P" + i).toList();

        List<SeatReservation> outcomes = reserveConcurrently(session, participantIds);

        assertEquals(capacity, Collections.frequency(outcomes, SeatReservation.RESERVED));
        assertEquals(participants - capacity, Collections.frequency(outcomes, SeatReservation.SESSION_FULL));
        assertEquals(capacity, session.registeredCount());
        assertEquals(0, session.availableSeats());
    }

    @RepeatedTest(10)
    void shouldGiveOnlyOneSeatWhenSameParticipantRegistersConcurrently() throws Exception {
        int attempts = 50;
        Session session = new Session("S2", "Concurrency in Java", 5);
        List<String> sameParticipant = Collections.nCopies(attempts, "P01");

        List<SeatReservation> outcomes = reserveConcurrently(session, sameParticipant);

        assertEquals(1, Collections.frequency(outcomes, SeatReservation.RESERVED));
        assertEquals(attempts - 1, Collections.frequency(outcomes, SeatReservation.ALREADY_REGISTERED));
        assertEquals(1, session.registeredCount());
    }

    private static List<SeatReservation> reserveConcurrently(Session session, List<String> participantIds)
            throws InterruptedException, ExecutionException, TimeoutException {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch startGate = new CountDownLatch(1);
        try {
            List<Future<SeatReservation>> futures = new ArrayList<>();
            for (String participantId : participantIds) {
                futures.add(pool.submit(() -> {
                    startGate.await();
                    return session.reserveSeat(participantId);
                }));
            }
            startGate.countDown();

            List<SeatReservation> outcomes = new ArrayList<>();
            for (Future<SeatReservation> future : futures) {
                outcomes.add(future.get(5, TimeUnit.SECONDS));
            }
            return outcomes;
        } finally {
            pool.shutdown();
            assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
        }
    }
}
