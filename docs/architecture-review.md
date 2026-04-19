# Architecture Review — Clean Architecture Assessment

Overall score: **7/10**

The project has a solid clean architecture foundation with clear module boundaries and good
dependency direction in most areas. The issues documented below are concrete violations that
can be fixed incrementally without a full rewrite.

---

## Module dependency map

```
Expected (clean):
  UI (app) → Domain → Repositories → Database / Network

Actual (with violations):
  UI (app) ──────────────────────────────────────────→ Database / Network / Tracker
     ↓
  Domain ──→ Repositories
     ↓
  Tracker  ←─ (domain incorrectly imports from here)
```

| Module | Should depend on | Actually depends on | Status |
|---|---|---|---|
| `domain` | `model`, `shared` | `model`, `shared`, **`tracker`** | ❌ Violation |
| `repositories` | `database`, `model`, `network`, `shared` | Same | ✅ OK |
| `tracker` | `model`, `shared`, `database` | `model`, `shared`, `database`, `network`, `logger`, `storage`, `serialization` | ⚠️ Overloaded |
| `database` | `model` | `model`, Room | ✅ OK |
| `model` | — | Serialization only | ✅ OK |
| `shared` | — | `androidx.core`, Coroutines | ✅ OK |
| `app` | All modules | All modules | ✅ Expected |

---

## Layer-by-layer analysis

### Domain layer — `domain/`

**Verdict: NEEDS FIXES**

The base interactor classes and several interactor implementations import types from the
`tracker` module. Domain must not depend on any feature module — it is supposed to be the
innermost layer with zero dependencies on outer rings.

#### Violation 1 — `Result` type imported from `tracker`

All four base interactor files import `Result` from `tracker` instead of `shared`:

```kotlin
// WRONG — in domain base classes
import com.ericafenyo.tracker.data.model.Result
```

Affected files:
- `domain/src/main/java/.../domain/Interactor.kt`
- `domain/src/main/java/.../domain/FlowInteractor.kt`
- `domain/src/main/java/.../domain/ParameterizedInteractor.kt`
- `domain/src/main/java/.../domain/ParameterizedFlowInteractor.kt`

`Result` is already present in `shared/` — the domain module just needs to import it from
the right place.

#### Violation 2 — `CoroutineDispatchers` imported from `tracker`

Several interactors import the coroutine dispatchers wrapper from `tracker` rather than
from `shared`:

```kotlin
// WRONG — in domain interactors
import com.ericafenyo.tracker.util.CoroutineDispatchers
```

Affected files:
- `domain/src/main/java/.../domain/account/AuthenticateInteractor.kt`
- `domain/src/main/java/.../domain/account/AuthenticatedUserInteractor.kt`
- `domain/src/main/java/.../domain/user/AddUserInteractor.kt`

`CoroutineDispatchers` belongs in `shared/` and the class is already there
(`shared/src/main/java/com/ericafenyo/tracker/util/CoroutineDispatchers.kt`). The only
issue is domain reaching into `tracker` instead of `shared`.

#### What's good in the domain layer

- No Android framework imports (`android.*`) — domain is pure Kotlin ✅
- Repository interfaces are injected, not implementations ✅
- Base interactor pattern (`FlowInteractor`, `ParameterizedInteractor`, etc.) is well-structured ✅
- Proper use of `Flow<Result<T>>` for reactive data ✅
- Error handling via sealed `Result` type ✅

---

### Repository layer — `repositories/`

**Verdict: ACCEPTABLE**

Dependency direction is correct (repositories depend on `database` and `network`, not on
`domain`). A few implementation details need tightening.

#### Issue 1 — Database entities leaking into repository layer

Mapper files and data source implementations import Room entities directly, creating tight
coupling between the repository layer and the database schema:

```kotlin
// In SettingsMapper.kt
import geotrails.database.entity.SettingsEntity
```

Affected files:
- `repositories/src/main/java/.../repositories/settings/SettingsMapper.kt`
- `repositories/src/main/java/.../repositories/photo/internal/PhotoRepositoryImpl.kt`
- `repositories/src/main/java/.../repositories/photo/PhotoLocalDataSource.kt`

