package com.eventregistration.records;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Turns registration records into a readable report, grouped by session.
 */
public final class RegistrationReportGenerator {

    /**
     * Generates the report lines. Sessions are sorted by id and participants by id, so the
     * report is the same no matter in which order the worker threads saved the records.
     *
     * @param records the records to report on
     * @return the report, one line per element
     */
    public List<String> generate(List<RegistrationRecord> records) {
        Map<String, List<String>> participantsBySession = records.stream()
                .collect(Collectors.groupingBy(
                        RegistrationRecord::sessionId,
                        TreeMap::new,
                        Collectors.mapping(RegistrationRecord::participantId, Collectors.toList())));

        List<String> lines = new ArrayList<>();
        lines.add("Registration records: " + records.size() + " confirmed");
        participantsBySession.forEach((sessionId, participantIds) -> lines.add(
                "  " + sessionId + ": " + participantIds.size() + " registration(s) -> "
                        + String.join(", ", participantIds.stream().sorted().toList())));
        return lines;
    }
}
