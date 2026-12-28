# বলো (Bolo) — Product Requirements Document (PRD) & Roadmap

**Tagline:** বলো, লেখা হয়ে যাবে। ("Say it, it becomes writing.")  
**Version:** 2.0 (Cleaned & hardened PRD; replaces v1 draft of 2026-12-27)  
**Last Updated:** 2026-12-28  
**Status:** Chunk 0 verified & approved (`2026-12-27`). Currently at **Contract Lock + Component Preview** gate before Chunk 1 code.  
**Owner:** Shahidul Islam  
**Target Device:** OnePlus 11R, Android 16 (OxygenOS)  
**Product Name:** বলো (Bolo) — *proposed; final owner confirmation open (`D-01`)*

> **Source of Truth:** This document (`docs/PLAN.md`) is the canonical product specification and roadmap. Technical/data/security contracts live in [`docs/CONTRACT.md`](CONTRACT.md), current chunk status in [`docs/BUILD-STATE.md`](BUILD-STATE.md), decision history in [`docs/DECISIONS.md`](DECISIONS.md), and session evidence in [`docs/LOG.md`](LOG.md). See [`docs/INDEX.md`](INDEX.md) for the full map.

---

## Plain-Language Sign-Off Summary (Non-Coder Director Protocol)

- **You will see/do:** Press and hold a calm floating button over any app to speak in Bangla, English, or Banglish — in multiple segments — then tap Send so clean **Promito Bangla** / English text lands directly at your cursor. Or open the Bolo app directly to pick a manual writing mode (Article, Prompt, Email/Message, Summary, Dev Feedback, Social Post, or Custom) and dictate or re-process saved notes.
- **Data saved:** Only on your phone — 30+ days of text history (searchable, pinnable), custom vocabulary, custom modes, app settings, and encrypted Gemini API keys. Temporary audio segments are deleted immediately after successful transcription. Zero cloud backup and zero device-to-device transfer of history or keys.
- **Why this way:** Chunk 0 proved `gemini-transcribe-1` transcribes Bangla/English/Banglish in ~2.5s, but it does not obey rewrite instructions or enforce Promito Bangla spelling by itself (it produced `প্রচন্ড`, mixed ASCII `.` with `।`, and wrote `মুকিম` for `MUQIME`). A **2-stage pipeline** (`gemini-transcribe-1` audio STT → tiny text-only Gemini Flash formatting) gives ~3–4s speed, exact Promito Bangla orthography, and rich manual modes while staying on the free tier.
- **What could break:** (1) OnePlus OxygenOS aggressively kills background overlay apps unless guided through Auto-launch + battery exemption + a lightweight persistent service. (2) Android 13–16 blocks Accessibility Service on sideloaded APKs ("Restricted setting") until unlocked once in App Info. (3) If Gemini Flash is temporarily overloaded (503), Stage 2 degrades gracefully to Stage 1's clean transcript so speech is never lost.

---

## 0. Governance — SADS Orchestrator Rules

Every agent working on this repository operates under **SADS** (`npx skills add SHAHID8142/shahid-aperio-design-skill -g -y`):

- **Approval-gated chunks only:** Never build the whole app in one leap. Every chunk ends with real-device proof on the OnePlus 11R, a SADS audit block, and owner approval.
- **Always-on adversarial checks:** Devil's advocate before building, Red team before shipping, Autopsy after failures or completion. Challenge with evidence; never flatter or blindly obey unsafe/broken instructions.
- **Documentation discipline:** Decision changes update `docs/PLAN.md` + `docs/DECISIONS.md` with owner approval first, then code.
- **Git & secret discipline:** Commit at every approved chunk/gate, before risky changes, and after verified fixes; push at gates (owner authorised public repo `SHAHID8142/bolo-voice-app`). Never commit API keys, `.env`, keystores, or `.sads/`. Never force-push.
- **SADS feedback:** Any material SADS rule conflict, stale rule, or gap goes through SADS's deterministic `sads-feedback.mjs` gate, never raw `gh`.

---

## 1. Product Vision, Users & Scope

### Core Job
A native Android utility with one job: turn natural Bangla, English, and mixed Banglish speech into clean, publication-ready text anywhere on the phone — either via a floating button over any app, or inside the Bolo app using manual writing modes.

### Primary Use Cases
1. **Development & design feedback:** While reviewing another app (e.g., MUQIME) or working with coding agents, speak feedback in segments while looking at the screen and send one structured message without typing.
2. **WhatsApp & everyday messaging:** Speak naturally in Bangla or Banglish instead of slow phone typing.
3. **Structured writing via Manual Modes:** Open Bolo to dictate an **Article**, **Prompt**, **Message/Email**, **Summary/Bullets**, **Dev Feedback**, or **Social Post** — or re-process an earlier dictation into another format.

