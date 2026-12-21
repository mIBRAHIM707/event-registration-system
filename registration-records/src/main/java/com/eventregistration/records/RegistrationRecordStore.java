package com.eventregistration.records;

import java.util.List;

/**
 * Keeps the records of confirmed registrations. Implementations must be thread-safe,
 * because many worker threads save records at the same time.
 */
public interface RegistrationRecordStore {

    /**
     * Stores a confirmed registration.
     *
     * @param registrationRecord the record to store
     */
    void save(RegistrationRecord registrationRecord);

    /**
     * Returns the records of one session in the order they were saved.
     *
     * @param sessionId the session id
     * @return an unmodifiable snapshot of the session's records
     */
    List<RegistrationRecord> findBySession(String sessionId);

    /**
     * Returns every stored record in the order they were saved.
     *
     * @return an unmodifiable snapshot of all records
     */
    List<RegistrationRecord> findAll();

    /**
     * Returns the number of stored records.
     *
     * @return the record count
     */
    int count();
}
