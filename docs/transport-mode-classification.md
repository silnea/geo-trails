# Transport Mode Classification — Architecture & Roadmap

Goal: collect rich multi-modal sensor data during trips, upload labeled data to a server,
train a Random Forest classifier (based on Fourez et al., WCTR 2023) to determine the mode
of transport, and build our own dataset that goes beyond the paper for future research.

---

## Reference paper

*"Transport Mode Detection on GPS and accelerometer data: a temporality based workflow"*
Fourez et al., WCTR 2023 — achieves **99.57% accuracy** with Random Forest using GPS + accelerometer.

The paper's core contribution: **time gap features between successive observations** are the most
discriminating signal — more important than speed, magnitude, or bearing. We follow its methodology
for initial training but collect a richer sensor set for future work.

---

## What the current app already gives you

| Capability | Location |
|---|---|
| GPS tracking | `tracker/` — `ActionProcessor`, location updates, `Analyser` |
| Backend sync | `tracker/sync/Synchronizer` + `SynchronizationWorker` — batches and uploads |
| Structured storage | `database/` — Room entities, ready to extend |
| Auth + user identity | `domain/account/` — needed to associate labels with users |
| Route visualization | Mapbox integration in `app/ui/screens/map/` |

---

## Sensor data to collect

We collect everything available. The paper uses only GPS + accelerometer for its RF model,
but the richer dataset gives us options for future architectures (LSTM, Transformers, etc.)
and additional research questions.

### GPS — paper-specified fields

| Field | Description | Unit |
|---|---|---|
| `timestamp` | Acquisition time | Unix ms |
| `lat` | Latitude | WGS 1984 |
| `lon` | Longitude | WGS 1984 |
| `location_accuracy` | Coordinate accuracy | meters |
| `location_speed` | Speed from previous point | m/s |
| `location_speed_accuracy` | Speed accuracy | m/s |
| `location_heading` | Bearing w.r.t. North | degrees [0, 360) |

Android API: `FusedLocationProviderClient` — all fields come directly from `Location`.

### Accelerometer — paper-specified fields

| Field | Description | Unit |
|---|---|---|
| `timestamp` | Acquisition time | Unix ms |
| `x` | X-axis acceleration (gravity-corrected) | m/s² |
| `y` | Y-axis acceleration (gravity-corrected) | m/s² |
| `z` | Z-axis acceleration (gravity-corrected) | m/s² |

Android API: `TYPE_LINEAR_ACCELERATION` (gravity already removed by OS).

### Additional sensors — for our own dataset

| Sensor | Android type | Signal | Research value |
|---|---|---|---|
| Gyroscope | `TYPE_GYROSCOPE` | Angular velocity x, y, z | Rotation patterns per mode |
| Rotation vector | `TYPE_ROTATION_VECTOR` | Device orientation quaternion | Orientation-invariant features |
| Gravity | `TYPE_GRAVITY` | Gravity vector x, y, z | Device tilt / phone placement |
| Barometer | `TYPE_PRESSURE` | Atmospheric pressure | Elevation changes (stairs, hills, tunnels) |
| Magnetometer | `TYPE_MAGNETIC_FIELD` | Magnetic field x, y, z | Indoor positioning, metro detection |

All stored raw with timestamps — feature engineering happens server-side.

---

## Data acquisition rules (from the paper)

Event-driven collection, not continuous polling. This saves battery and is what makes the
time gap features meaningful.

### GPS — collect a point when BOTH conditions are met:
- User has moved **≥ 50 meters** from the previous point
- **≥ 10 seconds** have elapsed since the previous point

### Accelerometer — collect a point when BOTH conditions are met:
- Detected acceleration has changed by **≥ 1 m/s²** from the previous point
- **≥ 1 second** has elapsed since the previous point

### Additional sensors:
Collect at a fixed low rate (e.g. 1 Hz) while a trip is active. These are supplementary —
no strict threshold rules needed since they are not used in the initial RF pipeline.

---

## Transport mode labels — 7 classes (paper) + extensible

`still` | `walk` | `bike` | `car` | `bus` | `metro` | `train`

