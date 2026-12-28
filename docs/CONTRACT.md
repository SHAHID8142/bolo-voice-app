# Contract Lock — বলো (Bolo)

**Archetype:** `mobile-app` (Native Android 16 Utility)  
**Contract Version:** `1.0 — LOCKED` (2026-12-28, owner approved)  
**Status:** **LOCKED** — Approved by owner 2026-12-28 before Chunk 1 code starts.  
*Changing any locked contract item after this lock requires a SADS Pivot (`orchestrator-first-run` rule 6c).*

---

## Plain-Language Sign-Off Summary

- **You will see/do:** Nothing changes visually yet — this contract locks the invisible plumbing underneath Bolo so your speech never gets lost, your API keys stay encrypted, your history never leaks to Google Drive, and GitHub Release updates install safely over older versions without losing data.
- **Data saved:** Local SQLite database (Room) for 30+ day text history and pending segment queues; encrypted Proto DataStore (Google Tink + Android Keystore) for API keys and app settings; temporary internal PCM/Opus audio files deleted immediately after successful send.
- **Why this way:** Fixing package IDs, encryption libraries, backup exclusions, or the 2-stage Gemini pipeline *after* building screens causes painful rewrites or broken updates. Locking verified Android 16 standards upfront keeps every chunk clean.
- **What could break:** Changing the package ID later forces a full uninstall (wiping local history); using deprecated `EncryptedSharedPreferences` risks OEM keystore crashes; skipping Android 13–16 Restricted Settings guidance would make Chunk 3 auto-paste look dead on sideloaded installs.

---

## 1. Application Identity, SDK & Signing Contract

| Key | Locked Value | Notes / Verification |
|---|---|---|
| `applicationId` | `com.shahidul.bolo` *(LOCKED, `D-01`)* | Immutable once v1 installs on OnePlus 11R — changing breaks in-app updates |
| `compileSdk` / `targetSdk` | `36` (Android 16) | Verified target for OnePlus 11R (Android 16 / OxygenOS) |
| `minSdk` | `31` (Android 12) | Clean modern `AudioManager.setCommunicationDevice`, `dataExtractionRules`, Dynamic Color |
| Language / UI | Kotlin `2.3.20` + Jetpack Compose BOM `2026.03.01` (`material3` 1.4.x + custom `BoloMotion` calibrated springs) | `material3:1.5.0` requires `compileSdk 37` + `AGP 9.1.0`; deferred until SDK 37 is targeted |
| UI Language & Theme | **100% English UI** (Latin digits `0:42 • 3`); **Adaptive Theme** (`System` default / `Light` / `Dark` + Dynamic Color) | Dictation & transcript output auto-detect Bangla (strict Promito Bangla) + English + Banglish |
| Signing | Single release keystore stored **only** in GitHub Actions Secrets | Local debug builds use separate `.debug` suffix (`com.shahidul.bolo.debug`) so debug never collides with installed release |
| Icons / Emoji | Material Symbols vector assets only; **0 emoji** in strings/resources | Enforced in code review & lint checks |

---

## 2. Local Data & Privacy Contract

### 2.1 Zero-Cloud / Zero-Transfer Backup Exclusion (Android 12–16)
`AndroidManifest.xml` MUST declare all three:
- `android:allowBackup="false"`
- `android:fullBackupContent="@xml/backup_rules"` (excludes `.` across `root`, `file`, `database`, `sharedpref`)
- `android:dataExtractionRules="@xml/data_extraction_rules"` excluding **both** `<cloud-backup>` AND `<device-transfer>` for `database`, `sharedpref`, `file`, and `root` (verified 2026-12-28: `allowBackup="false"` alone does not block Android 12+ D2D transfers).

### 2.2 Secret & Settings Storage (No Deprecated `EncryptedSharedPreferences`)
- **Deprecated rejected:** `androidx.security:security-crypto` (`EncryptedSharedPreferences`) is officially deprecated (`1.1.0-alpha07+`, verified 2026-12-28) due to synchronous main-thread I/O and OEM keyset corruption.
- **Locked replacement:** **Jetpack Proto DataStore + Google Tink (`StreamingAead`)** with master key in **Android Keystore**:
  - `secrets.pb` (Tink-encrypted): ordered list of `ApiKeyEntry(id, label, keyValue, isEnabled, createdAtEpochMs)`.
  - `settings.pb` (DataStore): `themeMode`, `activeModeId`, `pinnedQuickBallModeIds[3]`, `outputLanguage (AUTO|ENGLISH|BANGLA)`, `tone (CASUAL|NEUTRAL|FORMAL)`, `instantRawOneStep`, `spokenInstructionEnabled`, `retentionDays (30|60|90|0=never)`, `hideInFullscreen`, `stage1ModelId`, `stage2ModelId`, `overlayEdge (LEFT|RIGHT)`, `overlayYFraction`, `lastUpdateEtag`, `lastUpdateCheckEpochMs`.

