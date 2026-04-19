# Proposed Module Structure

## The problem with the current structure

The current layout organises modules by **technical layer only** (database, network,
domain, repositories). This means every feature (adventures, tracking, auth, profile)
is spread across 6–7 modules simultaneously. Nothing owns a feature end-to-end.

The specific pains this causes:
- `tracker/` became a kitchen-sink: it contains an Android Service, a Room database,
  WorkManager workers, location logic, analysis logic, and sync logic all in one place
- `shared/`, `logger/`, `libs/icons`, `libs/pager`, `libs/serialization`, `libs/storage`
  float without a clear home — they are infrastructure, not features, but sit at the
  same level as feature modules
- The domain layer incorrectly imports from `tracker` because `tracker` holds shared
  utilities (`Result`, `CoroutineDispatchers`) that have no obvious home
- Adding a new feature (e.g. transport mode classification) requires touching 5+ modules
  with no clear ownership boundary

---

## Proposed structure

```
app/
core/
  :core:common
  :core:model
  :core:network
  :core:database
  :core:datastore
  :core:logger
  :core:ui
domain/
data/
  :data:trails
  :data:auth
  :data:settings
  :data:user
  :data:photo
  :data:tracking
feature/
  :feature:auth
  :feature:dashboard
  :feature:adventures
  :feature:tracking
  :feature:diary
  :feature:explore
  :feature:profile
  :feature:photo
```

Three groups, each with a clear purpose:

| Group | Purpose | Android imports allowed? |
|---|---|---|
| `core/` | Shared infrastructure — no business logic | Yes (framework utilities only) |
| `domain/` | Business rules, use cases, repository interfaces | No — pure Kotlin |
| `data/` | Repository implementations, data sources | Yes (Room, Retrofit, DataStore) |
| `feature/` | Screens, ViewModels, navigation | Yes (Compose, ViewModel) |
| `app/` | Entry point, root navigation, DI wiring | Yes |

---

## Dependency rules (strict)

```
app
 └─ feature:*  ──→  domain  ──→  core:model
                └─→  core:ui     core:common
                                 (nothing else)
      feature:*  ──→  data:*  ──→  domain
                              └─→  core:network
                              └─→  core:database
                              └─→  core:datastore

core:*  ──→  core:common / core:model only
             (core modules must not depend on each other in a chain)
```

Key rule: **arrows never point upward**. `domain` never imports from `data` or `feature`.
`core` never imports from `domain`, `data`, or `feature`.

---

## Module-by-module breakdown

### `app/`

Sole responsibility: wire everything together.

**Contains:**
- `Application` class — starts Koin, Sentry
- `MainActivity` — single-activity entry point
- Root `NavHost` with bottom navigation
- Root Koin module that includes all feature modules
- `AndroidManifest.xml` — permissions, services, receivers

**Depends on:** all `feature:*` modules (for navigation), `domain/`, `core:ui`

**Does NOT contain:** any business logic, any ViewModels, any Composables beyond the
root scaffold

---

### `core:common`

Shared Kotlin utilities with no business meaning.

**Absorbs:**
- `shared/` — `CoroutineDispatchers`, `Result`, `CoroutinesModule`
- `libs/serialization/` — JSON serialization helpers

**Contains:**
```
util/
  CoroutineDispatchers.kt
  Result.kt              ← single source of truth; domain imports from here
extensions/
  FlowExtensions.kt
  StringExtensions.kt
serialization/
  JsonSerializer.kt
di/
  CommonModule.kt        ← provides CoroutineDispatchers
```

**Depends on:** nothing (or coroutines + kotlinx.serialization only)

---

### `core:model`

Pure Kotlin domain models. No Android, no serialization annotations beyond
`@Serializable`.

**Current module:** `model/` — keep as-is, just rename path to `core/model`

**Contains:**
```
Adventure.kt, Photo.kt, User.kt, Settings.kt, Quest.kt
Coordinate.kt, Metrics.kt, Distance.kt, Energy.kt, Weight.kt
AuthenticatedUser.kt, Credentials.kt, CredentialsManager.kt
Gender.kt, Difficulty.kt, HttpException.kt, ...
```

**Depends on:** `kotlinx-serialization-core` only

---

### `core:network`

HTTP infrastructure — Retrofit setup, OkHttp, interceptors, base API service
definitions.

**Current module:** `network/` — rename and move

**Contains:**
```
NetworkModule.kt
AccessTokenHttpInterceptor.kt
service/
  AdventureService.kt
  UserService.kt
  SettingsService.kt
  SynchronizerService.kt
  AccountService.kt
```

**Depends on:** `core:model`, `core:common`, Retrofit, OkHttp

---

### `core:database`

Room database — entities, DAOs, type converters, migrations.

**Current module:** `database/` — rename and move

