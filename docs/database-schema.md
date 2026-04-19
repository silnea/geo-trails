# Database Schema — Full Application Redesign

Covers both the Android app (Room / SQLite) and the server (MongoDB / Mongoose).
Includes existing collections, new sensor collection schemas, and future social/community collections.

---

## Android App — Room Database

Two databases exist today: `AppDatabase` (main app) and `TrackerDatabase` (tracking module).
The redesign consolidates into a single `AppDatabase` with a version migration.

### Existing tables (keep & evolve)

#### `users`
Replaces the current implicit user from auth. Needed for social features and multi-device.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | TEXT | PK | Server-assigned UUID |
| `email` | TEXT | NOT NULL | |
| `display_name` | TEXT | NOT NULL | |
| `avatar_url` | TEXT | NULLABLE | |
| `created_at` | INTEGER | NOT NULL | Epoch ms |

#### `settings`
Evolves from current `SettingsEntity`. Adds theme preference, units, notifications.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | TEXT | PK | |
| `gender` | TEXT | NOT NULL | Enum: MALE, FEMALE, UNSPECIFIED |
| `height` | REAL | NOT NULL | cm |
| `weight` | REAL | NOT NULL | kg |
| `quests` | TEXT | NOT NULL | JSON blob (CaloriesQuest + DistanceQuest) |
| `theme` | TEXT | NOT NULL | Enum: LIGHT, DARK, SYSTEM |
| `units` | TEXT | NOT NULL | Enum: METRIC, IMPERIAL |

---

### Trip & adventure tables

#### `trips`
The core entity. Replaces both `adventures` and `analyzed_data`. A trip is a recorded journey
from start to stop — raw sensor data attaches to it, and adventures are the processed result.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | TEXT | PK | UUID |
| `user_id` | TEXT | FK → users.id | |
| `title` | TEXT | NULLABLE | User can name it later |
| `transport_mode` | TEXT | NULLABLE | User label: still, walk, bike, car, bus, metro, train |
| `predicted_mode` | TEXT | NULLABLE | ML-predicted mode (after server inference) |
| `status` | TEXT | NOT NULL | Enum: RECORDING, COMPLETED, SYNCED, ANALYZED |
| `start_time` | INTEGER | NOT NULL | Epoch ms |
| `end_time` | INTEGER | NULLABLE | Null while recording |
| `distance` | REAL | NULLABLE | Meters, computed after analysis |
| `duration` | INTEGER | NULLABLE | Seconds |
| `speed` | REAL | NULLABLE | Average m/s |
| `calories` | INTEGER | NULLABLE | |
| `geometry` | TEXT | NULLABLE | Encoded polyline |
| `image_path` | TEXT | NULLABLE | Cover image URL |
| `synced_at` | INTEGER | NULLABLE | When sensor data was uploaded |

#### `photos`
Keep as-is, add trip_id FK.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | TEXT | PK | UUID |
| `trip_id` | TEXT | FK → trips.id, NULLABLE | |
| `caption` | TEXT | NOT NULL | |
| `hash` | TEXT | NOT NULL | |
| `latitude` | REAL | NOT NULL | |
| `longitude` | REAL | NOT NULL | |
| `timestamp` | INTEGER | NOT NULL | Epoch ms |

---

### Sensor data tables (new)

These store raw sensor readings during an active trip. Rows are written at high frequency
and bulk-uploaded to the server after the trip ends.

#### `gps_readings`
GPS points collected with event-driven rules (≥ 50m moved AND ≥ 10s elapsed).

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | INTEGER | PK, autoincrement | |
| `trip_id` | TEXT | FK → trips.id, NOT NULL, INDEX | |
| `timestamp` | INTEGER | NOT NULL | Epoch ms |
| `latitude` | REAL | NOT NULL | WGS 84 |
| `longitude` | REAL | NOT NULL | WGS 84 |
| `accuracy` | REAL | NOT NULL | Meters |
| `speed` | REAL | NOT NULL | m/s (from Location) |
| `speed_accuracy` | REAL | NULLABLE | m/s (API 26+) |
| `bearing` | REAL | NOT NULL | Degrees [0, 360) |
| `altitude` | REAL | NULLABLE | Meters |

