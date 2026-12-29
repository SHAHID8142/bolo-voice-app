# Work & Verification Log — বলো (Bolo)

Append-only history of sessions, verification evidence, and gate outcomes. Never edit or delete past entries; add dated correction entries if needed.

---

## 2026-12-27 — Initial Plan, Repo Setup & Chunk 0 Verification (Reconstructed from Git History)
- **Agent / Source:** Prior session (verified from commits `08a3b78`, `130b8ef`, `f72861b` and `docs/CHUNK0-RESULTS.md`)
- **Task / Phase:** Project initialization + Chunk 0 Gemini model verification
- **Done:**
  - Created public GitHub repo `SHAHID8142/bolo-voice-app`, `AGENTS.md`, `README.md`, `HANDOFF.md`, `docs/PLAN.md`, `docs/BUILD-STATE.md`.
  - Connected Gemini API key via secure vault (never stored in repo); live `models` endpoint returned `200` (75 models including `gemini-transcribe-1`, `gemini-transcribe-live-1`, `gemini-3.8-flash`).
  - Tested 3 real voice samples (~55–59s each: Bangla, English, Banglish) on `gemini-transcribe-1` and `gemini-3.8-flash`.
- **Evidence:**
  - Commits: `08a3b78`, `130b8ef`, `f72861b` (pushed to `origin/main`).
  - `docs/chunk0/r1-transcribe.json` (200 in 2.64s), `r2-transcribe.json` (200 in 2.66s), `r3-transcribe.json` (200 in 2.37s).
  - `docs/CHUNK0-RESULTS.md`: `gemini-transcribe-1` PASS; Flash audio slow/overloaded (92.6s with 5,934 thinking tokens; subsequent 503/timeouts).
- **Owner Approval:** Chunk 0 transcription quality approved by owner (`2026-12-27`).
- **Untested / Carry-over to Chunk 2:** Native `custom_vocabulary` config (`MUQIME`, `SADS`, `ChatGPT`) and Flash fallback speed with compressed Opus + `thinkingBudget: 0`.

---

## 2026-12-28 12:02 +06:00 — Comprehensive Docs Audit, PRD v2 Overhaul & SADS Record Architecture
- **Agent / Model:** Antigravity (Gemini)
- **Task / Phase:** Docs audit, flaw/contradiction resolution, PRD hardening, Promito Bangla & Manual Modes integration, SADS record restructuring (Pre-Chunk 1 Contract Lock gate)
- **Checkpoint Created Before Edits:** `sads-checkpoint-chunk0-20261228-1159` at `f72861b`
- **Owner Directives Incorporated (2026-12-28):**
  1. Strict **Promito Bangla** spelling (`বাংলা একাডেমি প্রমিত বানানরীতি`) for Bangla output & UI (`D-06`).
  2. **Manual In-App Modes** (Article, Message/Email, Summary/Bullets, Dev Feedback, Social Post, Custom) alongside Quick Ball pinned modes (`D-07`).
  3. **Clean, unique, latest Android 16 native UI/UX** (`MaterialExpressiveTheme`, calm expressive register, zero emoji, Material Symbols only) (`D-02`).
