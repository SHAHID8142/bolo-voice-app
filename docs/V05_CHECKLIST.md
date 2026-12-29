# Bolo v0.5 Checklist & File Map (`feat/v0.5-reliability-ux-polish`)

- **Branch:** `main` (merged from `feat/v0.5-reliability-ux-polish` at `f63a872` for **`v0.5.0`** release)
- **Target Device:** OnePlus 11R (Android 16 / OxygenOS 16)
- **Contract Lock Status:** `docs/CONTRACT.md` v1.0 + `D-18` (Play Protect sideload safety — NO `BIND_ACCESSIBILITY_SERVICE`), `D-19` (Home Studio + Room History), `D-20` (Single movable orb), `D-21` (v0.5 audit recovery & UI/UX polish)

## File Map

| Area | Exact Files |
|---|---|
| Network client & retries | `app/src/main/java/com/shahidul/bolo/ai/GeminiRestClient.kt`, `NetworkRetryPolicy.kt`, `NetworkPrewarmer.kt` |
| Pipeline & Stage runner | `app/src/main/java/com/shahidul/bolo/ai/DictationPipeline.kt`, `PipelineStageRunner.kt`, `PipelineSupport.kt`, `DeliveryModels.kt`, `PromitoBanglaPostProcessor.kt`, `PromitoPromptBuilder.kt`, `SegmentTranscriptCache.kt` |
| Audio capture, flush & silence trim | `app/src/main/java/com/shahidul/bolo/audio/AudioSegmentRecorder.kt`, `OpusAudioEncoder.kt`, `SegmentAudioValidator.kt`, `SegmentSilenceTrimmer.kt`, `SegmentDiskStore.kt` |
| Session state & Foreground services | `app/src/main/java/com/shahidul/bolo/session/DictationStateMachine.kt`, `BoloSessionHolder.kt`, `SendKeepAliveService.kt`, `MicRecordingService.kt`, `OfflineQueueRetryWorker.kt` |
| Floating Orb & Edge-Tuck Overlay | `app/src/main/java/com/shahidul/bolo/overlay/OverlayKeepAliveService.kt`, `OrbServiceHelpers.kt`, `OrbTuckPolicy.kt`, `OverlayWindowHosts.kt`, `FloatingVoiceOrb.kt`, `QuickBallMenu.kt` |
| Modes Catalogue | `app/src/main/java/com/shahidul/bolo/ui/components/BoloModels.kt`, `ManualModesStudio.kt`, `BoloPromptAgentSpec` |
| Home Studio & History & Setup UI | `MainActivity.kt`, `BoloHomeScreen.kt`, `BoloDictateTab.kt`, `StudioEntryCards.kt`, `StudioBottomDock.kt`, `BoloHistoryTab.kt`, `BoloHistoryDetailSheet.kt`, `HistoryQueueAndSheet.kt`, `BoloSetupTab.kt`, `BoloAiSettingsCards.kt`, `BoloDiagnosticsCard.kt` |

## Task Queue Status (`T01`–`T18` + `D-21` Recovery)

