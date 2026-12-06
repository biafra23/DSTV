---
description: "Clean Architecture, module boundaries (:api, :shared, :tvApp), MVVM, Koin DI, SOLID principles, tests per layer, and the feature checklist."
paths:
  - "api/**/*"
  - "shared/**/*"
  - "tvApp/**/*"
  - "*.kts"
---

# Architecture

Loaded when you work in `api/`, `shared/`, `tvApp/`, or root build scripts.
DSTV follows Clean Architecture with MVVM in the presentation layer and Koin
for dependency injection.

## The modules

### `:api` (`com.dreamingspanish.tv.api`)

Remote HTTP data-source module (KMP Android library):

- Ktor client setup (`HttpClientFactory`, `PlatformHttpEngine`, `ApiLogger`).
- Auth token contract (`TokenProvider`).
- Endpoint definitions (`DreamingSpanishEndpoints`) and API clients
  (`DreamingSpanishAuthApi`, `DreamingSpanishCatalogApi`,
  `DreamingSpanishUserActivityApi`).
- Serializable network DTOs (`model/AuthModels.kt`, `CatalogModels.kt`,
  `UserActivityModels.kt`) and schema inspection (`JsonSchemaInspector`).
- Must not depend on `:shared`, `:tvApp`, Compose, or Room.

### `:shared` (`com.dreamingspanish.tv.shared`)

Core business logic, persistence, DI wiring, and presentation state (KMP
Android library), strictly separated by layer:

| Package | Layer | Holds |
|---|---|---|
| `domain/model/` | Domain | Pure immutable domain models (`DomainModels.kt`). No Android, Room, Ktor, or Compose imports. |
| `domain/repository/` | Domain | Repository interfaces (`Repositories.kt`: `AuthRepository`, `CatalogRepository`, `WatchHistoryRepository`, `MyListRepository`, `QueueRepository`, `UserProgressRepository`). |
| `data/db/` | Data | Room KMP entities (`Entities.kt`), DAOs (`Daos.kt`), database (`AppDatabase.kt`). |
| `data/mapper/` | Data | Mapping functions between `:api` DTOs, Room entities, and `domain` models (`Mappers.kt`). |
| `data/repository/` | Data | Concrete implementations of `domain/repository/` interfaces (`*RepositoryImpl.kt`). |
| `androidMain/.../data/` | Data (Android) | Platform persistence (`AndroidTokenStorage`). |
| `viewmodel/` | Presentation | Shared `androidx.lifecycle.ViewModel` classes (`HomeViewModel`, `VideoDetailViewModel`, `SeriesViewModel`, `SearchViewModel`, `MyListViewModel`, `ProgressViewModel`, `AuthSettingsViewModel`, `HistoryAndQueueViewModels`). |
| `di/` | Wiring | Koin modules (`KoinModules.kt`, `PlatformModule.kt`, `PlatformModule.android.kt`). |

### `:tvApp` (`com.dreamingspanish.tv`)

Android TV host application:

- Composition root (`TvApplication`, `di/TvKoinModules.kt`).
- Single TV activity and Navigation 3 graph (`TvActivity`,
  `navigation/TvNavRoutes.kt`).
- Compose for TV screens (`ui/*Screen.kt`), reusable TV cards and components
  (`ui/cards/`, `ui/components/`), and TV theme (`ui/theme/DreamingTheme.kt`).
- Media player and HLS subtitle helpers (`AndroidTVPlayer.kt`,
  `HlsSubtitleParser.kt`).

More in `.claude/rules/hosts.md` and `.claude/rules/ui.md`.

## The dependency rule: arrows point inward only

- `domain/` (`:shared`) depends on nothing in `data/`, `viewmodel/`, `:api`,
  or `:tvApp`. It must never import Android Framework classes, Room, Ktor, or
  Compose.
- `data/` (`:shared`) implements `domain/repository/` interfaces and translates
  `:api` DTOs and Room entities into domain models.
