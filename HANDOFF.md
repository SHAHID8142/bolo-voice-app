# HANDOFF — বলো (Bolo)

**Last updated:** 2026-12-29 11:36 +06:00
**Active Branch:** `main` (merged `feat/v0.5-reliability-ux-polish` at `f63a872`; releasing signed `v0.5.0`)

## Current Verified State

- **`v0.5.0` Merged & Ready on `main`:**
  - Merged `feat/v0.5-reliability-ux-polish` (`4554775`) into `main` (`f63a872`) with zero conflicts after owner approval (`"now merge to the main and release."`).
  - **Reliability & Pipeline (`T02–T06`, `T09–T13`):** `SendKeepAliveService` foreground send protection, `20s/60s/90s/120s` OkHttp long-audio timeouts, silent retry backoff + `429` backup-key failover, synchronous audio flush & post-DB cleanup, streaming `32 KB` silence trimming (`80ms/270ms`), background `>= 8s` contiguous-run pre-transcription (`120s` Stage 1 budget), deterministic `PromitoBanglaPostProcessor`, `Prompt Agent` English lock, and persisted `DiagnosticsStore` + Device Health card. (`T07–T08` skipped per locked `D-18` Play Protect constraint — clipboard delivery stays intact.)
  - **UI & Floating Orb (`T14–T17`, `D-21`):** `34dp × 52dp` translucent `Bolo` edge-tuck handle tab + status ring + landscape auto-hide, clutter-free `Bolo Studio` Home (`Everyday | Prompt | Compose | More` + scrollable studio cards + bottom `Tap to Speak | Edit Clip` dock), and compact 3-line History cards with unified `HistoryDetailSheet`.

## Next Step (Chunk 5 Gate)

1. Owner updates to signed **`v0.5.0`** via `Setup → App updates → Check` on OnePlus 11R (in-place upgrade from `v0.4.1`).
2. After burn-in confirmation on OnePlus 11R, reply **"Start Chunk 5"** (Quick Settings Tile, Assist/Hold-Home launcher, local backup/import, final polish).
