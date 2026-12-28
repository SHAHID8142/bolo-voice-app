# Docs Index — বলো (Bolo)

Hot reading map for every agent and session (keep ≤80 lines; read hot tier first).

- **Project:** বলো (Bolo) — Native Android 16 Bangla–English voice dictation utility
- **Archetype / Track:** `mobile-app` / `Full`
- **Current Phase:** `Gate` — Chunk 1 complete and verified; awaiting owner approval (Contract Lock v1.0, Chunk 0 & Direction A Preview approved)
- **Target Phone:** OnePlus 11R, Android 16 (OxygenOS)
- **Last Updated:** 2026-12-28

## Reading Order (New Session / Handoff)

1. [`HANDOFF.md`](../HANDOFF.md) — Current handoff packet, exact next step, open blockers
2. [`AGENTS.md`](../AGENTS.md) — Canonical SADS block, project rules, Do-Not-Repeat list
3. [`docs/INDEX.md`](INDEX.md) — This map
4. [`docs/BUILD-STATE.md`](BUILD-STATE.md) — Ground-truth phase, chunk status, checkpoints, Decision Inbox
5. [`docs/LOG.md`](LOG.md) — Latest append-only session & verification entries

## Document Map (One File = One Job)

| File | Role | Edit Rule |
|---|---|---|
| [`AGENTS.md`](../AGENTS.md) | SADS core rules + Do-Not-Repeat (≤10) | Append-only Do-Not-Repeat from real failures; ask before SADS block edits |
| [`HANDOFF.md`](../HANDOFF.md) | Structured next-agent handoff packet | Rewritten at every session freeze / gate |
| [`README.md`](../README.md) | Public GitHub repo overview | Updated when product scope or UX changes |
| [`docs/INDEX.md`](INDEX.md) | One-screen hot navigation map | Updated when docs or phase structure changes |
| [`docs/PROJECT.md`](PROJECT.md) | SADS project brief & archetype/track summary | Updated on Pivot or scope change |
| [`docs/PLAN.md`](PLAN.md) | **Canonical PRD & Roadmap** (source of truth) | Update with owner approval before changing code |
| [`docs/CONTRACT.md`](CONTRACT.md) | Mobile-app technical, schema, API & security lock | Locked by owner before Chunk 1 code; changes = Pivot |
| [`docs/BUILD-STATE.md`](BUILD-STATE.md) | Live phase, chunks, checkpoints & Decision Inbox | Overwritten as verified state advances |
| [`docs/DECISIONS.md`](DECISIONS.md) | ADR-style decision log (`D-01`+) | Append-only; superseded entries stay readable |
| [`docs/LOG.md`](LOG.md) | Append-only dated work & verification evidence | Never edit or delete past entries |
| [`docs/CHUNK0-RESULTS.md`](CHUNK0-RESULTS.md) | Chunk 0 real-voice model test verdict | Historical test record (raw JSON in `docs/chunk0/`) |

## Active Approved Highlights

- `D-02`: Native Kotlin + Jetpack Compose + Material 3 Expressive (Android 16), zero emoji, Material Symbols only.
- `D-03`: Public GitHub repo (`SHAHID8142/bolo-voice-app`), signed APKs via GitHub Actions Releases, verified daily in-app update check.
- `D-04`: Local-only 30+ day history, zero cloud backup + zero device transfer (`allowBackup="false"` + `dataExtractionRules`), BYO Gemini API key (Tink + Keystore encrypted).
- `D-01`: App name **Bolo** (brand: বলো / Bolo), `applicationId = com.shahidul.bolo` (**LOCKED**).
- `D-06`: Promito Bangla (বাংলা একাডেমি প্রমিত বানানরীতি) mandatory for **Bangla dictation output** *(UI switched to 100% English per `D-13`)*.
- `D-07`: Unified modes: Quick Ball (Raw / Polish / Prompt + More) + Manual In-App Modes (Article, Message & Email, Summary & Bullets, Dev Feedback, Social Post, Custom) via 2-stage pipeline.
- `D-08`: Clean, unique, latest Android 16 native UI/UX (calm expressive craft, Component Preview gate before Chunk 1).
- `D-09` / `D-10`: Instant 0ms tap menu (no double-tap), slide-inward-to-cancel, tap-to-toggle, S1–S15 state audit, 10-min cap (warn at 9:00) (**LOCKED**).
- `D-11` / `D-13`: **100% English UI**, Latin tabular digits (`0:42 • 3`), **Adaptive System / Light / Dark + Dynamic Color** (**LOCKED**).
- `D-12`: `docs/CONTRACT.md` v1.0 locked + Android 16 (API 36) SDK install authorized (**LOCKED**).
- `D-14`: One-shot Transcribe + Translate + Polish (`Output Language: Auto | EN | BN`), in-app `Tone`, `Edit Clipboard`, `Original/Final` + 1-tap Re-roll, Chunk 4 Voice Snippets (**LOCKED**).

## Pending Owner Decisions

- **Chunk 1 Approval Gate:** Approve Chunk 1 (Floating Voice Orb, S1–S15 gestures, 16 kHz PCM segment recording, Bluetooth mic router, Quick Settings tile, interactive Setup & live emulator proof) and authorize pushing the Chunk 1 commit to `origin/main`.
- **Next Chunk Ordering:** Run **Chunk 1B** (Release Keystore + GitHub Actions signed release + verified In-App Updater for 1-tap phone updates) next, or go directly to **Chunk 2** (Gemini 2-stage Promito Bangla + Translate & Polish)?