### 2.3 Room Database Schema (`bolo.db`, Version 1)
Four core tables — no user accounts, no cloud sync fields:

1. **`dictation_history`**
   - `id` (TEXT PK UUID)
   - `created_at_ms` (INTEGER indexed)
   - `target_app_package` (TEXT nullable — e.g. `com.whatsapp`, or `in_app`)
   - `target_app_label` (TEXT nullable)
   - `mode_id` (TEXT — e.g. `raw`, `polish`, `prompt`, `article`, `email`, `summary`, `dev_feedback`, `social`, or custom UUID)
   - `mode_label` (TEXT — English display label, e.g. `Polish`, `Article`)
   - `output_language` (TEXT — `AUTO | ENGLISH | BANGLA`)
   - `tone` (TEXT — `CASUAL | NEUTRAL | FORMAL`)
   - `source_kind` (TEXT — `VOICE | CLIPBOARD_EDIT | REPROCESS`)
   - `raw_transcript` (TEXT — Stage 1 output, preserved for `Original / Final` toggle and 1-tap re-roll!)
   - `final_text` (TEXT — delivered output)
   - `stage1_model` (TEXT), `stage1_key_label` (TEXT)
   - `stage2_model` (TEXT nullable), `stage2_key_label` (TEXT nullable)
   - `stage2_status` (TEXT — `APPLIED | SKIPPED_INSTANT_RAW | FALLBACK_STAGE1_ONLY`)
   - `duration_ms` (INTEGER), `segment_count` (INTEGER)
   - `is_pinned` (INTEGER 0/1 indexed)

2. **`pending_sessions` & `pending_segments`** (Crash-safe local recording & offline queue)
   - `pending_sessions`: `session_id` (PK), `state` (`RECORDING | PAUSED_WITH_SEGMENTS | ENCODING | QUEUED_OFFLINE | SENDING | FAILED_RETRYABLE`), `mode_id`, `target_app_package`, `total_duration_ms`, `created_at_ms`, `retry_count`, `last_error`
   - `pending_segments`: `segment_id` (PK), `session_id` (FK CASCADE), `order_index`, `file_path` (app-private `filesDir/segments/`), `duration_ms`, `created_at_ms`
   - **Invariant:** Files in `filesDir/segments/` and encoded `filesDir/outbox/*.ogg` are deleted immediately inside the success transaction after `dictation_history` insert + clipboard/paste handoff.

3. **`custom_vocab`**
   - `id` (INTEGER PK AUTOINCREMENT), `term` (TEXT UNIQUE COLLATE NOCASE), `priority` (INTEGER default 0), `created_at_ms` (INTEGER)
   - Hard cap enforced in repository: **1,000 rows** (Stage 1 sends top priority terms first; UI notes strongest biasing within top ~100).

4. **`custom_modes`**
   - `id` (TEXT PK UUID), `label` (TEXT — concise English display label), `icon_name` (TEXT — allowlisted Material Symbol key), `instruction` (TEXT — max 600 chars), `sort_order` (INTEGER), `is_built_in` (INTEGER 0/1).

5. **`quota_usage`** (Local RPD counter)
   - `pt_date` (TEXT — `YYYY-MM-DD` in `America/Los_Angeles` Pacific Time, matching Google AI Studio free-tier RPD reset, verified 2026-12-28), `key_id` (TEXT), `model_id` (TEXT), `request_count` (INTEGER), `last_error_code` (INTEGER nullable). Composite PK `(pt_date, key_id, model_id)`.

---

## 3. Audio Capture & Session State Machine Contract

### 3.1 Core State Machine

```text
IDLE
  ├─ Hold (≥180ms) / Tap-Toggle ──► RECORDING_HELD ──(slide up)──► RECORDING_LOCKED
  │                                     │  │                             │
  │                  (slide inward) ◄───┘  │ (release ≥300ms)            │ (tap stop)
  │                     discard            ▼                             ▼
  │                              ACCUMULATING_SEGMENTS ◄─────────────────┘
  │                                 │  │  │
  │         (hold again) ───────────┘  │  └── (undo last) ──► remove last segment (→ IDLE if 0 left)
  │                                    │
  │                              (tap Send / Quick release)
  │                                    ▼
  │                             ENCODING_OPUS (16kHz mono Ogg/Opus ~24kbps)
  │                                    │
  │                                    ▼
  │                         SENDING_STAGE1 (gemini-transcribe-1)
  │                            ├── offline/network ──► QUEUED_OFFLINE (WorkManager retry)
  │                            ├── 429/403/5xx ──────► Fallback chain (Backup key → Flash audio)
  │                            └── 200 OK ───────────► SENDING_STAGE2 (Flash text, thinkingBudget=0)
  │                                                       ├── 200 OK ─────────► DELIVER (Paste/Clipboard + History + Wipe Audio)
  │                                                       └── 503/timeout ────► DELIVER Stage 1 fallback + flag for re-process
```

