# বলো (Bolo)

![Bolo — Speak. It writes.](assets/hero.svg)

A personal Bangla–English voice dictation app for Android. Hold a floating button, speak in segments, send once — and the text lands at your cursor.

## What it is

Bolo is a native Android app with one job: turning speech into writing, anywhere on the phone. A small floating button sits over every app. You press and hold it and talk; when you release, that segment is stored, not processed. Hold again to add another segment, as many as you like. When you are done, one tap on Send sends everything together, and the transcription pastes itself into the input box you were using — a WhatsApp message, a note, a search field — or falls back to the clipboard when pasting is not possible.

It speaks two languages: Bangla and English, detected automatically. Speak Bangla and get Bangla script. Speak English and get English. Mix them, as people naturally do, and the mix comes back correctly. A custom vocabulary teaches it names that must be spelled exactly, such as SADS and MUQIME.

## Why it exists

Typing Bangla on a phone is slow, and typing long feedback is slower. Bolo was built for two everyday moments: sending Bangla messages without typing them, and giving development feedback out loud while looking at a screen — speaking in pieces, thinking between segments, and sending it all as one clean piece of text. No account, no server, no subscription: the phone talks directly to Google with your own API key, and the cost stays at zero on the free tier.

## Who it is for

Bolo is a personal app, built for its owner — a Bangla speaker who works between Bangla and English all day and would rather talk than type. It is not on the Play Store. Anyone who wants to use it brings their own Gemini API key; the app contains no key of its own.

## How it works

1. **Tap** the floating button to open its small menu: Quick Bolo, speak in segments, history, settings, hide. **Drag** it anywhere; it snaps to the nearest edge so it never covers your work.
2. **Press and hold** to record a segment. A waveform and timer show while you speak, with a light vibration at the start.
3. **Release** to store the segment. The button shows the total time and segment count. Hold again to keep adding segments; delete the last one with a tap if you misspeak; slide up to lock hands-free for a long dictation.
4. **Send** when you are done. All segments go out in a single request, so the transcription keeps the full context of what you said.
5. The text **pastes at your cursor**. If pasting is not possible, it waits on the clipboard with a short message telling you so. It never pastes into password fields.

For a short one-liner, Quick mode skips the segments: speak, release, sent.

| Gesture | What it does |
|---|---|
| Tap | Opens the small menu: Quick Bolo, speak in segments, history, settings, hide |
| Press and hold | Records a segment; release to store it, hold again to add more |
| Drag | Moves the button; it snaps to the nearest edge |
| Slide up while holding | Hands-free lock for a long dictation |
| Double-tap | Quick mode: speak, release, sent |


### Output modes

| Mode | What comes back |
|---|---|
| **Raw** | Your words exactly as spoken, with only filler and pause words removed. Nothing is tidied. |
| **Polish** | Disorganised speech organised and cleaned up, meaning unchanged, with proper punctuation and paragraphs. |
| **Prompt** | Start by saying what the text is for ("this is a prompt, rewrite it nicely") and the rest comes back rewritten for that purpose, with the instruction itself left out. |


```mermaid
flowchart LR
    A["Press and hold<br/>speak a segment"] --> B["Release<br/>segment stored"]
    B -->|"hold again"| A
    B --> C["Tap Send<br/>all segments, one request"]
    C --> D["Gemini transcription<br/>Bangla + English auto-detect"]
    D --> E["Paste at cursor"]
    D --> F["Clipboard fallback"]
    G["Mode: Raw / Polish / Prompt"] -.-> D
```

### Under the hood

Native Kotlin and Jetpack Compose, with a Material 3 Expressive interface in a calm register: edge-to-edge layout, predictive back, native haptics, Dynamic Color, and one premium icon library. No emoji anywhere in the app. Transcription runs on Google's `gemini-transcribe-1` model; if its quota runs out, the app falls back automatically through a backup key and a Gemini Flash model. With no network, your recording waits on the phone and sends itself when the connection returns — speech is never lost.

## Bring your own Gemini API key

Each user enters their own Gemini API key in the app's settings. Keys are stored encrypted on the device and can be added in multiples as fallbacks. One honest warning: on Gemini's free tier, Google may use submitted audio to improve its products, so do not dictate anything secret or personally sensitive through a free-tier key.

## Privacy

Your transcription history stays on your phone — at least 30 days of it, searchable and pinned entries kept — with no cloud backup. Android's own auto-backup is explicitly excluded for history and API keys, so neither ever leaves the device. Only text is kept; audio is deleted after a successful transcription.
