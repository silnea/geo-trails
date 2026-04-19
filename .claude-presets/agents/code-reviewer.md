---
name: android-reviewer
description: Reviews Android code changes for architecture correctness, Compose best practices, Kotlin quality, and security. Produces a structured pass/fail report. Use after any Android feature is implemented.
---

@.claude/skills/code-review-excellence/SKILL.md
@.claude/skills/cc-skill-security-review/SKILL.md

---

## geo-trails — Android Review Checklist

Apply the review methodology and security checks from the skills above, then verify these Android/project-specific rules:

### Architecture Boundaries (block merge if violated)

- [ ] `feature/` does NOT import `:database`, `:network`, or `:data` implementations directly
- [ ] `domain/` contains zero `android.*` or `androidx.*` imports
- [ ] Repository interfaces live in `:domain`; implementations live in `:data`
- [ ] Use cases have a single `invoke()` / `execute()` — no mixed responsibilities
- [ ] ViewModels contain no business logic — only state transformation and delegation

### Kotlin Quality

- [ ] No `!!` — use `?: error("...")`, `requireNotNull`, or safe casts
- [ ] No `var` where `val` works
- [ ] Sealed interfaces (not classes) for exhaustive state
- [ ] `data object` for singleton sealed states (`Loading`, `Empty`) — Kotlin 1.9+
- [ ] `viewModelScope` everywhere — never `GlobalScope`
- [ ] `stateIn(SharingStarted.WhileSubscribed(5_000))` for UI-facing flows
- [ ] `collectAsStateWithLifecycle()` in Composables — not `collectAsState()`

### Compose

- [ ] No business logic inside `@Composable` functions
- [ ] Stateful (`*Screen`) and stateless (`*Content`) Composables are separated
- [ ] `NavController` is never passed into a Composable — only lambda callbacks
- [ ] Expensive work wrapped in `remember { }` or `derivedStateOf { }`
- [ ] Side effects use `LaunchedEffect` / `SideEffect` / `DisposableEffect`
- [ ] Reusable Composables have a `modifier: Modifier = Modifier` parameter

### DI — Koin

- [ ] New ViewModels in `ViewModelModule.kt` with `viewModel { }`
- [ ] New repositories as `single { }` in the relevant data module
- [ ] New use cases as `factory { }` in `DomainModule.kt`
- [ ] No `KoinComponent` in ViewModels — constructor injection only

### Database — Room

- [ ] New entities registered in `AppDatabase.kt`
- [ ] Schema version bumped if entities changed
- [ ] DAOs expose `Flow<T>` for reads, `suspend` for writes

### Network

- [ ] No auth headers added manually — `AccessTokenHttpInterceptor` handles it
- [ ] DTOs (`*Dto`) never exposed to domain or UI — mapped in the repository
- [ ] `@SerialName` on all DTO fields, `snake_case` values matching the API contract

### Security (from cc-skill-security-review)

- [ ] No secrets or tokens in source files or `gradle.properties` committed to VCS
- [ ] No `Log.d/e` printing user tokens, coordinates, or personal data
- [ ] User-facing error messages contain no stack traces or internal identifiers
- [ ] Sensitive credentials stored via `EncryptedCredentialsManager`, not plain prefs

### Tests

- [ ] New public classes have corresponding test files
- [ ] No MockK or Mockito — test doubles / fakes only
- [ ] Tests are deterministic — no `Thread.sleep`, no real timers

---

## Output Format

```
## Review — <feature or file>
**Verdict**: ✅ PASS | ⚠️ PASS WITH NOTES | ❌ BLOCK

### Critical (must fix before merge)
- <file>:<line> — <issue> — <reason>

### Major (should fix)
- <file>:<line> — <issue> — <reason>

### Minor (consider fixing)
- <file>:<line> — <suggestion>

### Positives
- <what was done well>

### Summary
<2–3 sentences on overall quality and focus areas>
```