| ID | Description | Status | Branch Commit | Notes |
|---|---|---|---|---|
| T01 | Feature branch, checklist & baseline | `[x]` | `3b56ed4` | Branch `feat/v0.5-reliability-ux-polish` created |
| T02 | FGS send scope & long-audio OkHttp timeouts | `[x]` | `d6fddfe` | `SendKeepAliveService` + `20s/60s/90s/120s` timeouts |
| T03 | Silent retry backoff & HTTP 429 key failover | `[x]` | `a893487` | `NetworkRetryPolicy` + unit tests |
| T04 | Synchronous IO flush gate & post-DB cleanup | `[x]` | `1fd92a4` | `SegmentAudioValidator` + unit tests |
| T05 | Multi-segment silence trimming | `[x]` | `e390832` | Upgraded to streaming 32 KB buffer + `80ms/270ms` cap in `D-21` |
| T06 | Overlay focus protection (`FLAG_NOT_FOCUSABLE \| FLAG_NOT_TOUCH_MODAL`) | `[x]` | `9dfa593` | Accessibility XML reverted to respect `D-18` |
| T07 | Accessibility multi-window Auto-Paste | `[SKIPPED]` | `ae28c0f` | Blocked by locked `D-18` (`BIND_ACCESSIBILITY_SERVICE` Play Protect block) |
| T08 | Accessibility clipboard restore | `[SKIPPED]` | `938e07b` | Blocked by locked `D-18` (clipboard delivery stays active) |
| T09 | Local ring-buffer Diagnostics & Device Health card | `[x]` | `4d8fdc0` | Persisted to `bolo_diagnostics_prefs` & `LocalClipboardManager` removed in `D-21` |
| T10 | Host TLS pre-warming + concise Stage 2 prompt | `[x]` | `e813365` | `NetworkPrewarmer` non-blocking |
| T11 | Background `>= 8s` segment pre-transcription | `[x]` | `82d05f1` | Fixed contiguous-run chunking & in-flight await in `D-21` |
| T12 | Deterministic `PromitoBanglaPostProcessor` | `[x]` | `43d89bc` | Pure Kotlin + thorough unit tests |
| T13 | 3 priority modes (`Everyday`, `Prompt Agent`, `Bangla Compose`) + `More` | `[x]` | `eb496f9` | Added `BoloModeSpec.shortLabel` & `effectiveOutputLanguage` in `D-21` |
| T14 | Edge auto-tuck Floating Orb & gesture exclusion | `[x]` | `51550bc` | Rebuilt `34dp × 52dp` handle tab, first-tap wake & centered edge rect in `D-21` |
| T15 | Orb live status ring & fullscreen landscape auto-hide | `[x]` | `f8e5008` | Aligned status ring inside padded `58dp` awake orb box in `D-21` |
| T16 | Home redesign (`Bolo Studio` feed + bottom Mic dock) | `[x]` | `4961511` | Removed duplicate top-bar icons, added `StudioBottomDock`, `Switch Mode`, `MoreModesBottomSheet` in `D-21` |
| T17 | History redesign (`3-line` cards + unified `HistoryDetailSheet`) | `[x]` | `7cbd571` | Removed 5-button row & `ReprocessBottomSheet`; added `Retry Queue Now` + unified detail sheet in `D-21` |
| T18 | Original autonomous summary | `[x]` | `88611b6` | Followed by full `D-21` audit & recovery pass below |
| **D-21** | **Option A Full Audit, Backend Fixes & UI/UX Recovery** | **`[x]`** | **`4554775` -> `f63a872`** | **Merged to `main` & verified `72/72` unit tests, `0` lint errors, `< 500` lines/file, Android 16 live visual pass** |

## Verification Metrics (`D-21` Recovery Commit)

- `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`: **`BUILD SUCCESSFUL` (`0` Kotlin warnings)**
- Unit tests: **`72/72` passed (`0` failed, `0` skipped)** across `DictationStateMachineTest`, `GeminiPipelineTest`, `HistoryAndSnippetTest`, `UpdaterSecurityTest`, `NetworkRetryPolicyTest`, `OrbTuckPolicyTest`, `PromitoBanglaPostProcessorTest`, `PromitoPromptAgentTest`, `SegmentAudioValidatorTest`, `SegmentSilenceTrimmerTest`, `SegmentTranscriptCacheTest`, `DiagnosticsStoreTest`
- Lint: **`0` errors** (`35` non-blocking warnings)
- Artifacts: `app-debug.apk` (`38,001,929` B), `app-release-unsigned.apk` (`3,338,645` B)
- Max Kotlin file length (`app/src/main/java`): **`496` lines** (`DictationStateMachine.kt`, every file `< 500` lines)
- Manifest & security hygiene: **`0`** `BIND_ACCESSIBILITY_SERVICE` entries in debug & release manifests; **`0`** hardcoded API keys; **`0`** emojis in UI strings

## OnePlus 11R Device Check List (Before Merging `feat/v0.5-reliability-ux-polish` -> `main`)

1. Install debug APK (`app-debug.apk`) over USB or test on OnePlus 11R (Android 16 / OxygenOS 16).
2. Confirm `Setup -> Diagnostics & Device Health` shows `Clipboard delivery` active, `Display over other apps: Granted`, and tap `Battery optimization` to whitelist if Restricted.
3. Enable `Orb Active`, switch to Launcher / WhatsApp, wait 4s, verify the sleek `34dp × 52dp` translucent Bolo edge tab appears neatly on the screen edge (no white slit or clipped shadow).
4. Tap the edge tab once to wake full orb, tap again for Quick Ball (`Everyday | Prompt | Compose | ...`), and long-press orb for >= 10s segment dictation + interleaved Undo/Send.
5. Check **Home (`Bolo Studio`)**: verify clean single top bar, switch `Prompt` (`Prompt Agent • English (auto)`), record with bottom `Tap to Speak` dock, test `Refine by Voice` + `Switch Mode` + `Cancel` refining context.
6. Check **History**: verify compact 3-line cards, 1-tap `Copy`, unified `HistoryDetailSheet` (`Final/Original`, `Pin`, `Share`, `Delete`, `Re-process`), and search.