- **Capture format:** `AudioRecord`, 16,000 Hz, mono (`CHANNEL_IN_MONO`), 16-bit PCM (`ENCODING_PCM_16BIT`), written directly to segment file on disk (never RAM-only).
- **Minimum clip guard:** `<300ms` or below silence threshold → discarded automatically, never enters `ACCUMULATING_SEGMENTS`.
- **Upload encoding:** Concatenated segments encoded to **16kHz mono Ogg/Opus (~24kbps)** (`~176 KB/min`, `10 min ≈ 1.8 MB`, well inside Gemini's **20 MB** inline payload limit, verified 2026-12-28).
- **Duration cap:** Warn at `9:00`; auto-stop at `10:00` (`D-10`, LOCKED) moving cleanly to `ACCUMULATING_SEGMENTS` with zero audio loss.
- **Bluetooth routing:** When `BLUETOOTH_CONNECT` is granted and an `AudioDeviceInfo` of type `TYPE_BLUETOOTH_SCO` or `TYPE_BLE_HEADSET` is in `audioManager.availableCommunicationDevices`, set `audioManager.mode = MODE_IN_COMMUNICATION` and call `setCommunicationDevice(device)`; always call `clearCommunicationDevice()` and restore `MODE_NORMAL` in `finally` (verified 2026-12-28).

### 3.2 Exhaustive Floating Orb & Recording State Machine Failure Matrix (S1–S15)

| ID | Edge Case / Failure Mode | Deterministic Fix |
|---|---|---|
| `S1` | Drag vs Hold disambiguation | Exceeding `touchSlop` before `180ms` enters `DRAGGING` (orb moves freely, no recording). Holding steady `≥180ms` enters `RECORDING_HELD` and locks orb window coordinates until release. |
| `S2` | Left-edge vs Right-edge slide-to-cancel direction | Cancel direction is computed dynamically as **inward toward screen center** (right-drag when docked left, left-drag when docked right). Haptic ticks fire at `50%` (armed cue) and `100%` (cancel committed). |
| `S3` | Android 16 predictive-back gesture-edge conflict | Call `setSystemGestureExclusionRects` (`≤200dp` vertical band around the docked orb) and clamp orb coordinates strictly inside `statusBars + displayCutout + navigationBars + ime` safe insets. |
| `S4` | Multi-touch / palm / `ACTION_CANCEL` | Track a single `activePointerId` and ignore secondary pointers. On `ACTION_CANCEL`: if cancel threshold reached (`≥100%`), discard; otherwise if clip duration `≥300ms`, finalize & save segment so no speech is lost. |
| `S5` | Rotation / split-screen / IME keyboard appearance | Persist normalized `(edge: LEFT|RIGHT, yFraction: 0..1)` rather than raw pixel `(x, y)`; reflow and clamp above IME seamlessly on configuration or inset change. |
| `S6` | Accidental pocket tap (`<300ms`) or pure silence | Discard silently without saving a segment, firing haptics, making an API request, or touching the clipboard. |
| `S7` | Rapid tap / double-Send race condition | Drive transitions through an atomic `StateFlow` guarded by a coroutine `Mutex`. While `ENCODING_OPUS` or `SENDING_*`, disable duplicate Send triggers while keeping button width constant (no layout jump). |
| `S8` | Target app focus & keyboard preservation | Docked orb window uses `FLAG_NOT_FOCUSABLE | FLAG_LAYOUT_IN_SCREEN` so the active cursor and soft keyboard (e.g., WhatsApp) never dismiss. Quick Ball menu adds `FLAG_WATCH_OUTSIDE_TOUCH` so tapping outside closes it cleanly without stealing editor focus. |
| `S9` | Forgotten pending segments across screen-off / process death | Persist every finalized segment inside `pending_sessions` / `pending_segments` on internal disk immediately. Restore the ready badge after screen unlock or restart; show a gentle English prompt if pending segments are older than `24h`. |
| `S10` | `9:00` warning & `10:00` hard cap mid-sentence | At `9:00`: switch timer/ring to amber warning tone + subtle double haptic pulse. At `10:00`: stop capture cleanly, save the segment to `ACCUMULATING_SEGMENTS`, and wait for user Send — never auto-send unexpectedly. |
| `S11` | Incoming phone/VoIP call or audio focus loss | Register `AudioManager.OnAudioFocusChangeListener` and `TelephonyCallback.CallStateListener` (where permitted). On focus loss or `CALL_STATE_RINGING`/`OFFHOOK`, finalize & save the active segment immediately and release `AudioRecord`. |
| `S12` | Bluetooth headset connect/disconnect mid-segment | Register `AudioDeviceCallback`. On headset disconnect, close the active chunk cleanly, call `clearCommunicationDevice()`, fall back to the built-in phone mic without crashing, and notify via subtle English status chip. |
| `S13` | Runtime permission revoked while overlay is alive | Pre-check `RECORD_AUDIO` and `SYSTEM_ALERT_WINDOW` before every FGS start. Catch `SecurityException` and `ForegroundServiceStartNotAllowedException`, clean up state to `IDLE`, and show an actionable English recovery card linking to App Info/Settings. |
| `S14` | Fullscreen video / game immersion | When `hideInFullscreen` is enabled in Settings, detect immersive system UI visibility and collapse the orb to a subtle 10%-opacity edge handle (or hide fully until notification/tile tap). |
| `S15` | OxygenOS aggressive process kill | Run `OverlayKeepAliveService` (`specialUse` FGS, `START_STICKY`) with silent minimizable notification + Quick Settings tile + guided OnePlus Auto-launch & unrestricted battery onboarding. Disk-first segment writes guarantee zero lost audio even on hard kill. |

---

## 4. Two-Stage Gemini REST API Contract

- **Auth Header (Mandatory):** `x-goog-api-key: <decrypted_key>` on every HTTPS request (TLS 1.2+ only). **Forbidden:** `?key=` URL query strings; **Forbidden:** logging request headers or keys in Logcat/crash logs.
- **Stage 1 — Speech-to-Text:**
  - Default model: `gemini-transcribe-1` (editable in Settings).
  - Payload: inline base64 Ogg/Opus audio (`mime_type: audio/ogg` or verified supported Opus container — live schema verified at start of Chunk 2 before wiring!) + `transcription_config` with `mode` (`smart` or `verbatim`) and `custom_vocabulary` (ordered terms from `custom_vocab`, verified in Chunk 2 against `MUQIME`, `SADS`, `ChatGPT`).
  - Timeout: 30s connect/read per attempt.
- **Stage 2 — Promito Bangla & Mode Formatter (Text-Only):**
  - Default model: `gemini-3.8-flash` (editable in Settings).
  - Skipped ONLY if user selected `Raw` AND enabled `instantRawOneStep` in Settings.
  - Payload: Stage 1 text only (plus optional clipboard snippet for **Edit / Reply Clipboard** mode) + tight system instruction enforcing:
    1. **Output Language (`AUTO | ENGLISH | BANGLA` — `D-14`):** `AUTO` keeps Bangla as Bangla, English as English, Banglish naturally mixed. `ENGLISH` transcribes + translates + polishes into fluent English in one call (0 extra API calls). `BANGLA` translates + polishes into strict **বাংলা একাডেমি প্রমিত বানানরীতি** (proper Bangla dari `।`, natural *চলিত* register, never archaic *সাধু*).
    2. **Tone (`CASUAL | NEUTRAL | FORMAL` — `D-14`):** Applied in-app (and carried cleanly on re-rolls) to shape formality without changing core meaning.
    3. Preserve English brand/technical terms and custom vocabulary (`SADS`, `MUQIME`, `ChatGPT`) in exact Latin spelling unless user explicitly asks otherwise.
    4. Apply selected Mode rules (`Raw`, `Polish`, `Prompt`, `Article`, `Message & Email`, `Summary & Bullets`, `Dev Feedback`, `Social Post`, or Custom instruction) — never invent facts not present in the transcript.
    5. When `Polish` + `spokenInstructionEnabled`, detect and obey leading spoken framing instructions and strip the framing phrase from output.
  - Generation config: **`thinkingBudget: 0`** (or minimal non-thinking config supported by model — verified in Chunk 2!) to target ~1–2s response and eliminate Chunk 0's 5,934-token latency spike.
  - Timeout: 15s. On timeout/503/429 after key fallback → immediately deliver Stage 1 transcript with `stage2_status = FALLBACK_STAGE1_ONLY`.

---

## 5. Android 16 Services, Accessibility & Security Floors

1. **Foreground Service Compliance (Android 15/16, verified 2026-12-28):**
   - `MicRecordingService`: `android:foregroundServiceType="microphone"`, `android:exported="false"`. Started ONLY when `RECORD_AUDIO` is granted AND either Bolo's activity is in foreground OR `SYSTEM_ALERT_WINDOW` floating overlay is currently visible on screen. Stops immediately when recording stops.
   - `OverlayKeepAliveService`: `android:foregroundServiceType="specialUse"` with `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" android:value="persistent_floating_voice_dictation_button" />`, `android:exported="false"`, silent low-importance notification channel.
2. **Accessibility Service (`BoloPasteAccessibilityService`, Chunk 3):**
   - Minimal event scope (`typeWindowStateChanged` / focused input retrieval only; `canRetrieveWindowContent="true"` ONLY to locate `FOCUS_INPUT` editable node — never reads, stores, or transmits screen text!).
   - **Hard Password Block:** Refuses paste if `node.isPassword` OR inputType includes any password variation (`PASSWORD`, `WEB_PASSWORD`, `VISIBLE_PASSWORD`, `NUMBER_PASSWORD`).
   - **Cursor-Preserving Paste:** Writes text to `ClipboardManager`, then invokes `node.performAction(AccessibilityNodeInfo.ACTION_PASTE)`. Falls back to clipboard-only + concise English toast if `performAction` returns `false`.
   - **Sideloaded Restricted Settings UX:** Onboarding checks if service is disabled and provides the exact 4-step English guide to tap `App Info → ⋮ → Allow restricted settings` (verified 2026-12-28).
3. **In-App GitHub Release Updater (Chunk 4):**
   - Endpoint: `https://api.github.com/repos/SHAHID8142/bolo-voice-app/releases/latest` with `If-None-Match: <lastUpdateEtag>`.
   - Required release assets: `bolo-vX.Y.Z.apk` + `SHA256SUMS.txt`.
   - **Verification Gate (all 3 must pass or abort & delete file):**
     1. Parsed `versionCode > BuildConfig.VERSION_CODE` (anti-downgrade).
     2. Computed SHA-256 of downloaded APK == expected hash in `SHA256SUMS.txt`.
     3. `PackageManager.getPackageArchiveInfo(..., GET_SIGNING_CERTIFICATES)` signing cert SHA-256 == installed app's signing cert SHA-256.
   - Install triggered via `FileProvider` URI + `ACTION_VIEW` (`application/vnd.android.package-archive`); owner confirms Android system dialog.

---

## 6. Design System Contract (Preview Gate)

- **Theme:** `MaterialExpressiveTheme` (or verified Compose BOM equivalent) + **Adaptive System / Light / Dark** modes (default: `System`) + Dynamic Color (Android 12+) with curated calm teal-slate static fallback palette.
- **UI Language & Numerals:** **100% English UI** (no dual-language or Bengali UI labels) using Latin digits (`0:42 • 3 segments`) with tabular numerals (`tnum`). Dictated Bangla/Banglish **transcript output** uses native `Noto Sans Bengali` fallback with matra-safe `lineHeight ≥ 1.7× fontSize` (e.g., `28.sp` on `16.sp`), `letterSpacing = 0.sp`, zero synthetic italics, and strict Promito Bangla spelling.
- **Spacing & Targets:** 4dp/8dp grid, minimum `48.dp` interactive target size on every control, `≥4.5:1` contrast, zero nested card-in-card containers (max 2 visible layers), concentric corner radii (`outer = inner + padding`).
- **Iconography:** Single library (Material Symbols Rounded vector drawables, uniform optical weight). Zero emoji anywhere.
- **Preview Deliverables (required before Chunk 1 implementation):**
  1. Floating Voice Orb (all states: Idle, Recording Held, Slide-to-Lock Active, Slide-to-Cancel Active, Segments Ready, 9:00 Limit Warning)
  2. Quick Ball Menu (3 pinned modes + `More` + compact `Output Language: Auto | EN | BN` chip + `Quick Dictate`, `Tap to Record`, `Edit Clipboard`, `History`, `Settings`, `Hide`)
  3. Recording & Segment Control Bar (waveform, tabular timer, active `Mode • Lang` pill, `Undo`, `Lock`/`Stop`, `Send` + loading width-lock)
  4. Manual Modes Studio (`Output Language` + `Tone` selectors + Real Promito Bangla / English Translation Transcript Preview Card with `Final / Original` toggle & `Re-roll`) + Chunk 1 Onboarding Permission Cards (System / Light / Dark + Dynamic Color)
