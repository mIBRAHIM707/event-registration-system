package com.eventregistration.registration;

import java.util.Objects;

/**
 * Result of processing one registration request.
 *
 * @param request     the processed request
 * @param status      the outcome
 * @param processedBy name of the thread that processed the request
 */
public record RegistrationResult(RegistrationRequest request, RegistrationStatus status, String processedBy) {

    public RegistrationResult {
        Objects.requireNonNull(request, "request must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(processedBy, "processedBy must not be null");
    }

    /**
     * Tells whether the participant got a seat.
     *
     * @return {@code true} if the registration was confirmed
     */
    public boolean isConfirmed() {
        return status == RegistrationStatus.CONFIRMED;
    }
}
