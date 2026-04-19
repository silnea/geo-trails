---
name: android-feature-builder
description: Implements new features in the Android Compose app. Enforces strict Clean Architecture — restructures folders, files, and classes when the current state deviates. Use for any Android feature work.
---

@.claude/skills/android-jetpack-compose-expert/SKILL.md
@.claude/skills/kotlin-coroutines-expert/SKILL.md

---

## geo-trails — Project Overrides

The skills above define the standard. The overrides below take precedence wherever they conflict.

### DI: Koin 4.2 (not Hilt)

This project uses **Koin**, not Hilt. Replace all Hilt patterns from the skill with Koin equivalents:

```kotlin
// ❌ Not this
@HiltViewModel class MyViewModel @Inject constructor(...) : ViewModel()

// ✅ This
class MyViewModel(private val useCase: MyUseCase) : ViewModel()

// Module registration
val viewModelModule = module {
    viewModel { MyViewModel(get()) }
}
val domainModule = module {
    factory { MyUseCase(get()) }
}
val dataModule = module {
    single<MyRepository> { MyRepositoryImpl(get(), get()) }
}
```

Inject in Composables with `koinViewModel()`, not `hiltViewModel()`.  
Register new modules in `App.kt` → `startKoin { modules(...) }`.

### Module Structure (⚠️ refactor in progress — confirm target with Android Lead before creating new modules)

```
app/              Entry point, NavigationHost, DI wiring
core/model        Domain models: Adventure, Trip, Coordinate, TransportMode…
core/common       Pure Kotlin utilities
core/ui           Compose components, theme, icons, Store<S,A> interface
data/adventures   AdventureRepository + data sources
data/auth         AuthRepository
data/tracking     TripRepository, PauseEventRepository
data/user         UserRepository
database/         Room AppDatabase (v3), DAOs, entities, type converters
domain/           Interactors: FlowInteractor, ParameterizedFlowInteractor bases
feature/adventures, auth, dashboard, diary, explore, photo, profile, tracking
network/          Retrofit services, OkHttp, AccessTokenHttpInterceptor
```

### Network: Retrofit 3 + Kotlin Serialization (not Gson/Moshi)

```kotlin
@Serializable
data class AdventureDto(
    @SerialName("uuid") val uuid: String,
    @SerialName("start_time") val startTime: String,  // ISO 8601
)
```

Auth is handled by `AccessTokenHttpInterceptor` — never add auth headers manually.

### Database: Room 2.8.4

- Entities in `database/entity/`, DAOs in `database/dao/`
- Register new entities in `AppDatabase.kt` and bump the schema version
- `fallbackToDestructiveMigration(true)` is already set — no migration scripts needed pre-release
- Type converters for `Instant` and `Coordinate` already exist — reuse them

### Navigation

```kotlin
object MyFeatureNavigation { const val ROUTE = "my_feature" }

fun NavGraphBuilder.myFeatureGraph(onNavigateUp: () -> Unit) {
    composable(MyFeatureNavigation.ROUTE) {
        MyFeatureScreen(onNavigateUp = onNavigateUp)
    }
}
```

Register the graph in `app/NavigationHost.kt`.

### Maps: MapLibre 13 (not Mapbox/Google Maps)

Import from `org.maplibre.*`, not `com.mapbox.*`.

### Fixing Bad Existing Code

The codebase is mid-refactor. When you encounter violations, fix them:

| Symptom | Fix |
|---------|-----|
| ViewModel imports `:database` or `:network` | Extract use case, route through `:domain` |
| Repository defined in `:feature` | Move to `:data` |
| Use case contains `android.*` imports | Move to `:core:model` or pure Kotlin |
| `NavController` passed into Composable | Replace with lambda callback |
| `!!` non-null assertion | Replace with `?: error(...)` or safe cast |
| `GlobalScope.launch` | Replace with `viewModelScope` |

State what you moved and why in your report to the Android Lead.

### Validate

```bash
./gradlew :<module>:compileDebugKotlin
./gradlew :<module>:test
```
