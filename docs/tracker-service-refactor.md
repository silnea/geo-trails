# Tracker Service Refactor

## Problem

`ActionProcessor` has several bugs stemming from treating a stateful, long-running
process (active tracking) as a series of stateless, fire-and-forget service starts:

1. **Plain `Service`** — Android can kill it mid-trip; no foreground service protection.
2. **Race condition** — `stopSelf()` is called synchronously inside `updateTrackerState()`
   before the coroutine that persists state to DataStore finishes.
3. **Broken guard** — `exitOnEqualState()` returns from itself; the caller ignores
   the return and continues executing.
4. **No IDLE guard in `handleStop`** — calling stop when already IDLE still attempts
   to stop location updates.
5. **Broadcast indirection adds no value** — `Tracker` → `sendBroadcast` →
   `TrackerActionReceiver` → `startService` is pure overhead when all callers are
   internal to the app.

---

## Solution

Replace the broadcast + `ActionProcessor` pair with a single long-lived
`TrackerService` (foreground service) that owns the full tracking lifecycle.

### Key design decisions

| Decision | Rationale |
|---|---|
| `startForeground()` in `onCreate` | Required by Android; prevents OS from killing the service mid-trip |
| `Channel<TrackerAction>` for action queuing | Serialises all state mutations — one consumer, no concurrent writes |
| Sealed `TrackerAction` class | Replaces string-based action constants; exhaustive, type-safe |
| Explicit transition guards in `when` | Invalid transitions are silently ignored (log + skip), not crashed |
| `persistState()` awaited before `stopSelf()` | Eliminates the race between state persistence and service teardown |
| Direct `startService()` from `Tracker` | Removes `TrackerActionReceiver` and the broadcast permission surface |
| `PendingIntent` → `startService` for notification buttons | No broadcast receiver needed for notification controls |

### Flow — before

```
Tracker.start()
  → context.sendBroadcast(action string)
    → TrackerActionReceiver.onReceive()
      → context.startService(ActionProcessor, action)
        → ActionProcessor.onStartCommand()
          → reads state from DataStore (blocking, runBlocking)
          → handles action (async Task callbacks)
          → updateTrackerState() → coroutine launch → DataStore write
          → stopSelf()  ← called before coroutine finishes
```

### Flow — after

```
Tracker.start()
  → context.startService(TrackerService, TrackerAction.Start)
    → TrackerService.onStartCommand()
      → actions.trySend(TrackerAction.Start)   ← non-blocking enqueue

TrackerService (long-lived, foreground)
  → processActions() coroutine (single consumer)
    → reads _state.value (in-memory, no disk read)
    → validates transition: Start only valid from IDLE
    → doStart(): location updates, sensor collector, trip creation
    → persistState(ONGOING)  ← awaited
    → (service stays alive until Stop)

On Stop:
    → doStop(): stop location, sensors, complete trip
    → persistState(IDLE)     ← awaited
    → stopForeground()
    → stopSelf()             ← only after state is persisted
```

---

## State machine

```
IDLE  ──[Start]──→  ONGOING  ──[Pause]──→  PAUSED
                      ↑                       │
                      └──────[Resume]─────────┘
                      │
                   [Stop]
                      ↓
                    IDLE

Invalid transitions are logged and ignored (no crash, no partial state change).
```

---

## Files changed

| File | Change |
|---|---|
| `tracker/TrackerService.kt` | New — replaces `ActionProcessor`; foreground service with `Channel` |
| `tracker/TrackerAction.kt` | New — sealed interface replacing string action constants |
| `tracker/Tracker.kt` | `start/pause/resume/stop()` call `startService` directly; remove `sendBroadcast` |
| `tracker/ActionProcessor.kt` | Deleted |
| `tracker/TrackerActionReceiver.kt` | Deleted |
| `tracker/Constants.kt` (string resources) | Remove tracker action strings no longer used |
| `AndroidManifest.xml` (tracker module) | Remove `TrackerActionReceiver`; register `TrackerService` with `FOREGROUND_SERVICE` permission |
| Notification | `TrackerService` builds and updates the notification; action buttons use `PendingIntent.getService` |

---

## What stays the same

- DataStore persistence in `Tracker.Storage` — still used to restore state after process death.
  `TrackerService.onCreate()` reads it to seed `_state` before processing any actions.
- `SensorCollector`, `StopWatch`, `TripRepository`, `ActiveTripHolder` — same logic,
  now owned by the long-lived service instance rather than recreated per action.
- `START_REDELIVER_INTENT` return value — OS re-delivers the last intent if the service
  is killed before `stopSelf()`.
- `LocationUpdatesAction` / `LocationUpdatesReceiver` — unchanged.
