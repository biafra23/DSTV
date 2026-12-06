---
name: release
description: "Cutting a release of DSTV. Covers preparing the single release PR (versionCode bump, CHANGELOG.md update), release APK signing status, and what pushing a v* tag publishes. The tag itself is always the owner's action. Use when the owner asks for a release, version bump, or v* tag."
---

# Releases: ask before cutting one

Everything a DSTV release needs goes into **ONE release PR** against `main`.
**Pushing the `v*` tag is the owner's action** — never push a `v*` tag on
your own initiative, because it triggers `.github/workflows/android-apk.yml`
to sign and publish a GitHub Release.

## 1. Check `versionCode` and versioning (`tvApp/build.gradle.kts`)

- `versionName` derives automatically from `git describe --tags --always`
  (leading `v` stripped). On a `v1.2.3` tag, the release APK reports
  `versionName = "1.2.3"` and `android-apk.yml` verifies it matches the tag
  before publishing.
- **Bump `versionCode`** monotonically in `tvApp/build.gradle.kts` whenever
  the new release should upgrade existing Android TV installs cleanly.
- Verify the full build locally:

  ```bash
  ./gradlew build
  ```

## 2. Update `CHANGELOG.md`

Maintain `CHANGELOG.md` in Keep a Changelog format (create it if this is the
first formal release):

- Turn `## [Unreleased]` into `## [X.Y.Z] - YYYY-MM-DD` (including any
  pre-release suffix such as `1.0.0-rc1`) and start a fresh `## [Unreleased]`
  section above it.
- Cross-check against `git log --first-parent <last-tag>..main` (or all
  commits since initial release) and summarize user-visible Android TV
  changes under Added, Changed, Fixed, Removed, or Security with PR/issue
  numbers.
- Ask the owner before writing if any commit since the last tag is an
  embargoed security fix (if so, keep wording neutral until the advisory is
  published; see `.claude/skills/security-fix/SKILL.md`).

## 3. Check Android TV release signing status

- `android-apk.yml` runs the isolated `sign-release` job on `v*` tags only
  when `tvApp/release-signing-cert.sha256` is committed AND the
  `android-release` GitHub environment has the keystore secrets configured
  (`ANDROID_RELEASE_KEYSTORE_BASE64`, `ANDROID_RELEASE_KEYSTORE_PASSWORD`,
  `ANDROID_RELEASE_KEY_ALIAS`, optional `ANDROID_RELEASE_KEY_PASSWORD`).
- Without `tvApp/release-signing-cert.sha256`, a `v*` tag publishes the debug
  APK alone (`DSTV-<tag>-android-tv-debug.apk`).
- With `tvApp/release-signing-cert.sha256` present, a signing failure fails
  closed and publishes no release assets.
- State clearly in the release PR description which case applies.

## What a `v*` tag publishes

Pushing `vX.Y.Z` (or `vX.Y.Z-<suffix>`) publishes a GitHub pre-release with:

- `DSTV-<tag>-android-tv.apk` — release APK (`com.dreamingspanish.tv`),
  signed with the pinned release key (when configured).
- `DSTV-<tag>-android-tv-debug.apk` — debug APK
  (`com.dreamingspanish.tv.debug`), signed with the repo's shared
  `debug.keystore` so it installs side-by-side on Android TV / Google TV.

## The release PR

Open a single PR against `main` following the `pr` skill, wait for CI and
review, and report "ready to merge". The owner merges the PR and pushes the
`v*` tag when ready.