- `viewmodel/` (`:shared`) depends on `domain/` (models and repository
  interfaces / use cases). It must never depend on `data/` implementations,
  Room DAOs, `:api` clients directly, or `:tvApp`.
- `:tvApp` UI renders state from `viewmodel/` and domain models; screens never
  call Room DAOs or `:api` clients directly.

Each of these is a finding:
- `domain/` importing `android.*`, `androidx.room.*`, `io.ktor.*`, or `data.*`.
- A ViewModel importing `android.content.Context`, `android.view.View`, or
  instantiating a repository/API client directly.
- A Composable screen performing network or database I/O directly.

## MVVM and reactive state

- ViewModels expose immutable UI state via `StateFlow` (and one-shot events,
  if needed, via `SharedFlow`), never `LiveData` or mutable Compose state
  exposed publicly.
- ViewModels hold **no Android Framework classes** (`Context`, `View`,
  `Activity`, `Window`).
- Prefer pure, stateless screen composables taking immutable state + event
  callbacks, bound in a thin route/screen wrapper that resolves the Koin
  ViewModel (`koinViewModel`).
- Errors the user must see are modeled in UI state, not thrown as uncaught
  exceptions across coroutine boundaries.

## Dependency injection (Koin)

- Always inject dependencies through constructors and bind them in Koin
  (`:shared` `KoinModules.kt` / `PlatformModule.android.kt`, `:tvApp`
  `TvKoinModules.kt`).
- Never instantiate repositories, HTTP clients, DAOs, or services inside a
  class.
- Bind implementations to their `domain/repository/` interfaces (`bind` or
  typed `single<SomeRepository> { ... }`), never expose concrete `*Impl` types
  to consumers.
- Keep `TvNavigationAndDiTest` verifying Koin module wiring when adding or
  changing DI definitions.

## SOLID principles

- **Single Responsibility:** One class, one reason to change. Keep screens,
  ViewModels, mappers, parsers (e.g., `HlsSubtitleParser`), and repositories
  focused.
- **Open/Closed:** Prefer extension via interfaces and sealed UI/domain states
  over sprawling boolean flags.
- **Liskov Substitution:** Every repository implementation honours its
  interface contract, including error and empty-state semantics.
- **Interface Segregation:** Keep repository interfaces focused on one area
  (catalog, watch history, my list, queue, auth, user progress).
- **Dependency Inversion:** Depend on abstractions (`domain/repository/`
  interfaces and `TokenProvider`), never concrete adapters.

## Tests per layer

All unit tests run via `./gradlew build`:

| Module / Layer | What to test | Location & Gradle task |
|---|---|---|
| `:api` | Endpoints, DTO serialization, auth headers, error handling with Ktor `MockEngine` | `api/src/androidHostTest` (`./gradlew :api:testAndroidHostTest`) |
| `:shared` | Repository logic, mappers, ViewModel state transitions with fakes and `runTest` | `shared/src/commonTest` (`./gradlew :shared:testDebugUnitTest`) |
| `:tvApp` | Pure TV helpers (e.g. `HlsSubtitleParser`), navigation routes, Koin DI verification | `tvApp/src/test` (`./gradlew :tvApp:testDebugUnitTest`) |

A test that requires a live TV device or live Dreaming Spanish network access
must not run unconditionally in unit tests (mark `@Ignore` and document how to
run it manually).

## Adding a feature

Follow this order and describe the PR along these steps:

1. **API (if needed):** DTOs and endpoint method in `:api` with a `MockEngine`
   host test.
2. **Domain:** Immutable domain models and repository interface changes in
   `:shared` `domain/`.
3. **Data:** Room entity/DAO (if cached), mapper, and `*RepositoryImpl` in
   `:shared` `data/`, with tests.
4. **Presentation state:** Immutable UI state and ViewModel updates in
   `:shared` `viewmodel/`, with state-transition tests.
5. **TV UI & DI wiring:** D-pad-accessible Compose TV UI in `:tvApp` and Koin
   bindings in `KoinModules` / `TvKoinModules`.