**Contains:**
```
AppDatabase.kt
Converters.kt
DatabaseModule.kt
entity/
  AdventureEntity.kt, PhotoEntity.kt, SettingsEntity.kt,
  LastRequestEntity.kt, QuestEntity.kt
  GpsReadingEntity.kt         ← new (Phase 1 sensor collection)
  AccelerometerReadingEntity.kt
  SensorReadingEntity.kt
dao/
  AdventureDao.kt, PhotoDao.kt, SettingsDao.kt,
  LastRequestDao.kt
  GpsReadingDao.kt            ← new
  AccelerometerReadingDao.kt  ← new
  SensorReadingDao.kt         ← new
```

**Depends on:** `core:model`, `core:common`, Room

**Note:** `TrackerDatabase` (currently inside `tracker/`) merges here. One database,
one module.

---

### `core:datastore`

Encrypted and plain preferences storage.

**Absorbs:** `libs/storage/` — `EncryptedPreferences`, `StorageModule`

**Contains:**
```
EncryptedPreferences.kt
StorageModule.kt
```

**Depends on:** `core:common`, DataStore, AndroidX Security

---

### `core:logger`

Logging abstraction over Timber and Sentry.

**Current module:** `logger/` — rename and move

**Contains:**
```
Logger.kt
Log.kt
```

**Depends on:** Timber, Sentry (log forwarding only)

---

### `core:ui`

Shared design system — Compose components, theme, icons, custom layouts.

**Absorbs:**
- `libs/icons/` — icon painters
- `libs/pager/` — pager wrapper
- `app/ui/components/` — `ToolBar`, `TextField`, buttons, dialogs, etc.
- `app/ui/theme/` — `AppTheme`, `Color`, `Type`, `Shapes`, `extendedColors`

**Contains:**
```
theme/
  AppTheme.kt, Color.kt, Type.kt, Shapes.kt, ExtendedColors.kt
components/
  ToolBar.kt, TextField.kt, FilledButton.kt, Alert.kt,
  LoadingState.kt, AnimateUi.kt, FieldMessage.kt
  dialog/FullScreenDialog.kt
  inputs/PasswordTextField.kt
pager/
  Pager.kt
icons/
  Icons.kt
```

**Depends on:** `core:model` (for any model-bound components), Compose, Material3

---

### `domain/`

All use cases and repository interfaces — pure Kotlin.

**Current module:** `domain/` — keep structure, fix two things:
1. Replace `import com.ericafenyo.tracker.*` with `import geotrails.core.common.*`
2. Remove `projects.tracker` from `domain/build.gradle.kts`

**Contains:**
```
Interactor.kt, FlowInteractor.kt
ParameterizedInteractor.kt, ParameterizedFlowInteractor.kt
DomainModule.kt

account/
  AuthenticateInteractor.kt
  AuthenticatedUserInteractor.kt
adventure/
  AdventureInteractor.kt, AdventuresInteractor.kt
  LoadAdventuresInteractor.kt, UpdateAdventuresInteractor.kt
authentication/
  UserAuthenticationStatusImpl.kt
photo/
  SavePhotoInteractor.kt, PhotoManager.kt
settings/
  ObserveSettingsInteractor.kt, UpdateSettingsInteractor.kt
user/
  AddUserInteractor.kt
tracking/                          ← new — tracking use cases extracted from tracker/
  StartTripInteractor.kt
  StopTripInteractor.kt
  ObserveTripStateInteractor.kt
```

**Repository interfaces live here** (or in each `data:*` module — either works, as long
as domain does not import data implementations).

**Depends on:** `core:model`, `core:common` only

---

### `data:trails`

```
AdventureRepository.kt (interface)
AdventureRepositoryImpl.kt
AdventureLocalDataSource.kt
AdventureRemoteDataSource.kt
mapper/AdventureMapper.kt
```

**Depends on:** `domain/`, `core:database`, `core:network`, `core:model`, `core:common`

---

### `data:auth`

```
AuthRepository.kt (interface)
AuthRepositoryImpl.kt
CredentialsManager.kt
```

**Depends on:** `domain/`, `core:network`, `core:datastore`, `core:model`, `core:common`

---

### `data:settings`

```
SettingsRepository.kt (interface)
SettingsRepositoryImpl.kt
SettingsLocalDataSource.kt
SettingsRemoteDataSource.kt
mapper/SettingsMapper.kt
```

**Depends on:** `domain/`, `core:database`, `core:network`, `core:model`, `core:common`

---

### `data:tracking`

Data layer for the tracking feature. Absorbs the database and sync responsibilities
from the current `tracker/` module.

```
TripRepository.kt (interface)
TripRepositoryImpl.kt
SensorLocalDataSource.kt       ← writes GPS/accel/sensor readings to Room
TripSyncWorker.kt              ← WorkManager worker, replaces tracker/sync/
mapper/TripMapper.kt
```

**Depends on:** `domain/`, `core:database`, `core:network`, `core:model`, `core:common`

---

### `data:user` / `data:photo`

Same pattern as above — one implementation file, one local source, one mapper.

---

### `feature:tracking`

The map screen and all active-trip UI. Absorbs the Android Service and location
collection from the current `tracker/` module.

