# বলো (Bolo) — Voice Dictation App: Complete Plan

**Tagline:** বলো, লেখা হয়ে যাবে। ("Say it, it becomes writing.")
**Date:** 27 December 2026
**Status:** Plan complete, build not started. The name "Bolo" is proposed; the owner's final approval is still pending.
**Owner:** Shahidul Islam
**Target phone:** OnePlus 11R, Android 16 (OxygenOS)

---

## 0. First Instruction for Any Agent — the SADS Orchestrator

Every agent working on this project (Muse, Antigravity, Gemini, Codex, or any other) must use **Shahidul's own SADS orchestrator**. This is not optional; it is this project's way of working.

- **Install (the one supported command):** `npx skills add SHAHID8142/shahid-aperio-design-skill -g -y`
- **Update:** `npx skills update -g --source SHAHID8142/shahid-aperio-design-skill -y`
- Start the project once by saying `SADS` or `/SADS`; after that the agent keeps working under SADS on its own, and the owner does not have to invoke it again in every prompt. Plain complaints ("this looks like AI slop", "not good") must also route to the right skill.
- **Way of working:** documentation and roadmap first, then small chunks — each chunk finished completely (frontend, backend, polish, responsive, audit, verification, try-to-break) and stopped at the owner's approval gate. The whole app must never be built in one leap.
- **A SADS audit block is mandatory in every report:** Project Type, Skills Applied, Nearby Skills Skipped, Conflicts Resolved, Verification Checked, plus a Git line (commit SHA, pushed/unpushed, tree clean/dirty).
- **Devil's advocate / Autopsy / Red team are always on.** The owner is a non-coder; if his request is wrong, against best practice, or against the law, challenge it with evidence instead of flattering him, suggest the better path, let the owner decide, then commit fully.
- **Commit/push discipline:** commit at an approved chunk/gate, before a risky change, and after a verified fix; push at the gate when a remote exists and the owner has authorised it. Never commit secrets, `.env` files, or API keys. Force-push is forbidden. Never leave a dirty working tree at the end of a session.
- **Agent feedback:** when a real conflict, stale rule, or gap is found in SADS rules, file the GitHub issue through SADS's deterministic feedback script, never through raw `gh`. Problems must not be avoided.
- This document is the project's source of truth. When a decision changes, update this document first and get the owner's approval, then change the code.

---

## 1. What the App Is, Who It Is For, and Why

A native Android app with one job: press and hold a floating button over any app and speak, and the speech becomes text that lands where the cursor is.

**Main uses:**
1. **Development feedback:** while building another app (for example MUQIME), look at the screen and say the feedback out loud, sending it to the agent without typing.
2. **WhatsApp and messaging:** say it instead of typing in Bangla.
3. Anywhere, as needed — browser, notes, chat, search.

**Languages:** Bangla and English only. Auto-detect: speak Bangla and get Bangla writing, speak English and get English writing, mix them and the mix comes back correctly. No other language is needed.

**Cost:** zero. The owner's own Gemini API key, free tier. There is no server of ours — the phone talks directly to Google.

---

## 2. User Experience (UX)

### Floating button (Quick Ball style)
- A small, semi-transparent button floats at the edge of the screen over every app. It can be dragged anywhere; on release it snaps to the nearest edge so it does not cover the screen.
- **Tap** opens a small menu: Quick Bolo / Speak in segments / History / Settings / Hide.
- **Press and hold** starts recording directly, without waiting for the menu.
- **Drag** moves the button. Tap, hold, and drag are three separate actions on one button, told apart by time and movement.
- No per-app auto-hide — it works over every app. Only hiding in fullscreen video/games can be turned on or off in settings.
- One tap on a Quick Settings tile turns the button on or off (optional, and it will be kept).

### Speaking in segments (the main mode)
1. Press and hold the button and speak — a waveform and timer show, and a light vibration marks the start.
2. Release, and that segment is stored, **not processed**. The button shows the total time and segment count, for example "0:42 • 3 segments".
3. Hold and speak again — as many segments accumulate as wanted. A wrong segment can be deleted with one tap (undo of the last segment).
4. Slide up for a hands-free lock — for speaking at length.
5. When done, **✓ Send** — all segments go together in a single request to Gemini (sending them separately breaks context and spends more quota).
6. The text comes back and pastes itself at the cursor. If pasting is not possible, it stays on the clipboard and a small message says "On the clipboard, paste it".