- **Flaws Caught & Resolved:**
  1. Architectural gap: `gemini-transcribe-1` is STT-only (ignored prompt spelling in Chunk 0; emitted `প্রচন্ড` and ASCII `.` in `r1-transcribe.json`) → architected **2-stage pipeline** (Stage 1 `gemini-transcribe-1` → Stage 2 text-only Flash with `thinkingBudget: 0`, graceful Stage 1 fallback on 503).
  2. Internal PRD contradiction between old "Writing style (Smart/Verbatim)" and bolted-on "Output modes (Polish toggle / Raw-Polish-Prompt)" → unified into Section 3 Modes matrix.
  3. Android 13–16 sideloaded APK **Restricted Settings** trap blocking Accessibility Service → added explicit 4-step Bangla walkthrough to Chunk 3 spec.
  4. Deprecated `EncryptedSharedPreferences` → replaced with **Jetpack Proto DataStore + Google Tink (`StreamingAead`) + Android Keystore**.
  5. Incomplete backup blocking (`allowBackup="false"` alone misses Android 12+ D2D transfers) → added mandatory `android:dataExtractionRules` (`cloud-backup` + `device-transfer` excluded).
  6. API key transport hygiene → locked `x-goog-api-key` HTTP header (never `?key=` URL query).
  7. In-app GitHub Release updater security → added anti-downgrade `versionCode`, `SHA256SUMS.txt` check, signing certificate verification, and `ETag` polling.
  8. Audio spec drift (`PLAN.md` §6 still said raw PCM + Files API vs Chunk 0's Opus ~24kbps) → aligned to 16kHz PCM segment capture → 24kbps Ogg/Opus encode (~1.8 MB/10 min, inline <20 MB).
  9. Bluetooth legacy SCO → updated to Android 12–16 `AudioManager.setCommunicationDevice()`.
  10. Quota meter reset window → aligned to **midnight Pacific Time (PT)**.
  11. Stale/missing SADS records → created `docs/INDEX.md`, `docs/PROJECT.md`, `docs/CONTRACT.md`, `docs/DECISIONS.md`, `docs/LOG.md`; corrected stale SHA (`130b8efc` → HEAD) and contradictory Chunk 0 note in `docs/BUILD-STATE.md`; synced `HANDOFF.md` and `README.md`.
- **Official Docs Verified (2026-12-28):**
  - Android `EncryptedSharedPreferences` deprecation (`security-crypto 1.1.0-alpha07+`) → Jetpack DataStore + Google Tink `StreamingAead`.
  - Android 15/16 Foreground Service rules: `FOREGROUND_SERVICE_MICROPHONE` requires `RECORD_AUDIO` + active visible `SYSTEM_ALERT_WINDOW` for background starts; `specialUse` manifest rules.
  - Android 13–16 Sideloaded Restricted Settings manual unlock flow (`Settings → Apps → App Info → ⋮ → Allow restricted settings`).
  - Android 12–16 `AudioManager.setCommunicationDevice()` + `MODE_IN_COMMUNICATION` replacing deprecated `startBluetoothSco()`.
  - Jetpack Compose Material 3 Expressive (`material3:1.5.0+` via Compose BOM, `MaterialExpressiveTheme`, `MotionScheme.expressive()`).
  - Gemini API: `x-goog-api-key` header, 20 MB inline payload limit, free-tier RPD reset at midnight Pacific Time (PT), `gemini-transcribe-1` `transcription_config` (`smart`/`verbatim` + `custom_vocabulary` up to 1,000 terms, best ~100).
- **Untested / Pending:** No app code or Android SDK download performed yet; awaiting owner sign-off on `D-01`, `D-09`, `D-10`, `D-11`, `D-12` before locking `docs/CONTRACT.md` and building the Chunk 1 Component Preview.
- **Next Step:** Owner reviews PRD v2 + Contract Lock draft + 5 short items in Decision Inbox → lock `CONTRACT.md` → download Android 16 SDK → build Component Preview for OnePlus 11R.

---

## 2026-12-28 12:12 +06:00 — Contract Lock v1.0, English-Only UI Pivot & S1–S15 State Audit
- **Agent / Model:** Antigravity (Gemini)
- **Task / Phase:** Lock `docs/CONTRACT.md` v1.0, propagate owner decisions (`D-01`, `D-09`, `D-10`, `D-11`/`D-13`, `D-12`), commit & push docs before installing API 36 SDK and building Component Preview.
- **Owner Decisions Recorded (2026-12-28):**
  - `D-01`: App name **Bolo** (`com.shahidul.bolo`) — LOCKED.
  - `D-09`: Remove double-tap (0ms instant tap menu), add dynamic inward slide-to-cancel + tap-to-toggle, document exhaustive **S1–S15** edge-case fixes in `docs/CONTRACT.md` §3.2 — LOCKED.
  - `D-10`: 10-min recording cap (warn at 9:00, auto-stop at 10:00 keeping segments) — LOCKED.
  - `D-11` / `D-13`: **100% English UI** (no dual-language or Bengali UI strings; Latin tabular digits `0:42 • 3`), **Adaptive System / Light / Dark + Dynamic Color**; Promito Bangla applied strictly to dictated Bangla output — LOCKED.
  - `D-12`: Lock `docs/CONTRACT.md` v1.0, push docs to `origin/main`, install Android 16 (API 36) SDK + `build-tools`, build & render Component Preview — LOCKED.
- **Next Step:** Commit & push locked docs → tag `sads-checkpoint-contract-lock-20261228-*` → install API 36 SDK → build & render real Jetpack Compose Component Preview (sidecar + debug Preview APK) and stop at Preview Approval Gate.
- **D-14 Folded In (2026-12-28 12:54 +06:00):** Owner approved keeping all important suggestions — `Output Language (Auto | English | Bangla)` one-shot transcribe+translate+polish, in-app `Tone (Casual | Neutral | Formal)`, `Edit / Reply Clipboard`, `Original/Final` toggle + 1-tap Re-roll, and Chunk 4 `Voice Snippets`.

---

## 2026-12-28 13:07 +06:00 — Component Preview Build, Sidecar Render & Visual Polish Pass
- **Agent / Model:** Antigravity (Gemini)
- **Task / Phase:** `Preview` — Scaffold Android 16 (API 36) Compose project, build reusable Material 3 preview components, render Light & Dark previews via Android Compose Preview sidecar, build debug Preview APK, visually inspect & polish.
- **Locked Docs Commit & Tag:** `2fb8d3a` (pushed to `origin/main`), tagged `sads-checkpoint-contract-lock-20261228-1256`.
- **Pinned Versions Verified (2026-12-28):**
  - Android SDK: `platforms/android-36`, `build-tools/36.0.0` (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 31`)
  - Gradle `9.1.0`, AGP `9.0.1`, Kotlin `2.3.20`, Compose BOM `2026.03.01`, Core KTX `1.18.0`, Activity Compose `1.13.0` (from official Android CLI `empty-activity` template).
  - Material 3 note: `androidx.compose.material3:material3:1.5.0` requires `compileSdk 37` + `AGP 9.1.0`, and `MaterialExpressiveTheme` / `MotionScheme` are marked `internal` in BOM `2026.03.01`'s `material3` 1.4.x. Used stable `MaterialTheme` + custom `BoloMotion` calibrated springs on `compileSdk 36`; noted cleanly in `docs/CONTRACT.md` §1.
  - Tooling note: Added 3-line macOS Homebrew `openjdk@21` fallback in `gradlew` (activates only when `$JAVA_HOME` is unset and `/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home/bin/java` exists) so the Compose Preview sidecar runs cleanly without sudo/system symlinks.
- **Visual Inspection & Polish Fixes Applied:**
  1. `ManualModesAndTranslatePreview`: expanded `heightDp = 1040` so `Social Post` and `+ Create custom mode` render completely with zero clipping.
  2. `QuickBallMenu`: balanced `EN` / `BN` / `Auto` pill buttons with `minWidth = 48.dp` and centered alignment.
  3. `RecordingControlBar`: raised `Send` loading pill disabled alpha to `0.85f` with `trackColor = Color.Transparent` for a crisp width-locked spinner.
  4. `PermissionOnboardingCards`: replaced space with non-breaking space `16\u00A0kHz.` to eliminate orphan `kHz.` wrap.
  5. Fixed KT-73255 `@param:DrawableRes` annotation targets in `BoloModels.kt` & `PermissionOnboardingCards.kt` → **0 Kotlin compiler warnings**.
- **Verification Evidence:**
  - `./gradlew :app:assembleDebug :app:lintDebug`: `BUILD SUCCESSFUL in 5s` (0 errors, 0 Kotlin warnings; `lint-results-debug.html` had 0 errors / 12 non-blocking warnings).
  - Preview APK built: `app/build/outputs/apk/debug/app-debug.apk` (~29 MB, gitignored).
  - Compose Preview sidecar render: `STATUS: completed ERROR: null COUNT: 8` — copied to `docs/previews/chunk1/{orb,quickball-bar,modes-translate,onboarding}-{light,dark}.png` and visually inspected via `read_file`.
- **Untested / Pending:** Real OnePlus 11R hardware install/touch pass (device not currently connected via ADB); no Chunk 1 WindowManager overlay or AudioRecord code written yet (blocked on owner Preview Approval).
- **Next Step:** Owner reviews 8 Light/Dark renders in **Android Compose Preview** pane (and/or installs `app/build/outputs/apk/debug/app-debug.apk` on OnePlus 11R). On approval, start Chunk 1 implementation.

---

## 2026-12-28 13:21 +06:00 — Direction A ("Expressive Acoustic Studio") Upgrade & Live Emulator Verification
- **Agent / Model:** Antigravity (Gemini)
- **Task / Phase:** `Preview` — Owner chose Direction A (`D-15`); upgraded theme tokens & all 5 preview components, caught & fixed Dark segmented thumb contrast + live edge-to-edge status bar tint, verified live on `muqime_pixel` (`emulator-5554`).
- **Before vs After Unslop Audit:**
  - Before (`7510981`): **10** (0 S1, 4 S2: wireframe 1dp borders everywhere, non-expressive separated pills/lists, small 6-bar waveform, flat teal-grey accent; 2 S3: transcript micro-actions & edge-to-edge dividers).
  - After (this commit): **0** (0 S1, 0 S2, 0 S3 — borderless tonal surface ladder, Android 16 `ConnectedSegmentedPill` with raised Dark thumb, `expressiveSlabShape` 24dp/6dp grouped slabs with 3dp gaps, 14-bar Acoustic Vermilion tapered waveform, editorial `17sp/30sp` matra-safe Bangla transcript canvas).
- **Live Emulator Verification (`muqime_pixel` / `emulator-5554`):**
  - Found existing `android-36.1/google_apis/arm64-v8a` system image at `/opt/homebrew/share/android-commandlinetools/` (zero extra 4.4 GB download).
  - First launch caught an edge-to-edge bug: white status bar band hiding white clock/battery icons (caused by `Modifier.windowInsetsPadding(WindowInsets.safeDrawing)` on `Scaffold` + missing reactive `SystemBarStyle`).
  - Fixed in `MainActivity.kt` (`LaunchedEffect(useDark)` calling `enableEdgeToEdge` with transparent `SystemBarStyle.dark`/`light`) and `PreviewShowcaseScreen.kt` (removed outer `windowInsetsPadding`). Rebuilt, reinstalled, and re-captured `docs/previews/chunk1/emulator-live.png` — verified crisp edge-to-edge Dark Dynamic Color rendering.
- **Verification Evidence:**
  - `./gradlew :app:assembleDebug :app:lintDebug`: `BUILD SUCCESSFUL in 5s` (0 errors, 0 Kotlin warnings).
  - Compose Preview sidecar: `RENDER_STATUS: completed ERROR: null COUNT: 8`.
  - Live focus confirmed: `Window{c425e54 u0 com.shahidul.bolo.debug/com.shahidul.bolo.MainActivity}`.
- **Next Step:** Owner views live emulator / 8 PNGs, approves Direction A Preview, and confirms whether to pull GitHub Actions signed release + In-App Updater forward as Chunk 1A.

---

## 2026-12-28 13:26 +06:00 — Component Preview Gate Approved & Closed
- **Owner Approval:** `"Approve"` (2026-12-28) — Direction A ("Expressive Acoustic Studio") approved after inspecting 8 Light/Dark PNGs and live `muqime_pixel` Android 16 emulator render.
- **Gate Closure:** Advancing from `Preview` → `Chunk 1` (Floating Voice Orb, S1–S15 gestures, 16kHz segment recording, Bluetooth router, Quick Settings tile, interactive Chunk 1 onboarding). Pushing approved Preview commits (`7510981`, `91201fe`) + gate closure to `origin/main` and tagging pre-Chunk-1 checkpoint.

---

## 2026-12-28 13:42 +06:00 — Chunk 1 Built, Live-Verified on Android 16 Emulator & Ready for Gate Approval
- **Agent / Model:** Antigravity (Gemini)
- **Task / Phase:** `Gate` — **Chunk 1** (Floating Voice Orb, S1–S15 gesture/session engine, 16 kHz PCM crash-safe segment store, Bluetooth mic router, Quick Settings tile, interactive onboarding & in-app capture).
- **What Was Built (all Kotlin files < 500 lines; Direction A components reused verbatim):**
  - Core engine: `BoloApplication.kt`, `data/OverlayPrefs.kt`, `audio/SegmentDiskStore.kt`, `audio/PcmAudioRecorder.kt`, `audio/BluetoothAudioRouter.kt`, `session/DictationStateMachine.kt`, `session/BoloSessionHolder.kt`.
  - Overlay & services: `overlay/OverlayKeepAliveService.kt` (461 lines), `overlay/OverlayWindowHosts.kt` (107 lines), `overlay/OrbTouchController.kt`, `overlay/OverlayLifecycleOwner.kt`, `overlay/BoloNotifications.kt`, `overlay/MicRecordingService.kt`, `overlay/BoloQuickSettingsTileService.kt`.
  - Interactive app shell: `ui/home/BoloHomeScreen.kt` (486 lines), `ui/home/PermissionHelpers.kt`, `MainActivity.kt` (runtime launchers, `ON_RESUME` refresh, reactive edge-to-edge `SystemBarStyle`).
  - Shared Direction A component deltas (backward-compatible optional params only; verified Preview compilation intact): `FloatingVoiceOrb.kt` (`liveWaveBars`), `RecordingControlBar.kt` (`isRecording`, `liveWaveBars`, `"Recording clip N on device"`), `PermissionOnboardingCards.kt` (`onItemClick`).
- **Real Defects Caught & Fixed During Live Verification:**
  1. `ComposeView.setOnTouchListener` on the overlay orb window was swallowed by child `AndroidComposeView` — fixed via parent `OrbTouchHost` (`onInterceptTouchEvent = true`) & `OutsideDismissHost` (`ACTION_OUTSIDE`), plus 250ms outside-dismiss re-open race guard and `isDraggingOrb` layout snap guard.
  2. Multi-touch S4 hardening in `OrbTouchController`: switched to `event.getRawX(idx)` / `event.getRawY(idx)` and handled primary `ACTION_POINTER_UP`.
  3. S13 pre-FGS mic permission guard added inside `MicRecordingService.startRecording()` so `startForegroundService()` is never invoked when `RECORD_AUDIO` is denied (prevents Android 12–16 `ForegroundServiceDidNotStartInTimeException`).
  4. Split `OverlayKeepAliveService.kt` (538 → 461 + 107 lines in `OverlayWindowHosts.kt`) to stay cleanly below the 500-line file threshold.
- **Verification Evidence (EXTRACTED from actual command & emulator output):**
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug --rerun-tasks :app:testDebugUnitTest` → `BUILD SUCCESSFUL in 7s` (53 tasks executed, 0 errors, 0 Kotlin warnings, 0 lint errors).
  - Unit tests (`DictationStateMachineTest`): `tests="4" skipped="0" failures="0" errors="0"` (`S6` short/silent discard, `S7` atomic WAV join + double-Send lock, `S9` crash recovery + Undo, `S10` 9:00 warning + 10:00 cap).
  - Live Android 16 emulator (`muqime_pixel` / `emulator-5554`):
    - Floating orb docked over Home (`docs/previews/chunk1/chunk1-overlay-live.png`).
    - 0ms tap opened Quick Ball over Home (`docs/previews/chunk1/chunk1-quickball-live.png`); outside tap dismissed cleanly.
    - Drag right→left snapped orb to left edge `[15, 679]` and persisted across `am force-stop` (`docs/previews/chunk1/chunk1-app.png`).
    - Hands-free recording activated Android 16 mic pill + live `Recording clip 1 on device` bar (`docs/previews/chunk1/chunk1-recording-bar-live.png`), streamed `999,848 B` PCM + `pending_session.tsv` to disk, tap-on-orb stopped cleanly, and `Send` produced exact `999,892 B` RIFF WAV (`+44 B` header) while cleaning `files/segments/`.
    - Red-Team S13 (holding orb with `RECORD_AUDIO` denied) displayed clean recovery notice with `S13_ZERO_CRASHES_PASS` / `ALL_CLEAN_ZERO_CRASHES` in `logcat -d "*:E"`.
- **Untested / Hardware-Only Checks (honest list):** Real OnePlus 11R hardware test (Bluetooth SCO/BLE headset disconnect S12, real incoming GSM/WhatsApp call S11, OxygenOS aggressive kill behavior S15, physical vibration feel).
- **Next Step:** Stop at Chunk 1 Approval Gate; await owner approval & Chunk 1B vs Chunk 2 ordering choice.

---

## 2026-12-28 13:52 +06:00 — Chunk 1 Gate Approved, Closed & Checkpointed
- **Owner Approval:** `"Approve"` (2026-12-28) — Chunk 1 approved (`e5a0a36`).
- **Deterministic Gate:** `sads-gate.mjs --project . --trust-project --allow-cmd "./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug"` → **`SADS GATE: PASS`** (exit `0`, evidence bound to `e5a0a36ed1a2`).
- **Checkpoint & Push:** Pushing Chunk 1 + gate closure to `origin/main` and tagging `sads-checkpoint-chunk1-20261228-1352`.
- **Next Step:** Awaiting owner choice between **Option A (Chunk 1B: Release Keystore + GitHub Actions + Verified In-App Updater)** vs **Option B (Chunk 2: Gemini 2-Stage Promito Bangla + Translate & Polish)**.

---

## 2026-12-28 14:06 +06:00 — Concept 1 Upgraded Brand Identity (Android 16 Adaptive Icon + Floating Voice Orb)
- **Agent / Model:** Antigravity (Gemini)
- **Task:** Owner chose Concept 1 and asked to upgrade and apply it across App Icon & Floating Voice Orb (`D-16`).
- **Changes:**
  - Added Android 16 Adaptive Icon (`ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `mipmap-anydpi-v26/ic_launcher*.xml`) and 24dp monochrome system mark (`ic_bolo_mark_mono.xml`); removed obsolete `ic_launcher_bolo.xml`.
  - Upgraded `FloatingVoiceOrb.kt` with bespoke `BoloStudioEmblem` (exact 1:1 optical gap with launcher icon), vivid Acoustic Vermilion held-recording pill, and obsidian+Vermilion hands-free locked capsule.
  - Added 40dp studio brand badge to `BoloHomeScreen.kt` header and extracted `BoloSetupTab.kt` (keeping `BoloHomeScreen.kt` cleanly at ~415 lines, all files < 500 lines).
  - Updated `AndroidManifest.xml` & `BoloNotifications.kt` to use the unified Bolo marks.
- **Verification Evidence:**
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → `BUILD SUCCESSFUL in 5s` (4/4 unit tests PASS, 0 errors, 0 Kotlin warnings, 0 lint errors).
  - Re-rendered all 8 Compose Preview PNGs (`RENDER_STATUS: completed`, updated `docs/previews/chunk1/orb-light.png` & `orb-dark.png` inspected via `read_file`).
  - Installed on live Android 16 emulator (`emulator-5554`), verified live App Drawer Adaptive Icon (`brand-launcher-icon.png`), live Floating Orb Idle (`chunk1-overlay-live.png`), live Hands-Free Locked pill + bar (`chunk1-recording-bar-live.png`), and live Home header (`chunk1-app.png`) with `FINAL_BRAND_ZERO_CRASHES`.
- **Next Step:** Owner reviews live upgraded icons/orb and confirms push + next chunk (**Option A: Chunk 1B Updater** vs **Option B: Chunk 2 Gemini**).

---

## 2026-12-28 14:09 +06:00 — Concept 1 Brand Upgrade Approved & Pushed
- **Owner Approval:** `"Approve looks nice and good to me"` (2026-12-28) — `D-16` locked and pushed to `origin/main` (`47a2b5e` + gate closure), tagged `sads-checkpoint-brand-v1-20261228-1409`.
- **Next Step:** Awaiting owner choice between **Chunk 1B (Verified In-App Updater + GitHub Actions Release)** vs **Chunk 2 (Gemini 2-Stage Promito Bangla + Translate & Polish)**.

---

## 2026-12-28 14:23 +06:00 — Chunk 1B (Verified In-App Updater + Release CI) & Floating Orb Shadow Fix + SADS Feedback #2
- **Agent / Model:** Antigravity (Gemini)
- **Task / Phase:** `Gate` — **Chunk 1B** (`D-17`) + owner-reported Floating Orb shadow clipping autopsy, fix, and permanent SADS gap issue filing.
- **What Was Built:**
  - **Verified In-App Updater (`com.shahidul.bolo.updater`):** `UpdateContractParser.kt` (152 lines), `ApkIntegrityVerifier.kt` (171 lines), `GitHubReleaseUpdater.kt` (283 lines), `DailyUpdateCheckWorker.kt` (72 lines, WorkManager `2.12.0` 24h connected ETag check), `BoloUpdateController.kt` (162 lines), `file_paths.xml` (strictly scoped to `cacheDir/updates/`), `BoloSetupTab.kt` (`App updates` card + progress + install permission flow), `BoloNotifications.kt` (`bolo_updates` channel).
  - **GitHub Actions CI & Release:** `.github/workflows/ci.yml` (`actions/checkout@v7`, `setup-java@v6`, `gradle/actions/setup-gradle@v6`), `.github/workflows/release.yml` (tags `v*.*.*`, secret-checked keystore decode to `$RUNNER_TEMP`, `apksigner verify`, `SHA256SUMS.txt`, `if: always()` keystore wipe, `softprops/action-gh-release@v3`), `app/build.gradle.kts` (env-var release signing + deterministic `versionCode` + R8 `proguard-rules.pro`), and `docs/RELEASE-SIGNING.md`.
  - **Floating Orb Shadow Autopsy & Permanent Fix:** Owner caught square shadow clipping/artifact around the floating ball. Root causes confirmed: (1) `WindowManager` `WRAP_CONTENT` overlay had only `4dp` padding while `shadowElevation = 8dp` needed ~16–22dp bleed; (2) `Surface(color = Color.Transparent, shadowElevation = 8dp)` caused Android hardware shadow bleed artifacts. Fixed via explicit two-layer `Modifier.dropShadow` (contact + soft ambient, matching `elevation-shadow-system` rule 7) on opaque `Box`/`Surface` + `16dp` horizontal / `12dp` top / `22dp` bottom bleed margins inside `OverlayKeepAliveService` & `0dp` outer clamp in `OverlayWindowHosts`; added to `AGENTS.md` Do-Not-Repeat.
  - **SADS Feedback Filed via Deterministic Gate:** `node sads-feedback.mjs file` → **`https://github.com/SHAHID8142/shahid-aperio-design-skill/issues/2`** (fingerprint `187307d8c6b5`, skill `elevation-shadow-system`, type `gap`, official docs `https://developer.android.com/develop/ui/compose/graphics` accessed 2026-12-28).
- **Verification Evidence (EXTRACTED):**
  - `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` → `BUILD SUCCESSFUL in 40s` (9/9 unit tests PASS: 4 `DictationStateMachineTest` + 5 `UpdaterSecurityTest` covering tamper, downgrade, untrusted hosts/HTTP, missing checksums, draft/prerelease, package ID & signing cert mismatch; R8 minified release APK built cleanly; 0 errors / 0 warnings).
  - Live `emulator-5554` verification: `docs/previews/chunk1/chunk1b-setup-updater.png` (live GitHub Releases check), `docs/previews/chunk1/chunk1b-light-orb-shadow-live.png` (100% unclipped circular studio shadow over bright Light screen), `docs/previews/chunk1/chunk1-overlay-live.png` (Dark Home + new Bolo dock icon), plus refreshed `orb-light.png` & `orb-dark.png`; `ALL_LIVE_CHECKS_ZERO_CRASHES`.
- **Untested / Owner-Action Items:** End-to-end signed APK self-upgrade requires owner's one-time Release Keystore creation (`docs/RELEASE-SIGNING.md`), uploading the 4 GitHub Secrets, and cutting tag `v0.1.1` (or `v0.2.0` after Chunk 2).
- **Next Step:** Stop at Chunk 1B Approval Gate; await owner approval to push & tag checkpoint, then proceed to Chunk 2 (Gemini 2-stage Promito Bangla + Translate & Polish).

---

## 2026-12-28 14:37 +06:00 — Pre-Chunk-2 Performance, Memory & UX Polish Pass (Measured)
- **Agent / Model:** Antigravity (Gemini)
- **Task:** Owner requested a full speed, memory, function, and UX audit & polish before advancing past Chunk 1B.
- **Measured Baseline vs After (EXTRACTED from `emulator-5554` & R8 release build):**
  - **R8 Release APK size:** `2.1 MB` (`2,058.8 KB` compressed: `classes.dex` 1,879 KB, `resources.arsc` 85.5 KB, `lib` 36.5 KB, `res` 17.0 KB, `WebViews = 0`; stripped `DebugProbesKt.bin`).
  - **Memory footprint (PSS):** `77.6 MB → 61.8 MB` (**-20.4% RAM**; Dalvik Heap `5.2 MB → 4.1 MB`, Native Heap `12.0 MB → 10.1 MB`, `Views = 8`).
  - **Cold start (Debug APK on emulator):** `554 ms → 534 ms` steady-state (ART speed-compiled).
- **Optimizations & UX Fixes Applied:**
  1. **Off-main-thread cold start (`BoloApplication.kt`, `BoloSessionHolder.kt`):** Moved `BoloNotifications.ensureChannels` and `DailyUpdateCheckWorker.schedule` (WorkManager SQLite init) onto `Dispatchers.IO` and made `BoloUpdateController` lazy.
  2. **Zero-allocation audio capture loop (`PcmAudioRecorder.kt`):** Hoisted `ByteBuffer.wrap` outside capture loop and buffered disk writes with `BufferedOutputStream(16 KB)`.
  3. **Eliminated recomposition/collector waste (`Theme.kt`, `OverlayKeepAliveService.kt`):** Memoized `dynamicDarkColorScheme`/`dynamicLightColorScheme` via `remember(dynamicColor, useDark, context)` (avoids 35 `Resources.getColor` calls per frame) and replaced 13 Hz `state.collectLatest` with `.map { ... }.distinctUntilChanged()`.
  4. **Zero-overlap Floating Orb UX (`OverlayKeepAliveService.kt`, `MainActivity.kt`, `OverlayPrefs.kt`, `FloatingVoiceOrb.kt`):** Auto-hides idle orb while Bolo's own app is open (reappears instantly on Home/other apps), gently dims to `0.78f` alpha after 3.5s calm rest over other apps, and sets default thumb position to `yFraction = 0.62f`.
  5. **Cleaner `Dictate` tab & tactile craft (`BoloHomeScreen.kt`, `BoloExpressive.kt`, `QuickBallMenu.kt`, `RecordingControlBar.kt`, `DictationStateMachine.kt`):** Added 1-tap **Quick dictation preset** slab (`Raw/Polish/Prompt` + `Auto-detect/English/Promito Bangla`), 1-tap `×` notice dismiss, native `CLOCK_TICK` haptics on segmented pills/Quick Ball, and unified two-layer `boloFloatingShadow` across Orb, Quick Ball, and Control Bar.
  6. **Repo & file hygiene:** Added `.kotlin/` to `.gitignore`; all Kotlin source files verified `< 500` lines (`OverlayKeepAliveService.kt` 482, `BoloHomeScreen.kt` 495).
- **Verification Evidence:** `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` → `BUILD SUCCESSFUL in 45s` (9/9 unit tests PASS, 0 errors/warnings); live screenshots `docs/previews/chunk1/chunk1b-app-clean.png` & `chunk1-overlay-live.png` inspected via `read_file`.

---

## 2026-12-28 14:41 +06:00 — Chunk 1B Gate Approved, Closed & Checkpointed
- **Owner Approval:** `"Approve / and give me the APK"` (2026-12-28) — Chunk 1B + shadow fix + perf/UX polish approved (`8401345..3684a46`).
- **Deterministic Gate:** `sads-gate.mjs --project . --trust-project --allow-cmd "./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease"` → **`SADS GATE: PASS`** (exit `0`, evidence bound to `3684a46bec3a`).
- **Checkpoint & Push:** Pushing Chunk 1B + perf/UX polish + gate closure to `origin/main` and tagging `sads-checkpoint-chunk1b-20261228-1441`.
- **APK Handed Over:** `app/build/outputs/apk/debug/app-debug.apk` (31 MB debug build, installable immediately on OnePlus 11R); signed `2.1 MB` Release APK available once owner runs 1-time keystore setup (`docs/RELEASE-SIGNING.md`).
- **Next Step:** Ready to start **Chunk 2** (Gemini 2-stage Promito Bangla + Translate & Polish + Tink/Keystore API Key Vault) on owner's go-ahead.

---

## 2026-12-28 16:04 +06:00 — Chunk 2 Built, Live-Verified on Android 16 Emulator & Ready for Gate Approval
- **Agent / Model:** Antigravity
- **Task / Phase:** `Gate` — **Chunk 2** (Two-stage Gemini pipeline, Promito Bangla, Translate+Polish, Tink+Keystore API key vault, Custom Vocabulary, PT Quota Meter, Edit Clipboard & Re-roll).
- **Official Docs Verified Today (`2026-12-28`):**
  - `com.google.crypto.tink:tink-android:1.24.0` + `androidx.datastore:datastore:1.3.0` (latest stable pinned in `gradle/libs.versions.toml`).
  - Gemini Interactions API (`POST /v1beta/interactions`, `Api-Revision: 2026-05-20`) is required for `gemini-transcribe-1` `generation_config.transcription_config` (`mode: {"type": "smart"|"verbatim"}` + `custom_vocabulary` up to 1,000 terms); `/v1beta/models/...:generateContent` rejects `transcription_config` with HTTP 400 (`Unknown name`)!
  - Gemini `:generateContent` REST discovery verified `ThinkingConfig.thinkingBudget: 0` for Stage 2 Flash.
- **What Was Built (all Kotlin files < 500 lines):**
  - `data/ApiKeyVault.kt` (Tink `StreamingAead` + Android Keystore `AES256_GCM_HKDF_4KB` + DataStore `bolo_api_keys.enc`, off-UI-thread lazy Keystore init, masked `toString()`, reorder + delete + live Test).
  - `data/QuotaMeterStore.kt` (midnight `America/Los_Angeles` PT daily request & HTTP error meter split by Stage 1/2 per key & model).
  - `data/CustomVocabAndModesStore.kt` (1,000-term cap, top-100 priority note, case-insensitive dedupe, custom modes capped at 600 chars).
  - `data/OverlayPrefs.kt` (editable `stage1Model` = `gemini-transcribe-1`, `stage2Model` = `gemini-3.8-flash`, `instantRawOneStep`, `spokenInstructionEnabled`).
  - `ai/OpusAudioEncoder.kt` (16 kHz mono 24 kbps Ogg/Opus via `MediaCodec` + `MediaMuxer` with non-blocking output drain & monotonic multi-segment PTS, automatic AAC M4A → WAV fallbacks).
  - `ai/PromitoPromptBuilder.kt`, `ai/GeminiRestClient.kt` (strict `x-goog-api-key` header auth, skips `thought: true` parts/steps, parses `:generateContent` + Interactions `steps`/`outputs` + array errors), `ai/DictationPipeline.kt` (fallback chain + non-rotation on offline errors + immediate Stage 1 fallback + temp audio wipe + clipboard + 1-tap `rerollText`).
  - UI & service wiring: `DictationStateMachine.kt` (476 lines), `BoloDictateTab.kt` (366 lines, split out of `BoloHomeScreen.kt` 279 lines), `BoloResultCard.kt` (174 lines, `Final|Original`, matra-safe Promito Bangla, `Copy/Share/Re-roll`), `BoloAiSettingsCards.kt` (469 lines, OnePlus Android 16 Restricted Settings unlock card, free-tier privacy notice, Tink key card, PT Quota Meter, starter vocab chips), `ManualModesStudio.kt` (474 lines, custom mode dialog & delete), `OverlayKeepAliveService.kt` (499 lines, Quick Ball `Edit Clipboard` + custom mode label resolution).
- **Defects Caught & Fixed During Verification:**
  1. **Gemini `transcription_config` schema mismatch (caught by live PT quota test):** `:generateContent` rejected `transcription_config` (`requestCount: 2`); switched `gemini-transcribe-1` Stage 1 to `POST /v1beta/interactions` (`requestCount: 1` confirmed live) + JSONArray error parser + `steps[]`/`outputs[]` extractors.
  2. **Opus multi-segment PTS & encode speed (caught on device):** Removed 0-byte segment-boundary buffer (`pts=0L`) and replaced blocking `10ms` output waits with non-blocking output draining (`~6s → <2.5s` for 41s audio on emulator).
  3. **R8 Tink release bloat (caught by release APK audit):** Replaced `-keep class com.google.crypto.tink.** { *; }` with Tink's embedded `META-INF/proguard/protobuf.pro`, cutting R8 release APK from `5.0 MB → 2.8 MB` (`-44%`).
  4. **Android 16 Restricted Settings UX (owner screenshot proof):** Surfaced `RestrictedSettingsUnlockCard` with 1-tap `Open App Info` whenever `Display over other apps` is off.
- **Verification Evidence (EXTRACTED):**
  - `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease --rerun-tasks :app:testDebugUnitTest` → `BUILD SUCCESSFUL in 1m 40s` (`17/17` unit tests PASS: `DictationStateMachineTest` 5/5, `GeminiPipelineTest` 7/7, `UpdaterSecurityTest` 5/5; `lintDebug` PASS 0 errors; R8 release APK `2.8 MB`).
  - Live Android 16 emulator (`emulator-5554`): `bolo_api_keys.enc` (`170 B` ciphertext, `DISK_ZERO_PLAINTEXT_LEAKS_PASS`, `LOGCAT_ZERO_KEY_LEAKS_PASS`), `2` real `.pcm` segments (`0:41`, `1.1 MB+`) compressed to `184,727 B` `.ogg` and wiped in `finally`, `bolo_quota_meter.xml` incremented cleanly (`requestCount: 1` on `gemini-transcribe-1` & `1` on `gemini-3.8-flash`), Custom Mode `Client Brief` + Vocab `MUQIME`/`SADS` persisted across kill, no-key Send preserved `seg_000.pcm` cleanly; screenshots in `docs/previews/chunk2/*.png` + `modes-translate-{light,dark}.png` inspected via `read_file`.
- **Honest Untested / Deferred Notes:**
  - Live end-to-end 200 OK transcription/translation with a real Google AI Studio API key awaits owner verification on OnePlus 11R (zero real keys exist in repo/test environment).
  - Custom 3-slot Quick Ball mode re-pinning remains on the default pinned trio (`Raw`, `Polish`, `Prompt`) in this slice (manual & custom modes work via Modes/Control Bar).
- **Next Step:** Stop at Chunk 2 Gate; await owner testing & **Approve** before pushing, tagging, and starting **Chunk 3 (Accessibility Auto-Paste at Cursor)**.

---

## 2026-12-28 16:14 +06:00 — Autopsy & Fix: Dimmed Idle Orb Rectangular Box Clipping (`graphicsLayer` Modifier Order)
- **Agent / Model:** Antigravity
- **Trigger:** Owner reported on physical OnePlus 11R (Android 16) that while active orb shadows were clean, a rectangular box/container became visible as soon as the idle orb dimmed to low transparency after 3.5s.
- **Reproduced Before Fix:** Captured `emulator-5554` after 5.5s idle over Phone (`repro-dimmed-true`) and scanned raw PNG pixels — shadow extended to `orb_bot` (`1078`) and dropped instantaneously to background color at `below_1px` (`y=1082`), visibly framing a 58dp × 58dp square box.
- **Root Cause:** In `FloatingVoiceOrb.kt`, `.graphicsLayer { alpha = restAlpha }` sat **after** caller `modifier` (`Modifier.padding(...)`). At `alpha == 1f`, Compose skipped offscreen `SaveLayer` allocation so `dropShadow` painted into the outer bleed padding; when `dimmed = true` (`alpha = 0.78f`), Compose allocated an offscreen `SaveLayer` shrunk to the unpadded 58dp × 58dp inner box, hard-clipping all circular shadow pixels outside it. Also noticed returning from `SEGMENTS_READY` to `IDLE` in `OverlayKeepAliveService.kt` missed re-scheduling `scheduleIdleDim()`.
- **Fix Applied:**
  1. `FloatingVoiceOrb.kt`: Wrapped dimmed `IDLE` `Box` with an **outer** `Box(Modifier.graphicsLayer { alpha = restAlpha })` strictly outside `modifier` bleed padding.
  2. `OverlayKeepAliveService.kt` & `BoloExpressive.kt` & `OverlayWindowHosts.kt`: Set `clipChildren = false` / `clipToPadding = false` on overlay hosts/`ComposeView`, widened bleed padding to `start = 22.dp, end = 20.dp, top = 18.dp, bottom = 28.dp`, tuned `ambientRadius = 10.dp, drop = 4.dp` (fitting 2× blur tail inside bleed padding with zero edge contact), and triggered `scheduleIdleDim()` when `needsBar` transitions back to `false`.
  3. Updated `AGENTS.md` Do-Not-Repeat rule #3 with the `graphicsLayer` modifier-order rule (kept 3 bullets ≤ 10).
- **Verified After Fix:**
  - `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`: PASS (`17/17` tests PASS, `0` lint/Kotlin errors, R8 `2.8 MB`).
  - Live `emulator-5554` 5.5s dimmed captures in both Light (`docs/previews/chunk2/after-dimmed-light.png`) and Dark (`docs/previews/chunk2/after-dimmed-dark.png`) modes verified visually and via raw RGB pixel scan (`orb_bot (214,208,208)` → `below_3 (223,217,215)` → `below_15 (246,240,238)` → `below_30 (253,246,244)` → `below_50 (255,248,246)`).
  - Compose Preview re-rendered (`8/8 completed`, `ERROR: None`).

---

## 2026-12-28 16:37 +06:00 — Chunk 2 Gate Approved, Closed & Checkpointed
- **Owner Approval:** `"approve"` (2026-12-28) — Chunk 2 & dimmed idle Floating Orb shadow fix approved (`45a6565`, `72505e6`).
- **Deterministic Gate:** `sads-gate.mjs --project . --trust-project --allow-cmd "./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease"` → **`SADS GATE: PASS`** (exit `0`, evidence bound to `72505e6060b4`).
- **Checkpoint & Push:** Pushing Chunk 2 + shadow fix + gate closure to `origin/main` and tagging `sads-checkpoint-chunk2-20261228-1637`.
- **Next Step:** Begin **Chunk 3 — Accessibility Auto-Paste at Cursor**.


---

## 2026-12-28 16:48 +06:00 — Chunk 3 Built, Runtime-Verified on Android 16 Emulator & Ready for Gate Approval
- **Agent / Model:** Antigravity
- **Task / Phase:** `Gate` — **Chunk 3** (Accessibility Auto-Paste at Cursor, Password/PIN Hard Block, OS-Update Disable Detector & Android 13–16 Restricted Settings Guide).
- **Official Docs Verified Today (`2026-12-28`):**
  - Android `AccessibilityService` manifest meta-data (`android:name="android.accessibilityservice"`, `SERVICE_META_DATA`), `canRetrieveWindowContent`, `flagRetrieveInteractiveWindows`, `ACTION_PASTE` (`AccessibilityNodeInfo`), `InputType` class/variation bitmasks (`TYPE_MASK_CLASS` before `TYPE_MASK_VARIATION` so `TYPE_TEXT_VARIATION_URI` `0x10` is not confused with `TYPE_NUMBER_VARIATION_PASSWORD` `0x10`).
  - `androidx.test:runner:1.7.0` and `androidx.test.ext:junit:1.3.0` (latest stable pinned for `androidTestImplementation` only).
- **What Was Built (all main Kotlin files < 500 lines):**
  - `res/xml/accessibility_service_config.xml` + `AndroidManifest.xml` (`BoloPasteAccessibilityService`, `BIND_ACCESSIBILITY_SERVICE`, `typeWindowStateChanged|typeViewFocused`, `notificationTimeout="100"`, `android:name="android.accessibilityservice"`).
  - `accessibility/AccessibilityPasteGuard.kt` (pure-Kotlin bitmask guard: blocks `isPassword` + all 4 text/web/visible/numeric password variations, skips own app, enforces editable/enabled + `ACTION_PASTE`).
  - `accessibility/BoloPasteAccessibilityService.kt` (on-demand `FOCUS_INPUT` lookup with active window + `windows` fallback; strictly executes cursor-preserving `ACTION_PASTE`; zero `ACTION_SET_TEXT`, zero screen/keystroke storage).
  - `data/OverlayPrefs.kt` (`accessibilityWasEnabled` persistence) + `MainActivity.kt` (`ON_RESUME` status sync + Accessibility settings intent).
  - `ui/home/BoloAccessibilitySetupCard.kt`, `PermissionHelpers.kt`, `BoloSetupTab.kt`, `BoloHomeScreen.kt`, `BoloResultCard.kt` (6th permission row `Auto-paste accessibility`, green active card, amber OS-update disable banner with `Re-enable`, unified 4-step Android 15/16 Restricted Settings guide with `Accessibility` + `Open App Info` CTAs, subtle result card paste indicator).
  - `ai/DictationPipeline.kt` (`deliverText`: Clipboard write -> 35ms settle -> `attemptPasteAtCursor` on `Dispatchers.Main.immediate`; `rerollText` keeps `allowAutoPaste = false`; `DeliveryMessageFormatter`), `DictationStateMachine.kt`, `OverlayKeepAliveService.kt`, `MicRecordingService.kt`.
- **Defect Caught & Fixed During Live Testing:**
  - `dumpsys accessibility` exposed `capabilities=0` due to `<meta-data android:name="android.accessibilityservice.AccessibilityService">` instead of `"android.accessibilityservice"`. Fixed manifest `meta-data` name and re-verified `dumpsys accessibility`: `feedbackType[FEEDBACK_GENERIC], capabilities=1, eventTypes=[TYPE_VIEW_FOCUSED, TYPE_WINDOW_STATE_CHANGED], notificationTimeout=100`.
- **Verification Evidence (EXTRACTED):**
  - `rg -n "ACTION_SET_TEXT" app/src/main/` → 0 code calls (comment note only).
  - `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` (`--rerun-tasks`) + `./gradlew :app:connectedDebugAndroidTest` on `emulator-5554` (Android 16): 20/20 JVM unit tests (`AccessibilityPasteGuardTest` 3/3, `DictationStateMachineTest` 5/5, `GeminiPipelineTest` 7/7, `UpdaterSecurityTest` 5/5), 2/2 live Android 16 instrumentation tests (`"Hello  world"` cursor index 6 + `"Bolo"` → `"Hello Bolo world"` with clipboard intact; text password + numeric PIN `EditText` → `PASSWORD_BLOCKED` untouched; own-app `EditText` → `OWN_APP_SKIPPED`), `lintDebug` 0 errors, R8 release APK `2.8 MB`, live emulator Setup state screenshots (`docs/previews/chunk3/chunk3-setup-{a11y,enabled,auto-disabled}.png`), real Settings (`AccessibilitySettingsActivity` & `SpaActivity` App Info) launch verified, zero crashes in `logcat`.
- **Honest Untested Notes:**
  - End-to-end auto-paste inside real WhatsApp / OnePlus OxygenOS sideloaded Restricted Settings unlock requires physical OnePlus 11R owner verification (verified against Android 16 framework `EditText` + Accessibility service binding on `emulator-5554`).
- **Next Step:** Commit Chunk 3 locally (unpushed until gate approval), bind `Evidence commit`, run `sads-gate.mjs`, and **STOP** for Owner approval at Chunk 3 Gate.


---

## 2026-12-28 17:06 +06:00 — Chunk 3 Gate Approved, Closed, Checkpointed & Pushed (Keystore Setup Pending for GitHub Release)
- **Owner Approval:** `"Approved and release on GitHub so I can install/update on my phone"` (2026-12-28) — Chunk 3 Accessibility auto-paste, password/PIN guard, OS-update disable detector & Restricted Settings guide approved (`30752bed8895`).
- **Deterministic Gate:** `sads-gate.mjs --project . --trust-project --allow-cmd "./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease"` → **`SADS GATE: PASS`** (exit `0`, evidence bound to `30752bed8895`).
- **Checkpoint & Push:** Pushing Chunk 3 + gate closure to `origin/main` and tagging `sads-checkpoint-chunk3-20261228-1706`.
- **GitHub Release Preflight Check (`gh secret list`, `gh release list`, `~/.bolo-keys/`):**
  - Found **0 releases** and **0 GitHub Actions secrets** (`BOLO_KEYSTORE_BASE64`, `BOLO_KEY_ALIAS`, `BOLO_KEYSTORE_PASSWORD`, `BOLO_KEY_PASSWORD` missing; `~/.bolo-keys/bolo-release.jks` does not exist yet).
  - Refused cutting an unsigned or debug-key release because Android + `ApkIntegrityVerifier` require persistent certificate continuity for future 1-tap in-app updates, and owner passwords must never enter agent commands/logs/git.
  - `.github/workflows/release.yml` & `Android CI` (`actions/checkout@v7`, `actions/setup-java@v6`, `gradle/actions/setup-gradle@v6`, `softprops/action-gh-release@v3`) verified valid & passing (`v7.0.1`, `v6.3.0`, `v6.5.0`, `v3.1.1`).
- **Next Step:** Owner runs the 2 interactive commands in `docs/RELEASE-SIGNING.md` (creating `~/.bolo-keys/bolo-release.jks` + uploading the 4 GitHub secrets), then agent tags & pushes `v0.3.0` (`versionCode=300`) so GitHub Actions builds and publishes signed `bolo-v0.3.0.apk` + `SHA256SUMS.txt`.


---

## 2026-12-28 17:19 +06:00 — Signed GitHub Release `v0.3.0` Published & Live-Verified on Android 16
- **Agent / Model:** Antigravity
- **Trigger:** Owner completed 1-time Release Keystore + uploaded all 4 GitHub Secrets and requested `"release v0.3.0 দাও"`.
- **Preflight & Build:** Verified all 4 secrets present (`gh secret list`: `BOLO_KEYSTORE_BASE64`, `BOLO_KEY_ALIAS`, `BOLO_KEYSTORE_PASSWORD`, `BOLO_KEY_PASSWORD`) without printing values; created and pushed annotated tag `v0.3.0`. GitHub Actions `.github/workflows/release.yml` (`Run 52283175386`) succeeded in `2m55s`.
- **Live Verification Evidence (EXTRACTED):**
  - Release URL: `https://github.com/SHAHID8142/bolo-voice-app/releases/tag/v0.3.0` (`isDraft: false`, `isPrerelease: false`, `publishedAt: 2026-12-28T11:17:08Z`).
  - Assets verified: `bolo-v0.3.0.apk` (`2,919,116 B`), `SHA256SUMS.txt` (`82 B`, SHA-256 `1929e2ea7b0f40e12f7db0a810198b1f47d3045c2e57120946b4c04cb555cf1b`), `releases/latest` JSON returns `v0.3.0`.
  - Downloaded asset checked with `shasum -a 256` (exact match) and `apksigner verify --print-certs` (`CN=Shahidul Islam, O=Bolo, C=BD`, SHA-256 `1c3a73d7a895fe6ae11dfe3831a35a1e7ef70257e8213031ff7bb5448436a0a1`).
  - Installed `com.shahidul.bolo` (`versionCode=300`, `versionName=0.3.0`) on `emulator-5554` (Android 16), opened `Setup -> App updates -> Check` → live UI displayed `"You're up to date (v0.3.0)."` with zero R8 crashes in `logcat`.
- **Next Step:** Owner installs `bolo-v0.3.0.apk` once on OnePlus 11R (replacing/separate from `.debug`), then say `"Start Chunk 4"` to begin Room 30-day history, Retry Queue, & Voice Snippets.


---

## 2026-12-28 17:40 +06:00 — Signed GitHub Release `v0.3.1` Published & Live 1-Tap In-App Update (`v0.3.0 -> v0.3.1`) Verified
- **Trigger:** Owner reported `App not installed.` on OnePlus 11R with `v0.3.0` (`v3`+`SourceStamp` signing) and raw `**Full Changelog**` markdown in old debug updater view.
- **Changes (`ebc4378`):**
  - `app/build.gradle.kts`: Configured `enableV1Signing = true`, `enableV2Signing = true`, `enableV3Signing = false` so signed releases match the exact `APK Signature Scheme v2` block used by working debug builds while preserving owner's `bolo-release.jks` cert (`1c3a73d7a895...`).
  - `updater/UpdateContractParser.kt` + `UpdaterSecurityTest.kt`: Sanitized release note Markdown (`**`, `` ` ``, `#`) so updater cards render plain text.
- **Verification Evidence (EXTRACTED):**
  - `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleRelease` → `BUILD SUCCESSFUL in 1m 30s` (`20/20` unit tests PASS, 0 lint errors).
  - GitHub Actions `.github/workflows/release.yml` (`Run 52286406173`, `2m54s`) published [`v0.3.1`](https://github.com/SHAHID8142/bolo-voice-app/releases/tag/v0.3.1): `bolo-v0.3.1.apk` (`2,932,671 B`, SHA-256 `a547b755d1012291dddc3f210740698d49ec69267b1ae692d2dad86a11c4e968`) + `SHA256SUMS.txt` (`82 B`), `apksigner verify` `v2=true, v3=false` PASS.
  - **Live Android 16 1-Tap Update Test (`emulator-5554`):** Launched `Bolo v0.3.0` (`Build 300`) → `Setup → App updates → Check` detected `v0.3.1` → `Download` verified SHA-256 + cert → `Install` opened `com.google.android.packageinstaller` (`Update this app? Bolo`) → `Update` upgraded cleanly in-place to `com.shahidul.bolo` `versionCode=301`, `versionName=0.3.1` (`Build 301`).
- **Next Step:** Owner installs `bolo-v0.3.1.apk` on OnePlus 11R (or connects via USB `adb` if OxygenOS still rejects with a hidden `INSTALL_FAILED_*` code), then proceed to **Chunk 4**.


---

## 2026-12-28 17:51 +06:00 — `D-18` Pivot: Remove `BIND_ACCESSIBILITY_SERVICE` & Release Clean `v0.3.2`
- **Trigger:** Physical OnePlus 11R screenshot proved Google Play Protect Enhanced Fraud Protection (`App blocked to protect your device` with only `Got it`, no `Install anyway`) hard-blocks sideloading any APK declaring `BIND_ACCESSIBILITY_SERVICE`. Owner chose `"পথ ২"` (`D-18`).
- **Pivot & Cleanup Applied (Rollback preserved on `sads-checkpoint-chunk3-20261228-1706`):**
  - Updated `docs/DECISIONS.md` (`D-18`), `docs/PLAN.md`, `docs/CONTRACT.md`, `docs/BUILD-STATE.md`, `docs/INDEX.md`, `HANDOFF.md`.
  - Removed `BoloPasteAccessibilityService`, `AccessibilityPasteGuard`, `accessibility_service_config.xml`, `BIND_ACCESSIBILITY_SERVICE` manifest entry, `BoloAccessibilitySetupCard.kt`, `accessibilityWasEnabled` pref, and Accessibility tests (`AccessibilityPasteGuardTest`, `AccessibilityAutoPasteInstrumentedTest`, unused `androidTestImplementation` dependencies).
  - Retained clean clipboard-first delivery (`DeliveryMessageFormatter`), `SYSTEM_ALERT_WINDOW` Restricted Settings guide (`RestrictedSettingsUnlockCard`), and Markdown-cleaned updater notes (`v0.3.2`).
- **Verification Evidence (EXTRACTED):**
  - `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` → `BUILD SUCCESSFUL in 1m 28s` (`103 actionable tasks: 103 executed`; `17/17` unit tests PASS: `DictationStateMachineTest` 5/5, `GeminiPipelineTest` 7/7, `UpdaterSecurityTest` 5/5; `lintDebug` 0 errors; `ZERO_ACCESSIBILITY_IN_RELEASE_MANIFEST`; all Kotlin files `< 500` lines, max `488`).
- **Next Step:** Commit, tag `v0.3.2`, publish via `.github/workflows/release.yml`, verify live APK on Android 16 + hand over to owner for OnePlus 11R install before Chunk 4.


---

## 2026-12-28 18:30 +06:00 — Chunk 4 & `D-19` Home Studio Redesign + Local Room History & Offline Queue
- **Trigger:** Owner tested live `v0.3.2` on physical OnePlus 11R (`"তোমার আমার সোনার বাংলা..."`), reported overlay popup + bar clashing inside the app, messy unorganized Home page, unclear local History storage + missing Search, and Stage 2 `HTTP 503` on Mobile Data (`AQ.` key authenticated cleanly). Owner approved **`A`** (`D-19`).
- **Changes Applied:**
  - **Zero In-App Overlay Overlap (`OverlayKeepAliveService.kt`):** Combined `BoloSessionHolder.appInForeground` cleanly into both `observeForegroundVisibility()` and `observeSessionForControlBar()` so floating orb, Quick Ball, and overlay control bar strictly dismiss/hide whenever Bolo is in the foreground, even during active in-app recording.
  - **`Home | History | Modes | Setup` Navigation & Home Studio (`BoloHomeScreen.kt`, `BoloDictateTab.kt`, `MainActivity.kt`):** Material 3 bottom `NavigationBar` with `Queued` badge, persistent top header with clickable `Orb Active / Orb Off` toggle pill, single focused `Voice Studio` card morphing cleanly in-place between `Tap to Speak / Edit Clip` and 14-bar active `RecordingControlBar`, compact quick preset strip, Latest Result card, and `Recent history` preview.
  - **Local Room History & Search (`BoloDatabase.kt`, `HistoryEntities.kt`, `BoloDaos.kt`, `HistoryRepository.kt`, `BoloHistoryTab.kt`, `HistoryQueueAndSheet.kt`):** Added Room `2.8.5` + KSP `2.3.6` (`bolo.db` strictly excluded from backup via `allowBackup="false"` & `data_extraction_rules.xml`), instant SQL Search across `finalText`/`rawTranscript`/`modeLabel`/`outputLanguage`, `All | Pinned | Queued` chips, local privacy banner, Pin/Copy/Share/`Final/Raw`/Delete/Re-process bottom sheet, and `30d | 60d | 90d | Forever` retention picker (`OverlayPrefs`, `BoloSetupTab`).
  - **Offline Retry Queue & Voice Snippets (`SegmentDiskStore.kt`, `OfflineQueueRetryWorker.kt`, `SnippetExpander.kt`, `VoiceSnippetsSection.kt`):** Offline-failed sessions move safely to `filesDir/outbox/<sessionId>` + Room `pending_sessions` and schedule WorkManager `CONNECTED` retry (`Retry Now` & `Discard` in History); Voice Snippets expand deterministically in `DictationPipeline` (preserving `$` / `\`).
  - **Gemini Key Diagnostics & Stage 2 `503` Resilience (`GeminiRestClient.kt`, `DictationPipeline.kt`, `BoloAiSettingsCards.kt`):** Updated key label to `Gemini API key (AQ.... or AIza...)`, raised key test timeout `12_000 -> 25_000 ms`, separated `SocketTimeoutException` / `UnknownHostException`, and added automatic Stage 2 Flash fallback (`settings.stage2Model -> gemini-3.5-flash-lite -> gemini-3.5-flash`) before falling back to Stage 1 transcript.
- **Verification Evidence (EXTRACTED):**
  - `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` → `BUILD SUCCESSFUL in 1m 24s` (`22/22` JVM tests PASS: `DictationStateMachineTest` 6/6, `GeminiPipelineTest` 7/7, `HistoryAndSnippetTest` 4/4, `UpdaterSecurityTest` 5/5; zero compiler warnings; `lintDebug` 0 errors; release APK `3,223,913 B`; `ZERO_ACCESSIBILITY_IN_RELEASE_MANIFEST`; max Kotlin file `494` lines).
  - Live Android 16 (`emulator-5554`): verified `Orb Active` visible on launcher, then `Window #6 ... mViewVisibility=0x8` (`View.GONE`) with zero overlay control bar while recording in-app; captured `docs/previews/chunk4/*.png` across Light & Dark themes.
- **Next Step:** Owner Gate approval (`Approve` / `release v0.4.0`) before publishing signed `v0.4.0` release for OnePlus 11R burn-in.


---

## 2026-12-28 18:49 +06:00 — Signed GitHub Release `v0.4.0` Published & Live 1-Tap Update (`v0.3.2 -> v0.4.0`) Verified
- **Trigger:** Owner approved Chunk 4 Gate (`"Approved"`).
- **Release Pipeline & Asset Verification (`EXTRACTED`):**
  - Tagged `sads-checkpoint-chunk4-20261228-1832` & `v0.4.0` (`264a026`) and pushed cleanly to `origin/main`.
  - GitHub Actions `.github/workflows/release.yml` (`Run 5229573...`, `4m17s`) published [`v0.4.0`](https://github.com/SHAHID8142/bolo-voice-app/releases/tag/v0.4.0): `bolo-v0.4.0.apk` (`3,249,946 B`, SHA-256 `8611f9b3844b390cf1b03ea773a59a102d778717cc1dfd68f61ea504fb3927b1`) + `SHA256SUMS.txt` (`82 B`).
  - Verified `shasum -a 256 -c SHA256SUMS.txt` (`OK`) and `apksigner verify --verbose --print-certs` (`APK Signature Scheme v2: true`, `v3: false`, `CN=Shahidul Islam, O=Bolo, C=BD`, SHA-256 `1c3a73d7a895fe6ae11dfe3831a35a1e7ef70257e8213031ff7bb5448436a0a1`).
- **Live Android 16 1-Tap In-App Update (`emulator-5554`):**
  - `Bolo v0.3.2` (`Build 302`) `Setup -> App updates -> Check` found `v0.4.0` -> `Download` displayed `"Verified SHA-256 & signing certificate. Ready to install v0.4.0."` -> `Install` opened `com.google.android.packageinstaller` (`Update this app?`) -> upgraded in-place to signed `com.shahidul.bolo` `versionCode=400`, `versionName=0.4.0`, and cold-launched `Voice Studio` + 4-tab `NavigationBar` in `420ms` with zero R8 crash.
- **Next Step:** Owner updates to `v0.4.0` on OnePlus 11R and replies `"Start Chunk 5"` (Launchers + Backup/Import + Final Ship polish) after real-device testing.


---

## 2026-12-28 19:24 +06:00 — `D-20` Single Movable Orb Redesign & Pipeline Speed Optimization (`v0.4.1`)
- **Trigger:** Owner tested `v0.4.0` on physical OnePlus 11R (`media_1798462729476_95bcb1bb.jpg`), reported the immovable bottom overlay `barView` blocks screen view redundantly while the movable orb already displays live status, chose **Option 1**, and asked to speed up processing.
- **Changes Applied:**
  - **Single Movable Overlay Orb (`OverlayKeepAliveService.kt`, `OverlayWindowHosts.kt`, `FloatingVoiceOrb.kt`, `QuickBallMenu.kt`):** Completely removed `barView` (`controlBarParams`) from external overlay rendering; added `OrbUiState.SENDING` spinner inside the movable orb; anchored `QuickBallMenu` dynamically above or below the orb's actual screen frame using `BOTTOM`/`TOP` gravity with contextual `Send Now`, `Undo`, `Discard`, or `Stop & Save`. `RecordingControlBar` stays strictly inside Bolo's in-app `Voice Studio`.
  - **Customizable Finish Behavior (`BoloModels.kt`, `OverlayPrefs.kt`, `BoloSetupTab.kt`, `DictationStateMachine.kt`, `MicRecordingService.kt`):** Added `RecordingFinishAction` (`READY_PILL` | `AUTO_SEND` | `AUTO_OPEN_MENU`) selector under `Setup -> Floating Orb behavior`.
  - **Processor / Pipeline Speed (`OverlayPrefs.kt`, `DictationPipeline.kt`, `DeliveryModels.kt`, `GeminiRestClient.kt`, `OpusAudioEncoder.kt`):** Upgraded Stage 2 default to `gemini-3.5-flash-lite` (with one-time auto-migration from default `gemini-3.8-flash`), lowered Stage 2 timeout to `7s`, enabled TLS `Connection: keep-alive` socket reuse, eliminated `OpusAudioEncoder` `0L` busy-wait polling (`32 KB` buffer + `1.5ms` dequeue timeout), preloaded Room snippets concurrently during Stage 1, and added `STT X.Xs + Polish Y.Ys` latency display.
- **Verification Evidence (EXTRACTED):**
  - `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` → `BUILD SUCCESSFUL in 1m 41s` (`23/23` JVM tests PASS: `DictationStateMachineTest` 7/7, `GeminiPipelineTest` 7/7, `HistoryAndSnippetTest` 4/4, `UpdaterSecurityTest` 5/5; `lintDebug` 0 errors; `3,240,297 B` release APK; max Kotlin file `495` lines).
  - Live Android 16 (`emulator-5554`): `dumpsys window` verified zero bottom `barView` window; `v041-launcher-quickball.png` shows orb-anchored Quick Ball cleanly above the orb leaving bottom launcher icons/dock unobstructed.
- **Next Step:** Tag and publish **`v0.4.1`** via signed GitHub Actions workflow (`release.yml`), verify release APK checksum & signature, and verify in-app update readiness.


---

## 2026-12-29 11:20 +06:00 — `D-21` Option A Audit, Backend Fixes & UI/UX Recovery (`feat/v0.5-reliability-ux-polish`)
- **Trigger:** Owner audited the prior autonomous `v0.5` branch (`feat/v0.5-reliability-ux-polish`), reported UI/UX regressions and asked to verify, compare against requirements, and fix cleanly without touching `main`. Owner approved **`Option A`** (`D-21`).
- **Root Fixes & Upgrades Applied on `feat/v0.5-reliability-ux-polish`:**
  - **Backend Bug Fixes & File Splits (`SegmentTranscriptCache.kt`, `SegmentSilenceTrimmer.kt`, `DiagnosticsStore.kt`, `BoloDiagnosticsCard.kt`, `DictationPipeline.kt`, `PipelineStageRunner.kt`, `PipelineSupport.kt`, `BoloSessionHolder.kt`, `BoloModels.kt`):**
    - Fixed `T11` interleaved uncached/cached merge-order bug (`groupContiguousUncachedRuns` + `awaitInFlightAndSnapshot()` with `12_000L` ms timeout) and bounded Stage 1 pipeline deadline (`120_000L` ms).
    - Replaced whole-file `readBytes()` in `SegmentSilenceTrimmer` with streaming `32 KB` `FileInputStream` chunks and aligned leading/trailing caps (`80ms` + `270ms` = `350ms`).
    - Added disk persistence (`bolo_diagnostics_prefs`, backup-excluded) for `DiagnosticsStore` ring buffer and replaced deprecated `LocalClipboardManager` in `BoloDiagnosticsCard.kt`.
    - Extracted `PipelineStageRunner` (< 290 lines) and fixed exhaustive-`when` compiler warning (`0` warnings).
    - Added `BoloModeSpec.shortLabel` and `BoloModeCatalog.effectiveOutputLanguage(...)` so `Prompt Agent` enforces and displays `English (auto)` consistently everywhere.
  - **Tucked Edge-Handle Orb & Status Ring (`OrbTuckPolicy.kt`, `FloatingVoiceOrb.kt`, `OverlayKeepAliveService.kt`, `OrbServiceHelpers.kt`):**
    - Rebuilt `T14` tucked orb from the broken thin white line into a `34dp × 52dp` translucent edge handle tab displaying the Bolo emblem + vermilion pending-segment dot, keeping `WRAP_CONTENT` shadow bleed padding untouched, anchoring `systemGestureExclusionRects` cleanly on the docked edge center (`computeGestureExclusionBox`), waking smoothly on first tap, and aligning `OrbStatusRingCanvas` inside the padded `58dp` awake box.
  - **Clean Single-Nav `Bolo Studio` (`T16`) & Compact `History` (`T17`) (`BoloHomeScreen.kt`, `BoloDictateTab.kt`, `StudioEntryCards.kt`, `StudioBottomDock.kt`, `BoloHistoryTab.kt`, `BoloHistoryDetailSheet.kt`, `HistoryQueueAndSheet.kt`, `QuickBallMenu.kt`, `MainActivity.kt`):**
    - Removed duplicate top-bar `History`/`Settings` icons; added scrollable studio feed with `Copy`, `Refine by Voice`, `Switch Mode`, `Final / Raw`, compact `EN/BN/Auto` metadata (`tnum`), `MoreModesBottomSheet`, and pinned thumb-zone `Tap to Speak | Edit Clip` dock with `Refining... Cancel`.
    - Rebuilt `BoloHistoryTab` into clean 3-line cards with 1-tap `Copy`, `Retry Queue Now` banner action, and one unified `HistoryDetailSheet` (`Final / Original`, selectable text, `Copy`, `Share`, `Pin/Unpin`, `Delete`, Priority 1-tap `Re-process`, and inline expandable `More modes & tone`).
- **Verification Evidence (EXTRACTED after final Kotlin edit):**
  - `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` -> `BUILD SUCCESSFUL in 1m 31s` (`106 actionable tasks: 106 executed`; `0` Kotlin warnings).
  - Unit tests: **`72/72` PASS** (`0` failed, `0` skipped) across 12 test classes.
  - Lint: **`0` errors** (`35` non-blocking warnings).
  - Build outputs: `app/build/outputs/apk/debug/app-debug.apk` (`38,001,929` B), `app/build/outputs/apk/release/app-release-unsigned.apk` (`3,338,645` B).
  - File hygiene: All `app/src/main/java` Kotlin files `< 500` lines (max `496` `DictationStateMachine.kt`); `0` `BIND_ACCESSIBILITY_SERVICE` entries; `0` hardcoded secrets; `0` emojis in UI strings.
  - Live Android 16 (`emulator-5554`): Verified Home (`Bolo Studio` Light & Dark, empty & populated, `Prompt Agent` English lock, `More` sheet), History (3-line cards + unified `HistoryDetailSheet`), Setup (`Diagnostics & Device Health`), tucked `34dp × 52dp` edge handle orb on launcher, awake orb, and Quick Ball menu (`Everyday | Prompt | Compose | ...` unclipped).
- **Next Step:** Pushed cleanly to `origin/feat/v0.5-reliability-ux-polish` (`main` untouched). Awaiting owner OnePlus 11R validation and merge approval for `v0.5.0`.


---

## 2026-12-29 11:36 +06:00 — Merge `feat/v0.5-reliability-ux-polish` -> `main` & Cut Signed `v0.5.0` Release
- **Trigger:** Owner ordered `"now merge to the main and release."`
- **Merge & Hygiene Verified:**
  - Merged `feat/v0.5-reliability-ux-polish` (`4554775`) cleanly into `main` (`f63a872`, `--no-ff`, zero merge conflicts).
  - Audited `git diff main..feat/v0.5-reliability-ux-polish -- app/src/main/AndroidManifest.xml`: only `SendKeepAliveService` (`specialUse`, `active_dictation_upload`) added; zero `BIND_ACCESSIBILITY_SERVICE` entries (`ZERO_ACCESSIBILITY_OK`).
  - Confirmed all 4 GitHub Release signing secrets present (`BOLO_KEYSTORE_BASE64`, `BOLO_KEYSTORE_PASSWORD`, `BOLO_KEY_ALIAS`, `BOLO_KEY_PASSWORD`) via `gh secret list`.
- **Next Step:** Run final verification gate on `main`, commit release metadata, tag `sads-checkpoint-v05-20261229-1136` + annotated `v0.5.0`, push `main` and `v0.5.0`, wait for `.github/workflows/release.yml` to publish `bolo-v0.5.0.apk`, verify checksum + signing cert (`v2=true, v3=false`), and test live in-app update (`v0.4.1 -> v0.5.0`) on Android 16.


---

## 2026-12-29 13:10 +06:00 — Battery Drain Autopsy & `v0.5.1` Power Optimization Hotfix
- **Trigger:** Owner reported `"the app is draining too much battery can you check and fix."` on OnePlus 11R after installing `v0.5.0`.
- **Root Causes Identified (SADS Autopsy + Live Android 16 Profiling):**
  1. **Overlay Compose lifecycle stayed `RESUMED` 24/7 (including Screen OFF & inside Bolo):** `OverlayLifecycleOwner` remained permanently in `Lifecycle.State.RESUMED` even when the phone screen turned off or `orbHost` was `View.GONE` inside Bolo, keeping Compose's frame clock / recomposer awake on OxygenOS.
  2. **Root-tree 13.3 Hz recomposition + GPU blur shadow thrashing during recording:** `PcmAudioRecorder` emitted RMS/timer every `75ms` into `DictationStateMachine.state`, causing `MainActivity` + `BoloHomeScreen` + `BoloDictateTab` + `RecordingControlBar`'s two-layer GPU `dropShadow` to re-rasterize 13 times/sec (`85.37%` janky frames measured in live 4s recording on `emulator-5554`).
  3. **Unbounded `OfflineQueueRetryWorker` retries:** Permanent failures (`HTTP 400/401/403/429`, missing key) returned `Result.retry()` forever in background WorkManager, repeatedly waking cellular/Wi-Fi radios.
  4. **Unthrottled `GeminiRestClient.preWarm()` + Redundant `systemGestureExclusionRects` IPC:** Fired a HEAD TLS wake on every single clip start and re-submitted `setSystemGestureExclusionRects` on every layout pass.
  5. **UX nudge:** `BoloDiagnosticsCard` showed a red error warning unless Android Battery Optimization was set to `Unrestricted`, pushing OnePlus 11R users into unrestricted standby drain even when Balanced mode works.
- **Fixes Applied (`v0.5.1`):**
  - `OverlayLifecycleOwner.kt` & `OverlayKeepAliveService.kt`: Added `setActive(active)` (`ON_PAUSE`/`ON_STOP` when screen OFF, inside Bolo, or fullscreen landscape; `ON_START`/`ON_RESUME` only when visibly on screen) + `ACTION_SCREEN_OFF` / `ACTION_SCREEN_ON` `BroadcastReceiver` + `lastExclusionKey` dedupe guard.
  - `DictationModels.kt`, `DictationStateMachine.kt`, `PcmAudioRecorder.kt`, `RecordingControlBar.kt`, `StudioBottomDock.kt`, `OrbServiceHelpers.kt`: Split 10 Hz (`100ms`) `LiveAudioMetrics` out of `DictationSessionState` into a lock-free `liveMetrics` flow collected only by leaf timer/waveform composables, and separated `RecordingControlBar`'s static GPU `boloFloatingShadow` backdrop from `LiveRecordingHeaderAndWave`.
  - `OfflineQueueRetryWorker.kt` & `BoloSessionHolder.kt`: Added `isErrorRetryableInBackground(...)` (stops background retries on `400/401/403/404/429`/missing key) and capped `MAX_BACKGROUND_RETRY_ATTEMPTS = 4`.
  - `GeminiRestClient.kt`: Added `PRE_WARM_COOLDOWN_MS = 180_000L` (3-minute cooldown) to `preWarm()`.
  - `BoloDiagnosticsCard.kt`: Changed Battery Optimization health row to treat `Balanced` as healthy/recommended and only suggest `Unrestricted` if OxygenOS actually kills the orb.
  - `BatteryOptimizationPolicyTest.kt`: Added 3 unit tests covering pre-warm cooldown, WorkManager retry cap/permanent-error filtering, and decoupled `liveMetrics` non-churn.
- **Verification Evidence (EXTRACTED):**
  - `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` -> `BUILD SUCCESSFUL in 1m 26s` (`75/75` unit tests PASS, `0` failed, `0` skipped; `0` Kotlin warnings; `lintDebug` `0` errors / `35` warnings; max Kotlin file `497` lines `< 500`).
  - Live Android 16 (`emulator-5554`): Idle tucked orb `Total frames rendered: 0`, `0%` CPU across all threads; on `KEYCODE_SLEEP`, overlay window immediately switched to `visibility=8` (`View.GONE`) with Compose lifecycle stopped.
- **Next Step:** Commit on `main`, tag `v0.5.1` (`versionCode=501`), push & publish signed GitHub Release.


---

## 2026-12-29 13:20 +06:00 — Full Zero-Trust Audit & Hardening Release (`v0.5.2`)
- **Trigger:** Owner ordered `"run zero Trust Audit and fix eveerything one by one. audit all aspect, state, imagine all situation and especially DO NOT MAKE MISTAKES."`
- **Zero-Trust Findings Fixed (`ZT-01`..`ZT-09`):**
  - `ZT-01` (`PcmAudioRecorder.kt`, `MicRecordingService.kt`): Added synchronous `forceAbortAndRelease()` invoked from `MicRecordingService.onDestroy()` when `recordingActive == true`, preventing hardware `AudioRecord` / audio-focus leaks and permanently stuck `RECORDING_*` state if the OS kills the service mid-capture.
  - `ZT-02` (`MainActivity.kt`): Raised `observeRecentHistory(3)` -> `observeRecentHistory(10)` to match `BoloDictateTab`'s 10-card Studio feed.
  - `ZT-03` (`OverlayKeepAliveService.kt`, `OrbServiceHelpers.kt`): Wrapped `windowManager.addView(...)` in `runCatching` and added `Settings.canDrawOverlays(this)` re-check in `syncOverlayVisibility()` so revoking overlay permission at runtime cleanly stops the service instead of crashing with `BadTokenException` / `SecurityException`.
  - `ZT-04` (`SendKeepAliveService.kt`, `BoloSessionHolder.kt`): Guarded `launchSend()` against empty segments and added `stopRequested` / `ACTION_STOP` handling inside `SendKeepAliveService.onStartCommand()` so `startForeground()` always completes before `stopSelf()`, eliminating Android 12–16 `ForegroundServiceDidNotStartInTimeException` races.
  - `ZT-05` (`GitHubReleaseUpdater.kt`, `BoloUpdateController.kt`): Resolved relative `Location` redirects against `URL(currentUrl)` before enforcing `isTrustedHttpsUrl(...)`, and set `forceBypassEtag = true` on manual user `Check` taps so manual checks never return stale cached `304` responses.
  - `ZT-06` (`OpusAudioEncoder.kt`): Replaced partial-prone `InputStream.skip()` in `TrimmedPcmReader` with exact 2-byte-aligned `FileChannel.position(start)` + guaranteed stream close on error, preventing 16-bit PCM byte-misalignment noise.
  - `ZT-07` (`SegmentTranscriptCache.kt`, `BoloSessionHolder.kt`, `SegmentTranscriptCacheTest.kt`): Added `CoroutineStart.LAZY` + `isJobTracked` ownership check + `releaseJob` cleanup in `finally` so a late background pre-transcription can never re-insert a transcript after `Undo`/`Cancel`.
  - `ZT-08` (`MainActivity.kt`): Added monotonic `initialTabNonce` so repeated Quick Ball shortcuts to the same tab (e.g., `History` -> `Home` -> `History`) always navigate reliably.
  - `ZT-09` (`DailyUpdateCheckWorker.kt`, `OverlayKeepAliveService.kt`, `SendKeepAliveService.kt`): Added API 33/34 SDK guards (`TIRAMISU` for `POST_NOTIFICATIONS`, `UPSIDE_DOWN_CAKE` for `FOREGROUND_SERVICE_TYPE_SPECIAL_USE`), fixing Android 12–13 compatibility and reducing `InlinedApi` lint warnings to `0`.
- **Zero-Trust Controls Verified Intact (Held):**
  - `AndroidManifest.xml` + `data_extraction_rules.xml` + `backup_rules.xml` + `file_paths.xml` (`allowBackup=false`, all backup/D2D domains excluded, zero `BIND_ACCESSIBILITY_SERVICE`, non-exported internal services, least-privilege `FileProvider`).
  - `ApiKeyVault.kt` (Tink `AES256_GCM_HKDF_4KB` + Android Keystore + AAD, masked `toString()`, header-only `x-goog-api-key`).
  - `ApkIntegrityVerifier.kt` + `UpdateContractParser.kt` (constant-time SHA-256, package match, anti-downgrade, cert match, HTTPS allowlist, immediate delete on reject).
  - `SnippetExpander.kt` (`Pattern.quote` + `Matcher.quoteReplacement`) & parameterized Room DAOs.
- **Verification Evidence (EXTRACTED):**
  - `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` -> `BUILD SUCCESSFUL` (`76/76` unit tests PASS, `0` failed, `0` skipped; `lintDebug` `0` errors / `32` warnings / `0` `InlinedApi`; `0` Kotlin warnings; max Kotlin file `492` lines `< 500`).
- **Next Step:** Commit on `main`, tag `v0.5.2` (`versionCode=502`), push & verify signed GitHub Release.
