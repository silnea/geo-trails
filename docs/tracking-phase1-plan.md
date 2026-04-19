# Plan: Implement Tracking Feature — Phase 1 (Sensor Collection Pipeline)

## Context

The app currently records GPS points every 5 seconds / 10 meters using
`FusedLocationProviderClient`. It collects no accelerometer, gyroscope, barometer, or
other sensor data. The goal (from `docs/transport-mode-classification.md`) is to collect
rich multi-modal sensor data during trips so it can be uploaded, labeled, and used to
train a Random Forest transport mode classifier.

This plan implements **Phase 1** of the transport mode classification pipeline, following
the clean architecture principles agreed on (interfaces in `domain/`, implementations in
`data`/feature layers, pure Kotlin domain with no Android imports).

---

## What gets built

### 1. New Room entities — `database/`

Three new entities replace the current `Record` (raw GPS in TrackerDatabase):

**`GpsReadingEntity`** — event-driven (≥50m moved AND ≥10s elapsed, per the paper)
```
id: Long (PK, autoGenerate)
tripId: String (FK → trips.id)
timestamp: Long (epoch ms)
latitude: Double
longitude: Double
accuracy: Float
speed: Float (m/s)
speedAccuracy: Float (nullable)
bearing: Float
altitude: Double (nullable)
```

**`AccelerometerReadingEntity`** — event-driven (≥1 m/s² change AND ≥1s elapsed)
```
id: Long (PK, autoGenerate)
tripId: String
timestamp: Long
x: Float (m/s², TYPE_LINEAR_ACCELERATION — gravity removed)
y: Float
z: Float
```

**`SensorReadingEntity`** — fixed ~1Hz for supplementary sensors
```
id: Long (PK, autoGenerate)
tripId: String
timestamp: Long
sensorType: String (GYROSCOPE | PRESSURE | MAGNETIC_FIELD | GRAVITY | ROTATION_VECTOR)
valueX: Float (nullable)
valueY: Float (nullable)
valueZ: Float (nullable)
valueW: Float (nullable — rotation vector quaternion 4th component)
```

Also add **`TripEntity`** to `database/` — the master record for a recording session:
```
id: String (PK, UUID)
userId: String
status: String (RECORDING | COMPLETED | SYNCED | ANALYZED)
transportMode: String (nullable — user label after trip)
startTime: Long
endTime: Long (nullable)
```

### 2. New DAOs — `database/`

- `GpsReadingDao` — `insertAll()`, `getByTripId()`, `deleteByTripId()`
- `AccelerometerReadingDao` — same pattern
- `SensorReadingDao` — `insertAll()`, `getByTripIdAndType()`, `deleteByTripId()`
- `TripDao` — `insert()`, `update()`, `getById()`, `getAll() : Flow<List<TripEntity>>`

### 3. `AppDatabase` version bump — `database/`

- Version 1 → 2, destructive migration (pre-release app)
- Add all four new entities to `@Database(entities = [...])`
- Expose new DAOs

### 4. Domain interfaces + interactors — `domain/`

**Repository interface (placed in `repositories/` due to existing circular dependency):**
```kotlin
// repositories/trip/TripRepository.kt
interface TripRepository {
    suspend fun createTrip(userId: String): String  // returns tripId
    suspend fun completeTrip(tripId: String)
    suspend fun labelTrip(tripId: String, mode: TransportMode)
    fun observeActiveTrip(): Flow<Trip?>
}
```

> Note: Ideally this interface lives in `domain/` (Option A clean architecture), but
> `domain/build.gradle.kts` already depends on `repositories/`, so moving it would create
> a circular dependency. Placed in `repositories/` for now following the existing pattern.

**New interactors:**
- `StartTripInteractor` — creates TripEntity, starts sensor collection
- `StopTripInteractor` — marks trip COMPLETED, stops sensors
- `LabelTripInteractor` — sets transportMode on trip after label screen
- `ObserveActiveTripInteractor` — exposes `Flow<Trip?>` to ViewModel

**New model:**
```kotlin
// model/Trip.kt
data class Trip(
    val id: String,
    val userId: String,
    val status: TripStatus,
    val transportMode: TransportMode?,
    val startTime: Instant,
    val endTime: Instant?
)

enum class TripStatus { RECORDING, COMPLETED, SYNCED, ANALYZED }

// model/TransportMode.kt
enum class TransportMode { STILL, WALK, BIKE, CAR, BUS, METRO, TRAIN }
```

### 5. `SensorCollector` — `tracker/`

New class that registers all Android sensors while a trip is active:

```kotlin
class SensorCollector(
    private val context: Context,
    private val tripId: String,
    private val gpsReadingDao: GpsReadingDao,
    private val accelReadingDao: AccelerometerReadingDao,
    private val sensorReadingDao: SensorReadingDao,
    private val dispatchers: CoroutineDispatchers,
)
```

**GPS** — update `LocationUpdatesAction` to use paper's rules:
```kotlin
LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10_000)
    .setMinUpdateDistanceMeters(50f)
    .build()
```

**Accelerometer** — `TYPE_LINEAR_ACCELERATION` with threshold gate in listener:
- Only save if `|Δmagnitude| ≥ 1 m/s²` AND `Δt ≥ 1s`

