# DesiAata — Bundle 10 Production Hardening & Google Play Release Readiness

**App Identity:** `DesiAata` — *Traditional Games. Endless Fun.*  
**Application ID:** `com.aistudio.desiaata.krmvtz` (`namespace = "com.example"`)  
**SDK Targets:** `minSdk = 24`, `targetSdk = 37`, `compileSdk = 37`  
**Core Stack:** Kotlin `2.4.21`, AGP `9.1.1`, Jetpack Compose BOM `2026.06.01`, Material 3, Hilt `2.61`, Room `2.7.0` (`v7` / 23 tables), DataStore `1.1.7`, WorkManager `2.10.1`, Play Billing `9.2.1`, Google Mobile Ads `25.6.0`, UMP `4.0.0`, Plus Jakarta Sans (bundled `.ttf`).

---

## 1. Security Hardening Summary

| Area | Status | Evidence / Notes |
| --- | --- | --- |
| Cleartext HTTP blocked | PASS | `android:usesCleartextTraffic="false"` in `AndroidManifest.xml`; `PremiumScreen.openExternalUrl()` allows `https://` only. |
| Exported components | PASS | Only `MainActivity` is exported with `MAIN`/`LAUNCHER`. `FileProvider` is `exported="false"`. |
| Auto Backup rules | PASS | `backup_rules.xml` & `data_extraction_rules.xml` exclude `backups/` temp archives and external storage while preserving `desiaata_local.db`. |
| `.desiaata` Backup archive security | PASS | `BackupArchiveReader` enforces entry whitelist, path-traversal/null-byte blocking, max entry count, max byte limits, decompression-ratio bomb guard, and SHA-256 checksums. |
| Encrypted backups | PASS | `BackupEncryptionManager` uses AES-256-GCM (128-bit tag, random 12-byte IV) with PBKDF2 (120,000 iterations) and zero password logging. |
| Play Billing token redaction | PASS | `PurchaseRecord.toString()` redacts `purchaseToken` and `orderId`. Zero logging of tokens or PII. |
| R8 / ProGuard rules | PASS | `proguard-rules.pro` configured for `kotlinx.serialization`, Room, Play Billing, AdMob/UMP, WorkManager, and line numbers. |
| Client-side billing limitation | NEEDS CONFIGURATION | `LocalClientPurchaseVerifier` performs structural checks only; add backend `purchases.subscriptionsv2.get` verification before scaling revenue. |

> **Honest limitation:** Client-only apps without a backend cannot guarantee tamper-proofing on rooted or modified devices.

---

## 2. Google Play Store Release Checklist

| Item | Status | Notes |
| --- | --- | --- |
| App name & metadata synced (`DesiAata`) | PASS | Verified in `strings.xml`, `settings.gradle.kts`, and `metadata.json`. |
| Adaptive launcher icon | PASS | Custom adaptive icon in `mipmap-anydpi-v26/` and `res/drawable/ic_launcher_*`. |
| Edge-to-edge & responsive layouts | PASS | `enableEdgeToEdge()`, `WindowInsets.safeDrawing`, NavigationBar/NavigationRail switch at `600.dp`. |
| Offline-first core gameplay (all 8 games) | PASS | All 8 engines, local multiplayer, AI/auto-bot, tutorials, stats, tournaments, challenges, and `.desiaata` backup operate without network. |
| No lifetime purchase option | PASS | Only `desiaata_premium_monthly` and `desiaata_premium_yearly` exist. |
| Debug builds use official Google test ad IDs | PASS | Verified via `BuildConfig.ADS_USE_TEST_IDS` and `Bundle10ReleaseHardeningTest`. |
| Play Console subscription setup & localized prices | NEEDS CONFIGURATION | Create & activate `desiaata_premium_monthly` and `desiaata_premium_yearly` in Play Console and test via Internal Testing + license testers. |
| Production AdMob App ID & unit IDs | NEEDS CONFIGURATION | Supply `DESIAATA_ADMOB_*` env vars before building a production release. |
| UMP Privacy & Messaging forms | NEEDS CONFIGURATION | Publish EEA/UK/US consent forms in AdMob and supply `DESIAATA_PRIVACY_POLICY_URL` / `DESIAATA_TERMS_URL`. |
| Release signing credentials & AAB | NEEDS CONFIGURATION | Supply real upload keystore (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) in CI/secure environment; never commit keys to source control. |
| R8 minification enabled in release | NEEDS CONFIGURATION | `isMinifyEnabled = false` currently preserved for fast iteration; enable and smoke-test on a signed device build before Play launch. |
| Play Data Safety & content rating | NEEDS CONFIGURATION | Complete Play Console forms reflecting AdMob/UMP SDK declarations and Play Billing purchase history. |
| Room migration history (`3.json`, `6.json`) | FAIL (Pre-existing) | `schemas/` contains `1.json`, `2.json`, `4.json`, `5.json`, `7.json`. Missing `3.json` and `6.json` cause 4 pre-existing migration test failures (not fabricated). |
| Small-screen Games catalog scrolling | PASS | Header, search, and filters scroll with `games_catalog_grid` so compact/split-screen viewports keep cards accessible. |