Index: `(trip_id, timestamp)`

#### `accelerometer_readings`
Linear acceleration (gravity-removed). Event-driven: ≥ 1 m/s² change AND ≥ 1s elapsed.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | INTEGER | PK, autoincrement | |
| `trip_id` | TEXT | FK → trips.id, NOT NULL, INDEX | |
| `timestamp` | INTEGER | NOT NULL | Epoch ms |
| `x` | REAL | NOT NULL | m/s² |
| `y` | REAL | NOT NULL | m/s² |
| `z` | REAL | NOT NULL | m/s² |

Index: `(trip_id, timestamp)`

#### `sensor_readings`
All other sensors. Collected at ~1 Hz while trip is active. Generic schema to support
gyroscope, barometer, magnetometer, gravity, rotation vector.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | INTEGER | PK, autoincrement | |
| `trip_id` | TEXT | FK → trips.id, NOT NULL, INDEX | |
| `timestamp` | INTEGER | NOT NULL | Epoch ms |
| `sensor_type` | TEXT | NOT NULL | GYROSCOPE, PRESSURE, MAGNETIC_FIELD, GRAVITY, ROTATION_VECTOR |
| `value_x` | REAL | NULLABLE | First axis / scalar for barometer |
| `value_y` | REAL | NULLABLE | Second axis |
| `value_z` | REAL | NULLABLE | Third axis |
| `value_w` | REAL | NULLABLE | Fourth component (rotation vector quaternion) |

Index: `(trip_id, sensor_type, timestamp)`

---

### Sync / cache tables

#### `last_requests`
Keep as-is. Tracks when data was last fetched from server.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | INTEGER | PK, autoincrement | |
| `request` | TEXT | UNIQUE | Enum: ADVENTURES, SETTINGS, etc. |
| `timestamp` | INTEGER | NOT NULL | Epoch ms |

#### `sync_queue`
Tracks what needs to be uploaded. Replaces the implicit sync logic in SynchronizationWorker.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | INTEGER | PK, autoincrement | |
| `trip_id` | TEXT | FK → trips.id, NOT NULL | |
| `data_type` | TEXT | NOT NULL | GPS, ACCELEROMETER, SENSORS, METADATA |
| `status` | TEXT | NOT NULL | PENDING, UPLOADING, COMPLETED, FAILED |
| `created_at` | INTEGER | NOT NULL | Epoch ms |
| `completed_at` | INTEGER | NULLABLE | |
| `retry_count` | INTEGER | NOT NULL | Default 0 |

---

### Social / community tables (future — Strava-like features)

These are stored locally as a cache of server data. The server is the source of truth.

#### `followers`
Local cache of follow relationships.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | INTEGER | PK, autoincrement | |
| `user_id` | TEXT | NOT NULL, INDEX | The user being followed |
| `follower_id` | TEXT | NOT NULL, INDEX | The user who follows |
| `created_at` | INTEGER | NOT NULL | Epoch ms |

Unique constraint: `(user_id, follower_id)`

#### `feed_items`
Local cache of the activity feed.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | TEXT | PK | Server-assigned UUID |
| `user_id` | TEXT | NOT NULL, INDEX | Who performed the activity |
| `display_name` | TEXT | NOT NULL | Denormalized for fast rendering |
| `avatar_url` | TEXT | NULLABLE | |
| `trip_id` | TEXT | NULLABLE | FK → trips.id if it's a trip activity |
| `type` | TEXT | NOT NULL | TRIP_COMPLETED, ACHIEVEMENT, STREAK |
| `transport_mode` | TEXT | NULLABLE | |
| `distance` | REAL | NULLABLE | Meters |
| `duration` | INTEGER | NULLABLE | Seconds |
| `geometry` | TEXT | NULLABLE | Encoded polyline for map preview |
| `like_count` | INTEGER | NOT NULL | Default 0 |
| `comment_count` | INTEGER | NOT NULL | Default 0 |
| `liked_by_me` | INTEGER | NOT NULL | Boolean 0/1 |
| `created_at` | INTEGER | NOT NULL | Epoch ms |

