---
description: "Kotlin conventions, Android TV minSdk 28 / Java 11 bytecode, Ktor HTTP, Room schemas, and auth token hygiene."
paths:
  - "**/*.kt"
  - "**/*.kts"
  - "gradle/**/*"
  - "gradle.properties"
---

# Kotlin conventions and Android TV platform direction

Loaded for every Kotlin and Gradle file.

## Kotlin conventions

- Official Kotlin style (`.editorconfig`): 120 columns, 4-space indentation,
  trailing commas on multi-line parameter/argument lists.
- Immutable by default: `val`, `data class`, read-only `List`/`Set`/`Map` in
  every public signature (never `MutableList` in state or return types).
- Structured concurrency only: `viewModelScope`, `rememberCoroutineScope`,
  and `runTest` in tests. Never `GlobalScope`. Never call blocking I/O or
  heavy parsing on `Dispatchers.Main`.
- Handle `CancellationException` cleanly: never swallow it in broad
  `catch (e: Exception)` blocks (rethrow `CancellationException` or use
  `runCatching` carefully).
- Keep `expect`/`actual` seams minimal (`PlatformHttpEngine`, `ApiLogger`,
  `PlatformModule`).

## Android TV runtime & compatibility

- Target platform is **Android TV / Google TV** (`minSdk = 28`,
  `compileSdk = 36`, `targetSdk = 36`, defined in `gradle/libs.versions.toml`).
- Do not use JDK APIs unavailable at API 28 without desugaring (e.g., avoid
  `java.net.http`, `java.util.HexFormat`, `Files.readString`/`writeString`,
  `InputStream.readAllBytes`, `Path.of`). Prefer Kotlin stdlib and `kotlinx.*`.
- Bytecode target across `:shared` and `:tvApp` is **Java 11**
  (`JavaVersion.VERSION_11` / `JvmTarget.JVM_11`); CI builds with **JDK 21**.
- Keep dependencies centralized in `gradle/libs.versions.toml` — never hardcode
  dependency versions in module `build.gradle.kts` files.

## HTTP client: Ktor

- All network requests use **Ktor** (`:api` with `ktor-client-cio` on Android,
  Coil 3 with `coil-network-ktor3`).
- Do not add OkHttp, Retrofit, or `java.net.http`.

## Persistence & Room schemas

- Local persistence in `:shared` uses Room KMP (`shared/schemas` is the
  configured schema directory).
- Any change to Room `@Entity` definitions or `AppDatabase` version must keep
  migrations/fallback behavior intentional and commit exported schema JSONs if
  generated.

## Auth token & credential hygiene

- Dreaming Spanish auth tokens live in `AndroidTokenStorage` and flow into
  `:api` exclusively through `TokenProvider`.
- **Never** log auth tokens, `Authorization` headers, cookies, or user
  passwords (configure Ktor logging to sanitize sensitive headers).
- **Never** store raw auth tokens in `UiState`, navigation route arguments, or
  crash/error messages shown on screen.
- **Never** commit real credentials, tokens, or personal cookies in source
  files, previews, or tests.

## Git repository format

- `biafra23/DSTV` uses Git **SHA-256** object format (64-character hex commit
  hashes). Any script, workflow, or Gradle snippet validating commit SHAs must
  accept 64-character hex strings (or `[0-9a-f]{40,64}`).