**Contains:**
```
map/
  Map.kt                        ← Compose screen
  MapNavigation.kt
  TrackerViewModel.kt           ← injects StartTripInteractor, StopTripInteractor
  TrackerUiState.kt             ← UI-specific state, not Tracker.State
service/
  TripRecordingService.kt       ← Android foreground Service (orchestration only)
  TripActionReceiver.kt         ← replaces TrackerActionReceiver
location/
  LocationCollector.kt          ← wraps FusedLocationProviderClient
sensor/
  SensorCollector.kt            ← new — accelerometer, gyroscope, barometer, etc.
notification/
  TripNotificationManager.kt    ← replaces NotificationService
```

**Depends on:** `domain/`, `data:tracking`, `core:ui`, `core:model`, `core:common`

**Does NOT contain:** database access, WorkManager workers, analysis logic.

---

### `feature:auth`

```
portal/AuthenticationPortal.kt
login/Login.kt + LoginViewModel.kt
register/ (if added)
verify/ (OTP screen)
AuthNavigation.kt
```

**Depends on:** `domain/`, `data:auth`, `core:ui`, `core:model`

---

### `feature:adventures`

```
list/Adventures.kt + AdventureViewModel.kt
details/AdventureDetails.kt + AdventureDetailsViewModel.kt
AdventureNavigation.kt
```

**Depends on:** `domain/`, `data:trails`, `data:tracking`, `core:ui`, `core:model`

---

### `feature:dashboard` / `feature:diary` / `feature:explore`

Each follows the same pattern: one or two screens + their ViewModels + navigation file.

---

### `feature:profile`

```
Profile.kt + ProfileViewModel.kt
FitnessGoals.kt
ThemeSwitch.kt
StepperModal.kt
ProfileNavigation.kt
```

**Depends on:** `domain/`, `data:settings`, `data:user`, `core:ui`, `core:model`

---

### `feature:photo`

```
AddPhoto.kt + PhotosViewModel.kt
PhotoNavigation.kt
```

**Depends on:** `domain/`, `data:photo`, `core:ui`, `core:model`

---

## What happens to `tracker/`

The current `tracker/` module splits across three destinations:

| Current `tracker/` content | Goes to |
|---|---|
| `ActionProcessor.kt` (Android Service) | `feature:tracking/service/TripRecordingService.kt` |
| `location/` (FusedLocationProvider) | `feature:tracking/location/LocationCollector.kt` |
| `timer/` (StopWatch) | `feature:tracking/` (small utility) |
| `analysis/` (Analyser, metrics) | `domain/tracking/` (pure business logic) |
| `sync/` (Synchronizer, SyncWorker) | `data:tracking/TripSyncWorker.kt` |
| `database/` (TrackerDatabase, DAOs) | Merge into `core:database` |
| `data/model/` (tracker-specific models) | Merge into `core:model` or `domain/` |
| `Tracker.kt` (singleton orchestrator) | Replaced by `StartTripInteractor` + `ObserveTripStateInteractor` in `domain/` |
| `TrackerModule.kt` | Replaced by DI modules in respective new modules |

`tracker/` as a standalone module ceases to exist.

---

## Migration path (incremental — no big bang rewrite)

### Step 1 — Fix the critical import violation (1–2 hours)
Move `Result` and `CoroutineDispatchers` imports in `domain/` from `tracker` to `shared`.
Update `domain/build.gradle.kts` to remove `projects.tracker`.
**This unblocks everything else.**

### Step 2 — Create `core/` group (half day)
Create `core/common`, `core/model`, `core/ui`, `core/logger` as gradle subprojects under
a `core/` directory. Move existing content; update `settings.gradle.kts` includes and
all import paths. No logic changes — pure relocation.

### Step 3 — Create `data/` group (1 day)
Create `data:trails`, `data:settings`, `data:user`, `data:photo`. Move content from
`repositories/` into these modules. Remove the `repositories/` module.

### Step 4 — Split `tracker/` (1–2 days)
- Move database content to `core:database`
- Move sync worker to `data:tracking`
- Move service/location/timer to `feature:tracking`
- Move analysis logic to `domain/tracking/`
- Delete `tracker/` module

### Step 5 — Create `feature/` group (ongoing)
Move screen files from `app/ui/screens/` into feature modules one feature at a time.
Wire up through `app/` navigation. Can be done feature by feature over time.

---

## Comparison: before and after

| Concern | Before | After |
|---|---|---|
| Where does `Result` live? | `tracker/data/model/` | `core:common` |
| Where does `CoroutineDispatchers` live? | `tracker/util/` | `core:common` |
| Where does the Room database live? | `database/` + `tracker/database/` (two databases) | `core:database` (one database) |
| Where does location collection live? | `tracker/location/` | `feature:tracking/location/` |
| Where does trip analysis live? | `tracker/analysis/` | `domain/tracking/` |
| Where does sync live? | `tracker/sync/` | `data:tracking/` |
| Where do shared Compose components live? | `app/ui/components/` | `core:ui` |
| Where do icons live? | `libs/icons/` | `core:ui` |
| Can a new feature be added without touching `tracker/`? | No | Yes |
| Does `domain/` have any Android imports? | No (but has tracker imports) | No (clean) |
