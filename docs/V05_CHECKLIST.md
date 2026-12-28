# Bolo v0.5 — Reliability & UX Polish Checklist

Branch: `feat/v0.5-reliability-ux-polish` (never `main`)
Baseline (T01): `./gradlew :app:compileDebugKotlin :app:testDebugUnitTest` → **BUILD SUCCESSFUL** (28 tasks, 23/23 JVM tests).

## Task Table

| ID | Task | Status | Commit |
|---|---|---|---|
| T01 | Branch, baseline check & file map | [x] | see git log |
| T02 | 2–10s send cancellation & long-audio timeouts | [x] | |
| T03 | Silent network retry, model ID check & HTTP 429 key failover | [x] | |
| T04 | Audio flush gate, validation & atomic file deletion | [x] | |
| T05 | Multi-segment merge safety & silence trimming | [x] | |
| T06 | Auto-paste fix part 1 (overlay focus & accessibility XML) | [x] (focus flags only; accessibility XML blocked by D-18) | |
| T07 | Auto-paste fix part 2 (multi-window node finder) | [SKIPPED] D-18: no AccessibilityService in the app | |
| T08 | Smart clipboard backup & restore | [SKIPPED] D-18: clipboard IS the delivery path, restoring would erase the transcript | |
| T09 | Local diagnostics log & device health card | [x] | |
| T10 | Speed boost part 1 (connection pre-warming) | [x] | |
| T11 | Speed boost part 2 (long-segment background pre-transcription) | [x] | |
| T12 | Deterministic Promito Bangla post-processor | [x] | |
| T13 | 3 priority core modes + keep extra modes under More | [x] | |
| T14 | Floating orb edge auto-tuck | [x] | |
| T15 | Orb live status ring & fullscreen landscape auto-hide | [x] | |
| T16 | Home screen redesign (Bolo Studio) | [x] (top-bar shortcuts, 3-mode selector + More, per-card Refine by Voice) | |
| T17 | History screen redesign (3-line cards + detail sheet) | [x] | |
| T18 | Final verification, audit & push | [x] | | |

## T18 Verification Report (branch `feat/v0.5-reliability-ux-polish`)

| Check | Result |
|---|---|
| `./gradlew :app:testDebugUnitTest` | **PASS** — 73 tests, 0 failures |
| `./gradlew :app:lintDebug` | **PASS** — 0 errors |
| `./gradlew :app:assembleDebug` | **PASS** — `app/build/outputs/apk/debug/app-debug.apk` |
| Hardcoded API keys | none in `app/src/main` (only a fake key string in `GeminiPipelineTest`) |
| Emoji in main source | none |
| Bangla UI labels | none (Bangla only in prompt strings and test fixtures) |

### Commit log (oldest first)

| Task | Commit |
|---|---|
| T01 | `3b56ed4` |
| T02 | `d6fddfe` |
| T03 | `a893487` |
| T04 | `1fd92a4` |
| T05 | `e390832` |
| T06 | `9dfa593` |
| T07 | `ae28c0f` (skipped, docs only) |
| T08 | `938e07b` (skipped, docs only) |
| T09 | `4d8fdc0` |
| T10 | `e813365` |
| T11 | `82d05f1` |
| T12 | `43d89bc` |
| T13 | `eb496f9` |
| T14 | `51550bc` |
| T15 | `f8e5008` |
| T16 | `4961511` |
| T17 | `7cbd571` |
| T18 | see final commit |

### OnePlus 11R manual test checklist

1. Record 2+ minutes in 3 segments, tap Send — the upload must not die after 2-10 s, and the
   "Bolo is sending your dictation" notification must stay up for the whole send.
2. Turn on airplane mode mid-send — error notice appears, segments stay on disk, queue banner
   shows in History.
3. Tap Send while the orb is collapsed and the Bolo app is closed.
4. Idle 3.5 s — orb tucks half off its edge, shrinks, and taps beside it pass through to the app.
   Tap the tucked orb, hold it (records), slide up to lock, slide in to cancel.
5. Rotate to landscape while a video plays — orb hides; return to portrait — orb returns.
6. Record >= 8 s, pause, record another short clip, press Undo — the background transcript for
   the undone segment must not appear in the final result.
7. Open History — cards show 3 lines max, tap opens the detail sheet, Copy / Pin / Delete /
   re-process into Everyday, Prompt Agent, Compose all work.
8. Setup -> Diagnostics & Device Health — shows overlay + battery state, last 10 requests, and
   Copy diagnostic summary (no keys or audio in the text).

## Known Blocking Finding (recorded before T02)

**`D-18` (owner-approved, LOCKED, 2026-12-28)** removed `BoloPasteAccessibilityService` and
`BIND_ACCESSIBILITY_SERVICE` from `AndroidManifest.xml` because Google Play Protect Enhanced
Fraud Protection hard-blocks sideloaded APKs that declare Accessibility on OnePlus 11R
(Android 16, BD region) — blocking both installs and 1-tap in-app updates.

There is **no** `accessibility_service_config.xml`, no AccessibilityService class, and no
auto-paste code in the tree (verified: `grep -ri accessibility app/src` matches only a preview
screen comment). T06/T07/T08 presuppose that service exists.

