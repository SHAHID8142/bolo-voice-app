# BUILD-STATE — বলো (Bolo)

- **Phase:** Gate
- **Archetype:** mobile-app
- **Track:** Full
- **Project Type:** Development / Backend & Process (native Android utility)
- **Chunk:** 4 - Room 30-Day Local History, Search, Offline Retry Queue, Voice Snippets & Home Studio Redesign (`D-19`)
- **Plan / PRD:** `docs/PLAN.md` (v2.1 + `D-18`, `D-19`, 2026-12-28)
- **Contract Lock:** `docs/CONTRACT.md` (`1.0 + D-18, D-19 — LOCKED`, 2026-12-28)
- **Checkpoint:** `sads-checkpoint-pivot-d18-20261228-1752` (clean `v0.3.2` baseline before Chunk 4)
- **Preview evidence:** Live Android 16 emulator (`muqime_pixel` / `emulator-5554`) screenshots `docs/previews/chunk4/chunk4-home-light.png`, `docs/previews/chunk4/chunk4-home-recording.png`, `docs/previews/chunk4/chunk4-history-light.png`, `docs/previews/chunk4/chunk4-history-search-empty.png`, `docs/previews/chunk4/chunk4-modes-snippets.png`, `docs/previews/chunk4/chunk4-setup-dark.png`, `docs/previews/chunk4/chunk4-setup-retention-dark.png`
- **Checks:** PASS — `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` (`22/22` JVM unit tests PASS across `DictationStateMachineTest` 6/6, `GeminiPipelineTest` 7/7, `HistoryAndSnippetTest` 4/4, `UpdaterSecurityTest` 5/5; zero compiler warnings; `lintDebug` 0 errors; `ZERO_ACCESSIBILITY_IN_RELEASE_MANIFEST`; `3,223,913 B` R8 release APK; all Kotlin files `< 500` lines; live emulator `dumpsys window` `mViewVisibility=0x8` proves zero overlay conflict while recording in-app)
- **Check command:** `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`
- **Evidence:** Implemented Option A Navigation (`Home | History | Modes | Setup`), focused `Voice Studio` Home redesign, strict in-app overlay suppression (`OverlayKeepAliveService` combines `appInForeground` into `orbHost` & `RecordingControlBar`), Room `2.8.5` (`bolo.db` excluded from cloud backup), instant full-text History Search + Filters + Pin + Re-process Bottom Sheet, `OfflineQueueRetryWorker`, deterministic `SnippetExpander`, `AQ.... or AIza...` key label + `25s` timeout + Stage 2 `503` Flash fallback (`gemini-3.5-flash-lite` / `gemini-3.5-flash`), and `30d | 60d | 90d | Forever` retention picker
- **Evidence commit:** 82937351667c
- **Owner approval:** approved (2026-12-28 — owner approved Chunk 4 Gate)
- **Remote:** `https://github.com/SHAHID8142/bolo-voice-app` (public, owner-authorised for gate pushes)

## Decision Inbox (Awaiting Owner Approval)

| Decision | Options | Recommended Default | Blocks |
|---|---|---|---|
| **Start Chunk 5 (Launchers & Final Ship Polish)** | After installing **`v0.4.0`** on OnePlus 11R and finishing burn-in checks, reply **"Start Chunk 5"** | Update via Bolo `Setup -> App updates` on OnePlus 11R, test Home/History/Overlay, then proceed | Starting **Chunk 5** implementation |

## Signed Release Status

- **Latest GitHub Release:** `v0.4.0` (`versionCode=400`, Chunk 4 Home Studio redesign, Room 30+ day History Search, Offline Queue & Voice Snippets, `v2` signing).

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
