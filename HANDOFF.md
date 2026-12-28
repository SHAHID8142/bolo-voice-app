# Handoff — Bolo / বলো (state as of v0.5 branch)

## v0.5 Reliability & UX Polish — branch `feat/v0.5-reliability-ux-polish`

**Status:** T01–T18 executed on branch (never `main`). T07 and T08 deliberately **skipped** because
locked decision `D-18` removed `BIND_ACCESSIBILITY_SERVICE` and the clipboard **is** the delivery
path — see `docs/V05_CHECKLIST.md` for the full evidence and reasons.

- Verification: `:app:testDebugUnitTest` **73 tests / 0 failures**, `:app:lintDebug` **0 errors**,
  `:app:assembleDebug` **PASS**.
- Not yet done on a real device: every OnePlus 11R manual check in `docs/V05_CHECKLIST.md`.
- Nothing merged into `main` and no tags created.
- Next step: owner reviews the branch, merges, then runs the OnePlus 11R checklist.

---

# Handoff — Bolo / বলো (state as of 2026-12-28 19:25 +06:00)

From: Antigravity  
To: Next session (**Chunk 5 — Launchers, Backup/Import & Ship**)  
Owner approvals pending: **Start Chunk 5** after verifying **`v0.4.1`** on OnePlus 11R.

- **Goal:** Build a native Android 16 (OnePlus 11R) Bangla–English voice dictation & manual-mode writing app with **100% English UI**, adaptive **System / Light / Dark + Dynamic Color**, **Promito Bangla** dictation output, one-shot **Transcribe + Translate + Polish**, zero cloud backup, and \$0 BYO Gemini API cost.
- **State:** **Chunk 4 (`v0.4.0` + `v0.4.1` `D-20`) Complete & Released → Ready for Chunk 5**.
- **Done + evidence:**
  - `D-20` Option 1 (`OverlayKeepAliveService.kt`, `OverlayWindowHosts.kt`, `FloatingVoiceOrb.kt`, `QuickBallMenu.kt`): removed fixed bottom overlay `barView` over other apps, added in-orb `SENDING` spinner, anchored `QuickBallMenu` cleanly above/below the orb, and added customizable `After recording finishes` (`Ready pill | Auto-send | Auto-open`) in `Setup`.
  - Latency optimization (`OverlayPrefs.kt`, `DictationPipeline.kt`, `DeliveryModels.kt`, `GeminiRestClient.kt`, `OpusAudioEncoder.kt`): default Stage 2 switched to `gemini-3.5-flash-lite` (auto-migrating uncustomized `gemini-3.8-flash` defaults once), `7s` Stage 2 timeout, TLS `keep-alive` pooling, `32 KB` / `1.5ms` `OpusAudioEncoder` loop, concurrent snippet loading during Stage 1, and per-stage latency telemetry (`STT X.Xs + Polish Y.Ys`).
  - `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` PASS (`23/23` JVM tests PASS, `lintDebug` 0 errors, `3,240,297 B` release APK, max Kotlin file `495` lines) + live Android 16 `v041-launcher-quickball.png` verified.
- **Next action:** Wait for owner OnePlus 11R confirmation on `v0.4.1` and `"Start Chunk 5"`, then implement Launchers (QS Tile + Hold Home), Backup/Import JSON (excluding keys), and Ship audit.
- **Verify by:** `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` and `node /Users/maryamahad/.gemini/config/skills/sads/scripts/sads-gate.mjs --project . --trust-project`.
- **Sign-off:** Antigravity, 2026-12-28 — `D-20` Option 1 + speed upgrade PASS (`v0.4.1`).
