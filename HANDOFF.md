# HANDOFF — বলো (Bolo)

**Last updated:** 2026-12-29 11:20 +06:00
**Active Branch:** `feat/v0.5-reliability-ux-polish` (`main` untouched at `ff578a4` with signed `v0.4.1`)

## Current Verified State

- **Audit & Recovery (`D-21` Option A Complete):** Recovered and hardened `feat/v0.5-reliability-ux-polish` after auditing the prior autonomous `v0.5` run:
  - **Backend fixes:** Fixed interleaved `[uncached, cached, uncached]` T11 transcript merge ordering + in-flight job await (`SegmentTranscriptCache.groupContiguousUncachedRuns` & `awaitInFlightAndSnapshot`), bounded Stage 1 pipeline budget (`120_000L` ms), replaced `file.readBytes()` OOM pattern in `SegmentSilenceTrimmer` with streaming `32 KB` chunks (`80ms` leading / `270ms` trailing), persisted `DiagnosticsStore` across cold restarts into `bolo_diagnostics_prefs` (backup-excluded), fixed `Prompt Agent` English lock consistency (`BoloModeCatalog.effectiveOutputLanguage`), extracted `PipelineStageRunner`, and eliminated all Kotlin compiler warnings.
  - **Tucked Floating Orb & Status Ring (`T14–T15`):** Rebuilt tucked state as a recognizable `34dp × 52dp` translucent edge tab handle with Bolo emblem and vermilion pending-segment dot (eliminating the thin white slit), kept `WRAP_CONTENT` shadow bleed intact, centered `systemGestureExclusionRects` on the docked edge (`computeGestureExclusionBox`), first-tap wakes full orb cleanly, and aligned `OrbStatusRingCanvas` inside the padded `58dp` awake orb box.
  - **Home Studio (`T16`) & History (`T17`) UI Redesign:** Removed duplicate top-bar `History`/`Settings` icons in `BoloHomeScreen`; rebuilt `BoloDictateTab` (`StudioEntryCards`, `StudioBottomDock`) into a scrollable studio feed with `Copy`, `Refine by Voice`, `Switch Mode`, `Final/Raw` cards, `MoreModesBottomSheet`, and pinned thumb-zone `Tap to Speak | Edit Clip` dock with `Refining... Cancel`; rebuilt `BoloHistoryTab` into clean 3-line cards with single 1-tap `Copy`, `Retry Queue Now`, and one unified `HistoryDetailSheet`.
- **Verification Gate (`--rerun-tasks`):**
  - `72/72` unit tests PASS (`0` failed, `0` skipped)
  - `lintDebug`: `0` errors
  - `assembleDebug` (`38,001,929` B) & `assembleRelease` (`3,338,645` B) PASS
  - All `app/src/main/java` Kotlin files `< 500` lines (max `496`), zero `BIND_ACCESSIBILITY_SERVICE`, zero emojis/Bangla UI labels.
  - Live Android 16 (`emulator-5554`) screenshots verified in Light & Dark modes (`v05-home-studio.png`, `v05-home-populated.png`, `v05-home-dark.png`, `v05-orb-tucked-launcher.png`, `v05-orb-awake-quickball.png`, `v05-history-populated.png`, `v05-history-detail-sheet.png`, `v05-more-sheet.png`, `v05-setup-health.png`).

## Next Step (Owner Decision Gate)

1. Test `app-debug.apk` from `feat/v0.5-reliability-ux-polish` on OnePlus 11R (checklist in `docs/V05_CHECKLIST.md`).
2. When satisfied, approve merging `feat/v0.5-reliability-ux-polish` -> `main` and publishing signed release `v0.5.0`.