### Languages & Cost
- **Languages:** Bangla and English only, auto-detected. Bangla output uses **প্রমিত বাংলা বানান** (Bangla Academy Promito standard); English stays English; mixed Banglish stays naturally mixed with exact spelling for brand/technical terms.
- **Cost:** \$0. Uses the owner's own Gemini API keys on the free tier. Direct phone-to-Google HTTPS; no custom backend server.

### Explicit Non-Goals (v1 — Not Doing)
- No Google Play Store listing or store-policy review scope (personal sideloaded app via GitHub Releases).
- No user accounts, cloud sync, cloud backup, or custom relay server.
- No audio archive retention after successful transcription (only text is kept; audio is kept solely while recording or retrying a failed send).
- No languages beyond Bangla and English.
- No multi-account quota farming (one primary project key + one optional backup project key only).
- No emojis anywhere in the app UI, notifications, menus, or error states.

---

## 2. User Experience (UX)

### 2.1 Floating Button (Quick Ball Style)
- A small, calm, semi-transparent circular button floats at the edge of the screen over every app.
- Draggable anywhere; on release it snaps smoothly to the nearest left/right screen edge so it never blocks active content.
- Works over all apps (no per-app blocklist). Optional setting to auto-hide during fullscreen video/games.
- **Quick Settings Tile** in Android's notification shade toggles the floating button on/off in one tap.

### 2.2 Conflict-Free Gesture Model
Each gesture has a distinct trigger window to prevent accidental recording, accidental moves, or sluggish taps:

| Gesture | Action | Safeguard |
|---|---|---|
| **Tap** | Opens Quick Ball menu immediately (0ms delay) | Instant response *(see `D-09`: removing double-tap avoids 250ms tap-lag)* |
| **Press & hold (≥200ms)** | Starts recording a segment immediately | Light haptic pulse + live waveform + timer within 100ms |
| **Slide up while holding** | Locks hands-free recording | Clear lock target + haptic confirmation; release keeps recording |
| **Slide inward while holding** | Cancels the current segment | Clear cancel target; releasing discards segment without saving |
| **Immediate drag** | Moves the floating button | Snaps to nearest edge on release; optional "lock position" toggle |
| **Tap-to-toggle (Accessible)** | Hands-free start/stop from Quick Ball menu or in-app | Required alternative for users/moments when holding is impractical |
| **Accidental tap (<300ms) / silence** | Ignored automatically | Never saves empty segments, never spends API quota, never pastes noise |

*Open decision (`D-09`): Double-tap for Quick mode is proposed to be removed so single-tap opens the Quick Ball menu with zero delay (Quick mode remains the top tap item in the menu).*

### 2.3 Speaking in Segments (Primary Flow)
1. **Hold & speak:** Floating pill expands calmly showing live audio waveform, elapsed timer, lock-up cue, and slide-cancel cue.
2. **Release:** Segment is saved to local disk (not sent yet). The floating button displays a compact badge with total duration and segment count (e.g., `০:৪২ • ৩টি অংশ`).
3. **Accumulate or undo:** Hold again to append more segments. Tap **Undo** to delete the last segment in one tap.
4. **Hands-free lock:** Slide up while holding to keep recording hands-free; tap stop when done with that segment.
5. **Send once:** Tap **Send** — all segments are joined, compressed, and sent in a single request to preserve full spoken context and quota.
6. **Delivery:** Resulting text pastes directly at the active cursor via Accessibility Service (Chunk 3). If pasting is unavailable or blocked, text stays on the clipboard with a brief Bangla toast ("ক্লিপবোর্ডে কপি করা হয়েছে, পেস্ট করুন").

### 2.4 Quick Mode
For short one-liners: tap **দ্রুত বলো** in the Quick Ball menu — speak, stop/release, and it transcribes and delivers immediately without a segment queue.

### 2.5 Manual In-App Mode Workspace
Opening the Bolo app directly gives full manual control:
- **Mode Picker Grid / List:** Choose any built-in or custom mode (Article, Prompt, Message/Email, Summary, Dev Feedback, Social Post, Polish, Raw, Custom).
- **Two ways to use a manual mode:**
  1. **Dictate inside the app:** Record in segments right inside Bolo with the chosen mode, review/edit the output, then copy or share.
  2. **Set active for Floating Button:** Select a mode (or pin up to 3 favorites to Quick Ball) so your next overlay dictation uses it directly.
- **Re-process History:** Any saved entry in 30-day history can be re-formatted into a different mode with one tap (e.g., convert a Raw or Polish dictation into an Article or Email without re-speaking).

### 2.6 Session Duration Limit
- Maximum **10 minutes** per recording session *(proposed; owner confirmation open in `D-10`)*.
- Gentle visual/haptic warning at **9:00**.
- Clean auto-stop at **10:00**; all segments remain safely stored and ready to send (speech is never lost).

