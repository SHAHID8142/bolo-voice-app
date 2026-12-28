# BUILD-STATE — বলো (Bolo)

- **Phase:** Gate
- **Archetype:** mobile-app
- **Track:** Full
- **Project Type:** Development / Backend & Process (native Android utility)
- **Chunk:** 2 - Two-Stage Gemini Pipeline, Promito Bangla, Translate+Polish, Tink Key Vault & Clipboard (ready for gate approval 2026-12-28)
- **Plan / PRD:** `docs/PLAN.md` (v2.1, 2026-12-28)
- **Contract Lock:** `docs/CONTRACT.md` (`1.0 — LOCKED`, 2026-12-28)
- **Checkpoint:** `sads-checkpoint-chunk1b-20261228-1441` (pre-Chunk-2 verified rollback target; `039b56f` pushed to `origin/main`)
- **Preview evidence:** Live Android 16 emulator (`muqime_pixel` / `emulator-5554`) screenshots `docs/previews/chunk2/chunk2-dictate.png`, `docs/previews/chunk2/modes-dialog.png`, `docs/previews/chunk2/chunk2-modes-custom.png`, `docs/previews/chunk2/chunk2-setup-ai.png`, `docs/previews/chunk2/chunk2-setup-quota.png`, `docs/previews/chunk2/chunk2-setup-vocab.png`, `docs/previews/chunk2/chunk2-no-key-error.png`, `docs/previews/chunk2/after-dimmed-light.png`, `docs/previews/chunk2/after-dimmed-dark.png`, plus refreshed Compose Previews `docs/previews/chunk1/{orb,modes-translate}-{light,dark}.png`
- **Checks:** PASS — `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` (17/17 unit tests PASS across DictationStateMachineTest 5/5, GeminiPipelineTest 7/7, UpdaterSecurityTest 5/5; R8 release APK 2.8 MB PASS; 0 errors, 0 Kotlin warnings, 0 lint errors)
- **Check command:** `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`
- **Evidence:** Tink+Keystore `bolo_api_keys.enc` (`170 B` ciphertext, zero disk/logcat plaintext leaks), live `MediaCodec` multi-segment `0:41` (`2 segments`) → `184,727 B` `.ogg` compressed & temp wiped cleanly, `/v1beta/interactions` `requestCount: 1` PT quota meter (`2026-12-28`), persistent Custom Modes & Custom Vocabulary, unclipped 5.5s idle-dimmed (`0.78f`) orb shadow verified pixel-by-pixel in Light & Dark modes, 8/8 Compose Previews (`ERROR: None`), zero Bolo logcat crashes
- **Evidence commit:** pending
- **Owner approval:** pending (awaiting Chunk 2 Gate approval & owner live test with real Gemini API key on OnePlus 11R)
- **Remote:** `https://github.com/SHAHID8142/bolo-voice-app` (public, owner-authorised for gate pushes)

## Chunks

- [x] **Chunk 0** — Gemini model verification on owner's real voice (`gemini-transcribe-1` PASS in 2.37–2.66s; approved 2026-12-27; evidence in `docs/CHUNK0-RESULTS.md`)
- [x] **Contract Lock** — `docs/CONTRACT.md` v1.0 locked (2026-12-28) with S1–S15 state audit, English-only UI (`D-13`), and adaptive System/Light/Dark + Dynamic Color theme
- [x] **Component Preview** — Direction A ("Expressive Acoustic Studio", `D-15`) real Jetpack Compose components verified via 8 Light/Dark renders + live Android 16 emulator (`91e7364`, approved 2026-12-28)
- [x] **Chunk 1** *(Approved 2026-12-28 — `e5a0a36`, `sads-gate.mjs` PASS + Concept 1 Brand Upgrade `122ac3b`)* — Floating Voice Orb (`OverlayKeepAliveService`), S1–S15 touch & session state machine, 16 kHz crash-safe PCM segment store, `MicRecordingService`, Bluetooth SCO/BLE router, Quick Settings tile, interactive onboarding & upgraded Concept 1 Adaptive Icon + Floating Orb
- [x] **Chunk 1B** *(Approved 2026-12-28 — `3684a46`, `sads-gate.mjs` PASS)* — Verified In-App GitHub Releases Updater (ETag daily WorkManager 2.12.0 check, 3-gate anti-downgrade + SHA-256 + signing cert check, FileProvider install, Setup UI), GitHub Actions CI + signed release workflow (`vX.Y.Z`), Floating Orb unclipped two-layer `boloFloatingShadow` fix + SADS feedback issue `#2`, and pre-Chunk-2 performance/UX polish (`2.1 MB` R8 release, `-20%` PSS, auto-hide orb in-app, Quick Preset strip)
- [ ] **Chunk 2** *(Gate Pending — built, tested, & live-verified 2026-12-28; awaiting owner approval)* — 2-stage Gemini pipeline (`gemini-transcribe-1` Interactions API + Stage 2 Flash Promito Bangla & Manual Modes + Translate+Polish + Edit Clipboard + Re-roll), Tink+Keystore API keys, custom vocab, PT quota meter, fallback chain, clipboard handoff
- [ ] **Chunk 3** — Accessibility cursor-safe `ACTION_PASTE`, password-field block, Android 13–16 Restricted Settings English guide
- [ ] **Chunk 4** — 30-day local history (search, pin, copy, share, mode re-process), zero-backup verification, Quick mode, fullscreen hide, offline queue, 1-week OnePlus 11R burn-in
- [ ] **Chunk 5** — Ship (SADS red team, battery/memory check, signed Release APK, structured owner Ship approval)

## Decision Inbox

1. **Chunk 2 Gate Sign-Off:** Install [`app-debug.apk`](file:///Volumes/SSD/CODES/bolo-voice-app/app/build/outputs/apk/debug/app-debug.apk), test with a real Gemini API key on OnePlus 11R, and reply **Approve** (to push + tag Chunk 2 and start **Chunk 3: Accessibility Auto-Paste**) or list corrections.
2. **One-Time Release Keystore Setup (`docs/RELEASE-SIGNING.md`):** Whenever ready to cut the first `2.8 MB` signed GitHub Release APK (`v0.2.0`), run the 2 commands in `docs/RELEASE-SIGNING.md` locally outside the repo.

## Verified Machine & Repo Facts (2026-12-28)

- **Android Toolchain:** `openjdk@21`, `platforms/android-36`, `build-tools/36.0.0`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 31`, Gradle `9.1.0`, AGP `9.0.1`, Kotlin `2.3.20`, Compose BOM `2026.03.01`, `tink-android:1.24.0`, `datastore:1.3.0`, `work-runtime-ktx:2.12.0`, `org.json:json:20261213` (test-only).
- **Live Emulator:** `muqime_pixel` (`emulator-5554`) running live with updated `app-debug.apk`.
- **Release Signing Secrets:** None configured on `SHAHID8142/bolo-voice-app` yet (setup steps documented in `docs/RELEASE-SIGNING.md`).
- **Evidence & Session History:** See `docs/LOG.md` (append-only) and `docs/CHUNK0-RESULTS.md`.
