package com.eventregistration.records;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable record of one confirmed registration. Being immutable, it can be shared
 * between threads without synchronisation.
 *
 * @param participantId   unique id of the participant
 * @param participantName display name of the participant
 * @param sessionId       id of the session the participant registered for
 * @param registeredAt    time at which the registration was confirmed
 * @param processedBy     name of the worker thread that confirmed the registration
 */
public record RegistrationRecord(
        String participantId,
        String participantName,
        String sessionId,
        Instant registeredAt,
        String processedBy) {

    public RegistrationRecord {
        requireText(participantId, "participantId");
        requireText(participantName, "participantName");
        requireText(sessionId, "sessionId");
        Objects.requireNonNull(registeredAt, "registeredAt must not be null");
        requireText(processedBy, "processedBy");
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
