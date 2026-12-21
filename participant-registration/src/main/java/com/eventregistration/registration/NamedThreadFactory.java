package com.eventregistration.registration;

import java.util.Objects;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Gives pool threads readable names such as {@code registration-worker-1}, which makes
 * the log output of concurrent processing easy to follow.
 */
public final class NamedThreadFactory implements ThreadFactory {

    private final String prefix;
    private final AtomicInteger threadNumber = new AtomicInteger();

    public NamedThreadFactory(String prefix) {
        this.prefix = Objects.requireNonNull(prefix, "prefix must not be null");
    }

    @Override
    public Thread newThread(Runnable task) {
        return new Thread(task, prefix + "-" + threadNumber.incrementAndGet());
    }
}
