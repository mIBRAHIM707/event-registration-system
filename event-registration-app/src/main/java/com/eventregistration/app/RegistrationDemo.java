package com.eventregistration.app;

import com.eventregistration.records.InMemoryRegistrationRecordStore;
import com.eventregistration.records.RegistrationRecord;
import com.eventregistration.records.RegistrationRecordStore;
import com.eventregistration.records.RegistrationReportGenerator;
import com.eventregistration.registration.NamedThreadFactory;
import com.eventregistration.registration.Participant;
import com.eventregistration.registration.RegistrationProcessor;
import com.eventregistration.registration.RegistrationRequest;
import com.eventregistration.registration.RegistrationResult;
import com.eventregistration.registration.RegistrationService;
import com.eventregistration.registration.RegistrationStatus;
import com.eventregistration.session.SessionManager;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Simulates registration opening: several producer threads submit requests at the same
 * time while a pool of worker threads processes them.
 *
 * <p>The demand is chosen so that the outcome can be checked: session S1 is
 * oversubscribed, S2 receives two duplicate requests, and S3 is oversubscribed.</p>
 */
public final class RegistrationDemo {

    private static final Logger LOGGER = Logger.getLogger(RegistrationDemo.class.getName());

    private static final int PRODUCERS = 3;
    private static final int CONSUMERS = 4;
    private static final int QUEUE_CAPACITY = 5;

    private static final List<String> NAMES = List.of(
            "Ayesha Khan", "Bilal Ahmed", "Sana Iqbal", "Hamza Ali", "Fatima Noor", "Usman Tariq",
            "Zainab Raza", "Ahmed Hassan", "Maryam Saeed", "Omar Farooq", "Hira Javed", "Saad Malik");

    /**
     * Runs the demo and returns what happened.
     *
     * @return the summary of the run
     */
    public DemoSummary run() {
        SessionManager sessionManager = new SessionManager();
        sessionManager.addSession("S1", "Opening Keynote", 5);
        sessionManager.addSession("S2", "Concurrency in Java", 4);
        sessionManager.addSession("S3", "CI/CD with GitHub Actions", 3);
        RegistrationRecordStore recordStore = new InMemoryRegistrationRecordStore();
        RegistrationService service = new RegistrationService(sessionManager, recordStore);

        List<RegistrationRequest> requests = buildRequests(participants());
        LOGGER.info(() -> String.format("Registration opens: %d requests, %d producer threads, %d worker threads",
                requests.size(), PRODUCERS, CONSUMERS));

        List<RegistrationResult> results = processConcurrently(service, requests);
        return summarize(requests.size(), sessionManager, recordStore, results);
    }

    private static List<RegistrationResult> processConcurrently(RegistrationService service,
                                                                List<RegistrationRequest> requests) {
        Queue<CompletableFuture<RegistrationResult>> pending = new ConcurrentLinkedQueue<>();
        ExecutorService producerPool = Executors.newFixedThreadPool(PRODUCERS, new NamedThreadFactory("producer"));
        try (RegistrationProcessor processor = RegistrationProcessor.start(service, CONSUMERS, QUEUE_CAPACITY)) {
            List<CompletableFuture<Void>> producers = new ArrayList<>();
            for (int p = 0; p < PRODUCERS; p++) {
                List<RegistrationRequest> share = everyNth(requests, p, PRODUCERS);
                producers.add(CompletableFuture.runAsync(() -> produce(processor, share, pending), producerPool));
            }
            // Wait until every producer has queued its requests, then until every request is processed.
            CompletableFuture.allOf(producers.toArray(CompletableFuture[]::new)).join();
            CompletableFuture.allOf(pending.toArray(CompletableFuture[]::new)).join();
        } finally {
            producerPool.shutdown();
        }
        return pending.stream().map(CompletableFuture::join).toList();
    }

    /** Producer task: submits its share of requests and logs each result when it arrives. */
    private static void produce(RegistrationProcessor processor, List<RegistrationRequest> share,
                                Queue<CompletableFuture<RegistrationResult>> pending) {
        String producer = Thread.currentThread().getName();
        try {
            for (RegistrationRequest request : share) {
                CompletableFuture<RegistrationResult> result = processor.submit(request);
                LOGGER.info(() -> producer + " queued    " + request.describe());
                pending.add(result.whenComplete((done, error) -> logResult(request, done, error)));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.warning(() -> producer + " was interrupted and stopped submitting");
        }
    }

    private static void logResult(RegistrationRequest request, RegistrationResult result, Throwable error) {
        if (error != null) {
            LOGGER.warning(() -> "Processing failed for " + request.describe() + ": " + error.getMessage());
        } else {
            LOGGER.info(() -> result.processedBy() + " processed " + request.describe() + " : " + result.status());
        }
    }

    private static DemoSummary summarize(int totalRequests, SessionManager sessionManager,
                                         RegistrationRecordStore recordStore, List<RegistrationResult> results) {
        List<DemoSummary.SessionSummary> sessions = sessionManager.sessions().stream()
                .map(session -> new DemoSummary.SessionSummary(session.id(), session.title(), session.capacity(),
                        session.registeredCount(), session.attendees().stream().sorted().toList()))
                .toList();
        Map<RegistrationStatus, Long> outcomes = results.stream()
                .collect(Collectors.groupingBy(RegistrationResult::status,
                        () -> new EnumMap<>(RegistrationStatus.class), Collectors.counting()));
        List<RegistrationRecord> records = recordStore.findAll();
        long distinctPairs = records.stream()
                .map(registrationRecord -> registrationRecord.participantId() + "@" + registrationRecord.sessionId())
                .distinct()
                .count();
        List<String> report = new RegistrationReportGenerator().generate(records);
        return new DemoSummary(totalRequests, sessions, outcomes, records.size() - distinctPairs, report);
    }

    private static List<Participant> participants() {
        List<Participant> participants = new ArrayList<>();
        for (int i = 0; i < NAMES.size(); i++) {
            String id = String.format("P%02d", i + 1);
            participants.add(new Participant(id, NAMES.get(i), id.toLowerCase(Locale.ROOT) + "@conference.example"));
        }
        return participants;
    }

    /**
     * Every participant wants the keynote (S1, 5 seats); P01-P04 want S2 (4 seats) and
     * P01 and P03 accidentally submit twice; P05-P10 want S3 (3 seats).
     */
    private static List<RegistrationRequest> buildRequests(List<Participant> participants) {
        Map<String, Participant> byId = participants.stream()
                .collect(Collectors.toMap(Participant::id, Function.identity()));
        List<RegistrationRequest> requests = new ArrayList<>();
        for (Participant participant : participants) {
            requests.add(new RegistrationRequest(participant, "S1"));
        }
        for (String id : List.of("P01", "P02", "P03", "P04", "P01", "P03")) {
            requests.add(new RegistrationRequest(byId.get(id), "S2"));
        }
        for (String id : List.of("P05", "P06", "P07", "P08", "P09", "P10")) {
            requests.add(new RegistrationRequest(byId.get(id), "S3"));
        }
        return requests;
    }

    private static List<RegistrationRequest> everyNth(List<RegistrationRequest> requests, int offset, int step) {
        List<RegistrationRequest> share = new ArrayList<>();
        for (int i = offset; i < requests.size(); i += step) {
            share.add(requests.get(i));
        }
        return share;
    }
}