#### `comments`
Local cache of comments on feed items.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | TEXT | PK | Server-assigned UUID |
| `feed_item_id` | TEXT | FK → feed_items.id, NOT NULL, INDEX | |
| `user_id` | TEXT | NOT NULL | |
| `display_name` | TEXT | NOT NULL | Denormalized |
| `avatar_url` | TEXT | NULLABLE | |
| `body` | TEXT | NOT NULL | |
| `created_at` | INTEGER | NOT NULL | Epoch ms |

#### `achievements`
Local cache of user achievements / badges.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | TEXT | PK | |
| `user_id` | TEXT | NOT NULL, INDEX | |
| `type` | TEXT | NOT NULL | FIRST_TRIP, DISTANCE_100K, STREAK_7, etc. |
| `title` | TEXT | NOT NULL | |
| `description` | TEXT | NOT NULL | |
| `icon_url` | TEXT | NULLABLE | |
| `unlocked_at` | INTEGER | NOT NULL | Epoch ms |

---

## Server — MongoDB (Mongoose)

The server is the source of truth for user data, social features, and ML training.
The app syncs to/from the server via the REST API. Backend: NestJS + Mongoose.

### Existing collections (already implemented)

These schemas already exist in `geo-trails-api`. Documented here for reference.

#### `users`

```js
{
  uuid:      String,    // unique, secondary identifier
  code:      String,    // unique, for lookup
  email:     String,    // unique, required
  username:  String,    // unique, sparse
  status:    String,    // enum: ACTIVE, SUSPENDED, DELETED (default: ACTIVE)
  activated: Boolean,   // default: false
  avatar:    String,    // URL
  createdAt: Date,      // auto (timestamps: true)
  updatedAt: Date,      // auto
}
```

#### `credentials`

```js
{
  password: String,     // bcrypt hash
  user:     ObjectId,   // ref → User, unique
  createdAt: Date,
  updatedAt: Date,
}
```

#### `refreshtokens`

```js
{
  value:           String,    // unique, required
  previousTokenId: ObjectId,  // optional, ref to previous token
  revokedAt:       Date,      // null if active
  userId:          ObjectId,  // ref → User
  createdAt:       Date,      // default: Date.now
}
```

#### `otps`

```js
{
  token:      String,
  email:      String,
  expiry:     Number,   // Unix timestamp
  isVerified: Boolean,
  requestId:  String,
  type:       String,   // enum: ACCOUNT_VERIFICATION, PASSWORD_RENEWALS
}
```

---

### Trips & sensor data (new collections)

#### `trips`
Replaces the current `Adventure` entity. Stores trip metadata and the user-provided transport mode label.

```js
{
  userId:               ObjectId,  // ref → User, required, indexed
  title:                String,
  transportMode:        String,    // user label: still, walk, bike, car, bus, metro, train
  predictedMode:        String,    // ML prediction
  predictionConfidence: Number,    // 0.0–1.0
  status:               String,    // enum: UPLOADED, PROCESSING, ANALYZED
  startTime:            Date,      // required
  endTime:              Date,
  distance:             Number,    // meters
  duration:             Number,    // seconds
  speed:                Number,    // average m/s
  calories:             Number,
  geometry: {                      // GeoJSON LineString
    type:        { type: String, default: "LineString" },
    coordinates: [[Number]],       // [[lon, lat], [lon, lat], ...]
  },
  imageUrl:             String,
  createdAt:            Date,      // auto
  updatedAt:            Date,      // auto
}
```

Indexes:
- `{ userId: 1, startTime: -1 }`
- `{ geometry: "2dsphere" }` — enables `$geoNear` and `$geoWithin` queries

#### `gps_readings` — time-series collection
Bulk-inserted from app upload. Created as a MongoDB time-series collection for efficient
storage and querying of timestamped sensor data.

