# Audit: `com.ericafenyo.tracker` module

**Date**: 2026-04-02
**Scope**: All Kotlin files under `feature/tracking/src/main/java/com/ericafenyo/tracker/`

---

## Findings by file

### `Tracker.kt`

**Finding 1**
- **Severity**: High
- **Location**: `Tracker.kt:1`
- **Issue**: Package declaration is `package what` — wrong package for the file's directory.
- **Why it matters**: The class compiles as `what.Tracker`, not `com.ericafenyo.tracker.Tracker`. Any code importing `Tracker` from the expected package either fails to compile or resolves a different class.
- **Suggested fix**: Change to `package com.ericafenyo.tracker`.

---

**Finding 2**
- **Severity**: High
- **Location**: `Tracker.kt:38` — `getState()`
- **Issue**: `runBlocking { state.first() }` blocks the caller thread; called from `start()`, `pause()`, `resume()`, `stop()` which are invoked from the UI.
- **Why it matters**: Blocking the main thread reading from DataStore (disk I/O) causes jank or ANR.
- **Suggested fix**: Remove `getState()` entirely. Use the `state: Flow<State>` directly in callers; or make `start/pause/resume/stop` suspend functions; or pre-load state into a `StateFlow` that callers read without blocking.

---

**Finding 3**
- **Severity**: High
- **Location**: `Tracker.kt:59–75` — `start()`, `pause()`, `resume()`, `stop()`
- **Issue**: All four methods call `context.startService()`. Min SDK is 26, where starting a foreground service from a backgrounded app requires `startForegroundService()`.
- **Why it matters**: Calling `startService()` when the app is background-restricted throws `IllegalStateException: Not allowed to start service Intent` on API 26+.
- **Suggested fix**: Replace every `context.startService(...)` call with `context.startForegroundService(...)`.

---

**Finding 4**
- **Severity**: Medium
- **Location**: `Tracker.kt:87–101` — companion singleton pattern
- **Issue**: Two separate mutable fields (`tracker` and `INSTANCE`) both serve as singleton holders. `initialize(context)` sets `tracker`; `getInstance()` copies it into `INSTANCE` on first call. If `getInstance()` is called before `initialize()`, `currentTracker` throws a bare `RuntimeException()` with no message.
- **Why it matters**: Double-singleton is confusing and fragile; a bare `RuntimeException()` produces useless crash reports.
- **Suggested fix**: Collapse to one `@Volatile INSTANCE`, initialized by `initialize(context)`. Throw `IllegalStateException("Tracker.initialize() must be called first")`.

---

**Finding 5**
- **Severity**: Low
- **Location**: `Tracker.kt:121` — `Configuration` data class
- **Issue**: `data class Configuration(val notification: Notification)` is defined but never instantiated or referenced.
- **Why it matters**: Dead code.
- **Suggested fix**: Delete it.

---

### `TrackerService.kt`

**Finding 6**
- **Severity**: High
- **Location**: `TrackerService.kt:204–212` — `awaitOrLog`
- **Issue**: On Task failure, `cont.resumeWithException(e)` throws the exception into the `processActions` coroutine. There is no try/catch around the `for (action in actions)` loop.
- **Why it matters**: A single failed GMS task (e.g., location permission revoked mid-trip) permanently kills the action-processing coroutine. All subsequent `TrackerAction` sends are silently swallowed — the service is alive but unresponsive.
- **Suggested fix**: Change the failure path in `awaitOrLog` to return `null` instead of throwing (swap `resumeWithException` for `resume(null, null)` and change return type to `Unit?`). The `?: return` guards in `doStart/doPause/doResume` already handle null correctly.

---

**Finding 7**
- **Severity**: High
- **Location**: `TrackerService.kt:162–163` — `doStop()`
- **Issue**: `tripRepository.recordResume(tripId)` is called unconditionally on every stop, even when the trip was never paused.
- **Why it matters**: Creates a spurious `PauseEvent` resume row in the database for every normal trip completion, corrupting elapsed-time calculations.
- **Suggested fix**: Only call `recordResume` if the current state is `PAUSE`: `if (state == PAUSE && tripId != null) tripRepository.recordResume(tripId)`.

---

**Finding 8**
- **Severity**: Medium
- **Location**: `TrackerService.kt:53` — `CoroutineScope(SupervisorJob())`
- **Issue**: `serviceScope` has no explicit dispatcher; defaults to `Dispatchers.Default`. All suspend work inside `doStart`, `doStop`, etc. (DB calls, repository calls) runs on the thread pool without any `withContext(Dispatchers.IO)` guard.
- **Why it matters**: `Dispatchers.Default` is a CPU-bound pool; blocking I/O there starves compute work.
- **Suggested fix**: Use the injected `CoroutineDispatchers` (already a dependency): `serviceScope = CoroutineScope(SupervisorJob() + dispatchers.default)`. Ensure repository/DAO calls switch internally to `dispatchers.io`, or add `withContext(dispatchers.io)` around all I/O in `doStart`/`doStop`.

