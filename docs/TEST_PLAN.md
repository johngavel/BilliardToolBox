<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — End-to-End Acceptance Test Plan (`v1.0.0`)

Manual acceptance checklist executed on a physical Android device during **Phase 4** before tagging `v1.0.0` via `.github/workflows/release.yml`.

---

## 1. Prerequisites & Build Verification

- [ ] **Persistent Android Keystore created:** `~/.config/billiardtoolbox-signing/release.jks` (`billiardtoolbox` alias) + gitignored `keystore.properties` (`chmod 600`) and `local.properties` (`sdk.dir=/home/user/Android/Sdk`).
- [ ] **GitHub Actions Release Secrets configured:** Added `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` under **GitHub Repo → Settings → Secrets and variables → Actions**.
- [ ] **Clean `./ci.sh` build:** Verified `./ci.sh` exits `0` with signed `dist/billiardtoolbox-android.apk` (`apksigner verify` passes).

---

## 2. Device Installation & UI Smoke Check (Physical Android Device)

- [ ] Install signed APK via USB (`adb install -r dist/billiardtoolbox-android.apk`) or download `billiardtoolbox-android.apk` from GitHub Releases onto the device.
- [ ] Launch **Billiard ToolBox** and verify launcher icon, Light/Dark/System themes, centralized accent styling, and readable touch targets across all 4 bottom-navigation tabs (**Scorekeeper**, **Shot Clock**, **Drills**, **Rules**).
- [ ] Open **Help / About** and verify `Billiard ToolBox v<appVersion>+<buildNumber>`, MIT License, Open Source Licenses, Quick Help, and Diagnostic Log viewer/copy/share (`logs/billiardtoolbox.log`).
- [ ] Rotate the device across landscape/portrait and confirm active match and shot-clock state survive configuration changes without loss.

---

## 3. Core Workflow Verification (Offline-First)

### 3.1 Match Scorekeeper
- [ ] **8-Ball / 9-Ball / 10-Ball Match:** Start a race-to-5 match, verify breaker indicator, increment racks, test **Undo** on an accidental point/rack, finish match to target, and confirm match saves to **Match History**.
- [ ] **Straight Pool (14.1):** Start a 50-point game, record made balls, test end-of-rack (`14` balls / re-rack reset), log consecutive fouls (`-1`, 3-foul `-15` alert), verify high-run tracking, and confirm Undo reverses foul/inning updates cleanly.
- [ ] **Process Death Resilience:** Force-background/reopen the app mid-match and confirm exact scores, innings, and active turn restore from `active-match.json`.

### 3.2 Shot Clock & Match Timer
- [ ] **Countdown & Alerts:** Start a 30s shot clock, confirm smooth countdown, amber transition at `10s`, red warning at `5s`, and audio/vibration alert at `0s`.
- [ ] **Extension & Turn Controls:** Tap **Extension** (`+30s`), verify per-rack extension allowance enforces limit, test **Pause/Resume**, **Reset**, and elapsed match timer accuracy.
- [ ] **Wake Lock:** With *Keep screen on* enabled in Settings, confirm screen remains awake while a match or clock is actively running.

### 3.3 Practice Drills & Session Stats
- [ ] **Drill Session Logging:** Select a seeded built-in drill, use the interactive `+ Hit` / `+ Miss` counter, record a high run + note (`≤ 500` chars), and save session.
- [ ] **Custom Drill & Analytics:** Create a custom drill, log 2 sessions, confirm success % and personal best update accurately, then delete custom drill with confirmation.
- [ ] **CSV / JSON Export:** Export drill sessions via Android Storage Access Framework (SAF) and inspect exported CSV & JSON files for completeness.

### 3.4 Rules & Foul Quick Reference
- [ ] **Filter & Search:** Switch discipline chips (`8-Ball`, `9-Ball`, `10-Ball`, `14.1`, `General`), search keywords (e.g., `"three foul"`, `"push out"`, `"ball in hand"`), and verify offline rule cards expand/collapse smoothly with Airplane Mode enabled.

---

## 4. Post-Test Cleanup (Optional Before Daily Use)
- [ ] Delete synthetic test matches and drill sessions (or **Clear Data** in **Settings** / Android App Info) before logging real matches and practice stats.

---

## 5. Sign-Off
