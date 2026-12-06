# CLAUDE.md

Instructions for an AI coding agent working in this repository; humans read
them too. **DSTV** (`biafra23/DSTV`) is an unofficial Android TV client for
Dreaming Spanish, built with Kotlin, Jetpack Compose for TV, Koin, Ktor,
Room, and ExoPlayer/HLS playback.

Words used throughout: **the owner** is the repository owner (`biafra23`). An
**owner ruling** is a decision only the owner can change. **A finding** is
something a reviewer must flag. **A repository interface** in `:shared`
(`domain/`) is a port; **a repository implementation** in `:shared` (`data/`)
is its adapter; **the host** (`:tvApp`) is the Android TV app module with the
composition root.

## How these instructions are organized

This file is always loaded. It holds the short form of every rule and says
where the full text is, so a session loads only what it needs. A rule file
(`.claude/rules/`) loads by itself when a file matching its `paths:` is read
or edited. A skill (`.claude/skills/<name>/SKILL.md`) loads on demand:
`/<name>`, or when the task matches its description.

| Rule file | Loads for | Full text of |
|---|---|---|
| `architecture.md` | `api/`, `shared/`, `tvApp/`, root `*.kts` | Clean Architecture, module boundaries, MVVM, Koin DI, SOLID, tests per layer, feature checklist |
| `platform.md` | every `.kt` and `.kts` file, `gradle/` | Kotlin conventions, Android TV `minSdk 28` / Java 11, Ktor HTTP, Room schemas, auth token hygiene |
| `ui.md` | `tvApp/` UI, navigation, player, resources | Android TV 10-foot UI, D-pad focus & initial focus, remote keys, media player, previews |
| `hosts.md` | `tvApp/` | `:tvApp` composition root, Leanback manifest invariants, debug vs release APKs, signing |
| `github-workflows.md` | `.github/`, `scripts/` | CI workflow invariants, `pr-scope.yml`, SHA-256 repo support, Claude reviewer, fork PR safety |
| `instructions.md` | this file, `.claude/`, `docs/` | how to maintain these instructions |

| Skill | Use it when | Role |
|---|---|---|
| `pr` | you reach step 3 of the Workflow, or handle a review comment or CI on a PR | developer |
| `feature-branch` | a work item needs more than one PR | developer |
| `release` | the owner asks for a release, a version bump, or a `v*` tag | developer |
| `reviewer` | you review a diff or a PR | reviewer |
| `ux` | you design or change a TV screen, dialog, focus flow, or copy | UX designer |
| `security-fix` | you work on, or come across, a vulnerability that is not public yet | developer |

**Roles.** A developer starts with this file; rules load as code is touched;
`/pr` comes at step 3 of the Workflow. A reviewer starts with `/reviewer`. A
UX designer starts with `/ux`. **Before changing code, make sure
`architecture.md` has loaded** (and `ui.md` for any TV screen or player
change). If your tool does not load rules or skills automatically, read the
files named above for your task before you start.

## Build & Run

```bash
# Full build: compile, all module unit tests, Android lint, debug + release APKs.
# Needs JDK 21 (bytecode targets Java 11) and Android SDK (ANDROID_HOME or local.properties).
./gradlew build

# Targeted module unit tests
./gradlew :api:testAndroidHostTest
./gradlew :shared:testDebugUnitTest
./gradlew :tvApp:testDebugUnitTest

# Build and sideload the debug APK onto a connected Android TV / Google TV device
./gradlew :tvApp:installDebug
adb shell am start -n com.dreamingspanish.tv.debug/com.dreamingspanish.tv.TvActivity

# Assemble both APKs
./gradlew :tvApp:assembleDebug :tvApp:assembleRelease

# Test the PR scope workflow rules locally
python3 -I scripts/test_pr_scope.py
```

## Architecture

Full text: `.claude/rules/architecture.md`.

- **Clean Architecture with MVVM.** Modules:
  - `:api` — Ktor HTTP client, Dreaming Spanish endpoints, and serializable API DTOs.
  - `:shared` — Domain models and repository interfaces (`domain/`), Room database, mappers, and repository implementations (`data/`), Koin DI modules (`di/`), and shared `ViewModel`s (`viewmodel/`).
  - `:tvApp` — Android TV Jetpack Compose host (`androidx.tv:tv-material`, Navigation 3, ExoPlayer/HLS player, Koin composition root).
- **The dependency rule: arrows point inward only.** `domain/` depends on
  nothing in `data/`, `:api`, or `:tvApp`. `data/` implements `domain/`
  interfaces. Presentation (`viewmodel/` and `:tvApp` UI) depends on `domain/`
  and never reaches directly into Room DAOs or `:api` clients. A violation is
  a finding.
