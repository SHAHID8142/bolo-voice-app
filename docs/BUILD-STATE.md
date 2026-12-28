# BUILD-STATE — বলো (Bolo)

- **Phase:** Gate
- **Archetype:** mobile-app
- **Track:** Full
- **Project Type:** Development / Backend & Process (native Android utility)
- **Chunk:** 1 - Floating Voice Orb, S1-S15 Gestures, Segment Recording & Onboarding
- **Plan / PRD:** `docs/PLAN.md` (v2.1, 2026-12-28)
- **Contract Lock:** `docs/CONTRACT.md` (`1.0 — LOCKED`, 2026-12-28)
- **Checkpoint:** `sads-checkpoint-chunk1-20261228-1352` (owner-approved Chunk 1 pushed to `origin/main`; previous rollback `sads-checkpoint-preview-20261228-1326`)
- **Preview evidence:** Live Android 16 emulator (`muqime_pixel` / `emulator-5554`) screenshots `docs/previews/chunk1/brand-launcher-icon.png`, `docs/previews/chunk1/chunk1-app.png`, `docs/previews/chunk1/chunk1-overlay-live.png`, `docs/previews/chunk1/chunk1-quickball-live.png`, `docs/previews/chunk1/chunk1-recording-bar-live.png`, plus upgraded `docs/previews/chunk1/orb-light.png` & `docs/previews/chunk1/orb-dark.png`
- **Checks:** PASS — `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` (4/4 unit tests PASS, 0 errors, 0 Kotlin warnings, 0 lint errors)
- **Check command:** `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`
- **Evidence:** Live emulator screenshots (`docs/previews/chunk1/chunk1-app.png`, `docs/previews/chunk1/chunk1-overlay-live.png`, `docs/previews/chunk1/chunk1-quickball-live.png`, `docs/previews/chunk1/chunk1-recording-bar-live.png`); JUnit report `app/build/test-results/testDebugUnitTest/TEST-com.shahidul.bolo.DictationStateMachineTest.xml` (4/4 PASS); live PCM write (`999,848 B`) → atomic RIFF WAV join (`999,892 B`); Red-Team S13 revoked-mic hold PASS (`ZERO_BOLO_CRASHES`)
- **Evidence commit:** e5a0a36ed1a2
- **Owner approval:** approved (2026-12-28 — owner replied "Approve" at Chunk 1 Gate; Component Preview approved 2026-12-28)
- **Remote:** `https://github.com/SHAHID8142/bolo-voice-app` (public, owner-authorised for gate pushes)

## Chunks

- [x] **Chunk 0** — Gemini model verification on owner's real voice (`gemini-transcribe-1` PASS in 2.37–2.66s; approved 2026-12-27; evidence in `docs/CHUNK0-RESULTS.md`)
- [x] **Contract Lock** — `docs/CONTRACT.md` v1.0 locked (2026-12-28) with S1–S15 state audit, English-only UI (`D-13`), and adaptive System/Light/Dark + Dynamic Color theme
- [x] **Component Preview** — Direction A ("Expressive Acoustic Studio", `D-15`) real Jetpack Compose components verified via 8 Light/Dark renders + live Android 16 emulator (`91e7364`, approved 2026-12-28)
- [x] **Chunk 1** *(Approved 2026-12-28 — `e5a0a36`, `sads-gate.mjs` PASS)* — Floating Voice Orb (`OverlayKeepAliveService`), S1–S15 touch & session state machine, 16 kHz crash-safe PCM segment store, `MicRecordingService`, Bluetooth SCO/BLE router, Quick Settings tile, interactive onboarding & in-app capture fallback
- [ ] **Chunk 2** — 2-stage Gemini pipeline (`gemini-transcribe-1` + Stage 2 Flash Promito Bangla & Manual Modes + Translate+Polish), Tink+Keystore API keys, custom vocab, clipboard, PT quota meter, fallback chain
- [ ] **Chunk 3** — Accessibility cursor-safe `ACTION_PASTE`, password-field block, Android 13–16 Restricted Settings English guide
- [ ] **Chunk 4** — 30-day local history (search, pin, copy, share, mode re-process), zero-backup verification, Quick mode, fullscreen hide, offline queue, GitHub Actions + verified in-app auto-updater, 1-week OnePlus 11R burn-in
- [ ] **Chunk 5** — Ship (SADS red team, battery/memory check, signed Release APK, structured owner Ship approval)

## Decision Inbox

1. **Next Chunk Ordering (blocking start of next chunk):** Build **Option A — Chunk 1B** (Release Keystore + GitHub Actions signed release + verified In-App Updater for 1-tap APK updates on OnePlus 11R) next, or **Option B — Chunk 2** (Gemini 2-stage Promito Bangla + Translate & Polish)?

## Verified Machine & Repo Facts (2026-12-28)

- **Android Toolchain:** `openjdk@21` (`/opt/homebrew/opt/openjdk@21`, auto-detected by `gradlew`), `platforms/android-36`, `build-tools/36.0.0`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 31`, Gradle `9.1.0`, AGP `9.0.1`, Kotlin `2.3.20`, Compose BOM `2026.03.01`.
- **Live Emulator:** `muqime_pixel` (`emulator-5554`, `android-36.1/google_apis/arm64-v8a` from `/opt/homebrew/share/android-commandlinetools`) running live with `app-debug.apk` installed and Floating Orb active.
- **APK Output:** `app/build/outputs/apk/debug/app-debug.apk` (gitignored, freshly built & verified).
- **Evidence & Session History:** See `docs/LOG.md` (append-only) and `docs/CHUNK0-RESULTS.md`.
