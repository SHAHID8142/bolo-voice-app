# Decisions Log — বলো (Bolo)

Append-only Architecture & Product Decision Register (ADR style). Superseded decisions remain readable with a superseding entry.

---

## Approved Decisions

### D-02 — Native Android 16 Stack, Unique Calm Expressive Craft, Zero Emoji
- **Date:** 2026-12-27 *(reinforced 2026-12-28)*
- **Status:** **Approved (Owner Directive)**
- **Decision:** Build natively in Kotlin + Jetpack Compose + Material 3 Expressive (`targetSdk 36`, `material3` 1.5+ Compose BOM) with a clean, unique, latest Android native feel (Dynamic Color, edge-to-edge, predictive back, native haptics, 48dp targets). Single icon library (**Material Symbols**); **zero emoji** anywhere. Component Preview approved before Chunk 1 code.
- **Alternatives rejected:** Flutter/React Native (weaker overlay/Accessibility/Android 16 native feel), web-style/iOS-style UI, mixed icon packs.
- **Reopen if:** Owner ever decides to target iOS (separate project/pivot).

### D-03 — Public GitHub Repo & Verified GitHub Releases Auto-Updater (No Play Store)
- **Date:** 2026-12-27 *(hardened 2026-12-28)*
- **Status:** **Approved (Owner Decision)**
- **Decision:** Keep repo public (`SHAHID8142/bolo-voice-app`), build signed release APKs via GitHub Actions on tags (signing keystore in GitHub Secrets), check Releases once/24h (+ manual check), verify anti-downgrade + SHA-256 + matching signing certificate, then let owner tap Android's install confirmation.
- **Alternatives rejected:** Private repo (would require embedding a GitHub token in the APK — insecure); Play Store (unnecessary Accessibility policy review friction for personal single-phone use).
- **Reopen if:** Owner decides to distribute publicly on Google Play later.

### D-04 — Local-Only 30+ Day History, Zero Cloud Backup, BYO Encrypted API Keys
- **Date:** 2026-12-27 *(hardened 2026-12-28)*
- **Status:** **Approved (Owner Rule)**
- **Decision:** History stays on-phone ≥30 days (30/60/90/never; pinned never deletes), audio deleted immediately after successful transcription, zero cloud backup AND zero device-to-device transfer (`allowBackup="false"` + `dataExtractionRules`), BYO Gemini keys encrypted via **Jetpack Proto DataStore + Google Tink + Android Keystore** (replacing deprecated `EncryptedSharedPreferences`), sent strictly via `x-goog-api-key` header.
- **Alternatives rejected:** Cloud sync / backend server (adds cost and privacy exposure), `EncryptedSharedPreferences` (deprecated by Google; OEM keyset corruption risk).

