# Docs Index — বলো (Bolo)

Hot reading map for every agent and session (keep ≤80 lines; read hot tier first).

- **Project:** বলো (Bolo) — Native Android 16 Bangla–English voice dictation utility
- **Archetype / Track:** `mobile-app` / `Full`
- **Current Phase:** `Roadmap` → **Contract Lock & Component Preview** gate (Chunk 0 approved; no app code yet)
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
- `D-06`: Promito Bangla (বাংলা একাডেমি প্রমিত বানানরীতি) mandatory for Bangla output & app UI.
- `D-07`: Unified modes: Quick Ball (Raw / Polish / Prompt + More) + Manual In-App Modes (Article, Message/Email, Summary/Bullets, Dev Feedback, Social Post, Custom) via 2-stage pipeline.
- `D-08`: Clean, unique, latest Android 16 native UI/UX (calm expressive craft, Component Preview gate before Chunk 1).

## Pending Owner Decisions (See `BUILD-STATE.md` Decision Inbox)

- `D-01`: Confirm final name **"বলো (Bolo)"** and package ID `com.shahidul.bolo`.
- `D-09`: Confirm gesture cleanup (remove double-tap for 0ms tap menu + add slide-to-cancel & tap-to-toggle).
- `D-10`: Confirm 10-minute recording session limit (warn at 9:00).
- `D-11`: Confirm Bangla digits (`০:৪২ • ৩টি অংশ`) vs Latin digits for UI timers/counts.
- `D-12`: Approve Contract Lock (`docs/CONTRACT.md`) + Android 16 SDK download for real Compose Component Preview.
