<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Google Play Store Release Guide

Step-by-step guide for publishing `android-app` to the **Google Play Store** (Phase 5, after v1 GitHub Releases are stable).

---

## 1. Google Play Console Account
1. Register a Google Play Developer account at [play.google.com/console](https://play.google.com/console) ($25 USD one-time fee).
2. Note the **Closed Testing** rule for personal accounts: at least **12 testers** must stay opted-in continuously for **14 days** before Production access is unlocked.

## 2. Build & Sign the Android App Bundle (`.aab`)
Google Play requires `.aab` (not `.apk`):
```bash
./gradlew :android-app:bundleRelease
```
- Output: `android-app/build/outputs/bundle/release/android-app-release.aab`
- Signed with your persistent upload key (`~/.config/billiardtoolbox-signing/release.jks` via `keystore.properties`).
- **Play App Signing:** Opt into Play App Signing in Play Console so Google manages the distribution key cleanly using your upload key.

## 3. Store Listing & Compliance Forms
Prepare and upload in Play Console:
- **Graphics:**
  - App icon (`512 × 512` PNG)
  - Feature graphic (`1024 × 500` PNG)
  - Phone screenshots (minimum 2, captured on device)
- **Listing text:**
  - **App title:** `Billiard ToolBox` *(16 chars, under 30-char limit)*
  - **Application ID:** `com.gavel.billiardtoolbox`
  - **Short & full descriptions**, category (*Sports*).
- **Forms:**
  - **Privacy Policy URL:** Link to hosted [PRIVACY_POLICY.md](PRIVACY_POLICY.md) (e.g., via GitHub Pages on `johngavel/BilliardToolBox`).
  - **Data Safety:** Declare completely offline local storage with zero data collection, zero network transmission, and zero third-party sharing/ads/analytics.
  - **Open-Source Licenses:** Verify bundled `assets/third_party_notices.txt` (runtime dependencies + Apache License 2.0 full text) is accessible via **Help & About → Open-Source Licenses** and matches [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).
  - **Content Rating** questionnaire.
  - **Target SDK:** Verify `targetSdk` meets Google Play's current annual API requirement (API 34/35+).

## 4. Rollout
1. Upload `.aab` to **Internal testing** → **Closed testing** (14 days / 12 testers for personal accounts).
2. Promote to **Production** once closed testing completes.