```js
// Collection options:
// { timeseries: { timeField: "timestamp", metaField: "tripId", granularity: "seconds" } }

{
  tripId:        ObjectId,  // metaField — ref → Trip
  timestamp:     Date,      // timeField
  location: {               // GeoJSON Point
    type:        { type: String, default: "Point" },
    coordinates: [Number],  // [lon, lat]
  },
  accuracy:      Number,    // meters
  speed:         Number,    // m/s
  speedAccuracy: Number,    // m/s (nullable)
  bearing:       Number,    // degrees [0, 360)
  altitude:      Number,    // meters (nullable)
}
```

Indexes:
- `{ tripId: 1, timestamp: 1 }` — auto-created by time-series
- `{ location: "2dsphere" }` — for spatial queries on individual points

#### `accelerometer_readings` — time-series collection
Linear acceleration (gravity-removed). Bulk-inserted from app upload.

```js
// Collection options:
// { timeseries: { timeField: "timestamp", metaField: "tripId", granularity: "seconds" } }

{
  tripId:    ObjectId,  // metaField — ref → Trip
  timestamp: Date,      // timeField
  x:         Number,    // m/s²
  y:         Number,    // m/s²
  z:         Number,    // m/s²
}
```

#### `sensor_readings` — time-series collection
All other sensors (gyroscope, barometer, magnetometer, gravity, rotation vector).
Generic schema to handle varying sensor types.

```js
// Collection options:
// { timeseries: { timeField: "timestamp", metaField: "metadata", granularity: "seconds" } }

{
  metadata: {
    tripId:     ObjectId,  // ref → Trip
    sensorType: String,    // GYROSCOPE, PRESSURE, MAGNETIC_FIELD, GRAVITY, ROTATION_VECTOR
  },
  timestamp: Date,         // timeField
  x:         Number,       // first axis / scalar for barometer (nullable)
  y:         Number,       // second axis (nullable)
  z:         Number,       // third axis (nullable)
  w:         Number,       // fourth component for rotation vector quaternion (nullable)
}
```

Indexes:
- `{ "metadata.tripId": 1, "metadata.sensorType": 1, timestamp: 1 }` — auto-created by time-series

---

### ML training pipeline collections (new)

#### `training_features`
Pre-computed 40-feature vectors from the paper's pipeline (60s sliding window, 5 stats x 8 attributes).
One document per observation point after pre-processing.

```js
{
  tripId:          ObjectId,  // ref → Trip, indexed
  observationTime: Date,
  source:          String,    // GPS or ACCELEROMETER
  transportMode:   String,    // from trip label
  features: {                 // 40 features as named fields for queryability
    min_location_accuracy:         Number,
    max_location_accuracy:         Number,
    mean_location_accuracy:        Number,
    median_location_accuracy:      Number,
    std_location_accuracy:         Number,
    // ... (5 stats × 8 attributes = 40 total)
    // Alternatively: [Number] — 40-element array if unnamed is preferred
  },
  createdAt: Date,
}
```

Indexes:
- `{ transportMode: 1 }` — for balanced sampling during training
- `{ tripId: 1 }`

#### `models`
Tracks trained model versions.

```js
{
  version:             Number,   // unique, auto-incrementing
  algorithm:           String,   // RANDOM_FOREST, KNN, etc.
  parameters:          Object,   // hyperparameters used (e.g. { n_estimators: 200 })
  accuracy:            Number,   // overall accuracy
  confusionMatrix:     Object,   // per-class results
  featureImportances:  Object,   // Gini importances for RF (nullable)
  trainingTripsCount:  Number,
  trainingPointsCount: Number,
  artifactPath:        String,   // S3/GCS path to .joblib file
  isActive:            Boolean,  // default: false — currently serving predictions
  createdAt:           Date,
}
```

Indexes:
- `{ version: 1 }` unique
- `{ isActive: 1 }` — quick lookup for the serving model

#### `predictions`
Log of every prediction made, for monitoring and feedback loop.

```js
{
  tripId:        ObjectId,  // ref → Trip
  modelId:       ObjectId,  // ref → Model
  predictedMode: String,
  confidence:    Number,    // highest class probability
  probabilities: Object,    // per-class probabilities { walk: 0.92, bike: 0.05, ... }
  actualMode:    String,    // user correction if wrong (nullable)
  createdAt:     Date,
}
```

