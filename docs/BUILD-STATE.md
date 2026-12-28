# BUILD-STATE — বলো (Bolo)

- **Phase:** Roadmap
- **Archetype:** mobile-app
- **Track:** Full
- **Project Type:** Development / Backend & Process (native Android utility)
- **Chunk:** Pre-Chunk 1 — Contract Lock & Component Preview (Chunk 0 approved 2026-12-27)
- **Plan / PRD:** `docs/PLAN.md` (v2.0, 2026-12-28)
- **Contract Lock:** `docs/CONTRACT.md` (`0.1-draft` — awaiting owner lock before Chunk 1 code)
- **Checkpoint:** `sads-checkpoint-chunk0-20261228-1159` (pre-reorg verified Chunk 0 + v1 docs snapshot at `f72861b`)
- **Owner approval:** pending (PRD v2 + Contract Lock + Decision Inbox below; Chunk 0 gate approved 2026-12-27)
- **Remote:** `https://github.com/SHAHID8142/bolo-voice-app` (public, owner-authorised for gate pushes)

## Chunks

- [x] **Chunk 0** — Gemini model verification on owner's real voice (`gemini-transcribe-1` PASS in 2.37–2.66s; approved 2026-12-27; evidence in `docs/CHUNK0-RESULTS.md`)
- [ ] **Pre-Chunk 1 Gate** — Lock `docs/CONTRACT.md` + render & approve real Jetpack Compose Material 3 Expressive Component Preview (Light/Dark/Dynamic Color, Promito Bangla)
- [ ] **Chunk 1** — Floating Voice Orb, gestures, segment recording + crash recovery, Bluetooth mic, Quick Settings tile, OxygenOS onboarding
- [ ] **Chunk 2** — 2-stage Gemini pipeline (`gemini-transcribe-1` + Stage 2 Flash Promito Bangla & Manual Modes), Tink+Keystore API keys, custom vocab, clipboard, PT quota meter, fallback chain
- [ ] **Chunk 3** — Accessibility cursor-safe `ACTION_PASTE`, password-field block, Android 13–16 Restricted Settings Bangla guide
- [ ] **Chunk 4** — 30-day local history (search, pin, copy, share, mode re-process), zero-backup verification, Quick mode, fullscreen hide, offline queue, GitHub Actions + verified in-app auto-updater, 1-week OnePlus 11R burn-in
- [ ] **Chunk 5** — Ship (SADS red team, battery/memory check, signed Release APK, structured owner Ship approval)

## Decision Inbox (Pending Owner Sign-Off — Full Detail in `docs/DECISIONS.md`)

| ID | Decision | Recommendation / Default | Blocks |
|---|---|---|---|
| `D-01` | Final app name & immutable Android package ID | **"বলো (Bolo)"** + `com.shahidul.bolo` | Chunk 1 project scaffold & signing |
| `D-09` | Floating button gesture cleanup | Remove double-tap (for 0ms tap menu), add slide-inward-to-cancel + tap-to-toggle in menu | Chunk 1 gestures & Preview cues |
| `D-10` | Max session recording duration | **10 minutes** (warn at 9:00, auto-stop at 10:00 keeping segments) | Chunk 1 timer & warning UI |
| `D-11` | UI numeral system for timers/counts | **Bangla digits** (`০:৪২ • ৩টি অংশ`) consistently | Component Preview typography |
| `D-12` | Lock `docs/CONTRACT.md` (`v0.1`) + Android 16 SDK install | Lock contract + install API 36 platform/build-tools on this Mac for real Compose Preview + OnePlus 11R Preview APK | Component Preview build |

## Verified Machine & Repo Facts (2026-12-28)

- **App code:** None written yet (docs & Chunk 0 evidence only).
- **Local toolchain:** `openjdk@21` (`/opt/homebrew/opt/openjdk@21`), `android` CLI `1.1.17205650`, `adb`, `gradle`, `sdkmanager` installed. `$HOME/Library/Android/sdk` currently contains `platform-tools` + `licenses` only (API 36 platform + `build-tools` needed before compiling Preview/APK). No ADB device currently attached.
- **Evidence & Session History:** See `docs/LOG.md` (append-only) and `docs/CHUNK0-RESULTS.md`.
