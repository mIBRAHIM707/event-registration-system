# Event Registration System

A small Java 17 / Maven system for a university technical conference. When registration
opens, many participants register at the same time for sessions that have a limited
number of seats. The system processes the requests concurrently, never lets a session
go over capacity, rejects duplicate registrations and keeps a record of every confirmed
registration.

Course: SE423L Software Construction.

## Modules

| Module | Responsibility | Main classes |
|---|---|---|
| `session-management` | Sessions and their seat capacity | `Session`, `SessionManager`, `SeatAllocator`, `SeatReservation` |
| `registration-records` | Records of confirmed registrations and the report | `RegistrationRecord`, `RegistrationRecordStore`, `InMemoryRegistrationRecordStore`, `RegistrationReportGenerator` |
| `participant-registration` | Participants, requests and concurrent request processing | `Participant`, `RegistrationRequest`, `RegistrationService`, `RegistrationProcessor` |
| `event-registration-app` | Wires the modules together and runs the demo | `EventRegistrationApp`, `RegistrationDemo` |

```
event-registration-app
 ├── participant-registration
 │    ├── session-management
 │    └── registration-records
 ├── session-management
 └── registration-records
```

`session-management` and `registration-records` do not depend on any other module.
`RegistrationService` only uses the `SeatAllocator` and `RegistrationRecordStore`
interfaces, so the registration module is not tied to their implementations and can be
tested with mocks.

## Concurrency design

- **Producer-Consumer:** producer threads call `RegistrationProcessor.submit()`, which
  puts the request on a bounded `LinkedBlockingQueue`. When the queue is full,
  `put()` makes the producer wait.
- **Thread pool:** consumers are worker threads of an `ExecutorService`
  (`Executors.newFixedThreadPool`). Each worker takes requests from the queue and
  processes them.
- **CompletableFuture:** `submit()` returns a `CompletableFuture<RegistrationResult>`
  at once. The worker completes it later, and callers chain `thenApply`,
  `whenComplete` or `exceptionally` instead of blocking.
- **Capacity lock:** every `Session` has its own `ReentrantLock`. The duplicate check,
  the capacity check and the seat update run inside one `lock()` / `finally unlock()`
  block, so the last seat cannot be given out twice and a participant cannot hold two
  seats. Different sessions use different locks and do not block each other.
- **Records:** `InMemoryRegistrationRecordStore` uses a `ReentrantReadWriteLock`, so
  workers append under the write lock while reports read under the shared read lock.
- **Shutdown:** `close()` stops accepting requests, sends one poison pill per worker so
  that every queued request is still processed, then shuts the pool down.
  `InterruptedException` is never swallowed: the interrupt flag is restored.

## Build, test and run

Requires JDK 17 and Maven 3.9+.

| Command | What it does |
|---|---|
| `mvn clean compile` | Compiles all modules |
| `mvn clean test` | Compiles and runs all JUnit tests |
| `mvn clean package` | Tests and builds the runnable JAR |
| `mvn clean verify` | Same as package, plus the JaCoCo coverage reports |

Run the concurrent registration demo:

```
mvn clean package
java -jar event-registration-app/target/event-registration-app.jar
```

The demo starts 3 producer threads and 4 worker threads and submits 24 requests:
all 12 participants want S1 (5 seats), P01-P04 want S2 (4 seats) and P01 and P03
submit twice, and P05-P10 want S3 (3 seats). Each result is logged with the name of the
worker thread that processed it. The final summary shows 12 confirmed, 10 rejected
because the session was full, 2 rejected as duplicates, and no session over capacity.

Reports after `mvn verify`:

- Test results: `*/target/surefire-reports/`
- Coverage: `event-registration-app/target/site/jacoco-aggregate/index.html`
  (XML for SonarQube: `jacoco.xml` in the same folder)

## Tests

JUnit 5 (5.10.2) with Mockito (5.12.0):

- `SessionSeatReservationTest`: session capacity and duplicate rules, written test-first
  (Red-Green-Refactor); boundary values capacity - 1, capacity and capacity + 1.
- `SessionConcurrencyTest`: 16 threads reserve seats at once; capacity is never exceeded
  and a participant who registers many times at once gets one seat.
- `RegistrationServiceTest`: valid, duplicate, full-session and unknown-session
  registrations with the real modules.
- `RegistrationServiceMockTest`: Mockito mocks and a stub verify that no record is saved
  for rejected requests.
- `RegistrationProcessorTest`: futures are completed on worker threads, can be chained,
  complete exceptionally on errors, and no request is accepted after shutdown.
- `RegistrationProcessorConcurrencyTest`: 8 producers and 4 workers process 360 requests
  with duplicates; every session ends exactly at capacity with no duplicate seats.
- Model, record store and report tests in each module, and a test of the demo.

## Continuous integration

`.github/workflows/maven-ci.yml` (Java CI Pipeline) runs on every push to any branch
and on pull requests to `main`. It sets up Temurin JDK 17 with a Maven cache, runs
`mvn -B clean verify`, runs the demo JAR, and uploads the test reports, the coverage
report and `event-registration-app.jar` as workflow artifacts.

## Development workflow

Each feature was built on its own branch and merged into `main` through a pull request:

1. `feature/build-and-ci`: multi-module Maven build, JUnit/JaCoCo set-up, workflow
2. `feature/domain-modules`: participant, session and record models
3. `feature/session-capacity-tdd`: seat capacity and duplicate rules, test-first
4. `feature/concurrent-processing`: registration service and Producer-Consumer pipeline
5. `feature/demo-and-docs`: runnable demo and documentation
