package com.eventregistration.records;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryRegistrationRecordStoreTest {

    private static final Instant REGISTERED_AT = Instant.parse("2026-12-21T09:00:00Z");

    private InMemoryRegistrationRecordStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryRegistrationRecordStore();
    }

    @Test
    void shouldStartEmpty() {
        assertEquals(0, store.count());
        assertTrue(store.findAll().isEmpty());
    }

    @Test
    void shouldSaveAndFindRecordsBySession() {
        store.save(recordFor("P01", "S1"));
        store.save(recordFor("P02", "S2"));
        store.save(recordFor("P03", "S1"));

        List<RegistrationRecord> sessionOneRecords = store.findBySession("S1");

        assertEquals(3, store.count());
        assertEquals(List.of("P01", "P03"),
                sessionOneRecords.stream().map(RegistrationRecord::participantId).toList());
    }

    @Test
    void shouldReturnSnapshotThatCannotBeModified() {
        store.save(recordFor("P01", "S1"));
        List<RegistrationRecord> snapshot = store.findAll();
        RegistrationRecord extraRecord = recordFor("P02", "S1");

        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(extraRecord));
    }

    @Test
    void shouldRejectNullRecord() {
        assertThrows(NullPointerException.class, () -> store.save(null));
    }

    @Test
    void shouldKeepEveryRecordWhenSavedConcurrently() throws InterruptedException {
        int threads = 8;
        int recordsPerThread = 250;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        List<CompletableFuture<Void>> writers = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            String sessionId = "S" + t;
            writers.add(CompletableFuture.runAsync(() -> {
                for (int i = 0; i < recordsPerThread; i++) {
                    store.save(recordFor("P" + i, sessionId));
                }
            }, executor));
        }

        CompletableFuture.allOf(writers.toArray(CompletableFuture[]::new)).join();
        executor.shutdown();

        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        assertEquals(threads * recordsPerThread, store.count());
        assertEquals(recordsPerThread, store.findBySession("S0").size());
    }

    private static RegistrationRecord recordFor(String participantId, String sessionId) {
        return new RegistrationRecord(participantId, "Name " + participantId, sessionId, REGISTERED_AT, "worker-1");
    }
}
