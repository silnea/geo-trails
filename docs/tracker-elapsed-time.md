# Tracker Elapsed Time Refactor

## Problem

`StopWatch` is a global singleton backed by a `ScheduledExecutorService`. It is accessed
directly from `Map.kt` inside a Composable:

```kotlin
val watch = StopWatch.getInstance()
watch.setListener { duration = it }            // set on every recomposition
val time = watch.format(duration)
```

Issues:

1. **Bypasses the ViewModel** — elapsed time lives as a local `remember` variable, not in
   `TrackerUiState`. Resets if the Composable is recreated.
2. **Not process-death safe** — the counter is in-memory. If the OS kills the service,
   `TrackerState` recovers from DataStore but the timer resets to zero.
3. **Wrong thread** — `ScheduledExecutorService` ticks fire on a background thread and
   directly mutate Compose state without a dispatcher.
4. **Listener set on every recomposition** — a new callback is registered each time the
   Composable recomposes.
5. **Unowned** — no lifecycle owner; the executor keeps running after tracking stops.

---

## Solution

Derive elapsed time from data already in the database: `Trip.startTime` (already persisted
on `createTrip`) and a new `Trip.pausedDurationMs` field.

```
elapsedMs = (now - trip.startTime) - trip.pausedDurationMs
```

Both values survive process death because they live in Room. The UI observes a `Flow<Long>`
that recomputes every second via `delay(1_000)` inside a coroutine — no
`ScheduledExecutorService`, no threads outside the coroutine ecosystem.

---

## Data flow

```
TrackerService
  doPause()  → tripRepository.recordPause(tripId)   ← writes pauseStartTime to DB
  doResume() → tripRepository.recordResume(tripId)  ← accumulates pausedDurationMs, clears pauseStartTime

TripRepository
  recordPause(tripId)   — stores current epoch ms as pauseStartTime on the entity
  recordResume(tripId)  — pausedDurationMs += (now - pauseStartTime); clears pauseStartTime

ObserveElapsedTimeInteractor   (domain/)
  observe(): Flow<Long> =
    observeActiveTrip()
      .flatMapLatest { trip ->
          RECORDING → flow { while(true) { emit(now - startTime - pausedDurationMs); delay(1s) } }
          else      → flowOf(0L)
      }

TrackerViewModel
  combine(tracker.state, observeActiveTrip, observeElapsedTime) → TrackerUiState.Success(elapsedMs)

TrackerUiState.Success
  elapsedMs: Long
  formattedElapsed: String    ← "HH:MM:SS", computed property

Map.kt
  reads state.formattedElapsed — no StopWatch, no local remember for duration
```

`flatMapLatest` cancels the previous ticker automatically when trip state changes.
No manual job management needed.

---

## Why not a companion object StateFlow on TrackerService?

The companion `StateFlow` approach requires the service instance to be running to produce
updates. If the process is killed mid-trip, the service restarts but `doStart()` never
runs (state is already `ONGOING`), so the `StateFlow` stays at 0 indefinitely.
The DB-derived approach has no cold-start gap — it reads `startTime` from Room and starts
ticking immediately.

---

## Files changed

| File | Change |
|---|---|
| `database/entity/TripEntity.kt` | Add `pausedDurationMs: Long = 0`, `pauseStartTime: Long? = null` |
| `database/AppDatabase.kt` | Bump version 2 → 3 (destructive migration already configured) |
| `core/model/Trip.kt` | Add `pausedDurationMs: Long` |
| `data/tracking/.../TripLocalDataSource.kt` | Update `toDomain()`; add `recordPause`, `recordResume` |
| `data/tracking/.../TripRepository.kt` | Add `recordPause(tripId)`, `recordResume(tripId)` |
| `data/tracking/.../TripRepositoryImpl.kt` | Implement both methods |
| `domain/tracking/ObserveElapsedTimeInteractor.kt` | New — `Flow<Long>` ticker derived from DB |
| `domain/DomainModule.kt` | Register `ObserveElapsedTimeInteractor` |
| `tracker/TrackerService.kt` | Remove `StopWatch`; call `recordPause`/`recordResume` in `doPause`/`doResume` |
| `feature/tracking/.../TrackerViewModel.kt` | Inject interactor; add `elapsedMs` to state |
| `feature/tracking/.../Map.kt` | Remove `StopWatch` and local `duration`; read `state.formattedElapsed` |

## Files deleted

| File | Reason |
|---|---|
| `tracker/timer/StopWatch.kt` | Replaced by coroutine Flow in `ObserveElapsedTimeInteractor` |
| `tracker/timer/TimerAction.kt` | Empty stub, no longer needed |
| `tracker/timer/TimerReceiver.kt` | Empty stub, no longer needed |
