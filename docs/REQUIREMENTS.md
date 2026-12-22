<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Requirements

> Status: **Draft (Pre-Phase 1)** — Documentation initialized; GitHub repository connected; ready for Phase 1 skeleton.

## 1. Overview & Goals
- **Problem Statement:** Players and leagues need an easy, reliable way at the table to track APA-style 8-Ball and 9-Ball matches (skill-level races, ball points, dead balls, innings, safeties, and timeouts), pace shots/timeouts, log practice drills, and verify rules/fouls without network access.
- **Purpose:** **Billiard ToolBox** — a personal, **Android-only** (`com.gavel.billiardtoolbox`) cue-sports utility written in **Java 17** with **Android Views**, built around **APA rules and scoring for 8-Ball and 9-Ball**, with 100% local on-device storage.
- **Main Repository:** GitHub — [https://github.com/johngavel/BilliardToolBox](https://github.com/johngavel/BilliardToolBox) (`git@github.com:johngavel/BilliardToolBox.git`).
- **Goals:**
  - **Authentic APA-Style Scorekeeping:** Model **APA 8-Ball** (`SL 2–7` race matrix, racks, innings, defensive shots, timeouts, B&R / 8OB) and **APA 9-Ball** (`SL 1–9` point targets `14–75`, 1-pt balls `1–8` + 2-pt `9`-ball, dead-ball tracking with 10-point rack audit, innings, defensive shots, timeouts, B&R / 9OS, and `20-0` match point conversion).
  - **Shot Clock & Coaching Timeout Timer:** Track shot pace (`20s` / `30s` / `45s` / `60s`), `60s` APA coaching timeouts, audio/haptic cues, and elapsed match time.
  - **Structured Practice & Progress Tracking:** Offer built-in 8-Ball/9-Ball drills and custom drills, simple attempt/high-run logging, session history, trend stats, and local CSV/JSON export.
  - **Instant Offline Rulebook:** Deliver a searchable, concise APA-based Rules & Foul Quick Reference usable without internet access.
  - **Clean Pure-Java Core:** Keep all APA scoring state machines, race/point tables, timer rules, drill statistics, rules catalog, and JSON storage in `:toolbox-core` (pure Java 17) separated from `:android-app` UI code.
  - **100% Local & Private:** Store all data strictly on the device with zero accounts, zero backend servers, and zero network dependencies.
- **Non-Goals (v1):**
  - Desktop (Linux/Windows), Web, or iOS clients (Android-only project).
  - Cloud sync, online league submission, or multi-device networking (all data stays 100% local).
  - Camera-based computer vision ball tracking or external hardware integrations.

## 2. Functional Requirements

### 2.1 APA-Based Match Scorekeeper (8-Ball & 9-Ball)
- **Match Setup:**
  - Select discipline: **APA 8-Ball** or **APA 9-Ball**.
  - Enter **Player 1** and **Player 2** names (with quick swap / recent names).
  - Select each player's **Skill Level** (`SL 2–7` for 8-Ball; `SL 1–9` for 9-Ball), automatically computing official APA **race-to racks** (8-Ball) or **ball-point targets** (`14–75` for 9-Ball), with an optional manual target override for casual/practice matches.
  - Track opening / current rack breaker.
- **APA 8-Ball Scoring:**
  - Rack-by-rack scoreboard tracking games won vs each player's race target.
  - Track **Innings** (incremented after both players complete a turn), **Defensive Shots (Safeties)** per player, and **Timeouts Used** per rack (`2` allowed for `SL <= 3`; `1` allowed for `SL >= 4`).
  - Record special rack outcomes: **Break & Run (B&R)**, **8-on-the-Break (8OB)**, **Early 8-Ball**, and **Scratch on 8-Ball** (with confirmation/clear attribution to the winning player).
  - Compute APA-style match result summary once a player reaches their rack target.
- **APA 9-Ball Scoring:**
  - Interactive rack ball tracker (`1–8` = **1 point** each; **9-ball** = **2 points**; **10 points** total per rack).
  - Mark any ball `1–8` as **Dead Ball** (awards `0` points) and `9`-ball dead/spotted cleanly; enforce/audit that `Player 1 rack points + Player 2 rack points + dead ball points == 10` on rack completion.
  - Auto-detect or manually mark **9-on-the-Snap (9OS)** (dead balls credited / remaining rack resolved per APA scoring) and **Break & Run (B&R)**.
  - Track **Innings**, **Defensive Shots (Safeties)** per player, and **Timeouts Used** per rack (`2` for `SL <= 3`; `1` for `SL >= 4`).
  - Automatically detect match victory when a player hits their `SL` target (`14, 19, 25, 31, 38, 46, 55, 65, 75`) and display the official **20-0 APA 9-Ball match point split** (e.g., `20-0`, `15-5`, `12-8`, etc.).
- **Live Match Controls & History:**
  - Large touch targets for rack/ball taps, `+1 Inning`, `+Safety`, `Use Timeout` (optionally launching the `60s` timeout timer), and **Undo Last Action** (session undo stack up to 50 actions).
  - **Screen Wake Lock option:** Keep display awake while a live match or timer is active.
  - Save active and completed matches locally (`Context.getFilesDir()/billiardtoolbox/`) so state survives app switching and screen rotation; view/filter/delete past matches in **Match History**.

### 2.2 Shot Clock, Timeout & Match Timer
- **Per-Shot & Timeout Countdowns:**
  - Shot clock presets aligned with league pacing (**20s**, **30s**, **45s**, **60s**) plus custom duration (`10–180s`).
  - Dedicated **`60s` Coaching Timeout** mode/button (since APA allows one 1-minute timeout per rack for `SL 4+`, two for `SL <= 3`).
  - Large high-contrast countdown readout visible at arm's length on a table rail.
- **Warnings & Controls:**
  - Visual color transition + optional audio cue and vibration at **10 seconds** (amber) and **5 seconds** (red) remaining, plus expiration alert (`0s`).
  - **Extension Button:** Grants extra seconds (configurable, default `+25s` / `+30s`) with per-rack tracking.
  - Controls for **Start**, **Pause**, **Reset Shot**, **Next Turn / Swap Player**, **Timeout Timer**, and overall **Elapsed Match Timer** (standalone tab or compact bar inside Scorekeeper).

### 2.3 Practice Drills & Session Stats
- **Built-In Drill Library & Custom Drills:**
  - Seeded default drills targeting 8-Ball & 9-Ball fundamentals (e.g., *Straight-In Stop Shot*, *Center-Ball Follow & Draw*, *3-Ball Run-Out*, *6-Ball Ghost*, *9-Ball Ghost*, *Safety & Speed Control*).
  - Create, edit, and delete custom drills (`Name`, `Skill Focus`, `Target Attempts` or `Target Score`, `Instructions`).
- **Logging Practice Sessions:**
  - Interactive live hit/miss counter (`+ Hit`, `+ Miss`, `Reset`) plus `High Run`, date/time, and short `Notes` (`≤ 500` characters).
- **Session Stats & Local Export:**
  - Summary view showing total sessions, attempts, overall success percentage, best score / high run, and recent trend per drill.
  - Export session history locally to **CSV** or **JSON** via Android Storage Access Framework (SAF).

### 2.4 APA-Based Rules & Foul Quick Reference
- **Offline Rulebook Content:**
  - Bundled locally inside the app, modeled on **APA 8-Ball** and **APA 9-Ball** rules:
    - **APA 8-Ball:** Open vs Closed table after the break, 8-on-the-Break, Early 8 / Scratch on 8 losses, legal hit & rail requirement, ball-in-hand fouls, timeouts (`2` for `SL 2–3`, `1` for `SL 4–7`).
    - **APA 9-Ball:** Lowest-numbered ball first, push-out (if applicable / APA note: APA 9-Ball has *no* push-out rule — clarify APA vs BCA/WPA distinction cleanly!), 9-on-the-Snap wins, spotting the 9-ball on a foul, ball-in-hand fouls, dead balls vs made balls, point targets (`SL 1–9`), timeouts (`2` for `SL 1–3`, `1` for `SL 4–9`).
    - **General / Scoring & Fouls:** Rack setup, double-hit / frozen ball rules, jump/masse cue rules, safety/defensive shot logging, and coaching etiquette.
- **Navigation & Search:**
  - Filter by category (`All`, `APA 8-Ball`, `APA 9-Ball`, `Fouls & BIH`, `Scoring & Timeouts`) and instant keyword search offline.

### 2.5 General App Capabilities
- **Help / About:** Displays app name (`Billiard ToolBox`), version + build number (`v<version>+<buildNumber>`), copyright & MIT license, GitHub repository link, open-source license notices, quick-help tips, and rotating diagnostic log viewer/share (`logs/billiardtoolbox.log`).
- **Settings:** Light / Dark / System theme toggle, Keep Screen On toggle during Match/Shot Clock, shot clock sound/vibration toggles, default shot-clock preset, and local JSON backup/export or clear-data controls.

## 3. Non-Functional Requirements & Platform Constraints
- **Platform:** Android only (`minSdk 26` / Android 8.0+, `targetSdk 34` / Android 14).
- **Language & UI Toolkit:** **Java 17** with **Android Views** + Material Components (`Theme.Material3.DayNight`).
- **Theme & Visual Design:** Single centralized `@color/accent` entry in `res/values/colors.xml` (default **Tournament Felt Green `#1F6F54`**) supporting **Light**, **Dark**, and **System** modes.
- **Persistence & Reliability:** Atomic JSON file writes (`*.tmp` + `.bak` backup) stored in local app-private storage (`Context.getFilesDir()/billiardtoolbox/`). Active match and timer state survive rotation and process death.
- **Privacy & Local-Only Guarantee:** Zero internet permission (`android.permission.INTERNET` omitted in v1), zero telemetry, zero ads, zero user accounts.
- **Usability:** Large, high-contrast touch targets for table-side Match Scorekeeping and Shot/Timeout Clock viewing.
