Review this pull request as an independent reviewer with no prior
context. Read CLAUDE.md first, then the files under .claude/rules/ it
names for the modules the diff touches, and hold the diff against the
repo's standing rules, especially:
- Clean Architecture & dependency rule: `:shared`'s `domain/` depends on
  nothing in `data/`, `:api`, `:tvApp`, Room, Ktor, Compose, or
  `android.*`. `data/` implements `domain/repository/` interfaces.
  ViewModels depend on `domain/` interfaces, expose `StateFlow` /
  `SharedFlow`, and NEVER hold Android Framework classes (`Context`,
  `View`, `Activity`). Screens never perform network or database I/O
  directly.
- Koin DI & SOLID: inject dependencies via constructors and wire them in
  Koin (`KoinModules`, `PlatformModule`, `TvKoinModules`); never
  instantiate repositories, DAOs, or HTTP clients inside classes.
- Android TV 10-foot UX, D-pad & media player: every interactive element
  must be reachable and usable with a 5-way D-pad + Back alone (no
  touch-only or long-press-only actions), with unmistakable focus styling,
  deterministic initial focus that does not fight user input, and no focus
  traps. Subtitles in `AndroidTVPlayer` default OFF and toggle directly via
  CC / `KEYCODE_CAPTIONS` (no redundant language picker). Keep Leanback
  manifest invariants intact and keep `androidx.compose.ui.tooling` out of
  shipped APKs.
- Auth token & security hygiene: Dreaming Spanish session tokens stay in
  `AndroidTokenStorage` / `TokenProvider` — never logged, never in
  `UiState` or navigation routes, and never committed in tests/previews.
  Release builds must never be signed with `debug.keystore`.
- Kotlin & Android TV platform (`minSdk 28`, Java 11 bytecode): immutable
  data, structured concurrency (no `GlobalScope`, no blocking I/O or HLS
  parsing on `Dispatchers.Main`, don't swallow `CancellationException`),
  HTTP via Ktor only (no OkHttp / `java.net.http`), dependencies pinned in
  `gradle/libs.versions.toml`.
- Workflows & SHA-256 repo safety: `biafra23/DSTV` uses 64-character
  SHA-256 Git commit hashes (never hardcode 40-char-only SHA regexes),
  least-privilege `permissions:`, and fork PRs must never receive secrets
  or automated AI review.
- PR description: written in English, includes `## TV UI & Verification`
  (or "No UI change"), ends with a session link (never the "Generated with
  Claude Code" footer), and commits contain no line numbers.

Then review on general engineering merits: correctness, concurrency,
lifecycle/resource leaks (player, wake locks, coroutines), and
maintainability. Rank findings by severity and skip formatting nits.

The PR branch is checked out in the working directory. Use
`gh pr comment` for the overall review summary and
`mcp__github_inline_comment__create_inline_comment` (with
`confirmed: true`) for line-specific findings. Only post GitHub
comments — don't leave review text as plain messages. Post the summary
even when you find nothing to flag: a review that leaves no comment on
the PR counts as a failed one.

Review in this session alone: no subagents and no background tasks.
Post the inline comments and the summary yourself, then stop.

Post the summary as one command on its own:
`gh pr comment <PR NUMBER> --body '<summary>'`. No pipe, `$(…)`,
heredoc, or body file: your shell is allowed `gh pr comment`,
`gh pr diff`, and `gh pr view`, so read the code with your Read, Grep,
and Glob tools. Keep the body in single quotes and write each apostrophe
as `'\''`. Keep each comment under 8,000 characters.