---

**Finding 9**
- **Severity**: Medium
- **Location**: `TrackerService.kt:126` — `doStart()`
- **Issue**: `tripRepository.createTrip(userId = "")` hardcodes an empty userId.
- **Why it matters**: Trips are not associated with the authenticated user; backend sync will fail or produce orphaned records.
- **Suggested fix**: Inject a `UserRepository` or `AuthRepository` and resolve the current user ID before calling `createTrip`.

---

**Finding 10**
- **Severity**: Medium
- **Location**: `TrackerService.kt:95` — `onStartCommand` returning `START_REDELIVER_INTENT`
- **Issue**: If the service is killed after delivering a `START` intent, Android re-delivers it on restart, causing `doStart()` to run again against a DataStore state that already says `ONGOING`.
- **Why it matters**: A second trip is created and a second `LocationUpdatesAction.start()` is issued, potentially creating orphaned trips and duplicate location subscriptions.
- **Suggested fix**: Return `START_STICKY` (restarts the service without re-delivering the intent; the service reads DataStore state in `onCreate` and resumes correctly) or add explicit idempotency checks in `doStart`.

---

### `LocationUpdatesReceiver.kt`

**Finding 11**
- **Severity**: High
- **Location**: `LocationUpdatesReceiver.kt:62` — `runBlocking(Dispatchers.IO)`
- **Issue**: `runBlocking` is called inside `onReceive`. BroadcastReceivers have a hard execution deadline (~10 s), and `runBlocking` blocks the thread dispatching the broadcast.
- **Why it matters**: Primary ANR vector in the module. If the DB insert is slow, the system kills the receiver. Also blocks the thread FusedLocationProvider uses to dispatch the broadcast.
- **Suggested fix**: Use `goAsync()` to obtain a `PendingResult`, launch a coroutine, do the inserts, then call `pendingResult.finish()`. Alternatively, forward the location data to `TrackerService` via intent and do all I/O there.

---

**Finding 12**
- **Severity**: High
- **Location**: `LocationUpdatesReceiver.kt:65` — `val location = locations.first()`
- **Issue**: Only the first location in the batch is processed; all remaining locations are silently dropped.
- **Why it matters**: `FusedLocationProviderClient` may batch-deliver multiple fixes if the device was in a low-power mode. Dropping them introduces gaps in the GPS track.
- **Suggested fix**: Iterate `for (location in locations) { … }`.

---

**Finding 13**
- **Severity**: Medium
- **Location**: `LocationUpdatesReceiver.kt:56–80` — dual-write to `GpsReadingDao` and `RecordCache`
- **Issue**: Every GPS fix is written to both the new pipeline (`GpsReadingDao`) and the legacy pipeline (`RecordCache`). The `RecordCache` write happens unconditionally, regardless of whether `tripId` is null.
- **Why it matters**: Two sources of truth. When the legacy pipeline is removed, this code will silently break GPS recording if not cleaned up at the same time.
- **Suggested fix**: Remove the `RecordCache` write. Migrate the analysis pipeline to read from `GpsReadingDao` directly.

---

### `ActiveTripHolder.kt`

**Finding 14**
- **Severity**: High
- **Location**: `ActiveTripHolder.kt:35` — `var currentTripId: String? = null`
- **Issue**: `currentTripId` lives only in memory. On process death (OOM kill, user force-stop), it is lost.
- **Why it matters**: After Android kills and restarts `TrackerService`, `Tracker.State` is restored from DataStore as `ONGOING`, but `currentTripId` is `null`. All subsequent GPS fixes are silently dropped from the new pipeline.
- **Suggested fix**: Persist the active trip ID in DataStore alongside the tracker state. Read it back in `TrackerService.onCreate()` the same way state is restored.

---

**Finding 15**
- **Severity**: Medium
- **Location**: `ActiveTripHolder.kt` — design
- **Issue**: Global shared mutable singleton coupling `TrackerService` and `LocationUpdatesReceiver`. `@Volatile` guarantees visibility but not atomicity.
- **Why it matters**: Any component in the process can read or overwrite `currentTripId`, creating invisible action-at-a-distance.
- **Suggested fix**: If `currentTripId` is persisted in DataStore (Finding 14), `LocationUpdatesReceiver` can query the DAO for the active trip directly. Eliminates the singleton entirely.

---

