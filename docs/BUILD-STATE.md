# BUILD-STATE — বলো (Bolo)

- **Phase:** Release (`v0.5.0` Merged to `main` & Publishing Signed Release APK)
- **Archetype:** mobile-app
- **Track:** Full
- **Project Type:** Development / Backend & Process (native Android utility)
- **Active Branch:** `main` (`feat/v0.5-reliability-ux-polish` merged at `f63a872`)
- **Plan / PRD:** `docs/PLAN.md` (v2.1 + `D-18`, `D-19`, `D-20`, `D-21`, 2026-12-29)
- **Contract Lock:** `docs/CONTRACT.md` (`1.0 + D-18, D-19, D-20 — LOCKED`)
- **Checkpoint (`main`):** `sads-checkpoint-v05-20261229-1135` / `v0.5.0`
- **Preview evidence:** Live Android 16 (`emulator-5554`) screenshots verified for `D-21` (`Bolo Studio` Light/Dark, `34dp × 52dp` edge-tuck orb handle, orb-anchored Quick Ball, `3-line` History cards, unified `HistoryDetailSheet`, `More modes` sheet, `Diagnostics & Device Health` card)
- **Checks:** PASS — `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` (`76/76` JVM tests PASS across 13 suites, `0` failed, `0` skipped, `0` Kotlin warnings, `lintDebug` `0` errors / `0` `InlinedApi`, max Kotlin file `492` lines)
- **Check command:** `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleRelease`
- **Owner approval:** Approved merge to `main` & signed `v0.5.0` release (`"now merge to the main and release."`, 2026-12-29 11:35 +06:00)
- **Remote:** `https://github.com/SHAHID8142/bolo-voice-app`

## Decision Inbox (Awaiting Owner Approval)

| Decision | Options | Recommended Default | Blocks |
|---|---|---|---|
| **Start Chunk 5 (Launchers & Final Ship Polish)** | Update to **`v0.5.0`** via `Setup → App updates → Check` on OnePlus 11R, verify burn-in, then reply **"Start Chunk 5"** | Update in-app from `v0.4.1` -> `v0.5.0`, verify edge-tuck Floating Orb & `Bolo Studio`, then proceed | Starting **Chunk 5** implementation |

## Signed Release Status

- **Target Release on `main`:** `v0.5.2` (`versionCode=502`, Zero-Trust Audit & Hardening Release: `ZT-01`..`ZT-09` service/mic leak guards, FGS start-stop race fix, runtime overlay revocation safety, exact PCM `FileChannel` alignment, manual updater ETag bypass, repeated Quick Ball tab nav fix, Android 12–13 API guards).
- **Previous Production Release:** `v0.5.1` (`versionCode=501`).

## Chunk Roadmap Status

| Chunk | Scope | Status | Verification / Tag |
|---|---|---|---|
| 0–4 (`D-18..D-20`) | Gemini baseline -> Contract Lock -> Floating Orb -> Promito 2-stage AI -> Room History & Single Orb (`v0.4.1`) | `DONE & APPROVED` | `sads-checkpoint-chunk4-20261228-1832` / `v0.4.1` |
| **4.5 (`D-21`)** | **v0.5 Reliability (FGS timeouts, retries, 429 failover, flush gate, diagnostics, pre-transcribe, Promito post-processor, Prompt Agent) + Edge-Tuck Orb + Bolo Studio Home & 3-line History** | **`MERGED & RELEASING`** | **`main` (`f63a872`) -> `v0.5.0`** |
| 5 | Launchers (QS Tile + Hold Home), Backup/Import, Final Ship Polish | `READY AFTER v0.5.0` | Awaiting OnePlus 11R `v0.5.0` confirmation |