### Quick mode
For short one-line speech: Quick from the menu, or double-tap — speak, release, and it sends straight away, with no segment-accumulating step.

### Limit
A maximum of 10 minutes at a time (proposed). A warning at 9 minutes; at 10 minutes it stops by itself and stays ready to send — speech is never lost.

### Writing style
- **Default: Smart clean writing** — hesitations and filler words removed, proper punctuation and paragraphs, but the meaning and voice exactly the owner's.
- **Verbatim mode** in settings — exactly what was said.
- **Custom word list:** words such as SADS, MUQIME, Aperio, and Pentagram can be added and removed in settings; Gemini is taught them in advance so it does not write them wrong (custom vocabulary, up to 1,000 words).

---

### Output modes (owner's directive, 27 December 2026)

Settings will have a toggle — **Polish on / off**:

- **Polish off (Raw):** no tidying up. The writing comes back exactly as spoken; only pause words and filler such as "উম্ম" ("umm") and "মানে মানে" ("I mean, I mean") are removed. Sentence structure and word choice — nothing changes.
- **Polish on:** if the speech is not well organised, it comes back organised and clean — the meaning stays the same.
- **Speaking with an instruction (when Polish is on):** state the purpose at the start of the speech and the output follows it. For example, say "এটি একটি প্রম্পট, সুন্দর করে rewrite করে দাও" ("this is a prompt, rewrite it nicely") at the start, and the rest comes back rewritten as a tidy prompt; the instruction part itself does not appear in the output.
- Safeguard: to avoid mistakes in recognising instructions, the Quick Ball menu will also have a mode selector (Raw / Polish / Prompt), so it never depends only on the spoken instruction. Which mode produced an output is recorded in history.

## 3. Gemini Models, Quota, and Fallback

### Primary model: `gemini-transcribe-1`
Google's model built only for transcription (released 10 December 2026): 93 languages, Smart transcription, a 1,000-word custom vocabulary, and up to 8 hours of audio in one request.

**Free tier (verified 27 December 2026):** both input and output are free; limits are 30 requests per minute, 100,000 tokens per minute, and 300 requests per day. Even 50 uses a day comes nowhere near the limits. If paid use is ever needed, the cost is about $0.19 per hour.

**Warning:** on the free tier, Google may use submitted audio to improve its products. Secret or personally sensitive things must not be spoken into this app — onboarding will state this clearly.

### Fallback chain (automatic when quota runs out)
1. Transcribe model + primary API key
2. Transcribe model + backup API key (separate project/account)
3. Gemini Flash model (the latest stable, for example `gemini-3.8-flash`) + primary key — audio is sent with a prompt that binds it to the same writing rules
4. Flash model + backup key

Rules:
- Fallback runs only on genuine failure (quota exhausted 429, key invalid 403). On network failure the key does not change; the audio is kept and retried later.
- Quota is counted per **project**, not per key — many keys in one project mean one quota. A backup only helps if it is a separate project/account.
- Rotating many accounts to multiply quota will not be attempted — Google could shut down the free tier for it. A primary key plus one backup is enough and sustainable.
- Which step succeeded is recorded in history, so it is clear whether fallback ran.

### API key management
- The owner's key is already created. The key must never be given in chat or in code — when the app is ready, it goes directly into the app's settings.
- Multiple keys can be added, each can be named (for example "Primary", "Backup"), their order can be arranged, and each key has a "Test" button.
- Keys stay encrypted inside the phone (Android Keystore). If the APK is given to someone else, extracting a key is possible — so this app is for the owner's own phone; if it is later given to others, each person enters their own key, and that arrangement exists from day one.
- **Quota meter:** how many times it was used today, how much on which key/model, and how much of the free limit remains — visible inside the app.

---

## 4. History and Backup — On the Phone, Not in the Cloud

- Every transcription is stored inside the phone, for **at least 30 days**.
- A list with date and time, which app it was pasted into, and which model/key was used; it can be searched, any entry can be copied back to the clipboard with one tap, and entries can be shared.
- After 30 days, old entries delete themselves. Settings offer 30 / 60 / 90 days or "never delete". **Pinned writing never deletes.**
- **There will be no cloud backup.** Android's own Google Drive auto-backup will be explicitly turned off for this app (history and keys excluded in the backup rules), so writing and keys never leave the phone.
- Only writing is kept, not audio — even all 30 days of writing together takes almost no space. After a successful transcription the audio is deleted; only on failure is audio kept for a retry, and it deletes as soon as that succeeds.
- The clipboard always holds the latest writing, even after auto-paste — so it can be pasted again somewhere else.

