# Handoff — Bolo / বলো (state as of 2026-12-28 13:52 +06:00)

From: Antigravity (Gemini)  
To: Next agent (or next turn)  
Owner approvals pending: Ordering choice — **Option A (Chunk 1B: Release Keystore + GitHub Actions + Verified In-App Updater)** vs **Option B (Chunk 2: Gemini 2-Stage Promito Bangla + Translate & Polish)**.

- **Goal:** Build a native Android 16 (OnePlus 11R) Bangla–English voice dictation & manual-mode writing app with **100% English UI**, adaptive **System / Light / Dark + Dynamic Color**, **Promito Bangla** dictation output, one-shot **Transcribe + Translate + Polish**, zero cloud backup, and \$0 BYO Gemini API cost.
- **State:** **Chunk 1 Approved & Checkpointed** (`sads-checkpoint-chunk1-20261228-1352`), plus **Concept 1 Upgraded Brand Identity (`D-16`)** implemented, tested, and committed locally on `main` (awaiting owner sign-off to push + ordering choice `A` vs `B`).
- **Done + evidence:**
  - Chunk 0 real-voice test (`docs/CHUNK0-RESULTS.md`), Contract Lock v1.0 (`2fb8d3a`), Direction A Preview (`91e7364`, tag `sads-checkpoint-preview-20261228-1326`), and Chunk 1 (`e5a0a36`, `sads-gate.mjs` exit `0`, tag `sads-checkpoint-chunk1-20261228-1352`).
  - Verified live on `muqime_pixel` (`emulator-5554`): Floating Orb, 0ms Quick Ball, outside-dismiss, right→left drag snap, hands-free recording (`999,848 B` PCM → `999,892 B` RIFF WAV), Red-Team `S13` (`ZERO_BOLO_CRASHES`), 4/4 JUnit tests PASS.
- **In progress, exact point:** Between chunks — Chunk 1 closed cleanly; waiting for owner to pick **A (Chunk 1B Updater)** or **B (Chunk 2 Gemini)**.
- **Next action:** Immediately on owner's `A` or `B` reply: if `A`, update `docs/PLAN.md` + `docs/DECISIONS.md` and build Chunk 1B (verified in-app updater + GitHub Actions signed release workflow); if `B`, start Chunk 2 (live Gemini schema verify → Opus encoder + 2-stage Promito Bangla + Translate & Polish + Tink/Keystore API key vault + PT quota meter).
- **Blockers / open questions:** Owner ordering choice (`A` vs `B`); physical OnePlus 11R Bluetooth/call/OxygenOS test pending owner's phone install of `app-debug.apk`.
- **Failed attempts not to repeat:** See `AGENTS.md` Do-Not-Repeat (parent `FrameLayout` touch interception for overlay `ComposeView`; pre-FGS `RECORD_AUDIO` check before `startForegroundService`).
- **Risks / do-not-touch:** Keep `allowBackup="false"`, `data_extraction_rules.xml`, `exported="false"` on both FGS, and zero secrets/keystores in git.
- **Verify by:** `JAVA_HOME="/opt/homebrew/opt/openjdk@21" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`.
- **Sign-off:** Antigravity (Gemini), 2026-12-28 — Chunk 1 Gate PASS & checkpointed; ready for Chunk 1B or Chunk 2.
