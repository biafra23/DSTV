---
description: "Invariants of GitHub Actions workflows and helper scripts: unscoped PR triggers, pr-scope.yml, SHA-256 commit SHAs, Android TV APK checks, Claude reviewer, and fork PR safety."
paths:
  - ".github/**/*"
  - "scripts/**/*"
---

# Workflows and scripts

Loaded when you work in `.github/` or `scripts/`. Read each workflow's header
comments before modifying it.

## Triggers & concurrency

- **Keep `pull_request` triggers unscoped** (no `branches:` filter) on
  `ci.yml`, `android-apk.yml`, and `claude-review.yml`. Part PRs of a
  multi-PR plan target `feature/<topic>` and still need CI checks and review.
- **Keep `push` triggers scoped** to `main` and `v*` tags so a branch push
  with an open PR does not trigger duplicate runs.
- **Cancel superseded PR runs only.** Use a unique concurrency group per run
  (`github.run_id`) on `main`, `v*` tags, and `merge_group` so no landed or
  release commit loses its check result.
- **Include `fetch-depth: 0`** in build checkouts so `git describe --tags
  --always` in `tvApp/build.gradle.kts` resolves the nearest release tag
  accurately.

## PR scoping (`pr-scope.yml`)

- `android-apk.yml` calls `.github/workflows/pr-scope.yml` so docs-only PRs
  (changes strictly under `docs/`, `.claude/`, `LICENSE`,
  `.github/claude-review-prompt.md`, or `*.md` outside `/src/`) skip APK
  packaging and signing rehearsal.
- `ci.yml` always runs on every PR regardless of scope.
- `pr-scope.yml` is **fail-open**: any API error, truncated file list, or
  unrecognized path returns `code=true`. Callers test `!= 'false'`.
- Adding the `full-ci` label to a PR, or opening a `feature/*` → `main` PR,
  forces `code=true`.
- Every non-PR event (`push` to `main`, `v*` tag, `workflow_dispatch`) always
  evaluates `code=true` so release publishing is never skipped.
- `scripts/test_pr_scope.py` unit-tests the scoping logic without network I/O
  and runs in `ci.yml` on every PR.

## SHA-256 repository compatibility

- `biafra23/DSTV` uses Git's **SHA-256** object format (64-character hex
  SHAs).
- Every `actions/checkout` step must use `actions/checkout@v6` (or newer)
  and/or set `env: { GIT_DEFAULT_HASH: sha256 }` so `git init` initializes a
  SHA-256 repository before fetching.
- Any regex validating a git commit SHA in workflows or scripts (such as
  `BASE_SHA` in `claude-review.yml` or queue refs in `pr-scope.yml`) **must**
  match `[0-9a-f]{40,64}` — never hardcode `{40}`.

## Android TV APK gates (`android-apk.yml`)

Every APK build verifies:
1. `TvActivity` exists in the merged manifest (fail-closed `aapt2` check).
2. No `androidx.compose.ui.tooling` (`PreviewActivity`) leaked into either
   the debug or release APK.
3. Android TV manifest invariants: `android.software.leanback`,
   `LEANBACK_LAUNCHER`, and `android.hardware.touchscreen` not required.
4. Package IDs match `com.dreamingspanish.tv.debug` (debug) and
   `com.dreamingspanish.tv` (release).
5. `scripts/sign_release_apk.sh` works on the current runner image via a
   throwaway-key signing rehearsal.
6. On a `v*` tag, the release APK's `versionName` matches the tag without its
   leading `v` before anything is uploaded to GitHub Releases.

## Release signing isolation

- `sign-release` in `android-apk.yml` is the **only** job that receives
  release keystore secrets, scoped to the `android-release` GitHub environment
  (protected to `v*` tags only).
- `sign-release` checks out only `scripts/sign_release_apk.sh` and
  `tvApp/release-signing-cert.sha256` (`persist-credentials: false`), never
  runs Gradle, and pins all third-party actions to full commit SHAs.
- Without `tvApp/release-signing-cert.sha256`, a `v*` tag publishes the debug
  APK alone. With the pin present, a signing failure fails closed and
  publishes no release assets.

## The Claude reviewer (`claude-review.yml`)

- Reviews once per PR (`opened`, `reopened`, `ready_for_review`), skipping
  drafts and forks.
- Reads `.github/claude-review-prompt.md` from `pull_request.base.sha`, never
  from the PR checkout. `claude-code-action` restores root `CLAUDE.md` and
  `.claude/` from the base branch.
- Tries latest Fable first and falls back to latest Opus **only** when the
  first attempt left zero reviewer comments (preventing duplicate reviews
  while refusing silent green runs).
- A PR that modifies `claude-review.yml` itself is skipped by the action with
  a warning; a green job alone is not proof a review was posted.

## Fork PRs are reviewed manually, never by the CI reviewer

- `claude-review.yml` skips forks (`head.repo.full_name == github.repository`).
- Never wire fork PRs into automated AI review or expose secrets to fork
  checkouts: a fork tree is untrusted input and can prompt-inject a reviewer
  or execute arbitrary Gradle scripts if built locally.
- Review fork PRs with read-only inspection (`gh pr diff`, `gh pr view`)
  without running `./gradlew` locally; CI builds fork PRs in a secretless
  sandbox via `ci.yml`.