Indexes:
- `{ tripId: 1 }`
- `{ modelId: 1, createdAt: -1 }`

---

### Social / community collections (future — Strava-like features)

#### `follows`

```js
{
  followerId:  ObjectId,  // ref → User
  followingId: ObjectId,  // ref → User
  createdAt:   Date,
}
```

Indexes:
- `{ followerId: 1, followingId: 1 }` unique compound
- `{ followingId: 1 }` — "who follows me" queries

#### `likes`

```js
{
  userId: ObjectId,  // ref → User
  tripId: ObjectId,  // ref → Trip
  createdAt: Date,
}
```

Indexes:
- `{ userId: 1, tripId: 1 }` unique compound
- `{ tripId: 1 }` — count likes on a trip

#### `comments`

```js
{
  tripId:    ObjectId,  // ref → Trip, indexed
  userId:    ObjectId,  // ref → User
  body:      String,    // required
  createdAt: Date,
  updatedAt: Date,
}
```

Indexes:
- `{ tripId: 1, createdAt: 1 }`

#### `achievements`

```js
{
  userId:      ObjectId,  // ref → User, indexed
  type:        String,    // FIRST_TRIP, DISTANCE_100K, STREAK_7, etc.
  title:       String,
  description: String,
  iconUrl:     String,    // nullable
  unlockedAt:  Date,
}
```

Indexes:
- `{ userId: 1, type: 1 }` unique compound

#### `notifications`

```js
{
  userId:    ObjectId,  // ref → User
  type:      String,    // LIKE, COMMENT, FOLLOW, ACHIEVEMENT
  actorId:   ObjectId,  // ref → User (nullable) — who triggered it
  tripId:    ObjectId,  // ref → Trip (nullable)
  message:   String,
  read:      Boolean,   // default: false
  createdAt: Date,
}
```

Indexes:
- `{ userId: 1, read: 1, createdAt: -1 }` — unread-first feed query

---

### User settings (new — does not exist in backend yet)

#### `user_settings`

```js
{
  userId:               ObjectId,  // ref → User, unique
  gender:               String,    // enum: MALE, FEMALE, UNSPECIFIED (default: UNSPECIFIED)
  height:               Number,    // cm (default: 170)
  weight:               Number,    // kg (default: 70)
  quests:               Object,    // fitness goals { calories: { target, unit }, distance: { target, unit } }
  theme:                String,    // LIGHT, DARK, SYSTEM (default: SYSTEM)
  units:                String,    // METRIC, IMPERIAL (default: METRIC)
  notificationsEnabled: Boolean,   // default: true
  profileVisibility:    String,    // PUBLIC, FOLLOWERS, PRIVATE (default: PUBLIC)
  updatedAt:            Date,
}
```

Indexes:
- `{ userId: 1 }` unique

---

## Migration notes

### App side
- Current `AppDatabase` version 1 → version 2 with destructive migration (acceptable for a pre-release app)
- Drop `adventures` table, replace with `trips`
- Drop `TrackerDatabase` entirely — `records` and `analyzed_data` are replaced by `trips` + sensor reading tables
- Sensor reading tables will grow large — implement periodic cleanup of synced data older than 7 days

### Server side
- Use MongoDB **time-series collections** for `gps_readings`, `accelerometer_readings`, and `sensor_readings` — they compress temporal data automatically and optimize range queries on `timestamp`
- Use **2dsphere indexes** on GeoJSON fields (`trips.geometry`, `gps_readings.location`) for spatial queries like proximity search and geo-fencing
- Use **TTL indexes** on sensor reading collections if automatic expiry of raw data is desired (e.g., delete raw readings after model training)
- The `training_features` collection is populated by the Python pre-processing pipeline — rebuilt when new labeled trips arrive
- Existing `Adventure` entity should be migrated to the new `trips` schema — map `adventure.polyline` to `trip.geometry` (decode polyline → GeoJSON LineString coordinates)
