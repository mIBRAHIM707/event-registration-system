package com.eventregistration.registration;

/**
 * A conference participant. Immutable, so it is safe to share between threads.
 *
 * @param id    unique participant id, for example a university registration number
 * @param name  full name
 * @param email contact e-mail address
 */
public record Participant(String id, String name, String email) {

    public Participant {
        requireText(id, "id");
        requireText(name, "name");
        requireText(email, "email");
        int at = email.indexOf('@');
        if (at <= 0 || at == email.length() - 1) {
            throw new IllegalArgumentException("email must look like name@domain: " + email);
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Participant " + field + " must not be blank");
        }
    }
}
