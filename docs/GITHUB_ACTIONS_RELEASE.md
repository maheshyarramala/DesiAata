# GitHub Actions Android Build & Release Setup

The workflow in `.github/workflows/android-release.yml`:
- Runs on **pushes to `main`**, **pull requests**, **tags matching `v*`**, and **manual `workflow_dispatch`**.
- **Verify job (`build-debug`):** builds `app-debug.apk`, compiles release Kotlin, runs core unit tests (including Bundle 9 & 10 suites), and uploads the debug APK artifact.
- **Release job (`release`):** runs on `v*` tags or manual dispatch, builds signed `desiaata-release.apk` and `desiaata-release.aab`, generates `SHA256SUMS.txt`, uploads artifacts, and publishes a GitHub Release when a tag is present.

## Required GitHub Repository Secrets
Add these under **Settings → Secrets and variables → Actions → Secrets**:

| Secret | Description |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded upload keystore (`.jks`) whose key alias is **`upload`** (matching `app/build.gradle.kts`). |
| `ANDROID_STORE_PASSWORD` | Keystore password (`STORE_PASSWORD`). |
| `ANDROID_KEY_PASSWORD` | Key password (`KEY_PASSWORD`). |

## Optional Secrets & Variables (Production Ads / Legal Links)
- **Secrets:** `DESIAATA_ADMOB_APP_ID`, `DESIAATA_ADMOB_BANNER_UNIT_ID`, `DESIAATA_ADMOB_INTERSTITIAL_UNIT_ID`, `DESIAATA_ADMOB_REWARDED_UNIT_ID` (if omitted, release builds fall back to official Google test IDs).
- **Variables:** `DESIAATA_PRIVACY_POLICY_URL`, `DESIAATA_TERMS_URL`.

## Encode Your Keystore
```bash
base64 -w 0 my-upload-key.jks > keystore.b64
```
(On macOS use `base64 -i my-upload-key.jks | tr -d '\n' > keystore.b64`.) Delete the `.b64` file after pasting it into GitHub Secrets.

## Trigger a Release
```bash
git tag v1.0.0
git push origin v1.0.0
```
Or run **Actions → Android Build & Release → Run workflow** and optionally enter a `release_tag` such as `v1.0.0`.
