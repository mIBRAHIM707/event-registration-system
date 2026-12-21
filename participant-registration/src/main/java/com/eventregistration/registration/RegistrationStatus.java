package com.eventregistration.registration;

/**
 * Final outcome of a registration request.
 */
public enum RegistrationStatus {

    /** The participant got a seat and a registration record was created. */
    CONFIRMED,

    /** The participant was already registered for the session. */
    DUPLICATE,

    /** The session had no free seats. */
    SESSION_FULL,

    /** The requested session does not exist. */
    UNKNOWN_SESSION
}
