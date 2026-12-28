# বলো (Bolo)

![Bolo — Speak. It writes.](assets/hero.svg)

A personal native Android 16 Bangla–English voice dictation and writing utility. Hold a calm floating button over any app — or pick a manual mode inside the app — speak in segments, send once, and get clean **Promito Bangla** and English text right at your cursor.

## What it is

Bolo has one job: turning natural Bangla, English, and mixed Banglish speech into clean, publication-ready text anywhere on your phone.

- **Over any app (Floating Voice Orb):** Press and hold the edge-snapped button to record a segment; release to store it locally without sending yet. Hold again to add more segments, undo the last one in one tap, slide up to lock hands-free, or slide inward to cancel. Tap **Send** and everything goes out together as one coherent request — pasting directly at your cursor in WhatsApp, notes, chat, or dev tools (with automatic clipboard fallback).
- **Inside the app (Manual Writing Modes):** Open Bolo directly to choose a structured mode — **Article**, **Prompt**, **Message / Email**, **Summary & Bullets**, **Dev Feedback**, **Social Post**, or your own **Custom Modes** — to dictate long-form pieces or re-process any saved history entry into another format without re-speaking.
- **Strict Promito Bangla (`প্রমিত বাংলা বানান`):** Bangla writing follows **Bangla Academy Promito spelling** with proper Bangla dari (`।`), keeping natural spoken *চলিত* flow while preserving English words and custom vocabulary terms (`SADS`, `MUQIME`, `Aperio`) in exact Latin spelling.

## Why it exists

Typing Bangla on a phone is slow, and typing long development feedback or articles is slower. Bolo is built for everyday Bangla messaging, speaking multi-segment dev feedback while reviewing screens, and drafting structured writing by voice — with **zero server, zero account, and zero subscription cost** using your own Gemini API key on the free tier.

## How it works

| Gesture | What it does |
|---|---|
| **Tap** | Opens the Quick Ball menu instantly (pinned modes, Quick Bolo, More Modes, History, Settings, Hide) |
| **Press & hold** | Records a segment with haptic pulse, live waveform, and timer; release to store locally |
| **Slide up while holding** | Locks hands-free recording for long dictation |
| **Slide inward while holding** | Cancels and discards the current segment without saving |
| **Drag** | Moves the floating button and snaps cleanly to the nearest screen edge |
| **Tap-to-toggle (menu / in-app)** | Hands-free recording alternative without needing to hold |

### Output Modes

Quick Ball keeps **3 pinned modes** (default: Raw, Polish, Prompt), **More…**, and a compact **`Output Language` pill (`Auto` | `EN` | `BN`)** for one-shot **transcribe + translate + polish** in one API call (e.g., speak Bangla → get polished English Email, Prompt, or Article). Inside the app, you also get **`Tone` (`Casual` | `Neutral` | `Formal`)**, **`Edit / Reply Clipboard`**, and an **`Original / Final` toggle with 1-tap Re-roll**:

| Mode | What comes back |
|---|---|
| **Raw** | Your exact words and structure with only filler/pause words removed and Promito Bangla spelling applied *(optional 1-step instant verbatim toggle in Settings)* |
| **Polish** *(Default)* | Disorganised speech organised into crisp, well-punctuated Promito Bangla / English paragraphs, meaning unchanged |
| **Prompt** | Spoken thoughts turned into a structured, actionable AI / coding prompt (spoken framing instructions stripped) |
| **Article** | Long-form structured article/blog post with title, intro, and logical subheadings — zero invented facts |
| **Message & Email** | Polite, clear work message or email with greeting, concise body, and sign-off |
| **Summary & Bullets** | Concise bullet points and action items from rambling notes |
| **Dev Feedback** | Structured problem / observed / expected notes preserving exact technical & brand terms |
| **Social Post** | Clean, human LinkedIn/Facebook post without clickbait or emoji spam |
| **Custom Modes** | User-defined manual modes with custom instructions, pinnable to Quick Ball |

```mermaid
flowchart LR
    A["Hold & speak<br/>segment stored locally"] --> B["Release<br/>more segments / Undo"]
    B -->|"hold again"| A
    B --> C["Tap Send<br/>Opus ~24kbps, one request"]
    C --> D["Stage 1: gemini-transcribe-1<br/>STT + Custom Vocabulary"]
    D --> E["Stage 2: Gemini Flash (text)<br/>Promito Bangla + Selected Mode"]
    E --> F["Cursor-safe Paste<br/>or Clipboard fallback"]
    D -.->|"if Stage 2 busy"| F
    G["Quick Ball / In-App Manual Mode"] -.-> E
```

## Under the hood

- **Latest Native Android 16 Craft:** Kotlin + Jetpack Compose + **Material 3 Expressive** (`targetSdk 36`, **100% English UI**, adaptive **System / Light / Dark + Dynamic Color** themes, calm calibrated spring motion, edge-to-edge, predictive back, native haptics, 48dp touch targets). Single icon library (**Material Symbols**) and **zero emoji** anywhere in the app.
- **Two-Stage Free-Tier AI Pipeline:** Stage 1 (`gemini-transcribe-1`) handles fast (~2.5s) audio STT with custom vocabulary; Stage 2 (text-only Gemini Flash with thinking disabled) enforces Promito Bangla orthography and the chosen Mode, degrading gracefully to Stage 1's transcript if Flash is busy.
- **Offline & Crash Safe:** Segments save directly to local storage as you speak; offline dictations queue safely and send automatically when connectivity returns; incoming calls or app kills never lose audio.
- **Verified In-App Updates:** Signed release APKs are built via GitHub Actions on version tags (`SHA256SUMS.txt` + signing-certificate verification + anti-downgrade check); the owner always taps Android's system install confirmation manually.

## Privacy & Bring Your Own Key

- **BYO Gemini API Key:** No API key ships inside the repo or APK. Enter your own primary (and optional separate-project backup) key in Settings; keys are encrypted at rest with **Jetpack Proto DataStore + Google Tink + Android Keystore** and sent strictly via the `x-goog-api-key` HTTP header.
- **Free-Tier Notice:** On Gemini's free tier, Google may use submitted audio/text to improve its products — never dictate passwords, secrets, or sensitive personal data.
- **Strictly On-Device History:** 30+ days of searchable, pinnable text history stays exclusively on your phone (`allowBackup="false"` plus Android 12+ `dataExtractionRules` blocking both cloud backup and device-to-device transfer). Audio files are deleted immediately after successful transcription.

## Project Docs

See [`docs/INDEX.md`](docs/INDEX.md) for the complete documentation map, [`docs/PLAN.md`](docs/PLAN.md) for the canonical PRD & roadmap, and [`docs/CONTRACT.md`](docs/CONTRACT.md) for the Android 16 technical contract.
