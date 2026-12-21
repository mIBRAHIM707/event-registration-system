package com.eventregistration.records;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegistrationReportGeneratorTest {

    private static final Instant REGISTERED_AT = Instant.parse("2026-12-21T09:00:00Z");

    private final RegistrationReportGenerator generator = new RegistrationReportGenerator();

    @Test
    void shouldGroupRecordsBySessionInSortedOrder() {
        List<RegistrationRecord> records = List.of(
                recordFor("P03", "S2"),
                recordFor("P02", "S1"),
                recordFor("P01", "S1"));

        List<String> report = generator.generate(records);

        assertEquals(List.of(
                "Registration records: 3 confirmed",
                "  S1: 2 registration(s) -> P01, P02",
                "  S2: 1 registration(s) -> P03"), report);
    }

    @Test
    void shouldReportZeroRecordsWhenEmpty() {
        assertEquals(List.of("Registration records: 0 confirmed"), generator.generate(List.of()));
    }

    private static RegistrationRecord recordFor(String participantId, String sessionId) {
        return new RegistrationRecord(participantId, "Name " + participantId, sessionId, REGISTERED_AT, "worker-1");
    }
}