**Supplementary sensors** at `SENSOR_DELAY_NORMAL` (~5 Hz, rate-limited to ~1 Hz in code):
- `TYPE_GYROSCOPE`
- `TYPE_PRESSURE`
- `TYPE_MAGNETIC_FIELD`
- `TYPE_GRAVITY`
- `TYPE_ROTATION_VECTOR`

### 6. `ActionProcessor` update — `tracker/`

Wire `SensorCollector` into the start/stop lifecycle:
- `handleStart()` → create trip via `TripRepository`, set `ActiveTripHolder.currentTripId`, instantiate and start `SensorCollector`
- `handleStop()` → stop `SensorCollector`, call `tripRepository.completeTrip()`, clear `ActiveTripHolder`

`ActiveTripHolder` is a singleton object that shares the active `tripId` between
`ActionProcessor` (which creates the trip) and `LocationUpdatesReceiver` (which receives
GPS updates).

### 7. Post-trip label bottom sheet — `app/`

After stopping a trip, show a modal bottom sheet with 7 transport mode options:
`still | walk | bike | car | bus | metro | train`

- New composable: `TransportModeLabelSheet.kt` in `app/ui/screens/map/`
- `TrackerViewModel` exposes `showLabelSheet: Boolean` and `activeTripId: String?` state
- On label selected → dispatch `LABEL_TRIP` action → `LabelTripInteractor`

### 8. `TrackerViewModel` update — `app/`

Inject `ObserveActiveTripInteractor` and `LabelTripInteractor` via Koin. Keep
`Tracker.getInstance()` for start/stop/pause/resume (legacy Tracker service).

```kotlin
data class Success(
    val isRecording: Boolean,
    val isPaused: Boolean,
    val showLabelSheet: Boolean,   // true when trip is COMPLETED, awaiting label
    val activeTripId: String?,
)
```

---

## Files created

| File | Module |
|---|---|
| `database/entity/TripEntity.kt` | `database` |
| `database/entity/GpsReadingEntity.kt` | `database` |
| `database/entity/AccelerometerReadingEntity.kt` | `database` |
| `database/entity/SensorReadingEntity.kt` | `database` |
| `database/dao/TripDao.kt` | `database` |
| `database/dao/GpsReadingDao.kt` | `database` |
| `database/dao/AccelerometerReadingDao.kt` | `database` |
| `database/dao/SensorReadingDao.kt` | `database` |
| `model/Trip.kt` | `model` |
| `model/TransportMode.kt` | `model` |
| `domain/tracking/StartTripInteractor.kt` | `domain` |
| `domain/tracking/StopTripInteractor.kt` | `domain` |
| `domain/tracking/LabelTripInteractor.kt` | `domain` |
| `domain/tracking/ObserveActiveTripInteractor.kt` | `domain` |
| `tracker/sensor/SensorCollector.kt` | `tracker` |
| `tracker/ActiveTripHolder.kt` | `tracker` |
| `repositories/trip/TripRepository.kt` | `repositories` |
| `repositories/trip/TripRepositoryImpl.kt` | `repositories` |
| `repositories/trip/TripLocalDataSource.kt` | `repositories` |
| `app/ui/screens/map/TransportModeLabelSheet.kt` | `app` |
| `app/di/ViewModelModule.kt` | `app` |

## Files modified

| File | Change |
|---|---|
| `database/AppDatabase.kt` | Add 4 new entities, bump to version 2, add 4 new DAOs |
| `database/DatabaseModule.kt` | Expose new DAOs via Koin |
| `tracker/location/LocationUpdatesAction.kt` | Change to 50m / 10s rules |
| `tracker/location/LocationUpdatesReceiver.kt` | Write GPS to `GpsReadingEntity` via `ActiveTripHolder` |
| `tracker/ActionProcessor.kt` | Wire `SensorCollector` + `TripRepository` into start/stop |
| `tracker/build.gradle.kts` | Add `projects.database` and `projects.repositories` |
| `repositories/RepositoryModule.kt` | Bind `TripRepository` → `TripRepositoryImpl` |
| `domain/DomainModule.kt` | Register 4 new tracking interactors |
| `app/ui/screens/map/TrackerViewModel.kt` | Inject interactors, update UiState |
| `app/ui/screens/map/TrackerAction.kt` | Add `LABEL_TRIP` data class |
| `app/ui/screens/map/Map.kt` | Show label sheet when `showLabelSheet == true` |
| `app/di/ViewModelModule.kt` | Add `TrackerViewModel(get(), get())` binding |

---

## Execution order

1. `model/` — add `Trip.kt`, `TransportMode.kt`
2. `database/` — add entities → DAOs → update `AppDatabase` → update `DatabaseModule`
3. `domain/tracking/` — add 4 interactors
4. `repositories/trip/` — add `TripRepository` interface, `TripRepositoryImpl`, `TripLocalDataSource`; update `RepositoryModule`
5. `tracker/` — add `ActiveTripHolder`, update `LocationUpdatesAction`, add `SensorCollector`, update `ActionProcessor` and `LocationUpdatesReceiver`
6. `app/` — update `TrackerViewModel`, add `TransportModeLabelSheet`, wire into `Map.kt`, update `ViewModelModule`

---

## Verification

- Build compiles: `./gradlew :database:build :domain:build :repositories:build :tracker:build :app:build`
- New entities appear in Room schema: `database/schemas/` after build
- `TrackerViewModel` wires to interactors via Koin
- On device: start trip → sensor data rows written to DB → stop trip → label sheet appears
