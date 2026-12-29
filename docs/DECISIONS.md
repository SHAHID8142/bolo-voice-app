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

### D-06 — Promito Bangla Spelling Standard (Dictation Output)
- **Date:** 2026-12-28 *(UI scope superseded by `D-13`: English-only UI)*
- **Status:** **Approved (Owner Directive)**
- **Decision:** Enforce **বাংলা একাডেমি প্রমিত বানানরীতি** across all **Bangla transcription outputs** (keeping natural *চলিত* style and exact English/custom brand spelling like `MUQIME`, `SADS`), including proper Bangla dari (`।`) instead of ASCII `.`. *(Note: app UI strings are 100% English per `D-13`.)*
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

### D-01 — App Name & Immutable Package ID
- **Date Decided:** 2026-12-28 (owner reply: "1. yes")
- **Status:** **Approved & LOCKED**
- **Decision:** Finalize app name **"Bolo"** (brand: বলো / Bolo) and immutable Android package ID `com.shahidul.bolo` (debug builds use `com.shahidul.bolo.debug`).

### D-09 — Floating Button Gesture Conflict Resolution & S1–S15 State Audit
- **Date Decided:** 2026-12-28 (owner reply: "2. yes check the states and imagine all possible problems and fixes.")
- **Status:** **Approved & LOCKED**
- **Decision:** Remove **double-tap** from the floating button for 0ms instant tap menu; add **dynamic inward slide-to-cancel** and **accessible tap-to-toggle** in menu; lock exhaustive **S1–S15** edge-case fixes in [`docs/CONTRACT.md` §3.2](CONTRACT.md).

### D-10 — 10-Minute Maximum Recording Session Limit
- **Date Decided:** 2026-12-28 (owner reply: "3. yes")
- **Status:** **Approved & LOCKED**
- **Decision:** Cap single recording session at 10 minutes (soft amber warning + double haptic at 9:00, clean auto-stop at 10:00 keeping all segments ready to send).

### D-11 — UI Numeral System (Superseded by D-13 for English-Only UI)
- **Date Decided:** 2026-12-28 (owner reply: "4. yes but the APP interface need to be in english not dual language or bengali neeeded for UI")
- **Status:** **Superseded by `D-13`**
- **Note:** Consistent single numeral system rule kept; because app UI is English-only, UI timers/counts use **Latin tabular digits** (`0:42 • 3`), never mixing `০` and `0`.

### D-12 — Contract Lock v1.0, Docs Push & Android 16 SDK Setup
- **Date Decided:** 2026-12-28 (owner reply: "5. yes")
- **Status:** **Approved & LOCKED**
- **Decision:** Lock [`docs/CONTRACT.md`](CONTRACT.md) `v1.0`, push locked docs to `origin/main`, install Android 16 (API 36) SDK + `build-tools`, and build/render the real Jetpack Compose Component Preview (sidecar + debug Preview APK for OnePlus 11R).

### D-13 — English-Only App UI & Adaptive Theme System
- **Date Decided:** 2026-12-28 (owner reply: "4. yes but the APP interface need to be in english not dual language or bengali neeeded for UI and make the UI adoptible like dark, light, and systeem themes.")
- **Status:** **Approved & LOCKED**
- **Decision:** All app UI chrome, labels, menus, onboarding, toasts, and errors are **100% English** with Latin tabular digits (`0:42 • 3`). No dual-language or Bengali UI strings. Dictation/transcription output remains Bangla + English auto-detect with strict **Promito Bangla** spelling (`D-06`), rendered in transcript cards with matra-safe `Noto Sans Bengali` fallback. Theme supports **System** (default), **Light**, and **Dark** plus Android 12+ **Dynamic Color** toggle with refined static fallback palettes.
- `D-14` — **One-Shot Translate + Polish & Power Writing Additions (2026-12-28, Approved & LOCKED):** Owner approved keeping all important suggestions:
  1. Orthogonal **`Output Language` selector (`Auto | English | Bangla`)** in Quick Ball + App Studio — transcribes, translates, and polishes in the existing Stage 2 Flash call (0 extra API calls).
  2. In-app **`Tone` selector (`Casual | Neutral | Formal`)** (kept off Quick Ball for overlay simplicity).
  3. **`Edit / Reply Clipboard`** voice-edit workflow (Chunk 2, zero extra permissions).
  4. **`Original / Final` toggle & 1-tap Re-roll** across Mode/Language/Tone (Chunk 2/4).
  5. **Voice Snippets** deferred cleanly to Chunk 4 Settings.

