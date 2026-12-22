# Scrolla engineering notes

[Overview](../README.md) · [Data handling](PRIVACY.md) · [Checks](VERIFICATION.md)

These notes describe the development tree. Sprint logs, plans and device reports in this folder describe earlier revisions.

## System overview

```mermaid
flowchart TD
  A[Android scroll events] --> B[Accessibility service]
  B --> C[Filter deltas and convert to cm]
  C --> D[Day, app and hour batches]
  D --> E[(Room per account)]
  E --> F[Compose screens and widgets]
  E <--> G[Sync engine]
  H[Foreground triggers and WorkManager] --> G
  I[Firebase Auth] --> G
  G <--> J[(Personal daily totals)]
  G --> K[(Firestore group scores)]
  K --> F
```

[Editable illustration](assets/architecture.svg) · [Measurement example](assets/measurement.svg) · [Python generator](../tools/readme-visuals.py)

## From an event to a score

The service uses a bounded map of 500 baselines. For a sequence of absolute Y positions 100, 350, 900, 50, 120, the accepted changes are 0, 250, 550, 0 and 70 pixels. The reset still moves the baseline. The 870 accepted pixels amount to 5.5245 cm at 400 vertical DPI. Zero position switches paths and clears the old baseline. Neither absolute nor relative motion identifies reading intent.

[BatchWriter](../app/src/main/kotlin/com/scrolla/service/BatchWriter.kt) commits day, app and hour buckets, daily totals and a health timestamp in a Room transaction. The service requests a drain after 50 accepted events or about ten seconds, including an idle callback. A failed SQLite transaction gets up to three attempts. A restored aggregate can exceed the local detail sum. The writer takes the greater of the accumulated aggregate plus this batch and the local sum. An interrupted process can lose outstanding memory buffers. There is no durable replay log.

## Synchronization

Foreground refresh and connected periodic work share [SyncEngine](../app/src/main/kotlin/com/scrolla/firestore/SyncEngine.kt). A mutex prevents overlapping passes. A full reconciliation compares up to 365 local rows against cloud history, preferring local differences. Subsequent passes offer two recent rows. Use one active device per account. Concurrent devices, long offline gaps and delayed server acknowledgements can leave totals inconsistent.

```mermaid
sequenceDiagram
    participant C as Client
    participant R as Room
    participant F as Firestore
    C->>R: Read account totals
    C->>F: Reconcile personal history
    F-->>C: Remote daily aggregates
    C->>R: Restore missing days
    C->>F: Upload local differences
    opt Eligible today and in a group
        C->>F: Write own dated score
    end
```

The board sorts ascending. [ScorePolicy](../app/src/main/kotlin/com/scrolla/firestore/ScorePolicy.kt) rejects zero, invalid, future and stale reports when read. The two-hour cutoff can exclude a genuinely quiet user. Permanent record candidates need a positive completed day, at least ten hours between the first and last activity buckets counted inclusively, an evening update and a qualifying membership date. These checks reduce false wins without establishing continuous observation.

A group join writes the membership link and group array together. Leaving removes owned scores before a transaction removes membership, clears attributed record fields and handles the last member. A missing legacy link or a name-only record may need separate cleanup. Rules validate document shape and identity. A client can still misreport distance.