---

## 3. Language Standards (Promito Bangla) & Output Modes

### 3.1 Promito Bangla Standard (Owner Directive, 2026-12-28)
- **Strict Orthography:** All Bangla transcription output and **100% of Bangla UI strings inside the app** follow **বাংলা একাডেমি প্রমিত বানানরীতি** (Promito Bangla standard):
  - Standard spellings (`প্রচণ্ড` not `প্রচন্ড`, `তৈরি` not `তৈরী`, `কী/কি` grammatical distinction, standard `ই-কার` / `উ-কার`, proper `ণত্ব-ষত্ব`).
  - Proper Bangla punctuation: use Bangla dari (`।`) at sentence ends in Bangla text — never ASCII `.` inside Bangla prose (fixing a defect observed in Chunk 0 `r1-transcribe.json`).
  - Colloquial spoken Bangla (*চলিত রীতি*) stays natural — Promito Bangla enforces **correct standard spelling**, not stiff archaic *সাধু ভাষা*.
- **Banglish & Technical Names:** English words and user-defined terms (`SADS`, `MUQIME`, `Aperio`, `ChatGPT`, `Gemini`, `Kotlin`) remain in exact Latin spelling and are never phonetically transliterated into Bangla script.

### 3.2 Unified Output Modes (Owner Directives, 2026-12-27 & 2026-12-28)
Replaces the earlier conflicting "Smart/Verbatim" vs "Polish toggle" split with one unified, transparent mode system:

| Mode | Bangla Label | Where Available | Behaviour | Pipeline |
|---|---|---|---|---|
| **Raw** | হুবহু | Quick Ball (pinned) + App | Preserves your exact words and sentence order; removes only filler/pause words (`উম্ম`, `মানে মানে`) and fixes Promito Bangla spelling & `।` punctuation. | Stage 1 + light Stage 2 spelling pass *(optional Settings toggle: "তাৎক্ষণিক হুবহু / 1-Step" skips Stage 2 for raw ~2.5s STT)* |
| **Polish** *(Default)* | পরিষ্কার লেখা | Quick Ball (pinned) + App | Organizes messy speech into clear, natural, well-punctuated Promito Bangla/English paragraphs while preserving exact meaning and voice. | Stage 1 + Stage 2 |
| **Prompt** | প্রম্পট | Quick Ball (pinned) + App | Converts spoken thoughts into a structured, actionable AI / coding-agent prompt; strips spoken framing ("এটি একটি প্রম্পট..."). | Stage 1 + Stage 2 |
| **Article** | প্রবন্ধ / আর্টিকেল | App Manual Modes *(pinnable)* | Formats long speech into a structured article/blog post in Promito Bangla or English (headline, intro, logical subheadings, clean paragraphs). Never invents facts beyond what was spoken. | Stage 1 + Stage 2 |
| **Message / Email** | মেসেজ ও ইমেইল | App Manual Modes *(pinnable)* | Shapes speech into a clear, polite work message or email (optional subject, greeting, crisp body, sign-off). | Stage 1 + Stage 2 |
| **Summary & Bullets** | সারসংক্ষেপ ও পয়েন্ট | App Manual Modes *(pinnable)* | Distills long or rambling speech into concise bullet points and clear action items. | Stage 1 + Stage 2 |
| **Dev Feedback** | ডেভ ফিডব্যাক | App Manual Modes *(pinnable)* | Structures app/UI feedback into: *সমস্যা / যা দেখা গেছে / প্রত্যাশিত ফলাফল* — preserving exact technical/brand names (`SADS`, `MUQIME`). | Stage 1 + Stage 2 |
| **Social Post** | সোশ্যাল পোস্ট | App Manual Modes *(pinnable)* | Produces a clean, human LinkedIn/Facebook post — calm voice, scannable line breaks, zero clickbait, zero emoji spam. | Stage 1 + Stage 2 |
| **Custom Modes** | নিজের মোড | App Settings + Manual Modes *(pinnable)* | Owner creates, edits, or deletes custom modes (name + short instruction) and can pin any favorite into the 3 Quick Ball slots. | Stage 1 + Stage 2 |

- **Quick Ball Discipline (`≤4` slots):** The floating Quick Ball menu shows **3 user-pinned modes** (default: Raw, Polish, Prompt) plus **অন্যান্য মোড…** (opens full manual mode picker) so one-handed overlay selection stays uncluttered.
- **Spoken Instruction Override:** When **Polish** is active (and "কথার শুরুতে নির্দেশনা বুঝে নাও" is enabled in Settings), starting speech with an explicit instruction (e.g., *"এটি একটি প্রম্পট, সুন্দর করে সাজিয়ে দাও"* or *"এটি একটি আর্টিকেল হিসেবে লিখে দাও"*) applies that instruction and excludes the instruction phrase from the output. Manual mode selection always wins cleanly without guessing.
- **Custom Vocabulary:** Settings holds up to **1,000 custom terms** (with a clear UI note that the first ~100 priority terms get strongest speech biasing in `gemini-transcribe-1`). Terms are passed via `transcription_config.custom_vocabulary` in Stage 1 AND reinforced in Stage 2's system prompt.

