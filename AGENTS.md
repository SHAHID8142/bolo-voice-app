# AGENTS.md — বলো (Bolo)

<!-- SADS:START -->
<!-- SADS block: 2026-12-27 -->
This project is built with SADS, Shahidul's orchestrator
(`npx skills add SHAHID8142/shahid-aperio-design-skill -g -y`).
Say SADS or /SADS once; after that route plain complaints correctly
without re-invocation. Devil's advocate / Autopsy / Red team always
on: challenge the owner with evidence, never flatter or obey blindly,
owner decides, then commit. Approval-gated chunks only, never build
the whole app in one leap. Every report carries the SADS audit block
(Project Type, Skills Applied, Nearby Skills Skipped, Conflicts
Resolved, Verification Checked) plus a Git line (SHA,
pushed/unpushed, tree clean/dirty). Commit at approved gates, never
secrets or API keys, never force-push. Material SADS rule conflicts
or gaps found during work go through the deterministic
sads-feedback script gate, never raw gh.
<!-- SADS:END -->

## Project rules

- Source of truth: `docs/PLAN.md`. Decision changes update the plan
  first with owner approval, then code.
- Owner phone: OnePlus 11R, Android 16. Test on that reality, not an
  emulator fantasy.
- Languages: Bangla and English only, auto-detect.
- Transcription history stays on the phone at least 30 days; no cloud
  backup; Android auto-backup excluded for history and API keys.
- API keys never enter chat, code, git, or logs. Owner enters keys
  only in secure entry or in the app's own settings.

## Do-Not-Repeat

- Never set `View.OnTouchListener` directly on a `WindowManager` `ComposeView` for overlay gestures or outside-touch dismissal (`AndroidComposeView` swallows touches); wrap `ComposeView` in a parent `FrameLayout` (`OrbTouchHost` / `OutsideDismissHost`) that intercepts via `onInterceptTouchEvent` / `dispatchTouchEvent`.
- Never call `startForegroundService()` for `MicRecordingService` before checking `RECORD_AUDIO` permission first; stopping before `startForeground()` risks `ForegroundServiceDidNotStartInTimeException` on Android 12–16.
- Never apply Compose `shadowElevation` on a `Surface(color = Color.Transparent)`, never place `Modifier.graphicsLayer { alpha < 1f }` after `padding(...)` (which shrinks its offscreen `SaveLayer` to the unpadded inner box and hard-clips circular shadows when dimmed), and always give `WRAP_CONTENT` `WindowManager` overlays `>= 20dp` sides / `18dp` top / `28dp` bottom bleed padding around `boloFloatingShadow`.
