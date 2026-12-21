package com.eventregistration.app;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.eventregistration.registration.RegistrationStatus;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(value = 30, unit = TimeUnit.SECONDS)
class RegistrationDemoTest {

    @RepeatedTest(3)
    void shouldFillSessionsWithoutOverbookingOrDuplicates() {
        DemoSummary summary = new RegistrationDemo().run();

        assertEquals(24, summary.totalRequests());
        assertTrue(summary.capacityRespected());
        assertEquals(0, summary.duplicateRecords());
        assertEquals(List.of(5, 4, 3),
                summary.sessions().stream().map(DemoSummary.SessionSummary::registered).toList());
        assertEquals(12, summary.count(RegistrationStatus.CONFIRMED));
        assertEquals(10, summary.count(RegistrationStatus.SESSION_FULL));
        assertEquals(2, summary.count(RegistrationStatus.DUPLICATE));
    }

    @Test
    void shouldGiveBothDuplicateSubmittersExactlyOneSeatInSessionTwo() {
        DemoSummary summary = new RegistrationDemo().run();

        assertEquals(List.of("P01", "P02", "P03", "P04"), summary.sessions().get(1).attendees());
    }

    @Test
    void shouldFormatSummaryLines() {
        List<String> lines = new RegistrationDemo().run().toLines();

        assertTrue(lines.contains("Capacity respected in every session: YES"));
        assertTrue(lines.contains("Duplicate registration records: 0"));
        assertTrue(lines.contains("Registration records: 12 confirmed"));
    }

    @Test
    void shouldRunApplicationEntryPoint() {
        assertDoesNotThrow(() -> EventRegistrationApp.main(new String[0]));
    }
}
