package com.eventregistration.registration;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.logging.Logger;

/**
 * Processes registration requests concurrently with a Producer-Consumer design.
 *
 * <ul>
 *   <li><b>Producers</b> are the threads that call {@link #submit}. A request is placed
 *       on a bounded {@link BlockingQueue}; when the queue is full, {@code put()} makes
 *       the producer wait (back-pressure).</li>
 *   <li><b>Consumers</b> are worker threads of a fixed thread pool
 *       ({@link ExecutorService}). Each one takes requests from the queue and processes
 *       them with the {@link RegistrationService}.</li>
 *   <li>{@link #submit} returns a {@link CompletableFuture} straight away. The worker
 *       completes it when the request has been processed, so callers can chain further
 *       work with {@code thenApply}, {@code thenAccept} or {@code exceptionally}
 *       instead of blocking.</li>
 * </ul>
 *
 * <p>{@link #close()} stops accepting new requests, lets the workers finish every
 * request already in the queue, and then shuts the thread pool down.</p>
 */
public final class RegistrationProcessor implements AutoCloseable {

    private static final Logger LOGGER = Logger.getLogger(RegistrationProcessor.class.getName());
    private static final QueuedRequest POISON_PILL = new QueuedRequest(null, null);
    private static final long SHUTDOWN_TIMEOUT_SECONDS = 30;

    private final RegistrationService registrationService;
    private final BlockingQueue<QueuedRequest> queue;
    private final ExecutorService consumers;
    private final int consumerCount;

    /** Producers share the read lock; shutting down takes the write lock. */
    private final ReadWriteLock shutdownLock = new ReentrantReadWriteLock();
    private boolean shutdown;

    private RegistrationProcessor(RegistrationService registrationService, int consumerCount, int queueCapacity) {
        this.registrationService = registrationService;
        this.consumerCount = consumerCount;
        this.queue = new LinkedBlockingQueue<>(queueCapacity);
        this.consumers = Executors.newFixedThreadPool(consumerCount, new NamedThreadFactory("registration-worker"));
    }

    /**
     * Creates a processor and starts its consumer threads.
     *
     * @param registrationService the service that processes each request
     * @param consumerCount       number of worker threads in the pool
     * @param queueCapacity       maximum number of requests waiting in the queue
     * @return the running processor
     */
    public static RegistrationProcessor start(RegistrationService registrationService, int consumerCount,
                                              int queueCapacity) {
        Objects.requireNonNull(registrationService, "registrationService must not be null");
        if (consumerCount <= 0 || queueCapacity <= 0) {
            throw new IllegalArgumentException("consumerCount and queueCapacity must be positive");
        }
        RegistrationProcessor processor = new RegistrationProcessor(registrationService, consumerCount, queueCapacity);
        for (int i = 0; i < consumerCount; i++) {
            processor.consumers.execute(processor::consumeRequests);
        }
        return processor;
    }

    /**
     * Producer side: queues a request for asynchronous processing.
     *
     * @param request the registration request
     * @return a future that is completed with the result once a worker has processed the request
     * @throws InterruptedException       if the caller is interrupted while waiting for queue space
     * @throws RejectedExecutionException if the processor has been shut down
     */
    public CompletableFuture<RegistrationResult> submit(RegistrationRequest request) throws InterruptedException {
        Objects.requireNonNull(request, "request must not be null");
        CompletableFuture<RegistrationResult> result = new CompletableFuture<>();
        shutdownLock.readLock().lock();
        try {
            if (shutdown) {
                throw new RejectedExecutionException("Registration processor has been shut down");
            }
            queue.put(new QueuedRequest(request, result));
        } finally {
            shutdownLock.readLock().unlock();
        }
        return result;
    }

    /**
     * Consumer side: runs on each worker thread until it receives the poison pill.
     */
    private void consumeRequests() {
        try {
            QueuedRequest next = queue.take();
            while (!next.isPoisonPill()) {
                process(next);
                next = queue.take();
            }
            LOGGER.fine(() -> Thread.currentThread().getName() + " finished: no more requests");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.warning(() -> Thread.currentThread().getName() + " was interrupted and stopped");
        }
    }

    private void process(QueuedRequest queued) {
        try {
            RegistrationResult result = registrationService.register(queued.request());
            LOGGER.fine(() -> result.processedBy() + " processed " + queued.request().describe() + ": " + result.status());
            queued.result().complete(result);
        } catch (RuntimeException e) {
            queued.result().completeExceptionally(e);
        }
    }

    /**
     * Stops accepting requests, waits until every queued request has been processed and
     * shuts the worker threads down.
     *
     * @throws InterruptedException if interrupted while waiting for the workers
     */
    public void shutdown() throws InterruptedException {
        shutdownLock.writeLock().lock();
        try {
            if (shutdown) {
                return;
            }
            shutdown = true;
            // One pill per worker. The queue is FIFO, so the pills come after every real request.
            for (int i = 0; i < consumerCount; i++) {
                queue.put(POISON_PILL);
            }
        } finally {
            shutdownLock.writeLock().unlock();
        }
        consumers.shutdown();
        if (!consumers.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            LOGGER.warning("Workers did not finish in time; forcing shutdown");
            forceShutdown();
        }
    }

    /**
     * Same as {@link #shutdown()}, for use with try-with-resources. If the calling thread
     * is interrupted, the workers are stopped at once and the interrupt flag is restored.
     */
    @Override
    public void close() {
        try {
            shutdown();
        } catch (InterruptedException e) {
            forceShutdown();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Tells whether {@link #shutdown()} or {@link #close()} has been called.
     *
     * @return {@code true} once the processor no longer accepts requests
     */
    public boolean isShutdown() {
        shutdownLock.readLock().lock();
        try {
            return shutdown;
        } finally {
            shutdownLock.readLock().unlock();
        }
    }

    private void forceShutdown() {
        consumers.shutdownNow();
        List<QueuedRequest> unprocessed = new ArrayList<>();
        queue.drainTo(unprocessed);
        unprocessed.stream()
                .filter(queued -> !queued.isPoisonPill())
                .forEach(queued -> queued.result().cancel(false));
    }

    /** A request waiting in the queue, together with the future its producer holds. */
    private record QueuedRequest(RegistrationRequest request, CompletableFuture<RegistrationResult> result) {

        boolean isPoisonPill() {
            return request == null;
        }
    }
}
