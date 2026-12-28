# BUILD-STATE — বলো (Bolo)

- **Phase:** Gate
- **Archetype:** mobile-app
- **Track:** Full
- **Project Type:** Development / Backend & Process (native Android utility)
- **Chunk:** 1B - Verified In-App Updater, GitHub Actions Signed Release & Floating Orb Shadow Fix
- **Plan / PRD:** `docs/PLAN.md` (v2.2, 2026-12-28 — Chunk 1B pulled forward per `D-17`)
- **Contract Lock:** `docs/CONTRACT.md` (`1.0 — LOCKED`, 2026-12-28)
- **Checkpoint:** `sads-checkpoint-brand-v1-20261228-1409` (pre-Chunk-1B verified rollback target; `122ac3b` pushed to `origin/main`)
- **Preview evidence:** Live Android 16 emulator (`muqime_pixel` / `emulator-5554`) screenshots `docs/previews/chunk1/chunk1b-light-orb-shadow-live.png`, `docs/previews/chunk1/chunk1b-setup-updater.png`, `docs/previews/chunk1/chunk1-overlay-live.png`, plus refreshed `docs/previews/chunk1/orb-light.png` and `docs/previews/chunk1/orb-dark.png`
- **Checks:** PASS — `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` (9/9 unit tests PASS across DictationStateMachineTest & UpdaterSecurityTest, R8 release APK PASS, 0 errors, 0 Kotlin warnings, 0 lint errors)
- **Check command:** `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`
- **Evidence:** Live Setup updater HTTP check (`docs/previews/chunk1/chunk1b-setup-updater.png`), Light & Dark unclipped two-layer orb shadow (`docs/previews/chunk1/chunk1b-light-orb-shadow-live.png`, `docs/previews/chunk1/chunk1-overlay-live.png`, `docs/previews/chunk1/orb-light.png`), JUnit XML reports (9/9 PASS), SADS feedback issue filed via `sads-feedback.mjs` (`https://github.com/SHAHID8142/shahid-aperio-design-skill/issues/2`, fingerprint `187307d8c6b5`), `ALL_LIVE_CHECKS_ZERO_CRASHES`
- **Owner approval:** pending (awaiting owner approval at Chunk 1B Gate; Chunk 1 & Brand v1 approved 2026-12-28)
- **Remote:** `https://github.com/SHAHID8142/bolo-voice-app` (public, owner-authorised for gate pushes)

## Chunks

- [x] **Chunk 0** — Gemini model verification on owner's real voice (`gemini-transcribe-1` PASS in 2.37–2.66s; approved 2026-12-27; evidence in `docs/CHUNK0-RESULTS.md`)
- [x] **Contract Lock** — `docs/CONTRACT.md` v1.0 locked (2026-12-28) with S1–S15 state audit, English-only UI (`D-13`), and adaptive System/Light/Dark + Dynamic Color theme
- [x] **Component Preview** — Direction A ("Expressive Acoustic Studio", `D-15`) real Jetpack Compose components verified via 8 Light/Dark renders + live Android 16 emulator (`91e7364`, approved 2026-12-28)
- [x] **Chunk 1** *(Approved 2026-12-28 — `e5a0a36`, `sads-gate.mjs` PASS + Concept 1 Brand Upgrade `122ac3b`)* — Floating Voice Orb (`OverlayKeepAliveService`), S1–S15 touch & session state machine, 16 kHz crash-safe PCM segment store, `MicRecordingService`, Bluetooth SCO/BLE router, Quick Settings tile, interactive onboarding & upgraded Concept 1 Adaptive Icon + Floating Orb
- [ ] **Chunk 1B** *(Gate — awaiting owner approval)* — Verified In-App GitHub Releases Updater (ETag daily WorkManager 2.12.0 check, 3-gate anti-downgrade + SHA-256 + signing cert check, FileProvider install, Setup UI), GitHub Actions CI + signed release workflow (`vX.Y.Z`), and Floating Orb unclipped two-layer `dropShadow` fix + SADS feedback issue `#2`
- [ ] **Chunk 2** — 2-stage Gemini pipeline (`gemini-transcribe-1` + Stage 2 Flash Promito Bangla & Manual Modes + Translate+Polish), Tink+Keystore API keys, custom vocab, clipboard, PT quota meter, fallback chain
- [ ] **Chunk 3** — Accessibility cursor-safe `ACTION_PASTE`, password-field block, Android 13–16 Restricted Settings English guide
- [ ] **Chunk 4** — 30-day local history (search, pin, copy, share, mode re-process), zero-backup verification, Quick mode, fullscreen hide, offline queue, 1-week OnePlus 11R burn-in
- [ ] **Chunk 5** — Ship (SADS red team, battery/memory check, signed Release APK, structured owner Ship approval)

## Decision Inbox

1. **Chunk 1B Approval Gate (blocking advance):** Approve Chunk 1B (Verified In-App Updater + Release CI + unclipped Floating Orb shadow fix) to push to `origin/main` and tag `sads-checkpoint-chunk1b-...`.
2. **One-Time Release Keystore Setup (`docs/RELEASE-SIGNING.md`):** Owner creates `~/.bolo-keys/bolo-release.jks` outside the repo, backs it up safely, and uploads the 4 GitHub Secrets so pushing tag `v0.1.1` builds the first signed Release APK for 1-tap OnePlus 11R updates (or proceed straight to Chunk 2 and tag `v0.2.0` once Chunk 2 lands).

## Verified Machine & Repo Facts (2026-12-28)

- **Android Toolchain:** `openjdk@21`, `platforms/android-36`, `build-tools/36.0.0`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 31`, Gradle `9.1.0`, AGP `9.0.1`, Kotlin `2.3.20`, Compose BOM `2026.03.01`, `work-runtime-ktx:2.12.0`, `org.json:json:20261213` (test-only).
- **Live Emulator:** `muqime_pixel` (`emulator-5554`) running live with updated `app-debug.apk`.
- **Release Signing Secrets:** None configured on `SHAHID8142/bolo-voice-app` yet (setup steps documented in `docs/RELEASE-SIGNING.md`).
- **Evidence & Session History:** See `docs/LOG.md` (append-only) and `docs/CHUNK0-RESULTS.md`.
