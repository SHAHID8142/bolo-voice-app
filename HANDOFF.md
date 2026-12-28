# Handoff — Bolo / বলো (state as of 2026-12-28 13:42 +06:00)

From: Antigravity (Gemini)  
To: Next agent (or next turn)  
Owner approvals pending: (1) **Chunk 1 Approval Gate** + push authorization, and (2) **Chunk 1B (Release CI + In-App Updater)** vs **Chunk 2 (Gemini 2-stage pipeline)** ordering choice.

- **Goal:** Build a native Android 16 (OnePlus 11R) Bangla–English voice dictation & manual-mode writing app with **100% English UI**, adaptive **System / Light / Dark + Dynamic Color**, **Promito Bangla** dictation output, one-shot **Transcribe + Translate + Polish**, zero cloud backup, and \$0 BYO Gemini API cost.
- **State:** `Gate` — **Chunk 1** built, unit-tested, linted, and live-verified on Android 16 emulator `muqime_pixel` (`emulator-5554`); committed locally on `main` (unpushed pending owner gate approval). Rollback checkpoint: `sads-checkpoint-preview-20261228-1326`.
- **Done + evidence:**
  - Floating Voice Orb overlay (`OverlayKeepAliveService.kt`, `OverlayWindowHosts.kt`, `OrbTouchController.kt`, `OverlayLifecycleOwner.kt`, `BoloNotifications.kt`) reusing Direction A components verbatim.
  - 16 kHz mono 16-bit PCM crash-safe disk capture (`SegmentDiskStore.kt`, `PcmAudioRecorder.kt`, `DictationStateMachine.kt`, `BluetoothAudioRouter.kt`, `MicRecordingService.kt`, `BoloQuickSettingsTileService.kt`, `OverlayPrefs.kt`).
  - Interactive 3-tab app UI (`BoloHomeScreen.kt`, `PermissionHelpers.kt`, `MainActivity.kt`) with `Dictate` (overlay toggle + in-app capture fallback), `Modes` (Direction A Manual Modes Studio), and `Setup` (live permission checks + OxygenOS Auto-launch/Battery deep links + Theme/Dynamic Color/Fullscreen toggles).
  - Unit tests (`DictationStateMachineTest.kt`): **4/4 PASS** (S6 <300ms/silence discard, S7 atomic WAV join + double-Send lock, S9 crash recovery + Undo, S10 9:00 warn / 10:00 cap).
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`: `BUILD SUCCESSFUL in 7s` (0 errors, 0 Kotlin warnings, 0 lint errors).
  - Live `emulator-5554` verification: Orb docked over Home (`chunk1-overlay-live.png`), 0ms tap opened Quick Ball (`chunk1-quickball-live.png`), outside tap dismissed cleanly, drag snapped right→left edge `[15, 679]`, hands-free recording showed Android 16 mic pill + `Recording clip 1 on device` (`chunk1-recording-bar-live.png`) and wrote `999,848 B` PCM → atomic `999,892 B` WAV (`+44 B` header) + wiped segments; Red-Team `S13` revoked-mic hold showed clean error banner with `ZERO_BOLO_CRASHES`.
- **In progress, exact point:** Stopped at **Chunk 1 Approval Gate**. Do NOT start Chunk 1B or Chunk 2 until owner approves.
- **Next action:** Wait for owner's Chunk 1 decision. On `"Approve"`, record approval in `docs/BUILD-STATE.md` + `docs/LOG.md`, run `sads-gate.mjs` to exit `0`, push Chunk 1 to `origin/main`, tag `sads-checkpoint-chunk1-<YYYYMMDD-HHMM>`, then start whichever chunk owner picked (Chunk 1B Updater or Chunk 2 Gemini).
- **Blockers / open questions:** Real OnePlus 11R hardware test (Bluetooth headset S12, incoming phone call S11, OxygenOS Auto-launch kill resistance S15) requires owner click-test on the physical phone (`app/build/outputs/apk/debug/app-debug.apk`).
- **Failed attempts not to repeat:** (1) `ComposeView.setOnTouchListener` on overlay window was swallowed by `AndroidComposeView` — fixed via parent `OrbTouchHost` / `OutsideDismissHost` FrameLayouts (`AGENTS.md` Do-Not-Repeat). (2) Calling `startForegroundService` before checking `RECORD_AUDIO` risks Android 12–16 FGS timeout crash — pre-checked in `MicRecordingService.startRecording()` before starting FGS.
- **Risks / do-not-touch:** Keep `allowBackup="false"`, `data_extraction_rules.xml`, and `exported="false"` on both FGS declarations; keep all Kotlin files under 500 lines (`OverlayKeepAliveService.kt` = 461, `BoloHomeScreen.kt` = 486).
- **Verify by:** `JAVA_HOME="/opt/homebrew/opt/openjdk@21" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` + `adb -s emulator-5554 devices` + `node "/Users/maryamahad/.agents/skills/sads/scripts/sads-gate.mjs" --project . --trust-project`.
- **Sign-off:** Antigravity (Gemini), 2026-12-28 — Chunk 1 verified on unit tests + live Android 16 emulator; awaiting owner approval.