---

## 5. Permissions and First-Time Setup (Onboarding)

On first open, each permission is taken step by step in Bangla, explaining why it is needed:

1. **Microphone** — for recording.
2. **Display over other apps** (overlay) — for the floating button.
3. **Accessibility Service** — to paste by itself at the cursor. The app still works without it; then writing only goes to the clipboard. It will never paste into a password field.
4. **Notification** — to show Android's mandatory foreground service notification while recording.
5. **Battery optimisation exemption + OxygenOS auto-start** — OnePlus's OxygenOS is notorious for killing background apps; without this step the floating button will suddenly vanish. There will be a button that takes the owner to the exact place in Settings.
6. **Entering and testing the API key** — after entering the key, a small test recording shows whether everything works.

Recording must also work through a Bluetooth headset microphone — when a headset is connected it uses that microphone, otherwise the phone's, choosing by itself.

---

## 6. Technical Structure (Native Android)

- **Language/framework:** Kotlin + Jetpack Compose, Material 3 — the way a real native Android app is made. Target Android 16, and it must be tested on the OnePlus 11R.
- **Floating button:** a WindowManager overlay window. Under Android 15+ rules, a microphone foreground service can be started from the background only while a visible overlay exists — our button is always visible, so this is the path that will be used.
- **Recording:** AudioRecord, 16 kHz mono — enough to understand speech, and files stay small. Segments are stored on the phone and joined into one file at send time.
- **Auto-paste:** the Accessibility Service finds the focused input box and pastes from the clipboard; if that is not possible, clipboard fallback.
- **Network:** the Gemini REST API directly (no heavy SDK). Audio is sent inline; the Files API is used if it is large.
- **Storage:** Room database (history), DataStore (settings), keys encrypted with Android Keystore.
- **Offline:** with no network, the audio and request stay stored on the phone and send by themselves when the network returns. Speech is never lost.
- **Battery:** while the button is idle the cost is almost zero; the foreground service runs only while recording.

### Handling failure
| Situation | Behaviour |
|---|---|
| No network | Audio stored; auto-send when the network returns, with a message |
| Quota exhausted (429) | The next step of the fallback chain |
| Key wrong/cancelled (403) | The next key; if all fail, a clear message in Bangla plus a button to settings |
| Paste not possible | Kept on the clipboard, with a message |
| App killed / phone restarted | Stored segments and unfinished requests come back, never lost |
| A phone call arrives mid-way | Recording stops; stored segments stay safe |

---

## 7. Design Direction

Following the owner's standing rules: clean, minimal, premium, humanised; no glow, no exaggerated effects, absolutely no AI slop.