- **MVVM.** Screens render immutable UI state and emit user intents.
  ViewModels expose `StateFlow` / `SharedFlow` and **must never hold Android
  Framework references** (`Context`, `View`, `Activity`).
- **Dependency injection.** Use Koin (`:shared` `KoinModules` / `PlatformModule`,
  `:tvApp` `TvKoinModules`). Always inject dependencies; never instantiate
  repositories, API clients, or databases inside classes.

## Conventions

Full text: `.claude/rules/platform.md`, `.claude/rules/ui.md`,
`.claude/rules/hosts.md`.

- Kotlin official style (`.editorconfig`), 120 columns, immutable by default,
  structured concurrency only (`viewModelScope`, `runTest`, no `GlobalScope`,
  never block the main thread).
- **Android TV first (10-foot / D-pad UX).** Every control must be reachable
  by D-pad alone with unmistakable focus styling and deterministic initial
  focus. Never rely on touch-only or long-press-only gestures.
- **Subtitles default OFF** in the video player and toggle directly via the
  CC overlay or `KEYCODE_CAPTIONS` (no redundant language picker for
  Spanish-only captions).
- **Token hygiene.** Session tokens live in `AndroidTokenStorage` /
  `TokenProvider` only; never log them, never expose them in `UiState`, and
  never commit credentials.
- Two Android TV apps come out of `:tvApp`: `debug`
  (`com.dreamingspanish.tv.debug`, signed with tracked `debug.keystore`) and
  `release` (`com.dreamingspanish.tv`, unsigned in CI until tag signing).

## Workflow — the mandatory steps for EVERY work item

Full text of steps 3 to 5: `.claude/skills/pr/SKILL.md`. Do every step, in
order. The PR is skipped only when the user explicitly says not to open one,
or for an embargoed security fix (below).

1. **Code** the change on a topic branch (an embargoed security fix: a local
   branch, never pushed).
2. **Review** your own diff (`/code-review` or `/reviewer`). Fix findings and
   run `./gradlew build`.
3. **PR.** Open the pull request: base `main`, or the feature branch for a
   part of a multi-PR plan.
4. **Wait for review comments and CI**, and make sure updates reach you (in
   Claude Code desktop: `mcp__ccd_pr__set_monitor` with `auto_fix: true`,
   `address_comments: true`; in claude.ai/code: `subscribe_pr_activity`).
   "Pushed" is not "done".
5. **Address every comment** on its own thread and drive CI to green. Keep
   watching until the PR is merged or closed.

**An embargoed security fix** uses `.claude/skills/security-fix/SKILL.md`
instead of steps 3 to 5: no PR and no push before the owner merges the fix,
with neutral wording until the advisory is published.

**MERGING IS THE OWNER'S ACTION. NEVER MERGE A PR YOURSELF.** Green CI plus
every comment answered means: report "ready to merge" and keep watching. The
only exception is a part PR into a `feature/<topic>` branch when the owner
explicitly said yes for that plan.

## Multi-PR plans land through a feature branch

Full text: `.claude/skills/feature-branch/SKILL.md`.

- **`main` must be releasable at every commit.**
- A work item needing more than one PR gets `feature/<topic>` off `main`
  first. Every part PR targets `feature/<topic>`. The final PR is
  `feature/<topic>` → `main`.
- Ask the owner once per plan whether you may merge part PRs into
  `feature/<topic>` yourself. A PR into `main` is never yours to merge.

## Releases — ask before cutting one

Full text: `.claude/skills/release/SKILL.md`.

- Everything a release needs goes into ONE release PR (`CHANGELOG.md`,
  `versionCode` bump if needed).
- **The `v*` tag is the owner's action.** Never push a `v*` tag on your own
  initiative.

## Pull requests and code review

Full text: `.claude/skills/pr/SKILL.md`; reviewer checklist:
`.claude/skills/reviewer/SKILL.md`.

- **Everything on GitHub is in English**: titles, descriptions, commits,
  replies. Commit messages never include line numbers.
- A PR description ends with the session link, never the "Generated with
  Claude Code" footer.
- Reply to every review comment individually on its own thread with a plain
  verdict: *Accepted*, *Disputed*, or *Deferred*. Verify every claim against
  the code first.
- Fix review comments on the PR's own branch, never in a separate PR.
- **Fork PRs are reviewed manually, never by the CI reviewer.**

## Platform & Android TV direction

Full text: `.claude/rules/platform.md`.

- **Android TV only** (`minSdk 28`, `compileSdk 36`, `targetSdk 36`),
  `android.software.leanback` required, `android.hardware.touchscreen` not
  required, landscape orientation.
- Java 11 bytecode (`JvmTarget.JVM_11`), built with JDK 21 on CI.
- HTTP via Ktor only (no OkHttp, no `java.net.http`).
- Repository uses Git **SHA-256** object format (64-character commit hashes).
