# Architecture

Geo Trails is an Android app built with Kotlin and Jetpack Compose. It follows clean architecture, using the vocabulary of hexagonal architecture (ports and adapters): the domain sits at the centre and knows nothing about Android, Room, Retrofit or the UI.

This document describes the target state. The codebase is being migrated towards it; see [Migration](#migration).

## Modules

There are four modules. Each one is a layer.

| Module | Role | Depends on |
|---|---|---|
| `domain` | The core: models, interactors, repository interfaces (ports) | nothing |
| `infrastructure` | Driven adapters: Room, Retrofit, DataStore, geo-sense, workers, repository implementations | `domain` |
| `presentation` | Driving adapter: Compose screens, ViewModels, navigation graphs, theme | `domain` |
| `app` | Composition root: `Application`, `MainActivity`, Koin wiring, navigation host | all three |

```
app ──► presentation ──► domain ◄── infrastructure
 └──────────────────────────────────────▲
```

- `domain` is a pure Kotlin (JVM) module, so Android imports there fail to compile.
- `presentation` and `infrastructure` never see each other. Only `app` knows both.
- Gradle enforces these rules. Konsist enforces the rules inside a module (see [Enforcement](#enforcement)).

We chose this over Google's layering, where the domain layer is optional and depends on the data layer. Here the dependency points inward: `infrastructure` implements interfaces that `domain` defines.

## Packages

The module is the layer. Below it, `domain` groups by role and the adapter layers group by feature:

```
com.ericafenyo.geotrails.domain.<role>
com.ericafenyo.geotrails.<infrastructure|presentation>.<feature>.<role>
```

The domain is the app's shared vocabulary. Models and repositories are used across features, so grouping them by feature would leave one-file packages and force an arbitrary owner. Screens and adapters belong to one feature each, so they group by feature. Feature names are the same in both adapter layers (`trail`, `tracking`, `user`, `settings`, `photo`, `auth`).

### domain

```
domain.model         Trail, TransportMode, Waypoint, Coordinate, User
domain.repository    TrailRepository, UserRepository, TripRepository, MobilityDetector (port for geo-sense)
domain.interactor    ObserveTrailsInteractor, SaveTrailInteractor, StartTrackingInteractor
domain.base          FlowInteractor, ParameterizedFlowInteractor
```

When `domain.interactor` passes about 20 files, split it by feature: `domain.interactor.trail`, `domain.interactor.tracking`.

### infrastructure

```
infrastructure.trail                 TrailRepositoryImpl (internal), trailInfrastructureModule
infrastructure.trail.local           TrailEntity, TrailDao
infrastructure.trail.remote          TrailDto, TrailService
infrastructure.trail.mapper          TrailMapper
infrastructure.tracking              geo-sense adapter
infrastructure.sync                  sync worker
infrastructure.shared.database       AppDatabase, type converters
infrastructure.shared.network        OkHttp, Retrofit, AccessTokenHttpInterceptor
infrastructure.shared.datastore      DataStore helpers
```

### presentation

```
presentation.trail.list         TrailsScreen, TrailsViewModel, TrailsUiState
presentation.trail.details      TrailDetailsScreen, TrailDetailsViewModel
presentation.trail.navigation   TrailNavigation (route constants, trailGraph())
presentation.shared.ui          theme, components, icons
```

### app

```
app.di           Koin setup: lists each layer's modules
app.navigation   NavigationHost
```

In the adapter layers, only move code into a `shared` package once two features need it.

## Models and mapping

Each adapter keeps its own types and maps at its edge. No adapter type enters `domain`.

| Type | Lives in | When |
|---|---|---|
| `Trail` | `domain.model` | Always. No framework annotations. |
| `TrailEntity` | `infrastructure.<feature>.local` | Always. Room annotations, matches the table. |
| `TrailDto` | `infrastructure.<feature>.remote` | Always. `@Serializable`, matches the API JSON. |
| `TrailUiModel` | `presentation.<feature>` | Only when the screen needs a different shape, such as formatted text. |

Mappers live in the layer that owns the outer type: entity and DTO mappers in `infrastructure`, UI mappers in `presentation`.

## Visibility and wiring

- Repository implementations, DAOs, entities and DTOs are `internal` to `infrastructure`.
- Each feature exposes a public Koin module that binds the port to its implementation:

  ```kotlin
  val trailInfrastructureModule = module {
    single<TrailRepository> { TrailRepositoryImpl(get(), get(), get()) }
  }
  ```

- `app` lists the modules in `startKoin`. It never names an implementation class.

## Presentation flow

- A ViewModel exposes one `StateFlow<UiState>` and calls interactors.
- Composables collect state with `collectAsState()` and send user actions back to the ViewModel. They hold no business logic.
- Interactors expose `Flow` for streams (`Observe…`) and `suspend` functions for one-shot work (`Get…`, `Save…`).

```
Composable ──action──► ViewModel ──► Interactor ──► Repository (port)
     ▲                     │                              ▲
     └── StateFlow<UiState>┘                 RepositoryImpl (infrastructure)
```

## Data

- Room is the single source of truth. The UI observes the database; the network refreshes it.
- Trip tracking comes from the geo-sense SDK, behind a port in `domain`. Elapsed time derives from the stored start time and pause events, so it survives process death.
- Pre-release, the database uses destructive migration. Add real migrations before the first public release.

## Logging and utilities

- `domain` does not log.
- `presentation` and `infrastructure` use Timber directly.
- Small utilities live in the layer that uses them. Code needed by more than one layer belongs in `domain` only if it is pure Kotlin.

## Enforcement

| Rule | Enforced by |
|---|---|
| Layer dependencies | Gradle module dependencies |
| No Android in `domain` | `domain` is a JVM module |
| Features in `presentation` do not import each other | Konsist test |
| `*RepositoryImpl`, DAOs, DTOs, entities are `internal` | Konsist test |
| Naming: `*Interactor`, `*ViewModel`, `*Entity`, `*Dao`, `*Dto` | Konsist test |

Konsist tests live in a `konsist-test` module and run with `./gradlew test`.

## Testing

| Level | Tools | Covers |
|---|---|---|
| Unit | JUnit 4, Coroutines Test, Truth | Interactors, ViewModels, mappers |
| Database | Room in-memory | DAOs, converters |
| Architecture | Konsist | The rules above |
| UI | Compose test, Espresso | Critical screens and flows |

Test `domain` most. It has no framework dependencies, so its tests run fast on the JVM.

## Adding a feature

1. Add the model to `domain.model`, the repository interface to `domain.repository` and the interactors to `domain.interactor`.
2. Add the entity, DAO, DTO, service, mappers and `RepositoryImpl` in `infrastructure.<feature>`, plus its Koin module.
3. Add screens, ViewModels and the navigation graph in `presentation.<feature>`.
4. Register the Koin modules and the graph in `app`.

## Migration

The codebase is moving to the structure above in five steps. Each step leaves `./gradlew build` passing.

| # | Step | Status |
|---|---|---|
| 1 | Move repository interfaces into `domain`; `data/*` depends on `domain` | Done |
| 2 | Move models into `domain`; `domain` is a pure Kotlin module | Done |
| 3 | Merge `data/*`, `database`, `network`, `core/datastore` and `core/serialization` into `infrastructure` | Merged. Entities, DTOs and mappers are still to do |
| 3b | Cut features off from `infrastructure` | Done. Only `app` depends on it |
| 4 | Merge `feature/*` and `core/ui` into `presentation` | Done |
| 5 | Rename packages to the scheme in [Packages](#packages) | Done |

The old tracker (service, receiver, state store, analysis pipeline) was removed. geo-sense replaces it.

Packages follow the scheme below. Three deliberate exceptions: `App` stays in `com.ericafenyo.geotrails` because the manifest and `applicationId` depend on it; `core/common` and `core/logger` keep their old packages; and `AppDatabase.DB_NAME` still holds the old string `com.ericafenyo.geotrails.database.AppDatabase`, because it is the on-device database file name and changing it would orphan existing data.

Open items:

- Entity, DTO and domain model separation inside `infrastructure`. The Room entities and Retrofit DTOs still share types with `domain` in places.
- Sensor storage (`SensorRepository`, the accelerometer and sensor tables). The removed collector was its only writer. Decide whether geo-sense replaces it.
- Features now share one module, so the compiler no longer stops one feature importing another. A Konsist test should enforce rule 2.
- Two interactor base families in `domain`: `domain.base` (most interactors) and `domain.base.legacy` (theme interactors, with a `Loading` state). Unify them and delete `legacy`.
- Konsist tests are not added yet.
