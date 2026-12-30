<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — End-to-End Acceptance Test Plan (`v1.0.0`)

Manual acceptance checklist executed on a physical Android device during **Phase 4** before tagging `v1.0.0` via `.github/workflows/release.yml`.

---

## 1. Prerequisites & Build Verification

- [x] **Persistent Android Keystore created:** `~/.config/billiardtoolbox-signing/release.jks` (`billiardtoolbox` alias) + gitignored `keystore.properties` (`chmod 600`) and `local.properties` (`sdk.dir=/home/user/Android/Sdk`).
- [x] **GitHub Actions Release Secrets configured:** Added `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, and `ANDROID_KEY_ALIAS` under **GitHub Repo → Settings → Secrets and variables → Actions**.
- [x] **Clean `./ci.sh` build:** Verified `./ci.sh` exits `0` with signed `dist/billiardtoolbox-android.apk` (`apksigner verify` passes).

---

## 2. Device Installation & UI Smoke Check (Physical Android Device)

- [ ] Install signed APK via USB (`adb install -r dist/billiardtoolbox-android.apk`) or download `billiardtoolbox-android.apk` from GitHub Releases onto the device.
- [ ] Launch **Billiard ToolBox** and verify launcher icon, Light/Dark/System themes, centralized accent styling, billiard ball icons, and readable touch targets across all 5 bottom-navigation tabs (**Score**, **Clock**, **TPA**, **Drills**, **Rules**).
- [ ] Open **Help / About** and verify `Billiard ToolBox v<appVersion>+<buildNumber>`, MIT License, **Open-Source Licenses** viewer (runtime dependency attributions + full Apache 2.0 text), Quick Help, and Diagnostic Log viewer/copy/share (`logs/billiardtoolbox.log`).
- [ ] Rotate the device across **landscape and portrait** (especially on Scorekeeper & Shot Clock) and confirm UI layout adapts cleanly while active match and shot-clock state survive configuration changes without loss.
- [ ] Play background music on the device while running Shot Clock `10s` / `5s` / `0s` alerts to confirm chimes mix cleanly without pausing music, and confirm closing/reopening remembers the last active tab (or configured Default Startup Tab).

---

## 3. Core Workflow Verification (Offline-First)

### 3.1 Match Scorekeeper
- [ ] **Lag for Break & Opening Turn (8-Ball & 9-Ball):** Start an APA 8-Ball or 9-Ball practice match with **Lag at Table (Closest to Rail Wins)** selected, verify the **Lag for First Break** card prompts for which player finished closest to the head rail before Rack 1 scoring starts, tap a player to confirm they become opening breaker and active first shooter (reversible with Undo), and confirm presetting a lag winner in Match Setup jumps straight to Rack 1.
- [ ] **APA 8-Ball Match (with Optional Combined TPA):** Start an APA 8-Ball match with Player 1 & 2 Skill Levels (`SL 2–7`), leaving **Use Shot Clock during match** unchecked (and verify enabling it shows the inline strip), and **Track Accu-Stats TPA** enabled, confirm automatic APA race-to rack target lookup, log turns (`Break Balls` locked after break turn, `Dry Break` disabled when balls > 0, `Run Balls` counting only the shooter's own group + `8`-ball while hiding `Push Out (p)`, `S`, `M`, `K`, `Won Rack`), verify **Winner Breaks** transfers the break cleanly on each rack win, ending the **lag-loser (bottom-of-inning) player's** turn auto-increments **Innings** (`+1/-1` manual adjustment and inline `Undo` beside `Next Turn` in Standard mode also work), Defensive Shots, Rack Wins, Stalemate Rack (`X` rolls back rack innings/defenses & keeps same breaker), and Live TPA update together (`B&R`/`8OB`, timeouts `2` for `SL <= 3`, `1` for `SL >= 4`), test **Undo**, finish race verifying rack-score-only (`e.g. 4–2`) display, and confirm match saves to both **Match History** and **TPA History** without duplicate Career TPA counts. Also verify starting a normal APA 8-Ball match with TPA disabled works cleanly.
- [ ] **APA 9-Ball Match, Skill-Level Step-Up & Optional Combined TPA:** Start an APA 9-Ball match with Skill Levels (`SL 1–9`) and **Track Accu-Stats TPA** enabled (and verify standard APA 9-Ball without TPA separately), confirm target points (`14–75`), mark made & dead balls on the `1–8` rack grid (confirming dimmed `35%` body with color-matched `P1`/`P2` label, second-tap reset to `Open`, and that the `9`-ball always stays spotted `UNPOCKETED` on a foul, totaling `10` points per rack), confirm turn ball counts auto-fill TPA balls from rack taps while `Push Out (p)` stays hidden in APA combined mode, verify **Winner Breaks**, auto-inning increment on the **lag-loser (bottom-of-inning) player's** turn end, Defensive Shots, Stalemate Rack (keeps points/innings/defenses & marks remaining dead), and Live TPA update together, test **9-on-the-Snap**, reach target and choose **Step Up SL -> `<nextSl>` & Continue** to verify target updates to the lowest SL strictly exceeding score, play resumes seamlessly, and Match History records who won at the step-up milestone along with scores, then finish to the higher target and confirm `20-0` APA match-point calculation plus linked Career TPA deduplication.
- [ ] **Play-the-Ghost Mode:** Start a solo 9-Ball Ghost race to 5, test break scratch (Ghost wins rack) and clean money ball on break (Player wins rack), log player run-outs (incl. Break & Run) and ghost wins, test **Undo**, finish race, confirm Run-Out % calculates accurately and archives in **Match History** (`PLAY_THE_GHOST`).
- [ ] **Process Death & Custom History Dates:** Force-background/reopen the app mid-match to confirm exact state restores from `active-match.json`, then verify entering/editing custom backdated **Session Dates** across **Match History**, **TPA History**, **Break Logs**, and **Drill Session History** (checking newest-first sorting by Session Date and CSV/JSON export output).

### 3.2 Shot Clock & Match Timer
- [ ] **Countdown & Alerts:** Start a 30s shot clock, confirm smooth countdown, amber transition at `10s`, red warning at `5s`, per-second audio/haptic ticks at `5, 4, 3, 2, 1`, and non-interrupting audio/vibration alert at `0s` (both Shot Clock and `60s` Coaching Timeout).
- [ ] **Extension, Timeout & Turn Auto-Reset Controls:** Confirm the Shot Clock tab focuses strictly on shot-clock/timeout/extension controls (overall match elapsed time remains in Scorekeeper), tap **Extension** and **`60s` Coaching Timeout**, verify `+Extension` disables/dims when unavailable and resets on new rack (or unlocks with **Unlimited Practice Extensions**), verify advancing a turn auto-resets the compact Scorekeeper clock when **Auto-Reset on Turn Change** is enabled, and test **Pause/Resume** and **Reset**.
- [ ] **Wake Lock:** With *Keep screen on* enabled in Settings, confirm screen remains awake while a match or clock is actively running.

### 3.3 Accu-Stats TPA Match Tracker & History (`AS-inst.pdf`)
- [ ] **Inning Entry, Push Out (`p`), Solo Safety & 5-Error Math:** Log a multi-inning 2-player standalone match testing `M`, `M^n` (2 errors), `K`, `K+N` (Kick error), `Break+P` (Break error), `Push Out (p)` (`S^p` and declined push-out counting as safety — available in Standalone TPA), `S` followed by opponent ball/easy-miss (Safety error) vs immediate kick-in (no Safety error), and `Position` errors (`5a` scratch & `5b` incomplete run with `n`/`x`/circled kick-in exemptions), plus a **1-Player Solo TPA** session marking a Safety as Successful (`0` err) vs Unsuccessful (`1` Safety Error), verifying TPA updates live cleanly (`Balls / (Balls + Errors)`).
- [ ] **Undo, Save, Analytics Dashboard & Lifetime TPA History:** Test Undo on an inning, save/archive to **TPA History**, start a second TPA session, filter **TPA History** by Player Name, Source (`All`, `Standalone`, `APA 8-Ball + TPA`, `APA 9-Ball + TPA`), and Date Range to verify **Lifetime / Filtered Career TPA**, **Practice Analytics / Equalizer Trends** (`Avg Innings/Rack`, `Points/Inning`, `Ghost Run-Out %`, `Break Wet/Scratch %`, 5-error category shares), and match-by-match progression across all sessions, then export TPA history to CSV/JSON via SAF.

### 3.4 Practice Drills, Break Log & Geometry Calculator
- [ ] **Drill Session Logging:** Select a seeded built-in drill, use the interactive `+ Hit` / `+ Miss` counter, record a high run + note (`≤ 500` chars), and save session.
- [ ] **Break Performance Log:** Log break shots with balls made, cue-ball control (`Center Park`, `Drift`, `Scratch`), and `8OB`/`9OS`, confirming Wet Break %, Center-Park %, and Scratch % update accurately.
- [ ] **Diamond & Cut-Angle Calculator:** Verify **`0–80` Corner-5** / **Mirror** / **Plus-2** tap-to-pick sliders/diagram produce accurate aim diamonds and inspect **Cut-Angle / Tangent-Line (`90°`/`30°`)** visual guides.
- [ ] **Custom Drill & Analytics:** Create a custom drill, log 2 sessions, confirm success % and personal best update accurately, then delete custom drill with confirmation.
- [ ] **CSV / JSON Export & Full Backup Restore:** Export drill sessions via SAF, then in **Settings** export a **Full Backup (`.json`)**, clear local storage (or edit/delete test items with different timestamps), and **Restore Backup** (verifying Replace and Merge-by-ID with **newer `updatedAt` wins** preserve full Match, TPA, Break, Player Profile, and Drill histories cleanly).

### 3.5 Rules & Foul Quick Reference, Player Profiles & Share
- [ ] **Filter, Search & APA Race Charts:** Switch topic chips (`APA 8-Ball`, `APA 9-Ball`, `Fouls & BIH`, `Scoring & Timeouts`, `TPA Reference`), open **APA Race & `20-0` Charts** to confirm the direct 8-Ball Race (`SL 2–7`) and 9-Ball `20-0` (`SL 1–9`) tables render cleanly, search keywords (e.g., `"8 on the break"`, `"dead ball"`, `"timeout"`, `"ball in hand"`), and verify offline rule cards expand/collapse smoothly with Airplane Mode enabled.
- [ ] **Player Profiles (Dynamic Rename), Built-in `Generic` Opponent, Persistent Form Labels, Table Size Filters & Text Summary Share:** Create/select **Saved Player Profiles** (verifying visible labels on `Player Name`, `APA 8-Ball SL (2-7)`, `APA 9-Ball SL (1-9)`), test selecting **`Generic (Untracked Opponent)`** in 1v1 Match / 2P TPA Setup (confirming it is excluded from Solo/Ghost/Break Logs and player search history while keeping your own stats), log matches/TPA sessions, **rename** a Saved Player Profile and confirm past Match History, TPA History, and Analytics dynamically reflect the new name, filter by Table Size (`7ft/8ft/9ft`) and Player, and tap **Copy / Share Summary** both mid-match and on finished Match/Ghost/TPA cards to verify the formatted recap includes the lag winner and accurate **rack-by-rack summary of the current score**.

---

## 4. Post-Test Cleanup (Optional Before Daily Use)
- [ ] Delete synthetic test matches and drill sessions (or **Clear Data** in **Settings** / Android App Info) before logging real matches and practice stats.

---

## 5. Sign-Off