---

## 4. AI Pipeline, Models, Quota & Fallback

### 4.1 Two-Stage Pipeline (Evidence-Driven from Chunk 0)
Chunk 0 (`docs/CHUNK0-RESULTS.md`) proved two critical facts on Shahidul's real voice:
1. `gemini-transcribe-1` transcribes ~1 minute of Bangla, English, or Banglish in **2.37–2.66 seconds** with high accuracy — **but** it is a dedicated STT model that ignores free-form rewrite instructions and produced minor Promito spelling / punctuation defects (`প্রচন্ড`, ASCII `.`, phonetic `মুকিম`).
2. Sending raw audio to `gemini-3.8-flash` took **92.6 seconds** (consuming 5,934 thinking tokens) or timed out / returned 503 during peak load.

Therefore Bolo uses a **2-stage pipeline**:
- **Stage 1 (Audio → Draft Transcript):** `gemini-transcribe-1` via Gemini REST API using **compressed 16kHz mono Ogg/Opus (~24kbps)** audio (`~176 KB/min`, so a full 10-minute session is `~1.8 MB` — well under Gemini's **20 MB inline limit**, eliminating Files API complexity for ≤10-minute recordings). Configured with `transcription_config` (`smart`/`verbatim` + `custom_vocabulary`).
- **Stage 2 (Text → Promito Bangla + Mode Output):** Sends **only the Stage 1 text** (~200–2,000 tokens, never audio) to the configured Flash model (default `gemini-3.8-flash`, editable in Settings) with **`thinkingBudget: 0`** (disabling expensive thinking loops) and tight Mode + Promito Bangla rules. Expected latency: ~1–2s.
- **Graceful Stage 2 Failure:** If Stage 2 fails (503/timeout/429 across keys), Bolo **immediately delivers Stage 1's clean transcript** (never blocks or loses speech), marks the history item as *Stage 2 স্কিপ হয়েছে*, shows a clear Bangla notice, and offers a 1-tap **"আবার প্রসেস করুন"** button in History.

### 4.2 Automatic Fallback Chain (Stage 1 Audio)
Triggers **only** on real API quota/auth failures (`429`, `403`, or persistent `5xx`) — **never** on offline/network errors (offline keeps audio on disk and retries automatically when connected):
1. `gemini-transcribe-1` + Primary API key
2. `gemini-transcribe-1` + Backup API key *(must belong to a separate Google Cloud project; multiple keys in one project share one quota)*
3. Configurable Flash model (`gemini-3.8-flash`) with compressed Opus audio + `thinkingBudget: 0` + Primary API key
4. Configurable Flash model + Backup API key

### 4.3 API Key Security, Privacy & Quota Meter
- **Zero embedded keys:** No API key ever enters code, git, chat, build configs, or logs. Owner enters keys directly inside Bolo's Settings (multiple named keys, reorderable, each with a live **Test** button).
- **Modern encryption at rest:** Stored in **Jetpack Proto DataStore encrypted with Google Tink (`StreamingAead`) backed by Android Keystore** (explicitly avoiding deprecated `androidx.security:security-crypto` / `EncryptedSharedPreferences`).
- **Header-only auth:** Keys are transmitted exclusively in the HTTP header **`x-goog-api-key`** — never in URL query parameters (`?key=`), preventing accidental leakage into exception stack traces or network logs.
- **Quota Meter:** Tracks local daily requests per key and per model (separating Stage 1 Transcribe and Stage 2 Flash quotas), resetting daily at **midnight Pacific Time (PT)** to match Google AI Studio's free-tier RPD reset schedule.
- **Free-Tier Privacy Warning:** Onboarding and Key Settings clearly state in Bangla that Google may use free-tier submissions to improve products — do not speak passwords, secrets, or sensitive personal information.
- **Future-proof Model Names:** Both Stage 1 and Stage 2 model IDs are editable in Settings so model upgrades never require an app rebuild.

---

## 5. History, Local Storage & Privacy

- **Retention:** Every dictation is saved locally in Room SQLite for **at least 30 days** (Settings: `30 / 60 / 90 days / কখনো মুছবে না`). **Pinned entries never auto-delete.**
- **Stored metadata per entry:** timestamp, target app name, output mode used, Stage 1 raw transcript, final formatted text, Stage 1 & Stage 2 model/key names (showing if fallback ran), pinned status.
- **History Actions:** full-text search, filter by mode/pinned, 1-tap copy, share, pin/unpin, **re-process in another Mode**, delete single entry.
- **Strict Zero-Cloud / Zero-Transfer Exclusion:**
  - `android:allowBackup="false"`
  - `android:fullBackupContent="@xml/backup_rules"` (exclude all)
  - `android:dataExtractionRules="@xml/data_extraction_rules"` (Android 12+ explicit exclusion of **both** `<cloud-backup>` and `<device-transfer>` for Room database, DataStore files, and Tink keyset prefs).
- **Audio Cleanup:** Segment files are deleted immediately after successful transcription delivery. Audio stays on disk ONLY while accumulating segments, offline, or retrying a failure, and is deleted the moment processing succeeds.
- **Clipboard Retention:** The latest dictation stays on the clipboard even after successful auto-paste so the user can paste it a second time elsewhere.

---

## 6. Android 16 Architecture, Permissions & OnePlus 11R Reality

### 6.1 Native Stack
- **Language & UI:** Kotlin + Jetpack Compose + **Material 3 Expressive** (`androidx.compose.material3:material3` 1.5+ via Compose BOM, `MaterialExpressiveTheme`, calm motion).
- **SDK Targets:** `compileSdk = 36`, `targetSdk = 36` (Android 16), `minSdk = 31` (Android 12+ — clean modern APIs, zero legacy workarounds).
- **Networking:** Direct Gemini REST calls over OkHttp (or lightweight HTTP client) — no heavy third-party AI wrapper SDK.
- **Storage & Jobs:** Room (history + pending segment metadata), Jetpack DataStore + Google Tink (settings + encrypted API keys), WorkManager (offline send retry + daily GitHub Release check).

### 6.2 Phased Bangla Onboarding & Permissions
Requested **only when needed**, explained in plain Promito Bangla, with graceful degradation if denied:

| Step | Chunk | Permission / Setup | If Denied / Skipped |
|---|---|---|---|
| 1 | Chunk 1 | **Microphone (`RECORD_AUDIO`)** | Recording disabled; clear prompt with direct retry/settings button |
| 2 | Chunk 1 | **Display over other apps (`SYSTEM_ALERT_WINDOW`)** | Floating button unavailable; in-app manual dictation still works |
| 3 | Chunk 1 | **Notifications (`POST_NOTIFICATIONS`)** | Recording works, status indicator hidden; prompt explains Android FGS requirement |
| 4 | Chunk 1 | **Bluetooth (`BLUETOOTH_CONNECT`)** *(optional)* | Uses phone mic cleanly; headset auto-routing activates once granted |
| 5 | Chunk 1 | **OxygenOS Battery Exemption + Auto-Launch** | Direct deep-link to OnePlus battery/auto-launch screens; warns button may close in background |
| 6 | Chunk 2 | **Gemini API Key + Live Test + Privacy Notice** | Recording/segments still work locally; sending blocked until key added |
| 7 | Chunk 3 | **Accessibility Service + Android 13–16 Restricted Settings Guide** | App works fully via clipboard fallback (no auto-paste at cursor) |
| 8 | Chunk 4 | **Install Unknown Apps (`REQUEST_INSTALL_PACKAGES`)** | Requested only when owner initiates an in-app GitHub Release update |

> **Android 13–16 Sideloaded Restricted Settings Walkthrough (Chunk 3):** Because Bolo is sideloaded from GitHub Releases (not Google Play), Android blocks Accessibility Service with *"Restricted setting — For your security, this setting is currently unavailable."* Onboarding must guide the owner through the exact 4-step system flow in Bangla: (1) Tap Accessibility once to trigger Android's restriction log → (2) Open App Info → (3) Tap `⋮` → **"Allow restricted settings"** → (4) Return to Accessibility and toggle Bolo on.

### 6.3 Foreground Services & OxygenOS Survivability
- **Microphone FGS (`FOREGROUND_SERVICE_MICROPHONE`):** Runs **only during active recording**. Per Android 15/16 rules, starting from the background is permitted only when `RECORD_AUDIO` is granted AND a visible `SYSTEM_ALERT_WINDOW` overlay window is currently on screen.
- **Overlay Keep-Alive (`FOREGROUND_SERVICE_SPECIAL_USE`):** Lightweight, near-zero-CPU service with `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` declaration and a silent, minimizable notification channel — prevents OxygenOS from silently killing the idle floating button between dictations.

### 6.4 Audio Capture, Bluetooth & Interruptions
- **Capture & Crash Safety:** `AudioRecord` captures 16kHz mono PCM into numbered segment files on internal storage + atomic session metadata. Survives app kill, phone call, or reboot. At Send time, segments concatenate and encode to **16kHz mono Ogg/Opus (~24kbps)**.
- **Bluetooth Headset Mic:** Uses modern Android 12–16 **`AudioManager.availableCommunicationDevices` + `setCommunicationDevice()`** (`TYPE_BLUETOOTH_SCO` / `TYPE_BLE_HEADSET`) in `MODE_IN_COMMUNICATION` while recording, cleanly restored via `clearCommunicationDevice()` on stop (never deprecated `startBluetoothSco()`). Mid-recording disconnect falls back cleanly to phone mic without losing the segment.
- **Audio Focus & Calls:** Requests transient exclusive audio focus during capture (pauses media cleanly). Incoming phone call or focus loss pauses/stops the active segment safely with zero data loss.

### 6.5 Cursor-Safe Auto-Paste (Chunk 3)
- Accessibility Service locates the focused editable node and executes **`ACTION_PASTE`** (inserts at the cursor position without erasing existing text in WhatsApp, Muse, or browsers — never blind `ACTION_SET_TEXT` overwrite).
- **Hard Security Floor:** Explicitly checks `node.isPassword` and password input types (`TYPE_TEXT_VARIATION_PASSWORD`, `WEB_PASSWORD`, `VISIBLE_PASSWORD`, `NUMBER_PASSWORD`) — **never** pastes into password or OTP fields.
- If target field rejects paste (or Accessibility was auto-disabled after an OS update), text remains safely on the clipboard and Bolo alerts the user in Bangla with a quick settings shortcut if Accessibility went off.

---

## 7. Design Direction & Latest Native Android 16 Craft

**Owner Directives (2026-12-27 & 2026-12-28):** Clean, **unique**, unmistakably **latest Android 16 native** — feels like a flagship built-in system utility with its own quiet design signature. Zero web-like layouts, zero iOS tropes, zero generic template cards, zero neon glow/slop, zero emoji.

- **Latest Android 16 Material 3 Expressive (Calm Register):** `MaterialExpressiveTheme` (`material3` 1.5+ Compose BOM), calibrated spring `MotionScheme` (purposeful shape morphs without rubbery bounce), full edge-to-edge (`enableEdgeToEdge()`), Android 16 predictive back animations, native Material 3 Expressive components (`FloatingToolbar`, `ButtonGroup`, system `ModalBottomSheet`), native `HapticFeedbackConstants`, Dynamic Color wallpaper harmony with a refined fallback seed palette, and System / Light / Dark themes (default: System).
- **Clean & Unique Signature (Not a Generic Template):**
  - **Tactile Floating Voice Orb → Morphing Recording Capsule:** At rest, a restrained semi-transparent edge-snapped orb with zero decorative clutter; on press-and-hold, it morphs smoothly into a crisp recording capsule showing a live amplitude waveform, segment pill counter, and clear directional slide-up lock / slide-in cancel cues.
  - **Editorial In-App Manual Mode Studio:** Generous breathing room, single-surface hierarchy (no card-inside-card nesting), distinct Material Symbols iconography per mode, and a calm distraction-free dictation & history timeline where Promito Bangla typography carries the screen.
- **Touch & Accessibility Floor:** Minimum **48dp × 48dp** touch targets everywhere (floating button, Quick Ball items, undo/send controls, list actions), WCAG AA contrast (≥4.5:1 body text), TalkBack content descriptions on every control, reduced-motion respect (`ANIMATOR_DURATION_SCALE`).
- **Bangla Typography (`bangla-typography`):** System `Noto Sans Bengali` (native on OxygenOS/Android 16) paired with system Latin font, matra-safe line heights (body `1.7–1.8×`, headings `≥1.4×`), letter-spacing `0sp` on Bangla, no fake italics, strict **Promito Bangla spelling** on every label, tested with real conjuncts (`ক্ষ, ত্র, জ্ঞ, ষ্ট, ঙ্ক, প্রচণ্ড`) and longest real Bangla labels before every gate. Consistent numeral system per surface *(proposed: Bangla digits `০–৯` for timers/counts — `D-11`)*.
- **Icons (Single Library Rule):** **Material Symbols** only (consistent weight & optical style across the entire app). **Zero emoji anywhere** — UI, buttons, notifications, empty states, toasts.
- **Component Preview Gate:** Real Jetpack Compose components rendered in Light, Dark, and Dynamic Color must be approved by the owner before Chunk 1 implementation and reused verbatim across every chunk.

---

## 8. Distribution & Verified In-App Updates (GitHub Releases)

- **Repository:** Public GitHub repo (`SHAHID8142/bolo-voice-app`) — **Owner Decision (2026-12-27)**. Safe because zero API keys or secrets live in the repo or APK.
- **CI Release Pipeline (GitHub Actions):** Pushing a version tag (`vX.Y.Z`) builds a signed release APK using the release keystore stored solely in GitHub Actions Secrets, and publishes `bolo-vX.Y.Z.apk` + `SHA256SUMS.txt` on GitHub Releases.
- **In-App Auto-Updater:**
  - Checks GitHub Releases automatically once every 24 hours via WorkManager (using `ETag` / `If-None-Match` conditional headers to stay far below GitHub's 60 req/hr unauthenticated IP cap) + manual **"আপডেট খুঁজুন"** button in Settings.
  - **Mandatory Integrity Gate before Install Prompt:**
    1. Rejects any release whose `versionCode` is `≤` currently installed `versionCode` (anti-downgrade).
    2. Verifies downloaded APK's **SHA-256 hash** against `SHA256SUMS.txt` from the same release.
    3. Verifies downloaded APK's **signing certificate digest** matches the currently installed app's signature via `PackageManager` (prevents tampered or mismatched-key installs).
  - Downloads cleanly, notifies the owner, and opens Android's system Package Installer via `FileProvider` — the owner always taps the final **Install** confirmation manually.

---

## 9. Failure & Edge-Case Matrix

| Situation | Guaranteed Behaviour |
|---|---|
| No internet / flaky network | Audio segments stay queued on disk; WorkManager sends automatically when network returns; Bangla status notice; never rotates API keys |
| Quota exhausted (`429`) | Advances automatically to next step of fallback chain; logs exact step in History |
| API key invalid / revoked (`403`) | Tries backup key; if all fail, shows clear Promito Bangla error + direct button to Key Settings |
| Stage 2 Flash busy (`503` / timeout) | Delivers Stage 1 transcript immediately (zero data loss); flags entry for 1-tap re-process in History |
| Accidental tap (<300ms) or silence | Discarded silently; zero API call; zero paste |
| Incoming phone call / audio focus loss | Recording stops cleanly; all captured segments remain safely saved on disk |
| Bluetooth headset disconnects mid-segment | Falls back cleanly to phone mic or closes segment safely without losing audio |
| App killed or phone rebooted | Unfinished segments and offline queue recover automatically on restart |
| Target box blocks paste | Text stays on clipboard + short Bangla toast ("ক্লিপবোর্ডে আছে, পেস্ট করুন") |
| Focused field is password / OTP | Auto-paste strictly refused; clipboard fallback also warns / avoids silent password injection |
| Accessibility auto-disabled after OS update | App detects disabled service on next paste attempt and shows 1-tap Bangla guide to re-enable |
| Update APK checksum or signature mismatch | Downloaded APK deleted immediately; install blocked; clear security warning shown |

---

## 10. Phased SADS Roadmap & Approval Gates

Every chunk is verified on the owner's **OnePlus 11R (Android 16)**, carries a SADS audit block, commits cleanly at the gate, and waits for owner approval before starting the next chunk.

- **[x] Chunk 0 — Gemini Model Verification (DONE & APPROVED, 2026-12-27)**
  - Tested 3 real voice samples (~1 min each: Bangla, English, Banglish). `gemini-transcribe-1` passed in 2.37–2.66s.
  - Carry-overs logged for Chunk 2: verify native `custom_vocabulary` config (`MUQIME`, `SADS`, `ChatGPT`) and measure Stage 2 text-only Flash latency with `thinkingBudget: 0`.
  - Evidence: [`docs/CHUNK0-RESULTS.md`](CHUNK0-RESULTS.md).

- **[ ] Pre-Chunk 1 Gate — Contract Lock & Component Preview (CURRENT PHASE)**
  - Lock [`docs/CONTRACT.md`](CONTRACT.md) (package ID, data/Tink schema, 2-stage API contract, audio format, FGS/updater security) + settle open decisions (`D-01`, `D-09`, `D-10`, `D-11`).
  - Render real Jetpack Compose Material 3 Expressive components (Floating Ball 5 states, Quick Ball menu, Recording/Segment pill, Permission onboarding cards) in Light/Dark/Dynamic Color with real Promito Bangla text + installable Preview APK on OnePlus 11R.
  - *Gate:* Owner approves visual craft, Bangla typography, and Contract Lock.

- **[ ] Chunk 1 — Floating Button, Segment Recording & Onboarding**
  - Overlay button (instant tap menu, hold-to-record, drag + edge-snap, slide-up hands-free lock, slide-in cancel, tap-to-toggle), 16kHz PCM segment recording + crash recovery + 1-tap undo + 9/10-min limit, Bluetooth `setCommunicationDevice()` routing, audio focus & call safety, Quick Settings tile, OxygenOS Auto-launch/battery onboarding.
  - *Gate:* Works smoothly over other apps on OnePlus 11R; zero lost segments; survives background idle test.

- **[ ] Chunk 2 — Two-Stage Gemini Pipeline, Promito Bangla, Manual Modes & Clipboard**
  - Key settings (multiple keys, Tink + Keystore encryption, live Test button, `x-goog-api-key` header, free-tier privacy notice), Ogg/Opus ~24kbps encoding, Stage 1 `gemini-transcribe-1` (`custom_vocabulary` verified!), Stage 2 Flash (`thinkingBudget: 0`, strict Promito Bangla + all built-in Manual Modes: Raw, Polish, Prompt, Article, Message/Email, Summary, Dev Feedback, Social Post + Custom Modes), spoken-instruction override, Quick Ball mode pinning, fallback chain, PT-reset quota meter, clipboard output.
  - *Gate:* Speak Bangla/English/Banglish in Raw, Polish, Prompt, and Article modes; exact Promito Bangla spelling + exact `MUQIME`/`SADS` spelling lands on clipboard.

- **[ ] Chunk 3 — Accessibility Auto-Paste at Cursor**
  - Accessibility Service with cursor-preserving `ACTION_PASTE`, password-field hard block, Android 13–16 sideloaded Restricted Settings Bangla walkthrough, OS-update disable detector, clipboard fallback toast.
  - *Gate:* Speak over WhatsApp and Muse; text inserts cleanly at cursor without overwriting earlier text; password field strictly blocked.

- **[ ] Chunk 4 — 30-Day Local History, Offline Queue, Polish & GitHub Releases Auto-Updater**
  - Room 30-day history (search, filter, pin, copy, share, re-process in another mode), retention settings, verified zero-backup (`dataExtractionRules` + `allowBackup="false"`), Quick mode, fullscreen video/game hide, System/Light/Dark theme, WorkManager offline queue, GitHub Actions signed release workflow + verified in-app auto-updater (SHA-256 + cert check).
  - *Gate:* One-week real daily use on OnePlus 11R — floating button never disappears, zero lost recordings, zero cloud backup, in-app update verified end-to-end.

- **[ ] Chunk 5 — Ship**
  - Full SADS Red Team audit, battery & memory profiling, final signed Release APK published via GitHub Actions tag, rollback rehearsed, structured owner Ship approval.

---

## 11. Risks & Open Decisions

### Open Decisions (See [`docs/BUILD-STATE.md`](BUILD-STATE.md) Decision Inbox & [`docs/DECISIONS.md`](DECISIONS.md))
- `D-01` — Confirm final app name **"বলো (Bolo)"** and Android package ID (`com.shahidul.bolo`).
- `D-09` — Confirm removing double-tap from the floating ball (for 0ms tap menu) + adding slide-to-cancel & tap-to-toggle.
- `D-10` — Confirm 10-minute session cap (warning at 9:00, auto-stop at 10:00).
- `D-11` — Confirm Bangla digits (`০:৪২ • ৩টি অংশ`) vs Latin digits (`0:42 • 3টি অংশ`) for UI timers and counts.

### Tracked Technical Risks
1. **OxygenOS aggressive background killing** — Mitigated via lightweight `specialUse` overlay service, Quick Settings tile, guided OxygenOS Auto-launch/battery setup in Chunk 1, and 1-week burn-in in Chunk 4.
2. **Android 13–16 sideloaded Restricted Settings blocking Accessibility** — Mitigated via step-by-step Bangla walkthrough in Chunk 3 onboarding.
3. **Free-tier Gemini limits or model deprecation** — Mitigated via configurable model IDs in Settings, PT-reset local quota meter, 2-key + Flash fallback chain, and Stage 2 graceful fallback to Stage 1 transcript.
4. **Stage 2 Flash latency / 503 spikes** — Mitigated by sending text-only payloads with `thinkingBudget: 0` (re-measured in Chunk 2) and instant Stage 1 fallback.
5. **Promito Bangla consistency on edge spellings** — Mitigated via dedicated Promito Bangla rules in Stage 2 system prompt + Chunk 2 test suite covering tricky spellings (`প্রচণ্ড`, `তৈরি`, `কী/কি`, `।`, mixed `MUQIME`/`SADS`).

---

## 12. Measures of Success

1. Speaking Bangla/Banglish over WhatsApp lands cleanly at the cursor in **Promito Bangla spelling** with proper `।` punctuation, without erasing previously typed text.
2. Multi-segment dev feedback preserves exact custom terms (`SADS`, `MUQIME`) and structures cleanly under **Dev Feedback** or **Prompt** mode.
3. Opening Bolo manually lets the owner dictate or re-process an **Article**, **Email/Message**, **Summary**, or **Custom Mode** cleanly without inventing facts.
4. Across 7 days of real use on OnePlus 11R, the floating button never silently disappears and zero spoken audio is lost (including offline & incoming-call scenarios).
5. Thirty days of history stay strictly on-device (`allowBackup="false"` + `dataExtractionRules` verified), API keys stay Tink+Keystore encrypted, and recurring cost stays \$0.
