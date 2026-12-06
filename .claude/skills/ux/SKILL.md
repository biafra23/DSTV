---
name: ux
description: "Android TV 10-foot UX designer briefing for DSTV. Covers D-pad navigation geometry, focus visibility from 10 feet, deterministic initial focus, remote control ergonomics (playback, captions, dialogs), living-room visual hierarchy, and minimizing text input on TV. Use when designing or modifying any TV screen, card, dialog, player overlay, or copy."
---

# Designing Android TV UX for DSTV

The UX designer's briefing for **DSTV** (Dreaming Spanish on Android TV /
Google TV). Developer implementation rules live in `.claude/rules/ui.md` and
`.claude/rules/architecture.md`.

## Core 10-foot design principles

1. **Remote-first, zero touch assumptions.**
   Every user goal — browsing *Continue Watching*, picking a video, resuming
   playback, toggling Spanish subtitles, marking a video watched (with or
   without counting watch time), managing *My List* / *Queue*, searching, or
   signing in — must feel effortless with just **Up / Down / Left / Right /
   Center / Back** on a living-room remote.
2. **Minimum clicks to watch.**
   Optimize the happy path:
   - Opening the app lands focus on the first *Continue Watching* video so
     one Center press opens it.
   - Opening a video detail screen lands focus on *Resume* / *Play* so a
     second Center press starts playback.
   - Toggling captions in the player takes one press (CC button or hardware
     Captions key) — no multi-step language menu for Spanish-only subtitles.
3. **Unmistakable focus from 10 feet.**
   Focus is the TV cursor. Users must never squint to find what is selected.
   Combine clear visual cues (high-contrast border/outline, subtle scale,
   bright label/icon contrast) and ensure focus never disappears into
   invisible spacers or off-screen rows.
4. **Predictable spatial geometry.**
   - Arrange controls in clean horizontal rows (`LazyRow` / action bars) and
     vertical shelves (`LazyColumn`) so pressing Up/Down/Left/Right moves to
     the obvious visual neighbor.
   - Keep the navigation rail / top bar reachable without getting lost deep
     inside long carousels.
   - Respect TV overscan safe zones so focused, scaled cards never clip
     against screen edges.
5. **Respectful dialogs & confirmations.**
   - Keep prompts short, single-purpose, and immediately focused on the
     primary safe button (e.g., *Mark as watched* asking whether to count
     watch time).
   - Pressing `Back` always dismisses a dialog or overlay cleanly and returns
     focus to the triggering control.
6. **Minimize typing on TV.**
   On-screen TV keyboards are slow. Keep authentication (e.g., email OTP /
   code login) and search flows concise, forgiving, and clear about current
   step and error recovery.
7. **Living-room readability & visual calm.**
   - Dark-first palette (`DreamingTheme`) to avoid blinding glare in dark
     rooms.
   - Short, scannable titles, clear difficulty badges (`LevelBadge`:
     Superbeginner, Beginner, Intermediate, Advanced), duration, and watch
     progress indicators.
   - Clean loading, empty, and error states that always offer a focusable
     recovery action (e.g., *Retry* or *Sign in*) — never an unfocusable dead
     end.

## Media player UX

- Playback controls appear on demand (D-pad / media key) and auto-hide after
  inactivity during active playback; they stay visible while paused or
  focused.
- Subtitles start **OFF** by default and toggle directly on/off with clear
  active/inactive state feedback on the CC control.
- Progress bar and seek steps feel responsive with D-pad Left/Right and
  media Rewind/Fast-Forward keys.
- Exiting the player returns cleanly to the detail screen with updated watch
  progress.

## How a UX change lands

1. Describe the screen states (loading, populated, empty, error, dialog) and
   the exact D-pad focus path (initial focus, directional moves, Back
   behavior, post-action focus target).
2. Add or update Compose `@Preview`s (`960x540` dp 16:9) for new stateless
   TV screens/cards where practical.
3. Verify on an Android TV / Google TV device or TV emulator with D-pad keys
   when possible, and summarize what was tested in the PR's
   `## TV UI & Verification` section.
