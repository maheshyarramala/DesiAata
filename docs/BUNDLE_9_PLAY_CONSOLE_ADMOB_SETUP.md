# DesiAata — Bundle 9 Setup Guide: Google Play Billing, AdMob & UMP Consent

This document separates what is **implemented in code** from the **external Play Console / AdMob configuration** required before shipping a production release. No production IDs, store prices, or legal URLs have been fabricated in this repository.

## 1. Google Play Billing Setup

Create two **auto-renewing subscription** products in Google Play Console (**Monetize → Products → Subscriptions**). Lifetime purchases are intentionally excluded.

| Product ID | Intended Tier | Base Plan | Notes |
| --- | --- | --- | --- |
| `desiaata_premium_monthly` | Premium Monthly | Monthly (`P1M`) | Suggested India price: ₹49/month (configure in Play Console; app displays live Play localized pricing) |
| `desiaata_premium_yearly` | Premium Yearly | Yearly (`P1Y`) | Suggested India price: ₹399/year (configure in Play Console; app displays live Play localized pricing) |

### Play Console Checklist
1. Upload a signed build containing `com.android.vending.BILLING` (merged automatically by `billing-ktx:9.2.1`) to an **Internal Testing** track.
2. Add Gmail accounts under **Setup → License testing** so test purchases use Google Play's test card flow without charging real money.
3. Activate both subscription products and their base plans.
4. Configure grace period / account hold durations in Play Console (**Setup → Monetization setup**).
5. In production, verify subscription status transitions (`active`, `grace period`, `on hold`, `pending`, `expired`, `restored`) on a real device installed from Play Internal Testing.

### Security Note (`PurchaseVerifier`)
DesiAata currently binds `LocalClientPurchaseVerifier`, which performs structural validation only (non-blank token, known product ID, non-unspecified state) because the app is offline-first with no backend server. Before scaling paid subscriptions, implement the `PurchaseVerifier` interface against a backend calling the **Google Play Developer API (`purchases.subscriptionsv2.get`)** and verifying Real-time Developer Notifications (RTDN).

## 2. Google AdMob Setup

Debug builds automatically use **official Google test IDs** configured in `app/build.gradle.kts`:
- Test App ID: `ca-app-pub-3940256099942544~3347511713`
- Test Banner: `ca-app-pub-3940256099942544/6300978111`
- Test Interstitial: `ca-app-pub-3940256099942544/1033173712`
- Test Rewarded: `ca-app-pub-3940256099942544/5224354917`

Before publishing a **release** build, register DesiAata in AdMob, create one Banner, one Interstitial, and one Rewarded ad unit, and supply these environment variables (e.g., via AI Studio Secrets / CI environment):

```
DESIAATA_ADMOB_APP_ID=ca-app-pub-XXXXXXXXXXXXXXXX~XXXXXXXXXX
DESIAATA_ADMOB_BANNER_UNIT_ID=ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX
DESIAATA_ADMOB_INTERSTITIAL_UNIT_ID=ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX
DESIAATA_ADMOB_REWARDED_UNIT_ID=ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX
```

If release ad unit environment variables are left blank, the app safely blocks ad requests (`AD_UNIT_NOT_CONFIGURED`) instead of inventing IDs or crashing.

## 3. UMP Consent & Legal URLs

1. In AdMob → **Privacy & messaging**, create and publish the required regional consent messages (EEA/UK GDPR, US states) linked to your real Privacy Policy URL.
2. Provide your published legal URLs via environment variables so they appear on the Premium screen (links are hidden when blank — never placeholder URLs):
   ```
   DESIAATA_PRIVACY_POLICY_URL=https://<your-domain>/privacy-policy
   DESIAATA_TERMS_URL=https://<your-domain>/terms
   ```
3. When UMP marks `privacyOptionsRequired == true`, Profile → **About DesiAata & Privacy** automatically reveals the **Ad Privacy Choices** button.

## 4. Google Play Data Safety Checklist

Update your Play Console Data Safety form to reflect:
- **AdMob / UMP SDK:** Advertising ID, approximate location/IP, app interactions, diagnostics (as declared by Google Mobile Ads SDK for ad delivery, fraud prevention, and consent).
- **Google Play Billing:** Purchase history managed by Google Play.
- **Core Game Data:** Stored locally on-device in Room and DataStore; user-exported `.desiaata` backups remain under user control.
