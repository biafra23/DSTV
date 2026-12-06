---
description: "Android TV Compose UI rules: 10-foot legibility, D-pad focus & initial focus, remote key handling, media player & subtitles, dialogs, and previews."
paths:
  - "tvApp/src/main/java/**/ui/**/*"
  - "tvApp/src/main/java/**/navigation/**/*"
  - "tvApp/src/main/java/**/AndroidTVPlayer.kt"
  - "tvApp/src/main/java/**/HlsSubtitleParser.kt"
  - "tvApp/src/main/java/**/TvActivity.kt"
  - "tvApp/src/main/res/**/*"
---

# Android TV UI rules

Loaded when you work in `:tvApp` UI, navigation, media player, or resources.
DSTV is a **10-foot living-room Android TV app** operated with a directional
remote control, not a touch phone app.

## Toolkit & structure

- Use Jetpack Compose with **Compose for TV** (`androidx.tv.material3`,
  `androidx.tv.foundation`) and the app's `DreamingTheme`
  (`tvApp/.../ui/theme/DreamingTheme.kt`).
- Keep screens stateless where possible: collect `StateFlow` at the route /
  screen boundary (`collectAsStateWithLifecycle`) and pass immutable state +
  lambdas down to pure composables and cards (`ui/cards/`, `ui/components/`).
- Navigation uses Navigation 3 routes in `navigation/TvNavRoutes.kt` hosted by
  `TvActivity.kt`. Screens never mutate the back stack directly; pass
  navigation callbacks.
- All user-visible copy belongs in resources or concise English/Spanish UI
  strings appropriate for Dreaming Spanish learners.

## D-pad navigation and focus (mandatory on every screen)

Every interaction must be completable with a **5-way D-pad (Up, Down, Left,
Right, Center/Select) + Back** alone:

- **No touch-only controls.** Never add click-only surfaces that are not
  focusable, swipe-only gestures, or long-press-only actions without an
  accessible D-pad button or dialog alternative.
- **Unmistakable focus indicators.** Every focusable card, button, chip, nav
  item, and toggle must visibly highlight when focused (border, scale,
  elevation, or high-contrast container change) so focus is obvious from 10
  feet away.
- **Deterministic initial focus.** Every screen must land focus on its primary
  action when opened, without trapping or fighting user input afterwards:
  - `TvHomeScreen`: first item in *Continue Watching* (when present) receives
    initial focus until the user presses a key so pressing Center immediately
    opens it.
  - `VideoDetailScreen`: *Resume* / *Play* button receives initial focus once
    the playable stream is ready so pressing Center starts playback.
  - Dialogs and confirmation prompts (e.g., *Mark as watched* watch-time
    prompt): focus moves immediately into the dialog's primary/safe option
    and returns to the triggering control on dismiss.
- **No focus traps or dead ends.** Never leave focus stranded on a removed or
  disabled item (e.g., after marking a video watched, removing from My List,
  or clearing Queue). Move focus predictably to an adjacent item or parent
  container.
- **Back key behavior.** `KEYCODE_BACK` closes overlays/dialogs first, exits
  the video player cleanly (persisting watch progress), and navigates back
  through the TV stack predictably.

## 10-foot layout & legibility

- **Landscape 16:9 only.** Design for 1920x1080 (960x540 dp at `xhdpi`) and
  3840x2160 TV displays.
- **Overscan safe margins.** Keep primary content and focus-scaled cards clear
  of screen edges (generous horizontal/vertical content padding so focused
  cards do not clip at the viewport edge).
- **Dark-first high contrast.** Living-room TVs are viewed in dim rooms; use
  dark surfaces from `DreamingTheme` with high-contrast text and badges
  (`LevelBadge`).
- **Scannable typography.** Avoid dense paragraphs, tiny labels (`< 12sp`),
  or deep multi-column forms. Text entry on TV is painful — minimize typing
  and provide clear TV-friendly authentication/search flows.

## Media player & remote control (`AndroidTVPlayer.kt`)

- **Subtitles default OFF.** Even if an HLS master playlist marks a Spanish
  subtitle track `DEFAULT=YES`, override it so captions start OFF until the
  user enables them.
- **Direct CC toggle.** Because Dreaming Spanish videos have Spanish captions
  only, the CC overlay button and hardware `KEYCODE_CAPTIONS` key toggle
  Spanish subtitles directly on/off — do not add an unnecessary multi-language
  track picker sheet.
- **TV media keys.** Handle `DPAD_CENTER`/`ENTER`, `MEDIA_PLAY_PAUSE`,
  `MEDIA_PLAY`, `MEDIA_PAUSE`, `DPAD_LEFT`/`RIGHT` (and `MEDIA_REWIND`/
  `MEDIA_FAST_FORWARD`) for seeking, `CAPTIONS`, and `BACK`.
- **Overlay lifecycle.** Auto-hide playback controls after inactivity during
  playback; keep them visible while paused or while the user navigates them
  with the D-pad.
- **Keep screen on** while playing video, and release/clear the flag on pause
  or exit.
- **Off-main-thread parsing.** HLS manifest fetching/parsing
  (`HlsSubtitleParser`) and watch-progress persistence must never block the
  main thread.

## Compose previews & tooling

- Prefer adding `@Preview` composables for new stateless TV screens and cards
  using 16:9 TV bounds (e.g. `widthDp = 960, heightDp = 540`) and fake sample
  data (never real ViewModels, Koin lookups, or auth tokens).
- Keep `androidx.compose.ui.tooling` (`PreviewActivity`) **out** of shipped
  APKs. `android-apk.yml` enforces this on both debug and release manifests.