### D-15 — Visual Direction A: "Expressive Acoustic Studio"
- **Date Decided:** 2026-12-28 (owner reply: `"A"`)
- **Status:** **Approved & LOCKED** (owner reply `"Approve"`, 2026-12-28)
- **Decision:** Upgrade Bolo's visual system to Direction A ("Expressive Acoustic Studio"): warm mineral neutral grounds (`#F5F4F0` Light / `#0E1010` Dark), deep slate ink primary, **Acoustic Vermilion** (`#D9381E` Light / `#FF7B66` Dark) strictly for live recording & 14-bar tapered waveform, borderless tonal surface ladder, Android 16 **Connected Segmented Pills** (raised `#2E3535` thumb on `#131616` track in Dark mode), and **Expressive Grouped Slabs** (`24.dp` outer / `6.dp` inner seams, `3.dp` gap, zero horizontal dividers).
- **Evidence:** Before/After unslop score dropped **`10 → 0`** (S1 = 0, S2 = 0, S3 = 0); 8 renders + live `muqime_pixel` emulator screenshot in `docs/previews/chunk1/`.


### D-16 — Brand Identity: Concept 1 Upgraded ("Acoustic Studio Pulse — Bindu Spark")
- **Date Decided:** 2026-12-28 (owner reply: `"Concept 1 ইস গুড আমার মনে হয় এক্ট আপগ্রেড করে এইটাই বেবহার করা যাবে."`)
- **Status:** **Approved & LOCKED** (owner reply: `"Approve looks nice and good to me"`, 2026-12-28)
- **Decision:** Replace the legacy placeholder teal microphone icon and generic Floating Orb mic with the upgraded **Concept 1 ("Acoustic Studio Pulse — Bindu Spark")** mark across every Android 16 surface:
  - **Android 16 Adaptive App Icon** (`mipmap-anydpi-v26/ic_launcher.xml` + `ic_launcher_round.xml`): radial matte-obsidian studio surface (`#1E2429 → #0D1012`), 5 optically balanced rising alabaster bars (`#F7F6F2`), glowing Acoustic Vermilion Bindu Spark dot (`#E84528`, strictly within `r ≤ 29.7dp` inside the `33dp` safe circle), plus a crisp `<monochrome>` layer for Android 16 Material You Themed Icons.
  - **Floating Voice Orb (`BoloStudioEmblem`):** Bespoke Canvas mark in Idle + Segments Ready states, vivid Acoustic Vermilion active recording pill (`RECORDING_HELD`), and matte obsidian + Vermilion Lock badge capsule (`SLIDE_LOCK_ACTIVE`).
  - **Unified System Marks:** `ic_bolo_mark_mono.xml` wired into Quick Settings Tile, Foreground Notifications, and the 40dp Bolo Home header badge; removed legacy `ic_launcher_bolo.xml`.


### D-17 — Pull Verified In-App Updater & GitHub Actions Signed Release Forward to Chunk 1B
- **Date Decided:** 2026-12-28 (owner selected Chunk 1B via interactive decision prompt)
- **Status:** **Approved & LOCKED**
- **Decision:** Move the GitHub Actions signed Release CI workflow (`vX.Y.Z` tags publishing `bolo-vX.Y.Z.apk` + `SHA256SUMS.txt`) and the verified Android in-app updater (ETag daily WorkManager check + manual Setup check + 3-gate integrity verification: anti-downgrade `versionCode`, SHA-256 digest match, `PackageManager` signing certificate SHA-256 match + `FileProvider` install) forward from Chunk 4 to **Chunk 1B**, so the owner receives 1-tap verified updates on OnePlus 11R starting from Chunk 2 onward.


### D-18 — Pivot: Remove Accessibility Auto-Paste (`BIND_ACCESSIBILITY_SERVICE`) for Clean Sideload & 1-Tap Updates
- **Date Decided:** 2026-12-28 (owner selected `"পথ ২"`)
- **Status:** **Approved & LOCKED** *(supersedes Chunk 3 Accessibility auto-paste in `PLAN.md` §6.5, §10 & `CONTRACT.md` §5.2; preserved on tag `sads-checkpoint-chunk3-20261228-1706`)*
- **Decision:** Remove `BoloPasteAccessibilityService` and `BIND_ACCESSIBILITY_SERVICE` from the app so sideloaded GitHub Releases (`v0.3.2+`) and 1-tap in-app updates install cleanly on OnePlus 11R (Android 16 / Bangladesh region) without being hard-blocked by Google Play Protect's Enhanced Fraud Protection (*"App blocked to protect your device"* with no *"Install anyway"* button). Dictation delivers reliably to `ClipboardManager` (plus optional in-app share/copy and Restricted Settings guide kept solely for `SYSTEM_ALERT_WINDOW`).


