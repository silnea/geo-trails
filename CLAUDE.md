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
- `SENTRY_DSN` (optional)

## Architecture (snapshot — refactor in progress)

Full detail, rules and migration status: `docs/ARCHITECTURE.md`.

### Module Structure

Clean architecture with hexagonal vocabulary. Four layer modules plus `core/*` helpers:

```
app/              Composition root: App, MainActivity, NavigationHost, Koin wiring
domain/           Pure Kotlin. Models, interactors, repository interfaces (ports). Depends on nothing
infrastructure/   Adapters: Room, Retrofit, DataStore, repository implementations, workers. Depends on domain
feature/*         UI today (auth, dashboard, diary, explore, photo, profile, tracking, trails).
                  Target: merged into one `presentation` module. Depends on domain
core/
  common/         Shared utilities
  logger/         Timber abstraction
  ui/             Shared Composables, theme, icons, Store<S,A> interface
```

### Layer Dependencies

```
app ──► feature/* ──► domain ◄── infrastructure
```

- `domain` owns the models and the repository interfaces. `infrastructure` implements them.
- Features never depend on `infrastructure`. Only `app` sees both.
- Features should not depend on each other. Two exceptions remain: `profile → auth`, `tracking → photo`.
- Packages: `domain.<role>` (`model`, `repository`, `interactor`); adapters group by feature. The package rename is not done yet, so packages are still `com.ericafenyo.geotrails.*` and `repositories.*`.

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
- Tracking screen: `Store<UiState, Action>` dispatch pattern. The old tracker service was removed; geo-sense will replace it (start, pause, resume and stop are `TODO(geo-sense)` no-ops)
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
