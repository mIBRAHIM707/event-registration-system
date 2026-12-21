package com.eventregistration.app;

import com.eventregistration.registration.RegistrationStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What happened in a demo run: the state of every session, how many requests ended in
 * each status, and the registration records report.
 *
 * @param totalRequests    number of requests the producers submitted
 * @param sessions         final state of every session
 * @param outcomes         number of results per status
 * @param duplicateRecords number of records that repeat a participant-session pair (must be 0)
 * @param recordReport     report generated from the registration records
 */
public record DemoSummary(
        int totalRequests,
        List<SessionSummary> sessions,
        Map<RegistrationStatus, Long> outcomes,
        long duplicateRecords,
        List<String> recordReport) {

    /**
     * Final state of one session.
     *
     * @param id         session id
     * @param title      session title
     * @param capacity   number of seats
     * @param registered number of seats taken
     * @param attendees  ids of the participants holding a seat
     */
    public record SessionSummary(String id, String title, int capacity, int registered, List<String> attendees) {
    }

    /**
     * Number of results with the given status.
     *
     * @param status the status
     * @return the count, 0 if no result had this status
     */
    public long count(RegistrationStatus status) {
        return outcomes.getOrDefault(status, 0L);
    }

    /**
     * Tells whether every session stayed within its capacity.
     *
     * @return {@code true} if no session was overbooked
     */
    public boolean capacityRespected() {
        return sessions.stream().allMatch(session -> session.registered() <= session.capacity());
    }

    /**
     * Formats the summary for the log.
     *
     * @return the summary, one line per element
     */
    public List<String> toLines() {
        List<String> lines = new ArrayList<>();
        lines.add("===== Registration summary =====");
        for (SessionSummary session : sessions) {
            lines.add(String.format("%s %-28s %d/%d seats taken -> %s",
                    session.id(), session.title(), session.registered(), session.capacity(), session.attendees()));
        }
        lines.add(String.format("Requests: %d | confirmed: %d | rejected, session full: %d | rejected, duplicate: %d",
                totalRequests, count(RegistrationStatus.CONFIRMED), count(RegistrationStatus.SESSION_FULL),
                count(RegistrationStatus.DUPLICATE)));
        lines.add("Capacity respected in every session: " + (capacityRespected() ? "YES" : "NO"));
        lines.add("Duplicate registration records: " + duplicateRecords);
        lines.addAll(recordReport);
        return lines;
    }
}