- Floating button: small, calm, semi-transparent; a clear colour change and waveform while recording, a calm spin while processing, a small ✓ flash on success.
- Menu: a round Quick Ball style menu, large touch targets, usable with one hand.
- Screens inside the app (history, settings): native Material 3 style, System/Light/Dark theme (following the phone's system at first), Bangla writing at a comfortable reading size.
- All writing in Bangla, in simple language — technical words only where there is no alternative.
- **Native Android feel is mandatory (owner's directive, 27 December 2026):** the UI/UX must be of the best standard and the interface must have a completely native Android feel — as if it were the phone's own built-in app. That means: Android 16's Material 3 Expressive design language in a calm register (spring motion, shape morph, emphasized typography — but no exaggerated bounce), edge-to-edge layout, predictive back gesture, native haptic feedback, colours in harmony with the system font and Dynamic Color, 48dp minimum touch targets, and Android's own navigation and bottom sheet behaviour. A web-looking UI, iOS-style elements, or a generic template appearance will not do.
- Before a UI chunk starts, a component preview must be shown to the owner and approved; approved components are reused exactly, never rebuilt each time.

---

- **Icons (owner's directive, 27 December 2026):** one single premium-quality icon library will be used — Material Symbols, for the native Android feel (the same weight, the same style, consistent everywhere). Multiple libraries must not be mixed. **No emoji will be used anywhere in the app** — UI, buttons, notifications, empty screens, nowhere.

## 8. Work Steps (SADS Chunks and Gates)

At the end of each chunk the owner runs it on his own phone; only on his approval does the next chunk start. A commit in every chunk, a push at the gate (with the owner's permission), and a report with the SADS audit block.

**Chunk 0 — Model verification (before building the app)**
Three samples in the owner's own voice (Bangla only, Bangla-English mixed, English only) tested on both the Transcribe and Flash models. A report comparing writing quality, speed, and how well the custom word list works. If the quality is not liked, work stops here and the rest of the effort is saved.
*Gate: the owner approves the writing quality.*

**Chunk 1 — Floating button and segment recording**
Overlay button (tap menu, hold to record, drag to move, snap to edge), accumulating segments, deleting the last segment, hands-free lock, timer/waveform, Bluetooth microphone, the first steps of permission onboarding.
*Gate: the button works properly over other apps on the owner's phone.*

**Chunk 2 — Gemini and clipboard**
API key settings (multiple keys, test button), sending, Smart/verbatim modes, custom word list, writing to the clipboard, quota meter, fallback chain.
*Gate: speak, send, and correct writing arrives on the clipboard.*

**Chunk 3 — Auto-paste at the cursor**
Accessibility Service, paste testing in WhatsApp and the Muse app, password field blocking, fallback message when paste fails.
*Gate: speak in WhatsApp and the writing lands directly in the message box.*

**Chunk 4 — History, settings, and polish**
30-day history (search, pin, copy again, share), retention settings, confirming cloud backup is off, Quick mode, Quick Settings tile, fullscreen hide option, theme, offline queue, failure handling.
*Gate: in one week of daily use the button never vanishes and no speech is lost.*

**Chunk 5 — Ship**
Final audit (SADS red team), battery test, final APK, the owner's structured Ship approval. Putting it on the Play Store is outside this plan — if needed, a separate decision later (Play policy verification will be required because of Accessibility use).

---

### GitHub Releases and in-app updates (owner's directive, 27 December 2026)

- Every version will be published as an APK in a GitHub Release; the owner can download and install it from there.
- Settings will have a "Check for updates" option: when a new Release arrives the app will notify, download it, and start the install (under Android's rules the owner himself must tap the final install confirmation, and only an APK signed with the same signing key will install over the old one).
- Releases will be built by GitHub Actions from tags, so they never have to be built by hand each time; the signing key stays safely in a GitHub secret, not in the repo.
- Condition: if the repo is public, the app can see and download Releases without a token (the APK contains no API key; each person enters their own key, so it is safe). If the repo were private, a token would have to be embedded in the app, which is not safe — so a public repo is the recommendation. The final decision is the owner's.

- **Decision (27 December 2026): the repo will be public, with in-app updates.** It will not go on the Play Store (personal use), so the app will check for updates by itself once a day (once every 24 hours); if a new version exists it will download it by itself and notify — the owner will install it by tapping himself, because Android shows security warnings for installs from outside the Play Store, and that should stay in the owner's hands. Settings will also have a manual check option.

## 9. Risks and Open Decisions

1. **The name "Bolo"** — proposed; the owner's final approval is pending.
2. **The 10-minute maximum** limit — proposed; the owner can change it.
3. **OxygenOS background killing** — the biggest practical risk; verified through the battery/auto-start setup and Chunk 4's one-week test.
4. **The free tier can change** — Google can change the limits; the fallback chain and quota meter will handle that risk. Model names can be changed in settings so a new model does not require rebuilding the app.
5. **Bangla transcription quality** — verified in Chunk 0 itself; no building on assumption.
6. **Accessibility permission** — on some phones it can turn off after an update; the app will notice by itself and show the way to turn it back on, in Bangla.

## 10. Measures of Success

- A Bangla message in WhatsApp can be sent by speaking instead of typing, and the writing lands correctly.
- Development feedback can be spoken in segments and sent in one go, and the owner's own words (SADS, MUQIME) are written correctly.
- In one week of use the floating button never vanishes by itself, and no speech is lost.
- Thirty days of writing is available on the phone, and nothing goes to the cloud.
- The cost stays zero.

---

*This document was prepared on 27 December 2026 in discussion with the owner. Next step: with the owner's approval, start Chunk 0 with SADS.*
