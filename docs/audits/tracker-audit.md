# Audit — Tracker.kt & Tracking Subsystem

**Date**: 2026-04-03  
**Verdict**: ❌ BLOCK  
**Auditor**: android-reviewer agent  
**Target**: `feature/tracking/.../Tracker.kt` + full tracking pipeline

> The file itself is only 46 lines but the audit uncovered **8 high-severity bugs** in the surrounding system.

---

## Critical — Must Fix Before Merge

| # | File | Line | Issue |
|---|------|------|-------|
| C-1 | `TrackerService.kt` | 62 | Service scope leaks on process kill — not tied to lifecycle |
| C-2 | `TrackerService.kt` | 232 | `awaitOrLog` resumes with exception on Task failure; `?: return` guard never reached |
| C-3 | `TrackerService.kt` | 121 | `userId = ""` hardcoded — every trip stored with no user attribution |
| C-4 | `ActiveTripHolder.kt` | 34 | `currentTripId` lost on process death — GPS readings orphaned on OS restart |
| C-5 | `TrackerService.kt` | 155 | `recordResume` can fail silently → unclosed pause event → corrupted elapsed time |
| C-6 | `TrackerStateStore.kt` | 67 | `runBlocking` on main thread in `onCreate` — ANR risk |
| C-7 | `SensorCollector.kt` | 70 | Independent scope never cancelled if `stop()` skipped — sensor leak + battery drain |
| C-8 | `TrackerService.kt` | 63 | `Channel.UNLIMITED` — unbounded queue; rapid button taps grow without bound |

### C-1 — Service scope not lifecycle-safe
**Location**: `TrackerService.kt:62`  
`serviceScope` is created with `CoroutineScope(SupervisorJob())` with no dispatcher and no guaranteed cleanup. On Android 8+, a foreground service killed by the OS does not always call `onDestroy`, meaning the scope leaks.  
**Fix**: Use `LifecycleService` + `lifecycleScope`, or bind cleanup to a `finally` block inside `processActions`.

### C-2 — `awaitOrLog` exception propagation
**Location**: `TrackerService.kt:232`  
`addOnFailureListener` calls `cont.resumeWithException(e)`. Call sites use `?: return` expecting a `null` return on failure, but exceptions are thrown instead — the null guard is never reached. If FusedLocationProviderClient fails, the trip enters a partial state (created but no GPS being collected).  
**Fix**: Resume with `null` on failure (`cont.resume(null, null)`). The return type `Unit?` already conveys this intent.

### C-3 — Hardcoded empty `userId`
**Location**: `TrackerService.kt:121`  
`tripRepository.createTrip(userId = "")` — every trip is stored with no user attribution. Server-side sync and any user-scoped query will fail silently.  
**Fix**: Inject the authenticated user ID via the auth repository (Koin) or move trip creation into a domain interactor that owns the session.

### C-4 — `currentTripId` lost on process death
**Location**: `ActiveTripHolder.kt:34`  
`ActiveTripHolder` is a Kotlin `object` with a `@Volatile var currentTripId`. On process kill and restart, the Service restores `state = ONGOING` from DataStore but `currentTripId` is `null`. All GPS readings from that point are dropped — the trip is effectively headless.  
**Fix**: Persist `currentTripId` in `TrackerStateStore` alongside the state enum. Delete `ActiveTripHolder` entirely.

### C-5 — Unclosed pause event on stop
**Location**: `TrackerService.kt:155`  
In `doStop`, `tripRepository.recordResume(tripId)` is called to close any open pause event before completing the trip. If that call fails (DB error, null tripId), the `PauseEventEntity` is never closed. `observeTotalPausedMs` then computes incorrect elapsed time permanently, and the trip appears still-paused.  
**Fix**: Wrap in try/catch; always call `completeTrip` regardless of whether the pause-close succeeds.

### C-6 — `runBlocking` on main thread
**Location**: `TrackerStateStore.kt:67`  
`runBlocking { state.first() }` is called inside `Service.onCreate` (main thread). DataStore reads from disk asynchronously. On a slow device this blocks the main thread until disk I/O completes — real ANR risk.  
**Fix**: Move state restoration into the `processActions` coroutine before the channel loop begins.

### C-7 — `SensorCollector` scope leaks
**Location**: `SensorCollector.kt:70`  
`SensorCollector` creates its own `CoroutineScope(SupervisorJob() + dispatchers.io)` that is never cancelled unless `stop()` is explicitly called. Any code path that bypasses `doStop` (e.g., a crash in `doStop` itself) leaves sensors running and writing to the DB after the trip ends.  
**Fix**: Pass `serviceScope` into `SensorCollector` so its coroutines are children of the service scope and are cancelled automatically.

