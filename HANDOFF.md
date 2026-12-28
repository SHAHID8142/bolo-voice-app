# Handoff — বলো (Bolo) (state as of 2026-12-28 12:05 +06:00)

From: Antigravity (Gemini)  
To: Next agent (or next turn)  
Owner approvals pending: `D-01`, `D-09`, `D-10`, `D-11`, `D-12` (PRD v2 + `docs/CONTRACT.md` Lock + Android 16 SDK install for Component Preview)

- **Goal:** Build a native Android 16 (OnePlus 11R) Bangla–English floating voice dictation & manual-mode writing app with Promito Bangla spelling, zero cloud backup, and \$0 BYO Gemini API cost.
- **State:** Pre-Chunk 1 Gate (`Roadmap` → Contract Lock & Component Preview); Chunk 0 DONE & approved (2026-12-27); no app code exists yet; checkpoint tag `sads-checkpoint-chunk0-20261228-1159` created before docs overhaul.
- **Reading order:** `HANDOFF.md` → `AGENTS.md` → `docs/INDEX.md` → `docs/BUILD-STATE.md` → `docs/PLAN.md` → `docs/CONTRACT.md` → `docs/LOG.md`.
- **Done + evidence:**
  - Chunk 0 verified (`docs/CHUNK0-RESULTS.md`, `docs/chunk0/r{1,2,3}-transcribe.json`): `gemini-transcribe-1` 2.37–2.66s on real Bangla/English/Banglish voice. **Do not re-run Chunk 0.**
  - Full docs audit & SADS restructuring completed (2026-12-28): unified PRD v2 (`docs/PLAN.md`), mobile Contract Lock draft (`docs/CONTRACT.md`), ADR register (`docs/DECISIONS.md`), hot map (`docs/INDEX.md`), append-only log (`docs/LOG.md`), synced `docs/BUILD-STATE.md` & `README.md`.
  - Official docs verified (2026-12-28): Android Tink+DataStore (replacing deprecated `EncryptedSharedPreferences`), Android 15/16 FGS rules (`microphone` + `SYSTEM_ALERT_WINDOW` + `specialUse`), Android 13–16 sideloaded Restricted Settings unlock flow, `AudioManager.setCommunicationDevice()`, Material 3 Expressive (`material3:1.5.0+`), Gemini `x-goog-api-key` header, 20MB inline limit, PT RPD reset, `gemini-transcribe-1` `custom_vocabulary`.
- **In progress, exact point:** Between Chunk 0 and Chunk 1 — awaiting owner sign-off on PRD v2, `docs/CONTRACT.md`, and Decision Inbox (`D-01`, `D-09`, `D-10`, `D-11`, `D-12`).
- **Next action:** Once owner approves Decision Inbox + Contract Lock: (1) mark `docs/CONTRACT.md` locked and record answers in `docs/DECISIONS.md`, (2) commit docs gate, (3) install Android 16 (API 36) platform & `build-tools`, (4) build & render the real Jetpack Compose Material 3 Expressive Component Preview (images + clickable Preview APK for OnePlus 11R) and stop at Preview Gate before writing Chunk 1 app features.
- **Blockers / open questions:** 5 concise decisions in `docs/BUILD-STATE.md` Decision Inbox; OnePlus 11R not yet connected via ADB for device preview; API 36 SDK not downloaded yet.
- **Non-negotiable owner rules:**
  - Communicate & sign off in plain Bengali (owner is a non-coder senior graphic designer); show visual proof, never raw code diffs.
  - SADS orchestrator always on (Devil's Advocate / Red Team / Autopsy, approval-gated chunks, audit block + Git line in every report).
  - Clean, unique, latest Android 16 Material 3 Expressive native feel; Material Symbols only; **zero emoji** anywhere.
  - Strict **Promito Bangla** (`বাংলা একাডেমি প্রমিত বানানরীতি`) for Bangla output & UI; Manual In-App Modes (Article, Email/Message, Summary, Dev Feedback, Social Post, Custom) + Quick Ball modes via 2-stage pipeline.
  - Local 30+ day history only, `allowBackup="false"` + `dataExtractionRules` excluding cloud & D2D transfer, Tink+Keystore encrypted BYO keys, public GitHub Releases with verified auto-update.
- **Risks / do-not-touch:** Never re-run Chunk 0; never commit API keys/keystores/`.sads/`; never touch `docs/chunk0/*.json` raw evidence; never edit `AGENTS.md` SADS block without permission; never start Chunk 1 code before Preview approval.
- **Verify by:** `git status -sb`, `git tag -l`, check all relative links across `docs/*.md`, run `sads-gate.mjs` once Phase advances to Gate/Ship.
- **Sign-off:** Antigravity (Gemini), 2026-12-28 — Docs audit & PRD overhaul complete; waiting on owner review/commit approval. Untested: Android Gradle build (no app code yet).