### D-19 — Chunk 4 Navigation (`Home | History | Modes | Setup`), Focused Home Studio & Zero In-App Overlay Conflict
- **Date Decided:** 2026-12-28 (owner reply: `"A"` after physical OnePlus 11R live feedback)
- **Status:** **Approved & LOCKED**
- **Decision:**
  - Replace the top 3-pill tab strip with an Android 16 Material 3 bottom **`NavigationBar`** (`Home` | `History` | `Modes` | `Setup`).
  - Redesign `Home` (`TAB_HOME = 0`) as a focused dictation studio: compact top bar with `Bolo` mark + active preset + 1-tap `Orb Active / Orb Off` toggle pill (removing the redundant floating-orb explainer card from Home), a single thumb-friendly Studio Record/Control card (idle tap-to-speak swapping in-place to 14-bar waveform, timer, `Undo`, `Stop`, `Send`), compact `Mode • Output Language • Edit Clipboard` preset bar, Latest Result card (`Final / Original`, `Copy`, `Share`, `Re-roll`), and `Recent History` preview (`"See all in History"`).
  - Strictly suppress overlay windows (`orbHost`, `QuickBallMenu`, and `RecordingControlBar`) whenever `BoloSessionHolder.appInForeground == true`, even while a recording/session is active, eliminating overlapping in-app + overlay popups.
  - Persist local history (`DictationHistoryEntity`), Voice Snippets (`VoiceSnippetEntity`), and offline pending queue metadata (`PendingSessionEntity` / `PendingSegmentEntity`) in Room SQLite (`bolo.db`, strictly excluded from cloud backup & D2D transfer) with instant full-text search, filters (`All | Pinned | Queued`), 30/60/90/Forever retention, 1-tap Re-process, Stage 2 `503` backup Flash model fallback, and `AQ....` / `AIza...` key diagnostics.


### D-20 — Single Movable Bubble Redesign (Remove Fixed Bottom Overlay Bar) & Stage 2 Speed Upgrade
- **Date Decided:** 2026-12-28 (owner selected `"Option 1"` after physical OnePlus 11R screenshot + latency feedback)
- **Status:** **Approved & LOCKED** *(updates `CONTRACT.md` §3 / §4 / S8 for overlay bar removal & Stage 2 default)*
- **Decision:**
  - **Eliminate fixed bottom overlay `barView` (`RecordingControlBar` over other apps):** Outside Bolo, only the single movable Floating Voice Orb (`FloatingVoiceOrb`) appears — including `OrbUiState.SENDING` (spinner inside the movable orb) and `SEGMENTS_READY` (`0:04 • 1 seg`). `RecordingControlBar` remains solely inside Bolo's in-app `Voice Studio`.
  - **Orb-anchored contextual `QuickBallMenu`:** Position `QuickBallMenu` dynamically above or below the orb's `yFraction` instead of pinned at screen bottom, showing prominent `Send Now` / `Undo` / `Discard` (or `Stop & Save` when locked) whenever active segments exist.
  - **Customizable `"After recording finishes"` (`RecordingFinishAction`):** Owner chooses `Ready pill` (default multi-segment), `Auto-send` (immediate 1-step send on release/stop), or `Auto-open actions` (automatically opens orb-anchored `QuickBallMenu`).
  - **Processor / Pipeline Speed Optimization:** Switch `DEFAULT_STAGE2_MODEL` to verified low-latency `gemini-3.5-flash-lite` (auto-migrating uncustomized `gemini-3.8-flash` defaults once), tighten Stage 2 text timeout to `7s`, reuse pooled Keep-Alive TLS sockets in `GeminiRestClient`, eliminate `OpusAudioEncoder` busy-wait `0L` loops (`32 KB` buffer + `2ms` dequeue wait), and load Voice Snippets concurrently during Stage 1.


### D-21 — v0.5 Reliability & UX Polish Audit Recovery (`Option A` on `feat/v0.5-reliability-ux-polish`)
- **Date Decided:** 2026-12-29 (owner approved `"Option A"` after full audit of `freepi` branch `88611b6`)
- **Status:** **Approved & LOCKED**
- **Decision:**
  - **Preserve `D-18` (Clipboard Delivery):** Keep `BIND_ACCESSIBILITY_SERVICE` excluded (`T07`/`T08` remain deferred) while keeping `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL` focus protection (`T06`).
  - **Fix `T11` Ordering & Contiguous-Run Integrity + Streaming Silence Trim:** Group uncached segments into contiguous runs so cached long-segment transcripts (`>= 8s`) merge in strict spoken order (also awaiting in-flight jobs); scan PCM chunks streamingly in `SegmentSilenceTrimmer` (`<= 32 KB` buffer instead of whole-file `readBytes()`).
  - **Persist Local Diagnostics:** Store last 50 secret-free `DiagnosticsStore` records in app-private `SharedPreferences` (`bolo_diagnostics_prefs`, excluded from backup) with non-deprecated clipboard copy.
  - **Clean Single-Nav `Home` (`Bolo Studio`) & Compact `History`:** Remove duplicate top-bar History/Settings icons; elevate `Everyday | Prompt Agent | Bangla Compose` + `More ▾` sheet in Home Studio with scrollable session/recent dictation cards (`Copy`, `Refine`, `Switch Mode`, `Original / Final`), clear refining preview banner, and thumb-zone bottom Mic dock; enforce true compact 3-line History cards with a single `Copy` button opening one unified `HistoryDetailSheet`.
  - **Recognizable Edge-Tuck Orb (`T14–T15`):** Replace clipped white sliver with a proper translucent `38dp × 52dp` Bolo edge handle tab on left/right edges, accurate edge-centered `systemGestureExclusionRects`, and properly padded status ring + keep every Kotlin file `< 500` lines.