The paper's dataset covers these 7. Our dataset should also aim to cover them as a baseline.
Future additions: e-bike, scooter, tram, boat (as noted in the paper's future work section).

### Labeling strategy

The paper labeled points post-hoc using GIS software. For the app, a **post-trip label screen**
is the practical equivalent: after stopping a trip, ask the user to select the transport mode.

For mixed-mode trips (e.g. walk → metro → walk), a segment labeling UI can be added later.
Start with single-mode trips — simpler to collect and label correctly.

---

## Pre-processing pipeline — server-side, Python (follows the paper exactly)

### Step 1 — Filter GPS outliers
Remove GPS points where `location_accuracy > 100 meters`.

### Step 2 — Propagate labels
Assign trip label to all GPS and accelerometer points within the trip's time range.
Remove sensor points outside labeled observation periods.

### Step 3 — Compute additional attributes

| Attribute | Applied to | Description |
|---|---|---|
| `location_time_delta` | GPS | Time since previous GPS point (seconds) |
| `location_distance_delta` | GPS | Distance from previous GPS point (meters) |
| `accelerometer_time_delta` | Accelerometer | Time since previous accelerometer point (seconds) |
| `accelerometer_magnitude` | Accelerometer | √(x² + y² + z²) |

Compute per observation period. Drop the first point of each period (no previous point to diff).

### Step 4 — Data fusion + 60-second sliding window

1. Merge GPS and accelerometer into a single time-ordered series
2. For each observation point at time `t`, collect all points within `[t − 30s, t + 30s]`
3. Compute 5 statistical features over that window: `min`, `max`, `mean`, `median`, `std`
4. Applied to 8 attributes → **40 features per observation point** (paper's exact feature set)
5. Fill missing values by backward fill

### The 40 features (paper's feature set for initial RF model)

5 statistics × 8 attributes:

**GPS-derived (6):** `location_accuracy`, `location_speed`, `location_speed_accuracy`,
`location_heading`, `location_distance_delta`, `location_time_delta`

**Accelerometer-derived (2):** `accelerometer_magnitude`, `accelerometer_time_delta`

Additional sensor data (gyroscope, barometer, etc.) stored raw — feature engineering for
those can be explored in future experiments.

---

## Why time gaps are the most important features

From the paper's Gini importance analysis:

| Feature | Rank | Why it works |
|---|---|---|
| `std_location_distance_delta` | #1 | High variance in GPS distance gaps separates modes |
| `mean_accelerometer_time_delta` | #2 | Bus triggers accelerometer frequently; train/metro rarely (signal loss) |
| `mean_location_time_delta` | #3 | Still/metro/train have very large GPS time gaps |
| `std_location_speed` | #4 | Speed variance differs strongly between modes |

Time gap features have average Gini importance of **0.0296 vs 0.0235** for all others.

---

## Classifier — Random Forest

| Classifier | GPS + Accel | GPS only | Accel only |
|---|---|---|---|
| **Random Forest** | **99.57%** | **97.06%** | **98.65%** |
| KNN | 99.01% | 96.44% | 94.79% |
| ANN | 98.14% | 95.24% | 85.33% |
| SVM | 96.57% | 94.36% | 74.49% |

RF parameters (5-fold cross-validation): `n_estimators` ∈ {100, 200, 300}.
Implementation: `scikit-learn`.

---

## What's missing in the current app

### 1. Sensor collection (most critical gap)

The tracker only collects GPS. Need a new `SensorCollector` that subscribes to all sensors
during an active trip alongside the existing GPS collection.

```kotlin
// GPS — event-driven (paper rules)
val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10_000)
    .setMinUpdateDistanceMeters(50f)
    .build()

// Accelerometer — event-driven (paper rules, apply threshold in listener)
sensorManager.registerListener(
    listener,
    sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION),
    SensorManager.SENSOR_DELAY_NORMAL
)

// Additional sensors — fixed low rate
sensorManager.registerListener(listener, sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE), SensorManager.SENSOR_DELAY_NORMAL)
sensorManager.registerListener(listener, sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE), SensorManager.SENSOR_DELAY_NORMAL)
sensorManager.registerListener(listener, sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR), SensorManager.SENSOR_DELAY_NORMAL)
sensorManager.registerListener(listener, sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY), SensorManager.SENSOR_DELAY_NORMAL)
sensorManager.registerListener(listener, sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD), SensorManager.SENSOR_DELAY_NORMAL)
```

### 2. Database entities — two new core tables + one extended table

```
GpsReadingEntity
  id, trip_id, timestamp, lat, lon, accuracy, speed, speed_accuracy, bearing

AccelerometerReadingEntity          ← paper's primary sensor
  id, trip_id, timestamp, x, y, z

ExtendedSensorReadingEntity         ← our addition for future research
  id, trip_id, timestamp, sensor_type,
  value_x, value_y, value_z         ← gyroscope, gravity, magnetometer, rotation vector
  value_scalar                      ← barometer (single value)
```

### 3. Trip labeling

Post-trip bottom sheet with 7 mode options. Label stored with the trip and propagated to
sensor readings at processing time.

### 4. Upload endpoint

```
POST /trips/{id}/sensor-data
{
  "label": "bike",
  "gps": [ { timestamp, lat, lon, accuracy, speed, speed_accuracy, bearing }, ... ],
  "accelerometer": [ { timestamp, x, y, z }, ... ],
  "extended": [ { timestamp, sensor_type, x, y, z }, ... ]
}
```

---

## What's not necessary right now

| Feature | Current state | Recommendation |
|---|---|---|
| Photo capture | Implemented | Defer |
| Adventure editing / diary | Implemented | Defer |
| Social / community (Strava-like) | Not started | Defer to a later phase |
| Adventure details pager | Implemented | Defer |
| Settings sync | Implemented | Keep |

---

## Phased plan

### Phase 1 — Data collection pipeline
1. Replace continuous GPS polling with event-driven (50m / 10s) in `tracker/`
2. Add `SensorCollector` — accelerometer with 1 m/s² / 1s threshold + all other sensors at 1Hz
3. Add `GpsReadingEntity`, `AccelerometerReadingEntity`, `ExtendedSensorReadingEntity` to `database/`
4. Add post-trip label screen (bottom sheet, 7 modes)
5. Extend sync worker to upload labeled sensor data to server

### Phase 2 — Server-side training
6. Implement the paper's pre-processing chain in Python (filter → label propagation → attribute calculation → 60s sliding window → 40 features)
7. Train Random Forest with 5-fold CV, `n_estimators` ∈ {100, 200, 300}
8. Evaluate with confusion matrix — compare to paper's Figure 5 as a sanity check
9. Experiment with extended features (gyroscope, barometer) to see if they improve accuracy

### Phase 3 — Inference
10. Expose a prediction endpoint: receive sensor batch → return predicted mode
11. Surface predicted mode on the trip summary screen
12. (Later) Export model to TFLite for on-device inference

---

## Data volume estimate

With the paper's acquisition rules for a typical 30-minute cycling trip:
- GPS: ~36 points (50m at ~15 km/h ≈ one every 12s)
- Accelerometer: ~200–400 points (varies by terrain)
- Extended sensors at 1Hz: ~1800 points per sensor

Upload size: under 500 KB per trip — well within reasonable sync budgets.
Battery impact is low because GPS and accelerometer are event-driven, not continuous.
