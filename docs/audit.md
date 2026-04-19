# Clean Architecture Audit — geo-trails

> Audit date: 2026-03-27

---

## Critical (App-breaking)

### 1. `runBlocking` in HTTP interceptor
**File:** `network/.../AccessTokenHttpInterceptor.kt:39`

```kotlin
val accessToken = runBlocking { manager.getCredentials().accessToken }
```

Blocks the calling thread while waiting for credentials. On the main thread this causes ANR. Must be replaced with a synchronous token store or redesigned as an `Authenticator`.

---

### 2. Empty / throwing network service implementations

- `UserServiceImpl.kt` — `authenticate()` returns `Credentials()` (empty object)
- `SettingsServiceImpl.kt` — all methods throw `TODO()`
- `AdventureServiceImpl.kt` — `getAdventures()` throws `Exception("Not implemented")`

The app cannot log in or fetch any data.

---

### 3. Local data sources are fully stubbed out

- `AdventureLocalDataSource.kt` — returns `emptyFlow()` and `emptyList()` everywhere
- `SettingsLocalDataSource.kt` — all methods are empty bodies
- `PhotoLocalDataSource.kt` — `insert()` has its DAO call commented out

Database is never written to. App is stateless and loses all data on close.

---

### 4. DAOs never injected into data sources

`SettingsLocalDataSource.kt` has `@Inject constructor()` with no parameters while the DAO line is commented out. The database exists but nothing talks to it.

---

## High (Architecture violations)

### 5. Domain layer depends on `repositories` module
**File:** `domain/build.gradle.kts:55`

```kotlin
implementation(projects.repositories)
```

In Clean Architecture the dependency arrow must point **inward** — repositories depend on domain interfaces, not the other way around. Repository interfaces should live in `domain/`, with implementations in `repositories/`.

---

### 6. App module imports `repositories` and `database` directly

ViewModels and DI modules bypass the domain layer and reach into data modules. The domain layer exists but is often skipped.

---

### 7. Entity ↔ model mismatch causes data loss

`AdventureEntity` is missing `description` and `altitude` fields that exist on the `Adventure` domain model. These fields are silently dropped on write.

---

### 8. `AuthenticationRepository` interface is inconsistent

```kotlin
suspend fun signIn(name: String, email: String, password: String)  // no return type
suspend fun login(password: String, email: String)                  // different param order
```

Two methods for the same operation with different signatures, no return types, and different parameter ordering.

---

### 9. `Converters.kt` always returns empty list
**File:** `database/.../Converters.kt:46`

```kotlin
fun fromStrings(points: String): List<String> = listOf()  // ignores input entirely
```

Any list stored in the DB is always read back as empty. Route points are silently destroyed.

---

## Medium (Bugs / poor patterns)

### 10. Force-unwrap that can crash
**File:** `app/.../util/Context.kt:33`

```kotlin
return ContextCompat.getDrawable(this, id)!!
```

If the drawable ID doesn't resolve, this crashes instead of returning a placeholder.

---

### 11. Unnecessary `!!` after null check
**File:** `DiaryViewModel.kt:75`

```kotlin
if (data != null) {
    _adventures.value = data!!  // already smart-cast above
}
```

---

### 12. `ProfileViewModel` has an unexplained 2-second delay

```kotlin
viewModelScope.launch {
    delay(2000)
    _isLoading.value = true  // sets loading to TRUE after delay — backwards
}
```

Loading state is set after a wait rather than before a fetch. Looks like leftover debug code.

---

### 13. Mixed `LiveData` and `StateFlow` in the same ViewModel

`ProfileViewModel` exposes both `LiveData<Boolean>` and `Flow<ProfileViewState>`. Pick one — prefer `StateFlow` in Compose.

---

### 14. `FlowInteractor` wraps exception losing stack trace
**File:** `domain/.../FlowInteractor.kt:43`

```kotlin
.catch { e -> emit(Result.Error(Exception(e))) }
```

`Exception(e)` creates a new exception with the original as the message string, not as the cause. The original stack trace is gone.

---

### 15. `observableSelectedTheme` getter throws `Error()`
**File:** `PreferenceStorage.kt:68`

```kotlin
get() = throw Error()
```

Any code that reads this property crashes the app. Should return a `SharedPreferences`-backed `Flow`.

---

### 16. `AdventureRepositoryImpl` bypasses local cache

```kotlin
override fun adventures(): Flow<List<Adventure>> {
    return flow { emit(service.getAdventures()) }
//    return localSource.adventures()  // commented out
}
```

Always hits the network. No offline support, no caching.

---

### 17. Hardcoded CloudFront URL
**File:** `AdventureViewModel.kt:68`

```kotlin
val url = "https://d2ucnymlzowcof.cloudfront.net/$imagePath"
```

Should come from `BuildConfig`.

---

### 18. Hardcoded MongoDB ObjectId in default model
**File:** `Settings.kt:59`

```kotlin
id = "62459ab8da79e2aaf1c2fd82"
```

A real production ID embedded in source code.

---

## Low (Code quality / incomplete work)

### 19. `PhotoManager` interface has no implementation

Orphaned interface in `domain/` with no implementing class anywhere in the codebase.

---

### 20. Flux pattern is half-implemented

`ActionDispatcher`, `Store`, and `UiAction` exist but nothing uses the pattern consistently. Either commit to it or remove it.

---

### 21. Five interactor base classes

`Interactor`, `ParameterizedInteractor`, `FlowInteractor`, `ParameterizedFlowInteractor`, `SubjectInteractor` — fragmented and confusing. One or two flexible base classes is enough.

---

### 22. Debug log tags in production code

`Timber.tag("DEBUGGING_LOG")` appears in 20+ places across production code paths, not gated behind `BuildConfig.DEBUG`.

---

### 23. Unresolved `TODO()`s

- `UserAuthenticationStatusImpl.isRegistered()`
- `VerifyAccountViewModel` (multiple)
- `UpdateAdventuresInteractor` (KDoc is just "TODO")
- `PhotoRepositoryImpl.getPhoto()`

---

## Summary

| Severity | Count |
|----------|-------|
| Critical | 4     |
| High     | 5     |
| Medium   | 9     |
| Low      | 5     |

---

## Recommended Fix Order

1. Fix `runBlocking` in `AccessTokenHttpInterceptor` — ANR risk
2. Implement network services — nothing works without them
3. Wire up Room DAOs to local data sources — enable persistence
4. Fix `Converters.kt` — route data is being destroyed silently
5. Move repository interfaces into `domain/` — fix dependency inversion
6. Remove `projects.repositories` from `domain/build.gradle.kts`
7. Implement proper offline-first flow in `AdventureRepositoryImpl`
8. Standardize on `StateFlow`, remove `LiveData`
9. Fix `FlowInteractor` exception wrapping
10. Clean up `TODO()`s, debug log tags, and hardcoded values