### D-05 — Chunk 0 Model Verdict & Compressed Opus Audio
- **Date:** 2026-12-27
- **Status:** **Approved (Chunk 0 Gate Passed)**
- **Decision:** Adopt `gemini-transcribe-1` as Stage 1 primary STT (verified 2.37–2.66s on owner's Bangla/English/Banglish voice). Compress audio to **16kHz mono Ogg/Opus (~24kbps)** before send (~176 KB/min; 10 min ≈ 1.8 MB < 20 MB inline limit). Verify native `custom_vocabulary` config and Stage 2 Flash latency in Chunk 2.
- **Evidence:** [`docs/CHUNK0-RESULTS.md`](CHUNK0-RESULTS.md), `docs/chunk0/r{1,2,3}-transcribe.json`.

### D-06 — Promito Bangla Spelling Standard (প্রমিত বাংলা বানান)
- **Date:** 2026-12-28
- **Status:** **Approved (Owner Directive)**
- **Decision:** Enforce **বাংলা একাডেমি প্রমিত বানানরীতি** across all Bangla transcription outputs (keeping natural *চলিত* style and exact English/custom brand spelling like `MUQIME`, `SADS`) and across 100% of Bangla UI text in the app, including proper Bangla dari (`।`) instead of ASCII `.`.
- **Evidence:** Chunk 0 `r1-transcribe.json` showed `gemini-transcribe-1` outputting `প্রচন্ড` instead of `প্রচণ্ড` and ASCII `.` inside Bangla prose, confirming Stage 2 normalization is required.

### D-07 — Unified Output Modes + Manual In-App Modes + 2-Stage Pipeline
- **Date:** 2026-12-28 *(supersedes conflicting v1 PLAN §2 "Writing style" vs "Output modes")*
- **Status:** **Approved (Owner Directives 2026-12-27 & 2026-12-28)**
- **Decision:** Unify all modes into one system:
  - **Quick Ball (pinned ≤4 slots):** `Raw`, `Polish` (default), `Prompt`, plus `More Modes…` (user can pin any 3 favorites).
  - **Manual In-App Modes:** `Article`, `Message / Email`, `Summary & Bullets`, `Dev Feedback`, `Social Post`, plus user-defined `Custom Modes` — usable for in-app dictation, floating-button selection, or re-processing saved history entries.
  - **Architecture:** 2-stage pipeline — Stage 1 `gemini-transcribe-1` audio STT (~2.5s) → Stage 2 text-only Gemini Flash (`thinkingBudget: 0`, ~1–2s) for Promito Bangla + Mode formatting, with automatic fallback to Stage 1 transcript if Stage 2 is unavailable (503). Optional Settings toggle allows 1-step Instant Raw.
- **Why:** Resolves the architectural contradiction where `gemini-transcribe-1` (a pure STT model) ignored prompt instructions in Chunk 0 and cannot rewrite speech into an Article or Prompt on its own, while avoiding sending large audio to Flash (which took 92.6s in Chunk 0).

### D-08 — Languages Restricted to Bangla & English Only, Auto-Detect
- **Date:** 2026-12-27
- **Status:** **Approved (Owner Rule)**
- **Decision:** Support Bangla and English only (including mixed Banglish); no other language UI or transcription scope in v1.

---

## Pending Owner Decisions (Open in `BUILD-STATE.md` Decision Inbox)

### D-01 — App Name & Immutable Package ID
- **Date Opened:** 2026-12-27 (re-surfaced 2026-12-28)
- **Status:** **Pending Owner Confirmation**
- **Proposal:** Finalize name **"বলো (Bolo)"** and Android package ID `com.shahidul.bolo`.
- **Blocks:** Chunk 1 project scaffolding & signing setup (cannot change package ID after release without uninstalling).

### D-09 — Floating Button Gesture Conflict Resolution
- **Date Opened:** 2026-12-28 (Devil's Advocate)
- **Status:** **Pending Owner Confirmation**
- **Proposal:** Remove **double-tap** from the floating button so single-tap opens Quick Ball with 0ms lag (Quick mode stays top item in menu); add **slide-inward-to-cancel** while holding (`voice-recording` rule 2) and **tap-to-toggle** hands-free start in menu (`voice-recording` rule 5).
- **Alternative:** Keep double-tap on the ball and accept ~250ms delay on every single-tap menu open.
- **Blocks:** Chunk 1 gesture state machine & Component Preview interaction cues.

### D-10 — 10-Minute Maximum Recording Session Limit
- **Date Opened:** 2026-12-27
- **Status:** **Pending Owner Confirmation**
- **Proposal:** Cap single recording session at 10 minutes (warning at 9:00, auto-stop at 10:00 keeping all segments ready to send). At 24kbps Opus, 10 min ≈ 1.8 MB (comfortably inline).
- **Blocks:** Chunk 1 timer & warning UI.

### D-11 — UI Numeral System (Bangla vs Latin Digits)
- **Date Opened:** 2026-12-28 (`bangla-typography` rule 4)
- **Status:** **Pending Owner Confirmation**
- **Proposal:** Use **Bangla digits** (`০:৪২ • ৩টি অংশ`) consistently for UI timers, segment counts, and quota displays (never mix `০` and `0` in one number).
- **Alternative:** Latin digits (`0:42 • 3টি অংশ`).
- **Blocks:** Chunk 1 Component Preview typography strings.

### D-12 — Contract Lock & Android 16 SDK Setup for Component Preview
- **Date Opened:** 2026-12-28
- **Status:** **Pending Owner Confirmation**
- **Proposal:** Lock [`docs/CONTRACT.md`](CONTRACT.md) (`v0.1`) and download Android 16 (API 36) SDK platform + `build-tools` on this Mac to render real Compose Component Previews + build a clickable Preview APK for OnePlus 11R.
- **Blocks:** Pre-Chunk 1 Component Preview build.
