# BUILD-STATE — বলো (Bolo)

- **Phase:** Gate
- **Archetype:** mobile-app
- **Track:** Full
- **Project Type:** Development / Backend & Process (native Android utility)
- **Chunk:** 4 - Single-Orb Overlay (`D-20`: Option 1 + Stage 2 Speed Upgrade) & Local History
- **Plan / PRD:** `docs/PLAN.md` (v2.1 + `D-18`, `D-19`, `D-20`, 2026-12-28)
- **Contract Lock:** `docs/CONTRACT.md` (`1.0 + D-18, D-19, D-20 — LOCKED`, 2026-12-28)
- **Checkpoint:** `sads-checkpoint-chunk4-20261228-1832` (v0.4.0 verified baseline)
- **Preview evidence:** Live Android 16 emulator (`emulator-5554`) screenshots `docs/previews/chunk4/v041-setup-orb-behavior.png`, `docs/previews/chunk4/v041-launcher-quickball.png`
- **Checks:** PASS — `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` (`23/23` JVM unit tests PASS across `DictationStateMachineTest` 7/7, `GeminiPipelineTest` 7/7, `HistoryAndSnippetTest` 4/4, `UpdaterSecurityTest` 5/5; `lintDebug` 0 errors; `3,240,297 B` R8 release APK; all Kotlin files `< 500` lines, max `495`)
- **Check command:** `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`
- **Evidence:** Implemented `D-20` Option 1 (removed fixed bottom overlay `barView`, added `OrbUiState.SENDING`, orb-anchored `QuickBallMenu` with contextual `Send Now / Undo / Discard / Stop & Save`, and `After recording finishes` `Ready pill | Auto-send | Auto-open` selector) plus latency optimizations (`gemini-3.5-flash-lite` default Stage 2 model with one-time `gemini-3.8-flash` migration, `7s` Stage 2 timeout, TLS Keep-Alive pooling in `GeminiRestClient`, `OpusAudioEncoder` 32 KB chunk + `1.5ms` dequeue wait, concurrent snippet preload during Stage 1, and per-stage timing breakdown)
- **Evidence commit:** 485fbdbf40fe
- **Owner approval:** approved (2026-12-28 — owner chose `"Option 1"` and requested latency optimization)
- **Remote:** `https://github.com/SHAHID8142/bolo-voice-app` (public, owner-authorised for gate pushes)

## Decision Inbox (Awaiting Owner Approval)

| Decision | Options | Recommended Default | Blocks |
|---|---|---|---|
| **Start Chunk 5 (Launchers & Final Ship Polish)** | After installing **`v0.4.0`** on OnePlus 11R and finishing burn-in checks, reply **"Start Chunk 5"** | Update via Bolo `Setup -> App updates` on OnePlus 11R, test Home/History/Overlay, then proceed | Starting **Chunk 5** implementation |

## Signed Release Status

- **Latest GitHub Release:** `v0.4.1` (`versionCode=401`, `D-20` single movable orb overlay + orb-anchored Quick Ball + `After recording finishes` modes + `gemini-3.5-flash-lite` speed optimization, `v2` signing).

## Chunk Roadmap Status

| Chunk | Scope | Status | Verification / Tag |
|---|---|---|---|
| 0 | Repo + docs + Gemini real-voice baseline | `DONE & APPROVED` | `sads-checkpoint-chunk0-20261228-1159` |
| Contract Lock | `docs/CONTRACT.md` v1.0 (`D-01..D-14`, `D-18`, `D-19`) + API 36 SDK | `DONE & APPROVED` | `sads-checkpoint-contract-lock-20261228-1256` |
| Preview | Real Compose UI components + Light/Dark PNGs + Preview APK | `DONE & APPROVED` | `sads-checkpoint-preview-20261228-1324` |
| 1 | Floating Orb, Quick Ball, Control Bar, Recording FGS, Setup UI | `DONE & APPROVED` | `sads-checkpoint-chunk1-20261228-1356` |
| 1B | Brand v1 (`D-16`) + Verified GitHub Updater + Shadow & Perf Polish | `DONE & APPROVED` | `sads-checkpoint-chunk1b-20261228-1441` |
| 2 | 2-stage Gemini Promito Bangla, Translate+Polish, Key Vault, Quota, Custom Vocab/Modes | `DONE & APPROVED` | `sads-checkpoint-chunk2-20261228-1637` |
| 3 (Pivot `D-18`) | Superseded by `D-18`: Accessibility removed for Play Protect sideload compatibility; Clipboard-first + Overlay Restricted Settings retained | `DONE & APPROVED` | `sads-checkpoint-chunk3-20261228-1706` / `v0.3.2` |
| **4 (`D-19`)** | **Room 30-day History, Search, Offline Retry Queue, Voice Snippets, `Home \| History \| Modes \| Setup` Navigation, Zero In-App Overlay Overlap, Stage 2 `503` Fallback** | **`DONE & APPROVED`** | `sads-checkpoint-chunk4-20261228-1832` / `v0.4.0` |
| 5 | Launchers (QS Tile + Hold Home), Backup/Import, Final 1-week polish & Ship | `READY` | Awaiting `v0.4.0` OnePlus 11R burn-in confirmation |

## Unpushed / Dirty State Note

- Pushed cleanly to `origin/main` with `v0.4.0` signed release tag.
