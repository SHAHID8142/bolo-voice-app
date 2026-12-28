# Chunk 0 results — model test (2026-12-27, owner's own voice)

Samples: 3 recordings, 55-59s each (Bangla / English / Banglish mixed).

## gemini-transcribe-1 (primary) — PASS
- Bangla: 200 in 2.64s. English: 200 in 2.66s. Banglish: 200 in 2.37s.
- Quality: excellent. Natural punctuation, correct Bangla script,
  mixed speech kept mixed, meaning faithful.
- Weakness: proper names written phonetically in Bangla script
  (MUQIME -> মুকিম, ChatGPT -> চ্যাট জিবিটি). The spelling list in the
  prompt was not honoured by this model; the proper custom-vocabulary
  config must be used in the app and verified in Chunk 2.

## gemini-3.8-flash (fallback candidate) — SLOW tonight
- Three full-size attempts timed out at 120s. Compressed retry
  succeeded in 92.6s with 5,934 thinking tokens; transcript quality
  was very good and it spelled MUQIME correctly.
- Later attempts: 503 high demand, timeout. gemini-3.5-flash timed
  out, gemini-flash-latest returned 503. Flash family was overloaded
  on test night; speed must be re-measured before trusting fallback.
- Fallback design consequence: app must compress audio (mono 16kHz
  Opus, ~24kbps: 2.2MB -> ~176KB per minute) and cap thinking, and
  show honest progress; fallback is for quota exhaustion, not speed.

## Verdict
Primary model proven on the owner's real voice: ~2.5s for a minute
of speech, Bangla/English/mixed all correct. Chunk 0 gate = owner
approval of transcription quality (approved 2026-12-27). Open items
for Chunk 2: custom vocabulary config for names, Stage 2 text-only
Flash latency with `thinkingBudget: 0`, and audio-fallback re-test.

## 2026-12-28 Post-Audit Note (Extracted directly from `docs/chunk0/r1-transcribe.json`)
Inspecting the raw Stage 1 transcript in `r1-transcribe.json` revealed
two additional orthography defects beyond phonetic proper nouns:
1. Non-Promito Bangla spelling (`প্রচন্ড` instead of Promito `প্রচণ্ড`).
2. ASCII periods (`.`) mixed into Bangla prose instead of Bangla dari (`।`)
   (e.g., `"কাজ শুরু করলাম আজকেই. ... এতদিন. ... করতেছে."`).

This evidence directly supports the 2-stage pipeline in `docs/PLAN.md` v2:
Stage 1 `gemini-transcribe-1` (~2.5s STT + `custom_vocabulary`) followed
by fast Stage 2 text-only Gemini Flash (`thinkingBudget: 0`) for strict
Promito Bangla spelling and Manual Modes (Raw, Polish, Prompt, Article,
Email/Message, Summary, Dev Feedback, Social Post, Custom).
