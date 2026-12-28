# BUILD-STATE — বলো (Bolo)

- **Phase:** Preview
- **Archetype:** mobile-app
- **Track:** Full
- **Project Type:** Development / Backend & Process (native Android utility)
- **Chunk:** Component Preview Gate (awaiting owner approval before Chunk 1 code; Chunk 0 approved 2026-12-27; Contract Lock v1.0 approved 2026-12-28)
- **Plan / PRD:** `docs/PLAN.md` (v2.1, 2026-12-28)
- **Contract Lock:** `docs/CONTRACT.md` (`1.0 — LOCKED`, 2026-12-28)
- **Checkpoint:** `sads-checkpoint-contract-lock-20261228-1256` (locked Contract v1.0 + PRD v2.1 pushed at `2fb8d3a`)
- **Preview evidence:** Live emulator `muqime_pixel` (`emulator-5554`) screenshot `docs/previews/chunk1/emulator-live.png` (edge-to-edge Dynamic Color verified) + 8 Direction A Light/Dark Compose renders `docs/previews/chunk1/*.png`; `./gradlew :app:assembleDebug :app:lintDebug` PASS (0 errors, 0 Kotlin warnings); APK `app/build/outputs/apk/debug/app-debug.apk` (gitignored)
- **Owner approval:** pending (Component Preview Gate — waiting on owner review of Compose Preview pane + OnePlus 11R click-test before Chunk 1 code)
- **Remote:** `https://github.com/SHAHID8142/bolo-voice-app` (public, owner-authorised for gate pushes)

## Chunks

- [x] **Chunk 0** — Gemini model verification on owner's real voice (`gemini-transcribe-1` PASS in 2.37–2.66s; approved 2026-12-27; evidence in `docs/CHUNK0-RESULTS.md`)
- [x] **Contract Lock** — `docs/CONTRACT.md` v1.0 locked (2026-12-28) with S1–S15 state audit, English-only UI (`D-13`), and adaptive System/Light/Dark + Dynamic Color theme
- [ ] **Component Preview** — Real Jetpack Compose Material 3 Expressive components (Light/Dark/System + Dynamic Color, English UI + Promito Bangla transcript sample)
- [ ] **Chunk 1** — Floating Voice Orb, gestures (S1–S15), segment recording + crash recovery, Bluetooth mic, Quick Settings tile, OxygenOS onboarding
- [ ] **Chunk 2** — 2-stage Gemini pipeline (`gemini-transcribe-1` + Stage 2 Flash Promito Bangla & Manual Modes), Tink+Keystore API keys, custom vocab, clipboard, PT quota meter, fallback chain
- [ ] **Chunk 3** — Accessibility cursor-safe `ACTION_PASTE`, password-field block, Android 13–16 Restricted Settings English guide
- [ ] **Chunk 4** — 30-day local history (search, pin, copy, share, mode re-process), zero-backup verification, Quick mode, fullscreen hide, offline queue, GitHub Actions + verified in-app auto-updater, 1-week OnePlus 11R burn-in
- [ ] **Chunk 5** — Ship (SADS red team, battery/memory check, signed Release APK, structured owner Ship approval)

## Decision Inbox

- No pending decisions blocking Component Preview (`D-01`, `D-09`, `D-10`, `D-11`, `D-12`, `D-13`, `D-14` all resolved 2026-12-28 — see `docs/DECISIONS.md`).
- Next owner gate: **Component Preview Approval** (after Compose Preview render + OnePlus 11R Preview APK click-test).

## Verified Machine & Repo Facts (2026-12-28)

- **App code:** None written yet (docs & Chunk 0 evidence only).
- **Local toolchain:** `openjdk@21` (`/opt/homebrew/opt/openjdk@21`), `android` CLI `1.1.17205650`, `adb`, `gradle`, `sdkmanager` installed. `$HOME/Library/Android/sdk` currently contains `platform-tools` + `licenses` only (API 36 platform + `build-tools` needed before compiling Preview/APK). No ADB device currently attached.
- **Evidence & Session History:** See `docs/LOG.md` (append-only) and `docs/CHUNK0-RESULTS.md`.