Re-adding `BIND_ACCESSIBILITY_SERVICE` would revert a locked owner decision (AGENTS.md:
"Decision changes update the plan first with owner approval, then code") and re-introduce the
exact Play Protect block that broke the update path. Owner is away and unattended execution
cannot obtain that approval, so T06/T07 accessibility parts are **deferred, not silently
re-added**. Only the contract-safe parts are implemented.

## File Map (verified by grep on branch base `ff578a4`)

| Concern | File(s) |
|---|---|
| Gemini / OkHttp network client | `app/src/main/java/com/shahidul/bolo/ai/GeminiRestClient.kt` (uses `HttpURLConnection`, **no OkHttp dep**) |
| Stage 1/2 prompts & payloads | `ai/PromitoPromptBuilder.kt`, `ai/SnippetExpander.kt`, `ai/DeliveryModels.kt` |
| Send pipeline & coroutine scope | `ai/DictationPipeline.kt`, `session/DictationStateMachine.kt` (`sendWithPipeline`), `session/BoloSessionHolder.kt` (`appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)`, `sendActiveSession`) |
| Send entry points | `MainActivity.kt:191` (`rememberCoroutineScope`), `overlay/OverlayKeepAliveService.kt:379`, `overlay/MicRecordingService.kt:191` |
| Audio recorder | `audio/PcmAudioRecorder.kt` |
| Segment merger / encoder | `ai/OpusAudioEncoder.kt` (`encodeSegments`), `audio/SegmentDiskStore.kt` |
| Bluetooth routing | `audio/BluetoothAudioRouter.kt` |
| AccessibilityService / paste helper | **ABSENT by D-18** — clipboard-only delivery via `DictationPipeline.copyToClipboard` / `readClipboardText` |
| Floating orb overlay & WindowManager params | `overlay/OverlayWindowHosts.kt`, `overlay/OverlayKeepAliveService.kt`, `overlay/OrbTouchController.kt`, `overlay/OverlayLifecycleOwner.kt`, `ui/components/FloatingVoiceOrb.kt`, `ui/components/QuickBallMenu.kt` |
| Orb window flags (current) | `OverlayWindowHosts.kt:81` `FLAG_NOT_FOCUSABLE or FLAG_LAYOUT_IN_SCREEN`; `:117` `FLAG_NOT_FOCUSABLE or FLAG_WATCH_OUTSIDE_TOUCH` |
| Modes & prompts | `ui/components/BoloModels.kt` (`BoloModeCatalog`: raw, polish, prompt, article, email, summary, dev_feedback, social), `ai/PromitoPromptBuilder.kt`, `data/CustomVocabAndModesStore.kt` |
| Home screen | `ui/home/BoloHomeScreen.kt`, `ui/home/BoloDictateTab.kt`, `ui/home/BoloResultCard.kt`, `ui/home/VoiceSnippetsSection.kt`, `ui/components/RecordingControlBar.kt`, `ui/components/ManualModesStudio.kt` |
| History screen | `ui/home/BoloHistoryTab.kt`, `ui/home/HistoryQueueAndSheet.kt`, `data/db/HistoryRepository.kt`, `data/db/BoloDaos.kt`, `data/db/HistoryEntities.kt` |
| Settings screen | `ui/home/BoloSetupTab.kt`, `ui/home/BoloAiSettingsCards.kt`, `ui/home/PermissionHelpers.kt`, `data/OverlayPrefs.kt` |
| Session/state machine | `session/DictationStateMachine.kt`, `session/BoloSessionHolder.kt` |
| Offline retry worker | `worker/OfflineQueueRetryWorker.kt` |
| Manifest | `app/src/main/AndroidManifest.xml` (no `BIND_ACCESSIBILITY_SERVICE`) |
| Existing tests | `app/src/test/java/com/shahidul/bolo/{DictationStateMachineTest,GeminiPipelineTest,HistoryAndSnippetTest,UpdaterSecurityTest}.kt` |

## Current Model IDs & Timeouts (found in code at T01)

- Stage 1 default: `gemini-transcribe-1` (`data/OverlayPrefs.kt:32` `DEFAULT_STAGE1_MODEL`)
- Stage 2 default: `gemini-3.5-flash-lite` (`data/OverlayPrefs.kt:33` `DEFAULT_STAGE2_MODEL`; one-time auto-migration from `gemini-3.8-flash`)
- Stage 2 fallback chain: `[primary, gemini-3.5-flash-lite, gemini-3.5-flash]` (`DictationPipeline.kt:468`)
- Stage 2 thinking: `thinkingConfig.thinkingBudget = 0` (disabled)
- Timeouts: `STAGE1_TIMEOUT_MS = 22_000`, `STAGE2_TIMEOUT_MS = 7_000`, `KEY_TEST_TIMEOUT_MS = 25_000`
- GeminiRestClient: `connectTimeout = timeoutMs`, `readTimeout = timeoutMs`, `Connection: keep-alive`; **no** write/call timeout, no retry, no 429 key failover
- HTTP client lib: `java.net.HttpURLConnection` (no OkHttp dependency in `app/build.gradle.kts`)
