# PROJECT — বলো (Bolo)

SADS Interview & Project Brief Record (source of truth for full product specs: [`docs/PLAN.md`](PLAN.md); technical contract: [`docs/CONTRACT.md`](CONTRACT.md)).

## Plain-Language Summary (Non-Coder Director Protocol)

- **You will see/do:** Press and hold a calm floating button over any app (or open Bolo directly to pick a manual mode like Article, Prompt, Email/Message, Summary, Dev Feedback, or Social Post), speak Bangla, English, or Banglish in segments, and receive clean **Promito Bangla** / English writing pasted right at your cursor.
- **Data saved:** Local-only on your OnePlus 11R — 30+ days of searchable, pinnable text history, custom vocabulary, custom modes, app settings, and Tink+Keystore encrypted Gemini API keys. Audio deletes immediately after successful transcription. Zero cloud backup and zero device-to-device transfer.
- **Why this way:** Native Kotlin + Jetpack Compose + Material 3 Expressive gives a clean, unique, latest Android 16 feel; a 2-stage Gemini pipeline (`gemini-transcribe-1` STT → text-only Flash formatting) delivers ~3–4s speed, strict Promito Bangla spelling, and manual modes at \$0 cost.
- **What could break:** OxygenOS killing background overlays (mitigated via lightweight keep-alive service + guided Auto-launch setup), Android 13–16 Restricted Settings blocking sideloaded Accessibility (mitigated via 4-step Bangla guide), or temporary Gemini Flash 503 overload (mitigated via instant Stage 1 transcript fallback).

## Project Brief (SADS 8 Answers)

- **Archetype:** `mobile-app` (Native Android 16 Utility)
- **Track:** `Full`
- **Project Type:** Development / Backend & Process (native Android utility)
- **What:** Native Android floating voice dictation & manual-mode writing app (`বলো / Bolo` — name confirmation open `D-01`)
- **Why:** Eliminate slow Bangla phone typing for WhatsApp, multi-segment dev feedback (MUQIME / SADS), and structured writing (articles, prompts, emails)
- **Who:** Owner Shahidul Islam (personal use on OnePlus 11R, Android 16 / OxygenOS; non-coder senior graphic designer; Bengali communication)
- **Where it lives / Deploy target:** Public GitHub repo (`https://github.com/SHAHID8142/bolo-voice-app`); signed APK distributed via GitHub Actions Releases with verified daily in-app auto-updater (no Google Play Store)
- **Budget & Time:** \$0 recurring cost (owner's own Gemini API keys on free tier); chunked approval-gated build (Chunk 0 complete; Chunks 1–5 ahead)
- **Content & Language State:** Real Promito Bangla (`বাংলা একাডেমি প্রমিত বানানরীতি`) UI copy + Bangla/English auto-detect dictation; zero lorem ipsum, zero emoji
- **Design Taste:** Clean, unique, latest Android 16 native system — Material 3 Expressive in a calm register, Dynamic Color, edge-to-edge, predictive back, native haptics, 48dp targets, Material Symbols only, zero AI slop
- **Backend / Storage / Stack:** No backend server; direct phone-to-Gemini REST API (`x-goog-api-key` header); Room local SQLite + Jetpack Proto DataStore + Google Tink (Android Keystore) + WorkManager
- **Defaults Taken (Owner Can Change):** `D-01` name `বলো (Bolo)` / `com.shahidul.bolo`, `D-09` remove double-tap + add slide-to-cancel & tap-to-toggle, `D-10` 10-min recording cap, `D-11` Bangla digits `০–৯` for timers/counts, `D-12` Contract Lock `v0.1` + API 36 SDK install for real Compose Component Preview
- **Open Questions:** Tracked in [`docs/BUILD-STATE.md`](BUILD-STATE.md) Decision Inbox (`D-01`, `D-09`, `D-10`, `D-11`, `D-12`)