Entity types should stay internal to the database layer. Mappers that convert between
entities and domain models should live inside the database module or at the very least be
`internal` to the repository implementation package.

#### Issue 2 — Offline-first caching not implemented

`AdventureRepositoryImpl` has the local data source call commented out. The infrastructure
(local source, database, DAO) is all there but the cache layer is not active:

```kotlin
// repositories/src/main/java/.../repositories/adventure/internal/AdventureRepositoryImpl.kt
override fun adventures(): Flow<List<Adventure>> {
    return flow { emit(service.getAdventures()) }
    // return localSource.adventures()  ← commented out, never used
}
```

The correct offline-first pattern would be:
1. Emit from local source immediately
2. Fetch from network in the background
3. Write network result to local source
4. Local source emits the updated data reactively

#### Issue 3 — Inconsistent repository implementation style

Some repositories use companion object factories, others use plain class implementations.
The pattern should be standardised across all repositories.

#### What's good in the repository layer

- Repository interfaces clearly define contracts ✅
- Local and remote data sources are separated ✅
- No domain imports (correct unidirectional dependency) ✅
- Proper use of Flow for reactive streams ✅

---

### Tracker module — `tracker/`

**Verdict: OVERLOADED — needs responsibility split**

The tracker module currently bundles too many concerns into one module. A feature module
should not simultaneously contain an Android `Service`, WorkManager workers, a Room
database, location update logic, analysis logic, and sync logic.

#### Issue 1 — Business logic mixed into Android Service

`ActionProcessor` extends `android.app.Service`, meaning the core tracking state machine
is wired directly to the Android lifecycle. Business logic (start tracking, stop tracking,
compute state transitions) should live in domain use cases that the Service delegates to.

```kotlin
// tracker/src/main/java/.../tracker/ActionProcessor.kt
class ActionProcessor : Service() {  // business logic inside an Android component
    ...
}
```

#### Issue 2 — `runBlocking` on state access

`Tracker.kt` uses `runBlocking` to read state synchronously. This is a known anti-pattern:
it can block the calling thread (including the main thread) and defeats the purpose of
coroutines:

```kotlin
// tracker/src/main/java/.../tracker/Tracker.kt
fun getState(): State = runBlocking { state.first() }  // blocks the calling thread
```

Should be replaced with a `StateFlow<State>` exposed as a property, letting callers
collect it appropriately.

#### Issue 3 — Singleton with manual initialization

`Tracker` uses a manual singleton (`getInstance()`) instead of being provided through
the DI graph. This makes it harder to test and creates hidden global state.

```kotlin
// tracker/src/main/java/.../tracker/Tracker.kt
companion object {
    fun getInstance(): Tracker { ... }
}
```

#### Issue 4 — Too many module dependencies

`tracker/build.gradle.kts` depends on `network`, `storage`, `serialization`, `logger`,
`database`, `model`, and `shared`. A feature module should depend on repositories or
use cases — not on data layer modules directly.

#### What's good in the tracker module

- Room database for local storage is correctly used ✅
- WorkManager integration for background sync is appropriate ✅
- Some internal separation of concerns (analysis, sync, location) ✅

---

### Database layer — `database/`

**Verdict: GOOD**

Clean Room database setup. Entities, DAOs, and type converters are properly scoped and
there are no layer violations.

#### Minor issue — Manual singleton in AppDatabase

`AppDatabase` has a manually managed singleton companion object alongside the Koin module.
The singleton logic should be entirely handled by Koin's `single { }` binding to avoid
two sources of truth for the instance.

#### What's good

- Correct entity design ✅
- Type converters for `Instant` and `Coordinate` ✅
- No imports from domain or repositories ✅
- DAOs injected via `DatabaseModule` ✅

---

### Model layer — `model/`

**Verdict: EXCELLENT**

Pure Kotlin data structures with no Android imports and minimal dependencies (serialization
only). This is the layer that all others depend on and it is correctly kept clean.

---

### Shared module — `shared/`

**Verdict: GOOD**

Contains utilities used across layers (`CoroutineDispatchers`, `Result`,
`CoroutinesModule`). One naming issue: the package namespace is
`com.ericafenyo.tracker.*` but the module is called `shared`. The package name suggests
these belong in `tracker`, which is why `domain` imports them from `tracker` instead of
here. Renaming the package to `geotrails.*` would make the intent clear.

