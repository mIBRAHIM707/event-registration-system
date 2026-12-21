package com.eventregistration.registration;

import java.util.Objects;

/**
 * A participant's request to register for one session.
 *
 * @param participant the participant who wants a seat
 * @param sessionId   the id of the requested session
 */
public record RegistrationRequest(Participant participant, String sessionId) {

    public RegistrationRequest {
        Objects.requireNonNull(participant, "participant must not be null");
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("sessionId must not be blank");
        }
    }

    /**
     * Short description used in log messages, for example {@code P01 -> S1}.
     *
     * @return the participant id and session id
     */
    public String describe() {
        return participant.id() + " -> " + sessionId;
    }
}
