package com.eventregistration.records;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe in-memory {@link RegistrationRecordStore}.
 *
 * <p>A {@link ReentrantReadWriteLock} guards the list: worker threads take the write lock
 * to append a record, while reports and queries share the read lock and can run at the
 * same time as each other.</p>
 */
public final class InMemoryRegistrationRecordStore implements RegistrationRecordStore {

    private final List<RegistrationRecord> records = new ArrayList<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    @Override
    public void save(RegistrationRecord registrationRecord) {
        Objects.requireNonNull(registrationRecord, "registrationRecord must not be null");
        lock.writeLock().lock();
        try {
            records.add(registrationRecord);
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public List<RegistrationRecord> findBySession(String sessionId) {
        lock.readLock().lock();
        try {
            return records.stream()
                    .filter(registrationRecord -> registrationRecord.sessionId().equals(sessionId))
                    .toList();
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public List<RegistrationRecord> findAll() {
        lock.readLock().lock();
        try {
            return List.copyOf(records);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public int count() {
        lock.readLock().lock();
        try {
            return records.size();
        } finally {
            lock.readLock().unlock();
        }
    }
}