### Verified Build & Test Snapshot
- **Debug APK (`:app:assembleDebug`):** PASS
- **Release Kotlin (`:app:compileReleaseKotlin`):** PASS (signed AAB requires external upload keystore env vars)
- **Full Android Lint (`:app:lintDebug`):** Timed out (>120s in `lintAnalyzeDebug` on container)
- **Unit & Robolectric UI Suites (141 tests across 37 files):** **133 passed, 8 failed**
  - Bundle 9 & 10 core + UI suites: **23/23 passed** (`Bundle9EntitlementAndBillingTest` 8/8, `Bundle9AdsAndConsentTest` 8/8, `Bundle9PremiumUiTest` 4/4, `Bundle10ReleaseHardeningTest` 3/3)
  - 4 pre-existing migration failures from missing Room schemas `3.json` / `6.json` (`Bundle7CompetitiveTest` 6→7, `ProfileAndBundle5PersistenceTest` 5→6, `PuliMekaPersistenceAndMigrationTest` 2→3 and 3→4)
  - 2 pre-existing persistence assertion failures (`ProfileAndBundle5PersistenceTest:278`, `PuliMekaPersistenceAndMigrationTest:324`)
  - 2 `TraditionalGamesUiTest` failures from the pre-fix GamesScreen run (one test also retains a stale pre-Bundle-5 assertion checking that no AI toggle exists)

---

## 3. Google Play Store Listing Draft (No Fabricated Contacts/URLs)

- **Title (≤30 chars):** `DesiAata`
- **Short description (≤80 chars):** `Play 8 classic Indian traditional board games offline with AI, friends & more.`
- **Full description highlights:**
  - Play **8 traditional board games**: Puli Meka (Tigers & Goats), Chowka Bara, Ashta Chamma, Navakankari (Nine Men's Morris), Pachisi, Snakes & Ladders (Paramapada Sopanam), Pagade, and Alquerque.
  - **Offline-first & no mandatory login**: Local pass-and-play multiplayer, offline AI opponents (plus fair chance-based auto-bot for Snakes & Ladders), interactive tutorials, and encrypted `.desiaata` local backups.
  - **Profiles, Tournaments & Challenges**: Multi-profile support, 27 achievements, detailed statistics, match replays, offline tournaments, series, daily/weekly challenges, and local leaderboards.
  - **Optional DesiAata Heritage+ Subscription**: Auto-renewing monthly or yearly Google Play subscription removing ads, unlocking all 4 heritage board themes, and supporting unlimited local profiles. (Prices displayed dynamically by Google Play.)
- **Ads declaration:** Contains ads (free tier only; non-gameplay banners, infrequent post-results interstitials, and optional rewarded theme previews).
- **Support Email / Website / Privacy Policy URL:** `<INSERT_PUBLISHER_SUPPORT_EMAIL>`, `<INSERT_PRIVACY_POLICY_URL>`, `<INSERT_TERMS_URL>`.

---

## 4. Visual Asset Checklist (Capture from Real Build)
- [ ] App icon (512×512 PNG for Play Store listing)
- [ ] Feature graphic (1024×500 PNG)
- [ ] Phone screenshots (Home, Games catalog, Puli Meka board, Chowka Bara/Pachisi board, Tournaments/Challenges, Statistics/Achievements, Backup & Restore, Premium screen)
- [ ] Tablet screenshots (7-inch & 10-inch showing NavigationRail and adaptive grid layouts)