### `SensorCollector.kt`

**Finding 16**
- **Severity**: Medium
- **Location**: `SensorCollector.kt:57` — `val scope = CoroutineScope(SupervisorJob() + dispatchers.io)`
- **Issue**: The `CoroutineScope` is never cancelled when `stop()` is called. `stop()` only calls `sensorManager.unregisterListener(listener)`.
- **Why it matters**: In-flight `scope.launch { accelDao.insert(...) }` jobs outlive the sensor collection session. If `stop()` is followed immediately by another `start()`, two scopes are running concurrently, writing to the same DAO for different `tripId`s.
- **Suggested fix**: Add `scope.cancel()` to `stop()`, or accept a parent `CoroutineScope` from `TrackerService` so the lifecycle is managed externally.

---

### `PermissionsManager.kt`

**Finding 17**
- **Severity**: High
- **Location**: `PermissionsManager.kt:59` — `isCameraPermissionGranted()`
- **Issue**: Checks `ACCESS_FINE_LOCATION` instead of `android.Manifest.permission.CAMERA`.
- **Why it matters**: The function always returns the location permission status, never the camera permission. Any camera feature guarded by this method is either always blocked or always unguarded depending on location state.
- **Suggested fix**: Replace `FOREGROUND_LOCATION_PERMISSION` with `android.Manifest.permission.CAMERA`.

---

**Finding 18**
- **Severity**: Low
- **Location**: `PermissionsManager.kt:67–82` — `requestPermissions(activity, permissions)`
- **Issue**: Private method handling rationale display is never called. `requestForegroundLocationPermission` bypasses it and calls `ActivityCompat.requestPermissions` directly.
- **Why it matters**: Dead code; the rationale display logic is unreachable.
- **Suggested fix**: Delete the private method or refactor `requestForegroundLocationPermission` to call it.

---

**Finding 19**
- **Severity**: Low
- **Location**: `PermissionsManager.kt` — class design
- **Issue**: Activity-based API with a callback interface is incompatible with Compose's `rememberLauncherForActivityResult`.
- **Why it matters**: In a Compose-first app, this class cannot be used from Composables without threading an `Activity` reference through the call stack.
- **Suggested fix**: Delete `PermissionsManager`. Use `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` at each Composable call site. Keep the static `is*PermissionGranted` helpers if needed.

---

### `NotificationService.kt`

**Finding 20**
- **Severity**: Low
- **Location**: `NotificationService.kt` — entire file
- **Issue**: Empty `Service` subclass that does nothing. `onBind` returns null. No lifecycle body.
- **Why it matters**: Dead code. If declared in `AndroidManifest`, it adds an exported attack surface.
- **Suggested fix**: Delete it. Remove the corresponding manifest entry if present.

---

### `Constants.kt` (root package)

**Finding 21**
- **Severity**: Low
- **Location**: `Constants.kt:33–36`
- **Issue**: Defines `TRACKER_STATE_START`, `TRACKER_STATE_READY`, `TRACKER_STATE_ONGOING`, `TRACKER_STATE_DISABLED` — none of which correspond to the actual `Tracker.State` enum values (`IDLE`, `ONGOING`, `PAUSE`).
- **Why it matters**: Dead code from a prior state model. Any code referencing these constants is using stale semantics.
- **Suggested fix**: Delete the file. All state handling should reference `Tracker.State`.

---

## Summary table

| # | Severity | File | Issue |
|---|----------|------|-------|
| 1 | **High** | `Tracker.kt:1` | `package what` — wrong package, likely breaks compilation |
| 2 | **High** | `Tracker.kt:38` | `runBlocking` blocks caller thread (ANR risk on main thread) |
| 3 | **High** | `Tracker.kt:59–75` | `startService()` instead of `startForegroundService()` — crashes on API 26+ from background |
| 6 | **High** | `TrackerService.kt:204` | `awaitOrLog` throws on failure, permanently kills `processActions` coroutine |
| 7 | **High** | `TrackerService.kt:162` | Unconditional `recordResume()` in `doStop()` corrupts pause events |
| 11 | **High** | `LocationUpdatesReceiver.kt:62` | `runBlocking` in `onReceive` — ANR vector |
| 12 | **High** | `LocationUpdatesReceiver.kt:65` | Only first batched location processed; rest silently dropped |
| 14 | **High** | `ActiveTripHolder.kt:35` | In-memory only; lost on process death → silent GPS data loss after restart |
| 17 | **High** | `PermissionsManager.kt:59` | `isCameraPermissionGranted` checks location permission, not camera |
| 4 | **Medium** | `Tracker.kt:87–101` | Double singleton with bare `RuntimeException()` |
| 8 | **Medium** | `TrackerService.kt:53` | `serviceScope` defaults to `Dispatchers.Default`, I/O runs on wrong pool |
| 9 | **Medium** | `TrackerService.kt:126` | `createTrip(userId = "")` — hardcoded empty user ID |
| 10 | **Medium** | `TrackerService.kt:95` | `START_REDELIVER_INTENT` can cause duplicate trip creation on service restart |
| 13 | **Medium** | `LocationUpdatesReceiver.kt:56–80` | Dual-write to legacy and new pipeline, two sources of truth |
| 15 | **Medium** | `ActiveTripHolder.kt` — design | Global mutable singleton coupling two unrelated components |
| 16 | **Medium** | `SensorCollector.kt:57` | Coroutine scope never cancelled in `stop()` — scope and job leak |
| 5 | **Low** | `Tracker.kt:121` | `Configuration` data class — dead code |
| 18 | **Low** | `PermissionsManager.kt:67` | Private `requestPermissions` method — dead code, never called |
| 19 | **Low** | `PermissionsManager.kt` — design | Activity-based API incompatible with Compose |
| 20 | **Low** | `NotificationService.kt` | Empty stub service — dead code, possible manifest attack surface |
| 21 | **Low** | `Constants.kt` (root) | String constants that don't match current state model — dead code |

