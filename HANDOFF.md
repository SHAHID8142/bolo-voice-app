# Handoff — Bolo / বলো (state as of 2026-12-28 14:23 +06:00)

From: Antigravity (Gemini)  
To: Next agent (or next turn)  
Owner approvals pending: **Chunk 1B Approval Gate** (Verified In-App Updater + Release CI + unclipped Floating Orb shadow fix) to push to `origin/main` and advance to **Chunk 2**.

- **Goal:** Build a native Android 16 (OnePlus 11R) Bangla–English voice dictation & manual-mode writing app with **100% English UI**, adaptive **System / Light / Dark + Dynamic Color**, **Promito Bangla** dictation output, one-shot **Transcribe + Translate + Polish**, zero cloud backup, and \$0 BYO Gemini API cost.
- **State:** `Gate` — **Chunk 1B + Floating Orb Shadow Fix** built, unit-tested (9/9 PASS), R8 release-compiled, live-verified on Android 16 emulator (`emulator-5554`), and committed locally on `main` (unpushed pending owner gate approval). Rollback checkpoint: `sads-checkpoint-brand-v1-20261228-1409`.
- **Done + evidence:**
  - Verified In-App GitHub Releases Updater (`UpdateContractParser.kt`, `ApkIntegrityVerifier.kt`, `GitHubReleaseUpdater.kt`, `DailyUpdateCheckWorker.kt`, `BoloUpdateController.kt`), Setup `App updates` UI (`BoloSetupTab.kt`), `FileProvider` (`cacheDir/updates/`), WorkManager `2.12.0` 24h ETag check.
  - GitHub Actions workflows (`.github/workflows/ci.yml`, `.github/workflows/release.yml`) + `docs/RELEASE-SIGNING.md` + Gradle env-var release signing + `proguard-rules.pro`.
  - Fixed Floating Orb shadow clipping & transparent-surface artifact via shared two-layer `boloFloatingShadow` across Orb/Quick Ball/Control Bar + `16dp/12dp/22dp` unclipped overlay bleed margins; verified on bright Light (`chunk1b-light-orb-shadow-live.png`) and Dark/Sandstone (`chunk1-overlay-live.png`).
  - Pre-Chunk-2 performance & UX polish: R8 release APK `2.1 MB`, PSS dropped `77.6 MB → 61.8 MB` (-20%), WorkManager/notification init moved off main thread, `Theme.kt` dynamic colorScheme memoized, buffered zero-alloc audio loop, auto-hide idle orb inside Bolo's own UI (`chunk1b-app-clean.png`), 3.5s calm `0.78f` idle dim, 1-tap Quick Preset strip on `Dictate`, native `CLOCK_TICK` haptics.
  - Filed permanent SADS gap issue via `sads-feedback.mjs`: `https://github.com/SHAHID8142/shahid-aperio-design-skill/issues/2` (fingerprint `187307d8c6b5`).
  - `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` PASS (9/9 unit tests, 0 errors/warnings).
- **In progress, exact point:** Stopped at **Chunk 1B Approval Gate**. Do NOT start Chunk 2 until owner approves.
- **Next action:** On owner `"Approve"`, update `Owner approval: approved`, run `sads-gate.mjs` to exit `0`, commit/push gate closure, tag `sads-checkpoint-chunk1b-<YYYYMMDD-HHMM>`, and start **Chunk 2** (live Gemini `custom_vocabulary` & `thinkingBudget: 0` schema check → Opus encoder + 2-stage Promito Bangla + Translate & Polish + Tink/Keystore API vault).
- **Blockers / open questions:** One-time Release Keystore creation & uploading 4 GitHub Secrets (`docs/RELEASE-SIGNING.md`) must be done by owner locally before tagging the first signed GitHub Release.
- **Failed attempts not to repeat:** See `AGENTS.md` Do-Not-Repeat (parent `FrameLayout` touch interception; pre-FGS mic check; unclipped shadow bleed + no `shadowElevation` on `Color.Transparent` `Surface`). Also note `org.json` on JVM unit tests requires `testImplementation("org.json:json:20261213")`.
- **Verify by:** `JAVA_HOME="/opt/homebrew/opt/openjdk@21" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` + `sads-gate.mjs`.
- **Sign-off:** Antigravity (Gemini), 2026-12-28 — Chunk 1B + shadow fix + SADS feedback #2 verified; awaiting owner approval.
