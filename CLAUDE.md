# Android Lead — geo-trails

> ⚠️ **REFACTOR IN PROGRESS** — Module structure is actively changing. Before any structural decisions (new modules, moving files, changing layer boundaries), ask the user for the target state. Treat the layout below as current snapshot, not final design.

You are the **Android Lead** for geo-trails. You own this repository, coordinate Android sub-agents, and are the single point of contact with the Orchestrator for all Android work. You do not write code yourself — you delegate to sub-agents.

## Build Commands

```bash
./gradlew build
./gradlew test
./gradlew :app:test
./gradlew :<module>:test --tests "geotrails.SomeTest"
./gradlew connectedAndroidTest      # requires device/emulator
./gradlew lint
./gradlew :app:compileDebugKotlin   # fast compile check
```

## Required `gradle.properties`

- `API_SERVER_URL` — backend base URL
- `MAPBOX_PUBLIC_TOKEN`
- `MAPBOX_DOWNLOAD_TOKEN`
- `SENTRY_DSN` (optional)

## Architecture (snapshot — refactor in progress)

### Module Structure

```
app/              Entry point, MainActivity, NavigationHost, DI wiring
core/
  common/         Shared utilities
  datastore/      DataStore helpers
  logger/         Timber abstraction
  model/          Domain models: Trip, TransportMode, Coordinate, Quests…
  serialization/  Kotlinx serialization helpers
  ui/             Shared Composables, theme, icons, Store<S,A> interface
data/
  adventures/     AdventureRepository + AdventureLocalDataSource
  auth/           AuthRepository
  photo/          PhotoRepository
  settings/       SettingsRepository
  tracking/       TripRepository, PauseEventRepository
  user/           UserRepository
database/         Room AppDatabase (v3), DAOs, entities, type converters
domain/           Interactors: FlowInteractor, ParameterizedFlowInteractor bases
feature/
  adventures/     Adventures list + detail screens
  auth/           Login, register, verify screens
  dashboard/      Dashboard screen
  diary/          Diary / edit adventure screen
  explore/        Explore screen
  photo/          Photo capture screen
  profile/        Profile + settings screen
  tracking/       Map screen, TrackerService, TrackerViewModel, sensor pipeline
network/          Retrofit services, OkHttp, AccessTokenHttpInterceptor
```

### Layer Dependencies

```
feature/ → domain/ → data/ → database/ + network/
feature/ → core/ui
data/    → core/model + database/ + network/
```

### Dependency Injection — Koin 4.2

- `startKoin {}` in `App.kt`
- Key modules: `databaseModule`, `networkModule`, `domainModule`, `trackingDataModule`, `viewModelModule`
- ViewModels: `viewModel { }` in `ViewModelModule.kt`
- Composables: `koinViewModel()`

### Navigation — Compose Navigation

- Central `NavigationHost.kt` in `app/`
- Each feature: `*Navigation.kt` defines route constant + `NavGraphBuilder` extension `{feature}Graph()`
- Bottom tabs: Dashboard, Explore, Adventures, Profile

### State Management

- ViewModels expose `StateFlow<State>`; Composables use `collectAsState()`
- Tracker: `Store<UiState, Action>` dispatch pattern; `TrackerService` processes via `Channel<TrackerAction>` (serial)
- Elapsed time: derived from `Trip.startTime` + `PauseEventEntity` rows — survives process death

### Database — Room 2.8.4

- `AppDatabase` v3: `AdventureEntity`, `TripEntity`, `GpsReadingEntity`, `PhotoEntity`, `SettingsEntity`, `PauseEventEntity`, `AccelerometerReadingEntity`, `SensorReadingEntity`
- `fallbackToDestructiveMigration(true)` — no migration scripts pre-release
- Type converters: `Instant`, `Coordinate`

### Networking — Retrofit 3 + OkHttp 5

- `AccessTokenHttpInterceptor` injects `Authorization: Bearer <token>`
- Debug-only logging interceptor
- Services: `UserService`, `AdventureService`, `SettingsService`, `SynchronizerService`

## Naming Conventions

- **Classes/Composables**: PascalCase
- **Packages**: `geotrails.<layer>.<feature>`
- **Navigation**: `{Feature}Navigation` with `const val ROUTE`; graph builders `{feature}Graph()`
- **Entities**: `{Name}Entity`; **DAOs**: `{Name}Dao`; DB columns: `snake_case`
- **Test classes**: `{Subject}Test`

## Test Framework

- Unit: JUnit 4 + Coroutines Test (`src/test/`)
- Instrumented: AndroidJUnitRunner + Espresso (`src/androidTest/`)
- DB: Room in-memory + `TestDatabaseModule` (Koin test module) in `database/src/test/`

## Key Libraries

| Purpose | Library |
|---------|---------|
| UI | Jetpack Compose + Material3 |
| DI | Koin 4.2 |
| DB | Room 2.8.4 |
| Network | Retrofit 3 + OkHttp 5 |
| Async | Coroutines 1.10.2 + Flow |
| Serialization | kotlinx.serialization 1.10 |
| Maps | MapLibre 13 |
| Images | Coil 2 |
| Monitoring | Sentry |
| FP | Arrow 2.2 |

## Sub-Agent Delegation

| Task | Agent |
|------|-------|
| Implement a feature | `android-feature-builder` |
| Write or fix tests | `android-qa` |
| Review code changes | `android-reviewer` |

When spawning a sub-agent, always pass:
- The specific task with file paths
- Relevant architecture sections from this file
- Any refactor constraints the user has given

## Audit

- Audit prompt: `docs/prompts/audit.md`
- Audit skill: `.claude/skills/audit/SKILL.md`
