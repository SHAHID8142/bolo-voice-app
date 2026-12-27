# HANDOFF — বলো (Bolo) voice dictation app

Read this file first, then `AGENTS.md`, `docs/PLAN.md`,
`docs/BUILD-STATE.md`, and `docs/CHUNK0-RESULTS.md`, in that order.
`docs/PLAN.md` is the source of truth for every decision.

## Where the project stands (2026-12-27)

- Owner: Shahidul Islam, non-coder, senior graphic designer.
  Communicates in Bengali, short and direct. Sign off in plain
  Bengali. He cannot read code; show him visible results.
- Phone: OnePlus 11R, Android 16. Personal use only, no Play Store.
- Chunk 0 DONE and owner-approved: his own 3 voice samples
  (Bangla / English / Banglish, ~1 minute each) transcribed by
  `gemini-transcribe-1` in 2.4-2.7s with excellent quality.
  Weakness: names written phonetically (MUQIME as মুকিম) because the
  prompt spelling list was not honoured; use the model's proper
  custom-vocabulary configuration and verify it.
  Flash fallback was slow/overloaded that night (92.6s once, then
  503/timeouts); re-measure before trusting it. Compress audio
  (mono 16kHz Opus ~24kbps) before sending.
- No app code exists yet. Next step is Chunk 1 (see PLAN roadmap):
  component preview for owner approval FIRST, then floating button
  + segment recording. Never build the whole app in one leap.

## Non-negotiable owner rules (full detail in PLAN.md)

- Build with SADS: `npx skills add SHAHID8142/shahid-aperio-design-skill -g -y`.
  Devil's advocate / Autopsy / Red team always on; challenge the
  owner with evidence, never flatter; he decides, then commit.
  Approval-gated chunks, SADS audit block in every report, commit
  at gates, never secrets in git/chat/logs.
- UI/UX best-in-class, fully native Android feel: Material 3
  Expressive in a calm register, edge-to-edge, predictive back,
  native haptics, Dynamic Color harmony, 48dp targets. No web-like,
  iOS-like, or generic template look. One premium icon library only
  (Material Symbols), consistent weight/style, NO emoji anywhere
  in the app.
- Languages Bangla + English only, auto-detect, mixed stays mixed.
- Output modes: settings Polish toggle. Off = raw verbatim, only
  filler/pause words removed. On = cleaned up. Spoken instruction
  at the start (e.g. "this is a prompt, rewrite it nicely") makes
  the rest come back rewritten for that purpose, instruction
  excluded. Quick Ball menu mode selector (Raw/Polish/Prompt) as
  safeguard.
- History on the phone only, at least 30 days, no cloud backup;
  Android auto-backup excluded for history and API keys.
- API keys: owner enters his own Gemini key(s) in app settings;
  encrypted on device; never in code, git, chat, or logs. Model +
  key fallback chain per PLAN. Free-tier privacy warning in
  onboarding (Google may use free-tier audio to improve products).
- Distribution: public GitHub repo, APK via GitHub Releases built
  by GitHub Actions from tags, signing key in GitHub secrets.
  App checks for updates once a day, downloads automatically,
  owner taps install himself. Settings also has manual check.
- Name "বলো (Bolo)" is proposed, not yet owner-confirmed. Ask him.

## First message to send the owner

Confirm you read HANDOFF + PLAN, restate Chunk 1 scope in plain
Bengali, show the component preview plan, and ask before writing
app code. Do not re-run Chunk 0; it is proven and approved.
