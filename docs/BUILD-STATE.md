# BUILD-STATE — বলো (Bolo)

- **Phase:** Gate
- **Archetype:** mobile-app
- **Track:** Full
- **Project Type:** Development / Backend & Process (native Android utility)
- **Chunk:** 3 - Accessibility Auto-Paste at Cursor, Password Guard & Restricted Settings Guide
- **Plan / PRD:** `docs/PLAN.md` (v2.1, 2026-12-28)
- **Contract Lock:** `docs/CONTRACT.md` (`1.0 — LOCKED`, 2026-12-28)
- **Checkpoint:** `sads-checkpoint-chunk3-20261228-1706` (owner-approved Chunk 3 pushed to `origin/main`; previous rollback `sads-checkpoint-chunk2-20261228-1637`)
- **Preview evidence:** Live Android 16 emulator (`muqime_pixel` / `emulator-5554`) screenshots `docs/previews/chunk3/chunk3-setup-a11y.png`, `docs/previews/chunk3/chunk3-setup-enabled.png`, `docs/previews/chunk3/chunk3-setup-auto-disabled.png`
- **Checks:** PASS — `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` + `./gradlew :app:connectedDebugAndroidTest` (20/20 JVM tests + 2/2 Android 16 instrumentation tests PASS, 0 lint errors, 0 Kotlin warnings, R8 release APK 2.8 MB)
- **Check command:** `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`
- **Evidence:** `BoloPasteAccessibilityService` bound cleanly in `dumpsys accessibility` (`capabilities=1`), `ACTION_PASTE` middle-of-text cursor paste (`"Hello Bolo world"`) & password/PIN `EditText` hard block (`PASSWORD_BLOCKED` + `OWN_APP_SKIPPED`) verified live on `emulator-5554`, zero `ACTION_SET_TEXT` calls, 4-step Restricted Settings CTAs verified opening `AccessibilitySettingsActivity` & `SpaActivity` App Info, zero Bolo crashes in `logcat`
- **Evidence commit:** 30752bed8895
- **Owner approval:** approved (2026-12-28 — owner replied "Approved and release on GitHub so I can install/update on my phone")
- **Remote:** `https://github.com/SHAHID8142/bolo-voice-app` (public, owner-authorised for gate pushes)

## Decision Inbox (Awaiting Owner Action)

| Decision | Options | Recommended Default | Blocks |
|---|---|---|---|
| **One-Time Release Keystore & GitHub Secrets (Owner Requested GitHub Release)** | Run interactive `keytool` + 4 `gh secret set` commands from [`docs/RELEASE-SIGNING.md`](RELEASE-SIGNING.md) locally so passwords stay private to you (`~/.bolo-keys/bolo-release.jks`), then reply to cut `v0.3.0` | Set up persistent Release Keystore now (never use disposable/debug signing keys for GitHub Releases, which break future 1-tap updates) | Publishing signed `bolo-v0.3.0.apk` (`2.8 MB`) + `SHA256SUMS.txt` via `.github/workflows/release.yml` |

## Chunk Roadmap Status

| Chunk | Scope | Status | Verification / Tag |
|---|---|---|---|
| 0 | Repo + docs + Gemini real-voice baseline | `DONE & APPROVED` | `sads-checkpoint-chunk0-20261228-1159` |
| Contract Lock | `docs/CONTRACT.md` v1.0 (`D-01..D-14`) + API 36 SDK | `DONE & APPROVED` | `sads-checkpoint-contract-lock-20261228-1256` |
| Preview | Real Compose UI components + Light/Dark PNGs + Preview APK | `DONE & APPROVED` | `sads-checkpoint-preview-20261228-1324` |
| 1 | Floating Orb, Quick Ball, Control Bar, Recording FGS, Setup UI | `DONE & APPROVED` | `sads-checkpoint-chunk1-20261228-1356` |
| 1B | Brand v1 (`D-16`) + Verified GitHub Updater + Shadow & Perf Polish | `DONE & APPROVED` | `sads-checkpoint-chunk1b-20261228-1441` |
| 2 | 2-stage Gemini Promito Bangla, Translate+Polish, Key Vault, Quota, Custom Vocab/Modes | `DONE & APPROVED` | `sads-checkpoint-chunk2-20261228-1637` |
| **3** | **Accessibility cursor auto-paste, password/PIN guard, OS-update detector & Restricted Settings guide** | **`DONE & APPROVED`** | `sads-checkpoint-chunk3-20261228-1706` |
| 4 | Room 30-day history, Search, Retry Queue & Voice Snippets | `NOT STARTED` | Awaiting `v0.3.0` keystore/release or owner go-ahead |
| 5 | Launchers (QS Tile + Hold Home), Backup/Import, Final 1-week polish & Ship | `NOT STARTED` | Blocked on Chunk 4 Gate |

## Unpushed / Dirty State Note

- None — Chunk 3 approved, pushed to `origin/main`, and tagged cleanly (`sads-checkpoint-chunk3-20261228-1706`).