---

## Ranked top changes

Priority order if rewriting or triaging:

1. **Fix `package what` in `Tracker.kt`** — if this is failing to compile, nothing else matters.

2. **Persist `ActiveTripHolder.currentTripId` in DataStore** — the most impactful data-loss bug. After an OOM kill, the app restarts, location updates resume, and every GPS point is silently discarded because `currentTripId` is null.

3. **Fix `awaitOrLog` to not throw on failure** — a single failed GMS task bricks the action channel for the entire service lifetime. Change the failure path to return `null` instead of calling `resumeWithException`.

4. **Fix `runBlocking` in `LocationUpdatesReceiver`** — ANR risk on every GPS fix. Replace with `goAsync()` + coroutine or forward to `TrackerService`.

5. **Process all batched locations, not just `first()`** — straightforward loop change with real correctness impact.

6. **Fix `doStop()` unconditional `recordResume()`** — every trip completion writes a corrupt pause event. Condition on `state == PAUSE`.

7. **Replace `startService()` with `startForegroundService()`** in `Tracker.kt` — crashes when called from a backgrounded context.

8. **Cancel `SensorCollector.scope` in `stop()`** — stops coroutine leak and prevents cross-trip data bleed.

9. **Fix `isCameraPermissionGranted`** — wrong permission checked; camera feature is broken or erroneously permitted.

10. **Remove the legacy `RecordCache` write path** — unblocks deleting the entire legacy analysis pipeline.

---

## Overall architecture verdict

The module has the right structural shape: a foreground `Service` consuming a serial `Channel<TrackerAction>`, a sealed action type, and DataStore-backed state persistence. These are sound choices.

The implementation has three structural problems that cannot be patched incrementally:

### 1. `Tracker.kt` is the wrong abstraction

`Tracker` is a thin wrapper that calls `context.startService()` after reading DataStore state on the main thread with `runBlocking`. It adds no value over plain helper functions. The state is already owned by `TrackerService` (via DataStore); `Tracker` reads it redundantly and unsafely.

**Recommendation**: Delete `Tracker` and `Tracker.Storage`. Replace with a plain `object Tracker` or extension functions that call `startForegroundService()` directly, without any state read.

### 2. `ActiveTripHolder` is the wrong mechanism for cross-component trip ID sharing

`LocationUpdatesReceiver` is a system component invoked independently of `TrackerService`. Coupling them through a global in-memory singleton is fragile: it breaks on process death, cannot be tested in isolation, and bypasses dependency injection.

**Better design**: Remove the `PendingIntent` broadcast approach entirely. Register a `LocationCallback` inside `TrackerService` using `FusedLocationProviderClient.requestLocationUpdates(request, callback, looper)`. This keeps all GPS data flowing through the service, eliminates `ActiveTripHolder`, fixes the ANR, fixes batched-location loss, and removes the dual-pipeline write — all in one change.

### 3. The legacy analysis pipeline is an active liability

`RecordCache`, `AnalysisWorker`, `Analyser`, and `AnalysedDataSynchronizer` coexist with the new `GpsReadingDao`/`AccelerometerReadingDao` pipeline. The legacy path receives GPS data unconditionally, creates a second write path in `LocationUpdatesReceiver`, and makes it impossible to reason about which data is authoritative.

**Recommendation**: Commit to the new Room-based pipeline. Delete `RecordCache` and everything that feeds it.
