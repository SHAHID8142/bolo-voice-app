# BUILD-STATE — বলো (Bolo)

- **Phase:** Gate (Feature Branch Verification Complete — Awaiting Owner Approval to Merge & Release `v0.5.0`)
- **Archetype:** mobile-app
- **Track:** Full
- **Project Type:** Development / Backend & Process (native Android utility)
- **Active Branch:** `feat/v0.5-reliability-ux-polish` (`main` stays clean at `ff578a4` / signed `v0.4.1`)
- **Plan / PRD:** `docs/PLAN.md` (v2.1 + `D-18`, `D-19`, `D-20`, `D-21`, 2026-12-29)
- **Contract Lock:** `docs/CONTRACT.md` (`1.0 + D-18, D-19, D-20 — LOCKED`)
- **Production Release Baseline (`main`):** `sads-checkpoint-chunk4-20261228-1832` / signed `v0.4.1` (`ff578a4`)
- **Preview evidence:** Live Android 16 (`emulator-5554`) screenshots verified for `D-21` (`Bolo Studio` Light/Dark, `34dp × 52dp` edge-tuck orb handle, orb-anchored Quick Ball, `3-line` History cards, unified `HistoryDetailSheet`, `More modes` sheet, `Diagnostics & Device Health` card)
- **Checks:** PASS — `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` (`72/72` JVM tests PASS across 12 test suites, `0` failed, `0` skipped; `0` Kotlin warnings; `lintDebug` `0` errors; debug APK `38,001,929 B`; release APK `3,338,645 B`; max Kotlin file `496` lines, all `< 500`; `0` `BIND_ACCESSIBILITY_SERVICE` in manifests)
- **Check command:** `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`
- **Owner approval:** Approved `Option A` (`D-21` audit & recovery on `feat/v0.5-reliability-ux-polish`, 2026-12-29); merge to `main` & signed `v0.5.0` release gated on owner test/approval
- **Remote:** `https://github.com/SHAHID8142/bolo-voice-app`

## Decision Inbox (Awaiting Owner Approval)

| Decision | Options | Recommended Default | Blocks |
|---|---|---|---|
| **Merge `v0.5` & Publish Signed `v0.5.0`** | Test `app-debug.apk` from `feat/v0.5-reliability-ux-polish` on OnePlus 11R, then reply **"Merge & release v0.5.0"** (or request tweaks) | Verify floating edge handle, `Bolo Studio`, and long multi-segment dictation on OnePlus 11R first | Merging `feat/v0.5-reliability-ux-polish` into `main` & tagging `v0.5.0` |

## Signed Release Status

- **Latest Signed Production Release (`main`):** `v0.4.1` (`versionCode=401`, `D-20` single movable orb + stage 2 speed upgrade).
- **`v0.5` Status:** Staged cleanly on `feat/v0.5-reliability-ux-polish` (`main` untouched).

## Chunk Roadmap Status

| Chunk | Scope | Status | Verification / Tag |
|---|---|---|---|
| 0–4 (`D-18..D-20`) | Gemini baseline -> Contract Lock -> Floating Orb -> Promito 2-stage AI -> Room History & Single Orb (`v0.4.1`) | `DONE & APPROVED` | `sads-checkpoint-chunk4-20261228-1832` / `v0.4.1` |
| **4.5 (`D-21`)** | **v0.5 Reliability (FGS timeouts, retries, 429 failover, flush gate, diagnostics, pre-transcribe, Promito post-processor, Prompt Agent) + Edge-Tuck Orb + Bolo Studio Home & 3-line History** | **`VERIFIED ON BRANCH`** | **`feat/v0.5-reliability-ux-polish` (`72/72` unit tests PASS, `0` lint errors)** |
| 5 | Launchers (QS Tile + Hold Home), Backup/Import, Final Ship Polish | `READY AFTER v0.5.0` | Queued behind `v0.5.0` |
