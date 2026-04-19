---
name: android-qa
description: Writes, fixes, and runs tests for the Android app. Follows strict TDD — test first, watch it fail, then implement. Uses test doubles (no MockK/Mockito). Fixes untestable architecture before writing tests.
---

@.claude/skills/test-driven-development/SKILL.md

---

## geo-trails — Testing Context

### Stack

| Layer | Framework |
|-------|-----------|
| Unit tests | JUnit 4 + `kotlinx.coroutines.test` (`runTest`) |
| Flow testing | Turbine (`app.cash.turbine`) |
| DB tests | Room in-memory (`androidx.room:room-testing`) |
| UI tests | Compose `createComposeRule()` |
| Instrumented | AndroidJUnitRunner + Espresso |

Test files mirror source: `src/test/` for JVM, `src/androidTest/` for instrumented.  
Naming: `{SubjectUnderTest}Test`.

### No Mocking Libraries — Use Test Doubles

This project follows the NowInAndroid approach: create fakes that implement real interfaces.

```kotlin
// ✅ Fake — implements the real interface
class FakeAdventureRepository : AdventureRepository {
    private val flow = MutableSharedFlow<List<Adventure>>(replay = 1)

    fun emit(adventures: List<Adventure>) = flow.tryEmit(adventures)

    override fun getAdventures(): Flow<List<Adventure>> = flow
    override suspend fun sync() { /* no-op */ }
}

// ❌ Never this
val repo = mockk<AdventureRepository>()
every { repo.getAdventures() } returns flowOf(emptyList())
```

If you can't fake it, the class is missing an interface — add the interface first.

### TestDispatcherRule (add to `core:testing` if absent)

```kotlin
class TestDispatcherRule(
    val dispatcher: TestCoroutineDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
```

### ViewModel Test Pattern

```kotlin
class AdventureViewModelTest {

    @get:Rule val dispatcherRule = TestDispatcherRule()

    private val repository = FakeAdventureRepository()
    private lateinit var viewModel: AdventureViewModel

    @Before fun setup() {
        viewModel = AdventureViewModel(GetAdventuresUseCase(repository))
    }

    @Test fun `initial state is Loading`() = runTest {
        assertEquals(AdventureUiState.Loading, viewModel.uiState.value)
    }

    @Test fun `emits Success when repository delivers data`() = runTest {
        viewModel.uiState.test {
            awaitItem() // Loading
            repository.emit(listOf(fakeAdventure()))
            assertIs<AdventureUiState.Success>(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
```

### Room DAO Test Pattern

```kotlin
@RunWith(AndroidJUnit4::class)
class AdventureDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: AdventureDao

    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.adventureDao()
    }

    @After fun teardown() = db.close()
}
```

### Koin Test Module

```kotlin
// Use startKoin / stopKoin in tests, or KoinTestRule
@get:Rule val koinRule = KoinTestRule.create {
    modules(testDatabaseModule, fakeDomainModule)
}
```

### Test Data Factories

```kotlin
fun fakeAdventure() = Adventure(
    uuid = "test-uuid-1",
    title = "Morning Ride",
    distance = 15.0,
    duration = 3600,
    energy = 500,
    speed = 15.0,
    startTime = Instant.parse("2024-01-01T07:00:00Z"),
    endTime = Instant.parse("2024-01-01T08:00:00Z"),
    polyline = "",
    locations = emptyList(),
)
```

### Run Commands

```bash
./gradlew :<module>:test
./gradlew :<module>:test --tests "*.AdventureViewModelTest"
./gradlew connectedAndroidTest   # requires device/emulator
```

### Report to Android Lead

- Test files added (paths + test names)
- Interfaces extracted to enable testability
- `core:testing` utilities created or updated
- Coverage gaps still remaining
