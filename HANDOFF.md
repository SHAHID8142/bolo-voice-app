# Handoff — Bolo / বলো (state as of 2026-12-28 12:55 +06:00)

From: Antigravity (Gemini)  
To: Next agent (or next turn)  
Owner approvals pending: Component Preview approval (upcoming after Compose Preview render & OnePlus 11R Preview APK check). `D-01`, `D-09`, `D-10`, `D-11`, `D-12`, `D-13`, `D-14` all approved & LOCKED 2026-12-28.

- **Goal:** Build a native Android 16 (OnePlus 11R) Bangla–English voice dictation & manual-mode writing app with **100% English UI**, adaptive **System / Light / Dark + Dynamic Color** themes, **Promito Bangla** dictation output, one-shot **Transcribe + Translate + Polish**, zero cloud backup, and \$0 BYO Gemini API cost.
- **State:** `Roadmap` → Contract Lock v1.0 finalized & being pushed; Chunk 0 approved (2026-12-27); Android 16 Component Preview starting immediately after lock push.
- **Reading order:** `HANDOFF.md` → `AGENTS.md` → `docs/INDEX.md` → `docs/BUILD-STATE.md` → `docs/PLAN.md` → `docs/CONTRACT.md` → `docs/LOG.md`.
- **Done + evidence:**
  - Chunk 0 verified (`docs/CHUNK0-RESULTS.md`, `docs/chunk0/r{1,2,3}-transcribe.json`): `gemini-transcribe-1` 2.37–2.66s on real Bangla/English/Banglish voice. **Do not re-run Chunk 0.**
  - Full PRD v2.1 (`docs/PLAN.md`), locked mobile Contract v1.0 (`docs/CONTRACT.md` incl. S1–S15 failure matrix), ADR log (`docs/DECISIONS.md`), hot map (`docs/INDEX.md`), append-only log (`docs/LOG.md`), `docs/PROJECT.md`, `docs/BUILD-STATE.md`, and `README.md`.
  - Official docs verified (2026-12-28): Tink+DataStore (replacing deprecated `EncryptedSharedPreferences`), Android 15/16 FGS rules (`microphone` + `SYSTEM_ALERT_WINDOW` + `specialUse`), Android 13–16 sideloaded Restricted Settings unlock flow, `AudioManager.setCommunicationDevice()`, Material 3 Expressive (`material3:1.5.0+`), Gemini `x-goog-api-key`, 20MB inline limit, PT RPD reset, `gemini-transcribe-1` `custom_vocabulary`.
- **In progress, exact point:** Locking & pushing docs commit, tagging `sads-checkpoint-contract-lock-*`, installing Android 16 (API 36) SDK, then building Component Preview.
- **Next action:** Install `platforms/android-36` + `build-tools/36.0.0`, scaffold clean Android 16 Compose project, build & render 4 Compose `@Preview` screens + debug Preview APK for OnePlus 11R, stop at Preview Approval Gate.
- **Non-negotiable owner rules:**
  - Communicate & sign off in plain Bengali (owner is a non-coder senior graphic designer); show visual proof, never raw code diffs.
  - **100% English UI** with Latin tabular digits (`0:42 • 3`); **adaptive System / Light / Dark + Dynamic Color** (`D-13`).
  - Strict **Promito Bangla** (`বাংলা একাডেমি প্রমিত বানানরীতি`) for dictated Bangla output (`D-06`).
  - Unified modes + **`Output Language: Auto | English | Bangla`** (one-shot translate+polish), in-app **`Tone`**, **`Edit Clipboard`**, **`Original/Final` + Re-roll** (`D-14`).
  - Clean, unique, latest Android 16 Material 3 Expressive native feel; Material Symbols only; **zero emoji** anywhere.
  - SADS orchestrator always on; approval-gated chunks; local 30+ day history only; `allowBackup="false"` + `dataExtractionRules`; Tink+Keystore encrypted BYO keys; public GitHub Releases with verified auto-update.
- **Risks / do-not-touch:** Never re-run Chunk 0; never commit API keys/keystores/`.sads/`/`.apk`; never touch `docs/chunk0/*.json` raw evidence; never edit `AGENTS.md` SADS block without permission; never start Chunk 1 WindowManager overlay or AudioRecord before Preview approval.
- **Verify by:** `git status -sb`, `git tag -l`, markdown link check, `sads-gate.mjs --project . --trust-project`.
- **Sign-off:** Antigravity (Gemini), 2026-12-28 — Contract Lock v1.0 finalized with `D-14`. Untested: Android Gradle build (starting next).
