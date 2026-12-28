# BUILD-STATE — বলো (Bolo)

- **Phase:** Gate
- **Archetype:** mobile-app
- **Track:** Full
- **Project Type:** Development / Backend & Process (native Android utility)
- **Chunk:** 3 - Sideload Compatibility Pivot (`D-18`: remove `BIND_ACCESSIBILITY_SERVICE` for Google Play Protect sideload & 1-tap self-updates)
- **Plan / PRD:** `docs/PLAN.md` (v2.1 + `D-18`, 2026-12-28)
- **Contract Lock:** `docs/CONTRACT.md` (`1.0 + D-18 — LOCKED`, 2026-12-28)
- **Checkpoint:** `sads-checkpoint-chunk3-20261228-1706` (prior Accessibility build preserved; current clean state checkpointed on `v0.3.2`)
- **Preview evidence:** Live Android 16 emulator (`muqime_pixel` / `emulator-5554`) screenshots `docs/previews/chunk2/chunk2-dictate.png`, `docs/previews/chunk2/after-dimmed-light.png`, `docs/previews/chunk2/after-dimmed-dark.png`
- **Checks:** PASS — `./gradlew --rerun-tasks :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` (`17/17` JVM unit tests PASS across `DictationStateMachineTest` 5/5, `GeminiPipelineTest` 7/7, `UpdaterSecurityTest` 5/5; `lintDebug` 0 errors; `ZERO_ACCESSIBILITY_IN_RELEASE_MANIFEST`; R8 release APK PASS)
- **Check command:** `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`
- **Evidence:** `BIND_ACCESSIBILITY_SERVICE` & `BoloPasteAccessibilityService` removed per owner `D-18` (`পথ ২`), clipboard-first delivery retained with `RestrictedSettingsUnlockCard` for `SYSTEM_ALERT_WINDOW`, zero Accessibility declarations in merged release manifest, `17/17` unit tests & R8 release PASS
- **Evidence commit:** pending-commit
- **Owner approval:** approved (2026-12-28 — owner chose `"পথ ২"` to remove Accessibility for Play Protect-clean sideloading & 1-tap updates)
- **Remote:** `https://github.com/SHAHID8142/bolo-voice-app` (public, owner-authorised for gate pushes)

## Decision Inbox (Awaiting Owner Approval)

| Decision | Options | Recommended Default | Blocks |
|---|---|---|---|
| **Start Chunk 4 (History, Queue & Snippets)** | Reply **"Start Chunk 4"** after installing `v0.3.2` on OnePlus 11R | Install `bolo-v0.3.2.apk` on OnePlus 11R, then start Chunk 4 | Beginning **Chunk 4** implementation |

## Signed Release Status

- **Latest GitHub Release:** `v0.3.2` (`versionCode=302`, `D-18` Play Protect-clean release without `BIND_ACCESSIBILITY_SERVICE`, `v2` signing; replaces `v0.3.0`/`v0.3.1` for browser sideloading).

## Chunk Roadmap Status

| Chunk | Scope | Status | Verification / Tag |
|---|---|---|---|
| 0 | Repo + docs + Gemini real-voice baseline | `DONE & APPROVED` | `sads-checkpoint-chunk0-20261228-1159` |
| Contract Lock | `docs/CONTRACT.md` v1.0 (`D-01..D-14`, `D-18`) + API 36 SDK | `DONE & APPROVED` | `sads-checkpoint-contract-lock-20261228-1256` |
| Preview | Real Compose UI components + Light/Dark PNGs + Preview APK | `DONE & APPROVED` | `sads-checkpoint-preview-20261228-1324` |
| 1 | Floating Orb, Quick Ball, Control Bar, Recording FGS, Setup UI | `DONE & APPROVED` | `sads-checkpoint-chunk1-20261228-1356` |
| 1B | Brand v1 (`D-16`) + Verified GitHub Updater + Shadow & Perf Polish | `DONE & APPROVED` | `sads-checkpoint-chunk1b-20261228-1441` |
| 2 | 2-stage Gemini Promito Bangla, Translate+Polish, Key Vault, Quota, Custom Vocab/Modes | `DONE & APPROVED` | `sads-checkpoint-chunk2-20261228-1637` |
| **3 (Pivot `D-18`)** | **Superseded by `D-18`: Accessibility removed for Play Protect sideload compatibility; Clipboard-first + Overlay Restricted Settings retained** | **`DONE & APPROVED`** | `sads-checkpoint-chunk3-20261228-1706` (prior) / `v0.3.2` (clean release) |
| 4 | Room 30-day history, Search, Retry Queue & Voice Snippets | `NOT STARTED` | Awaiting `v0.3.2` test on OnePlus 11R / owner go-ahead |
| 5 | Launchers (QS Tile + Hold Home), Backup/Import, Final 1-week polish & Ship | `NOT STARTED` | Blocked on Chunk 4 Gate |

## Unpushed / Dirty State Note

- None once `D-18` pivot + `v0.3.2` release commit pushes cleanly to `origin/main`.