---

### Presentation layer — `app/`

**Verdict: ACCEPTABLE with fixes needed**

ViewModels follow the StateFlow + Store pattern correctly in most cases, but two specific
issues stand out.

#### Issue 1 — `TrackerViewModel` uses singleton instead of DI

```kotlin
// app/src/main/java/.../ui/screens/map/TrackerViewModel.kt
private val tracker: Tracker = Tracker.getInstance()  // bypasses Koin
```

Should be constructor-injected via Koin (`@Inject` or `get()` in a Koin module).

#### Issue 2 — UI state exposes internal tracker type

```kotlin
// TrackerViewModel.kt
data class Success(val trackerState: Tracker.State)
```

The UI state should be a UI-specific data class. Exposing `Tracker.State` directly
couples the Compose screen to the tracker module's internal types.

#### Issue 3 — `DashboardViewModel` not wired to domain

`DashboardViewModel` currently emits hardcoded test data instead of calling interactors.
The domain layer has `AdventuresInteractor` ready to use.

---

## Prioritised fix list

### Priority 1 — Critical (breaks architectural contract)

**Fix domain → tracker import violation**

Move `Result` and `CoroutineDispatchers` imports in all domain files from
`com.ericafenyo.tracker.*` to `com.ericafenyo.tracker.util.*` (shared module), then
remove `tracker` from `domain/build.gradle.kts` dependencies.

Files to change:
- `domain/src/main/java/.../domain/Interactor.kt`
- `domain/src/main/java/.../domain/FlowInteractor.kt`
- `domain/src/main/java/.../domain/ParameterizedInteractor.kt`
- `domain/src/main/java/.../domain/ParameterizedFlowInteractor.kt`
- `domain/src/main/java/.../domain/account/AuthenticateInteractor.kt`
- `domain/src/main/java/.../domain/account/AuthenticatedUserInteractor.kt`
- `domain/src/main/java/.../domain/user/AddUserInteractor.kt`
- `domain/build.gradle.kts` — remove `projects.tracker` dependency

---

### Priority 2 — High (DI and coupling)

**Inject `Tracker` in `TrackerViewModel`**

Register `Tracker` as a Koin `single {}` in `TrackerModule.kt` and inject it into the
ViewModel via the constructor. Remove the `getInstance()` call.

**Map tracker state to UI state**

Replace `data class Success(val trackerState: Tracker.State)` with a dedicated
`TrackerUiState` that contains only the fields the Compose screen actually needs
(e.g. `isTracking`, `distanceMeters`, `elapsedSeconds`).

---

### Priority 3 — Medium (reliability and correctness)

**Replace `runBlocking` in `Tracker.kt`**

Expose `val state: StateFlow<State>` as a public property. Callers collect it with
`collectAsStateWithLifecycle()` or `stateIn()`.

**Implement offline-first in `AdventureRepositoryImpl`**

Wire up the local data source: emit from Room first, then sync from network in the
background and update Room. Room's Flow will re-emit automatically.

**Rename shared package**

Rename `com.ericafenyo.tracker.*` package in `shared/` to
`geotrails.shared.*` so the location of shared utilities is unambiguous.

---

### Priority 4 — Low (code quality)

**Standardise repository implementation style**

Pick one pattern (class implementation preferred) and apply it consistently across all
repositories.

**Hide entity mappers**

Move entity-to-model mappers into the database module or mark them `internal` to the
repository implementation package to prevent entity types from leaking across layers.

**Connect `DashboardViewModel` to domain**

Replace hardcoded data with a call to `AdventuresInteractor` and render real data.

**Remove manual singleton from `AppDatabase`**

Let Koin's `single { }` binding own the lifecycle of the database instance.

---

## What to keep as-is

- Base interactor pattern (`FlowInteractor`, `ParameterizedInteractor`) — solid abstraction
- Repository interface contracts — cleanly defined
- `StateFlow` + Store pattern in ViewModels — correct approach
- `model` module as pure Kotlin — keep it dependency-free
- WorkManager for background sync in `tracker` — right tool for the job
- Room DAO and type converter design — clean and correct
