---
description: "The :tvApp Android TV host: Koin composition root, Leanback manifest invariants, debug vs release APKs, versioning, and signing."
paths:
  - "tvApp/**/*"
---

# The Android TV host (`:tvApp`)

Loaded when you work in `tvApp/`. The architecture and UI rules load beside
this file.

## Composition root

- `TvApplication` (`tvApp/.../TvApplication.kt`) is the single Android TV
  composition root. It starts Koin with `:shared`'s modules plus
  `TvKoinModules`.
- `TvActivity` hosts the single-activity Jetpack Compose TV UI and
  Navigation 3 graph.
- Keep Android-specific wiring (`Context`, `Application`, ExoPlayer host,
  Leanback manifest configuration) inside `:tvApp` (and `:shared`'s minimal
  `androidMain` seams), never inside `:shared`'s ViewModels or `domain/`.

## Android TV manifest invariants

`tvApp/src/main/AndroidManifest.xml` must always preserve Android TV
discoverability and Play/launcher compatibility:

- `<uses-feature android:name="android.software.leanback" android:required="true" />`
- `<uses-feature android:name="android.hardware.touchscreen" android:required="false" />`
- `android:banner="@drawable/app_banner"` on `<application>`.
- `TvActivity` declares `android:screenOrientation="landscape"` and the
  `android.intent.category.LEANBACK_LAUNCHER` intent filter.

`android-apk.yml` verifies these invariants on every built APK.

## Two Android TV apps: debug and release

`:tvApp` intentionally produces two side-by-side installable Android TV apps:

1. **Debug (`com.dreamingspanish.tv.debug`)**
   - `applicationIdSuffix = ".debug"`, `versionNameSuffix = "-DEBUG"`.
   - Signed with the repo-tracked `debug.keystore` (`debugShared` signing
     config, alias `debug`, password `android`) so debug builds from local
     machines and CI can update each other seamlessly on a Google TV / Android
     TV device without uninstalling.
   - Installs alongside the release app.
2. **Release (`com.dreamingspanish.tv`)**
   - Signed locally only when a git-ignored `keystore.properties` exists.
   - In CI, `:tvApp:assembleRelease` produces an **unsigned** APK. Never
     commit a release keystore or wire the public `debug.keystore` into the
     release build type.
   - On a `v*` tag, when `tvApp/release-signing-cert.sha256` is committed and
     the `android-release` GitHub environment holds the signing secrets, the
     isolated `sign-release` job in `.github/workflows/android-apk.yml` signs
     the release APK via `scripts/sign_release_apk.sh` and verifies its
     certificate against the pinned SHA-256.

## Versioning

- `versionName` derives from `git describe --tags --always` (with leading `v`
  stripped; fallback `"1.0.0"`). On a `v1.2.3` tag with full git history
  (`fetch-depth: 0`), the release APK reports `versionName = "1.2.3"`.
- `versionCode` in `tvApp/build.gradle.kts` must be bumped monotonically
  before cutting a new release intended to upgrade existing installs.

## Preview tooling

- Never add `compose.uiTooling` as an `implementation` dependency in `:tvApp`
  (it injects an exported `androidx.compose.ui.tooling.PreviewActivity`).
  `android-apk.yml` fails the build if `androidx.compose.ui.tooling` appears
  in either APK's merged manifest.