### C-8 — Unbounded action channel
**Location**: `TrackerService.kt:63`  
`Channel<TrackerAction>(capacity = Channel.UNLIMITED)` accepts actions without backpressure. A user spamming pause/resume fires one intent per tap, each enqueued. Processing each action requires a full DB + location round-trip — the queue can grow without bound.  
**Fix**: Use `Channel.CONFLATED` or `Channel(capacity = 1, onBufferOverflow = DROP_OLDEST)`.

---

## Major — Should Fix

| # | File | Issue |
|---|------|-------|
| M-1 | `TrackerService.kt:61` | `KoinComponent` in Service violates project DI rules — untestable |
| M-2 | `TrackerAction.kt` (both) | Two parallel `TrackerAction` sealed types — 3-hop mapping, naming inconsistency |
| M-3 | `TrackerViewModel.kt:91` | `sealed class` + `object Loading` — must be `sealed interface` + `data object` |
| M-4 | `TrackerViewModel.kt:71` | `SharingStarted.Eagerly` — ticker runs even with no UI observers |
| M-5 | `TrackerViewModel.kt:87` | `OPEN_CAMERA`, `TOGGLE_LOCK` silently discarded — dead actions |
| M-6 | `TrackerService.kt:119` | `LocationUpdatesAction` re-instantiated on every call — unstable `PendingIntent` |
| M-7 | `TripRepository.kt` | Repository interface in `:data`, not `:domain` — Clean Architecture violation |
| M-8 | `SensorCollector.kt` | Feature module imports `:database` DAOs directly — two-layer bypass |
| M-9 | `RecordCache.kt:55` | Hand-rolled singleton (`getInstance`) bypasses Koin — untestable |
| M-10 | `TrackerService.kt:163` | `recordResume` called unconditionally in `doStop` — wrong when state is ONGOING |

---

## Minor

| # | File | Line | Issue |
|---|------|------|-------|
| L-1 | `ActiveTripHolder.kt` | 28 | KDoc references deleted `ActionProcessor` class |
| L-2 | `TrackerService.kt` | 119 | `this` passed as context instead of `applicationContext` |
| L-3 | `TrackerService.kt` | 211 | Notification action icon hardcoded to `0` without comment |
| L-4 | `FlowInteractor.kt` | 42 | Dual public API (`invoke` vs `observe`) with different error semantics |
| L-5 | (no test files) | — | Zero test coverage for the entire tracking subsystem |

---

## Top Changes — Ranked by Impact

1. **Persist `currentTripId` + delete `ActiveTripHolder`** (C-4) — data loss on every OS-kill restart
2. **Remove `userId = ""`** (C-3) — all trips unattributed; breaks sync
3. **Fix `awaitOrLog` exception handling** (C-2) — service enters partial states silently on Task failure
4. **Fix `runBlocking` in `onCreate`** (C-6) — real ANR risk on cold devices
5. **Fix `recordResume` called unconditionally in `doStop`** (C-5 + M-10) — corrupts elapsed time
6. **Tie `SensorCollector` scope to `serviceScope`** (C-7) — sensors leak after trip end
7. **Move `TripRepository` interface to `:domain`** (M-7) — foundational CA violation
8. **Delete `RecordCache.getInstance()`; use Koin** (M-9) — hidden singleton bypasses DI
9. **Collapse the two `TrackerAction` types** (M-2) — 3-hop mapping for the same concept
10. **Switch to `SharingStarted.WhileSubscribed(5_000)`** (M-4) — stop ticker with no observers

---

## Architecture Verdict

**The high-level design is sound — keep it.** The serialized `Channel` state machine, DataStore persistence, and ViewModel-as-observer are the right building blocks. Do not throw them out.

**Three structural failures need targeted redesign:**

### 1. `TripRepository` interface must move to `:domain`
Domain interactors (`ObserveActiveTripInteractor`, `ObserveElapsedTimeInteractor`) currently import from `:data`, inverting the dependency arrow. The interface belongs in `:domain`; only the implementation stays in `:data`.

### 2. `ActiveTripHolder` → DataStore
Delete the in-memory singleton. Persist `currentTripId` alongside `Tracker.State` in `TrackerStateStore`. This fixes C-4 and is required for correct process-death recovery.

### 3. `SensorCollector` → `SensorRepository` interface
The feature module reaches directly into `:database` DAOs, bypassing the repository layer. Create a `SensorRepository` interface in `:domain`, implement it in `:data/tracking`.

---

### Proposed Replacement Structure

```
TrackerViewModel                   (feature) — reads state, dispatches TrackingScreenAction
Tracker                            (feature) — thin dispatcher, fires Intent to Service
TrackerService                     (feature) — Channel(CONFLATED) state machine on lifecycleScope
  ├─ TrackerStateStore             (feature) — DataStore: persists State + currentTripId, no runBlocking
  ├─ TripRepository                (domain interface) ← implemented in data/tracking
  ├─ SensorRepository              (domain interface) ← implemented in data/tracking
  └─ LocationRepository            (domain interface) ← implemented in data/tracking

ActiveTripHolder                   DELETED
RecordCache.getInstance()          DELETED → Koin single { }
```
