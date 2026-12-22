<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Requirements

> Status: **Draft (Pre-Phase 1)** — Documentation initialized; ready for GitHub repo creation, Gradle skeleton, and implementation.

## 1. Overview & Goals
- **Problem Statement:** Pool and billiards players often juggle separate scorecards, timers, drill notebooks, and rulebooks at the table. Having one fast, distraction-free offline Android utility keeps matches, practice sessions, and rule lookups streamlined.
- **Purpose:** **Billiard ToolBox** — a personal, **Android-only** (`com.gavel.billiardtoolbox`) cue-sports utility written in **Java 17** with **Android Views**, featuring a Match Scorekeeper, Shot Clock & Match Timer, Practice Drills & Session Stats, and an offline Rules & Foul Quick Reference.
- **Main Repository:** GitHub — `https://github.com/johngavel/BilliardToolBox` (`git@github.com:johngavel/BilliardToolBox.git`) *(to be created next)*.
- **Goals:**
  - **Table-side Match Scorekeeping:** Track matches cleanly across **8-Ball**, **9-Ball**, **10-Ball**, and **Straight Pool (14.1 Continuous)** with race targets, undo support, and saved match history.
  - **Accurate Shot Clock & Match Timing:** Provide a tournament-style shot countdown with configurable durations, per-rack extensions, audio/haptic warnings, and total match elapsed time.
  - **Structured Practice & Progress Tracking:** Offer built-in and custom drills, simple attempt/high-run logging, session history, accuracy trends, and CSV/JSON export.
  - **Instant Offline Rulebook:** Deliver a searchable, concise Rules & Foul Quick Reference usable without internet access in basements or pool halls.
  - **Clean Pure-Java Core:** Keep all domain models, scoring state machines, timer rules, drill statistics, rules catalog, and JSON storage in `:toolbox-core` (pure Java 17) separated from `:android-app` UI code.
  - **Offline-First & Private:** Work 100% locally with zero login, zero backend servers, and zero cloud sync required in v1.
- **Non-Goals (v1):**
  - Desktop (Linux/Windows), Web, or iOS clients (Android-only project).
  - Cloud sync, user accounts, social feeds, or multi-device synchronization (deferred beyond v1).
  - Camera-based computer vision ball tracking or Bluetooth scoreboard hardware.

## 2. Functional Requirements

### 2.1 Match Scorekeeper
- **Supported Disciplines:**
  - **8-Ball:** Rack-based race (`1–21+` racks), player names, break turn indicator, rack win / foul / safety or notes, match winner detection.
  - **9-Ball:** Rack-based race or point scoring (`1–9` / custom), dead/fouled balls tracking per rack (optional toggle), rack win + run-out / golden break marker.
  - **10-Ball:** Rack-based race with call-shot/early-10 rules support and rack outcome tracking.
  - **Straight Pool (14.1 Continuous):** Ball-by-ball / rack-by-rack points towards target score (e.g., `50`, `100`, `125`, `150`), current inning run, high run per player, consecutive foul counter (`-1` per foul, `-15` three-foul rule alert), and remaining balls on table (`14` + re-rack trigger).
- **Live Match Controls:**
  - Enter **Player 1** and **Player 2** names (with quick swap / recent names), game type, and race/target score (plus optional ball-spot/handicap).
  - Increment/adjust scores cleanly with large touch targets suitable for table-side viewing.
  - **Undo Last Action:** Session undo stack (up to 50 actions) reversing accidental rack wins, fouls, or point entries.
  - **Screen Wake Lock option:** Keep display awake while a live match or shot clock is active (configurable in Settings).
- **Match History:**
  - Completed and in-progress matches are saved locally so switching apps or rotating the screen never loses match state.
  - Users can review past matches (filter by discipline, date, or player) and delete entries with confirmation.

### 2.2 Shot Clock & Match Timer
- **Per-Shot Countdown:**
  - Preset durations (**30s**, **35s**, **45s**, **60s**) plus custom duration (`10–180s`).
  - Optional longer **First-Shot / Push-Out** duration after the break (e.g., `60s`).
  - Large high-contrast countdown readout visible at arm's length on a table rail.
- **Warnings & Extensions:**
  - Visual color transition + optional audio cue and vibration at **10 seconds** (amber) and **5 seconds** (red) remaining, plus expiration alert (`0s` foul warning).
  - **Extension Button:** Grants extra seconds (configurable, default `+30s`) with per-player / per-rack usage counter (default `1` extension per rack).
- **Match Timer Integration:**
  - Controls for **Start**, **Pause**, **Reset Shot**, **Next Turn / Swap Player**, and **Extension**.
  - Tracks overall elapsed match duration alongside the shot clock, and can run standalone or embedded inside the Match Scorekeeper view.

### 2.3 Practice Drills & Session Stats
- **Built-In Drill Library & Custom Drills:**
  - Seeded default drills covering core skills (e.g., *Straight-In Stop Shot*, *Center-Ball Follow & Draw*, *3-Ball Run-Out*, *6-Ball Ghost*, *9-Ball Ghost*, *Cue-Ball Speed Control*).
  - Users can create, edit, and delete custom drills (`Name`, `Category/Skill Focus`, `Target Attempts` or `Target Score`, `Instructions`).
- **Logging Practice Sessions:**
  - Record completed sessions with date/time, **Drill**, **Successes / Attempts** (or **Points / Target**), optional **High Run**, and short **Notes** (≤ 500 characters).
  - Live calculator/counter during an active drill (`+ Hit`, `+ Miss`, `Reset`, `Save Session`).
- **Session Stats & Export:**
  - Summary dashboard showing total sessions, attempts, overall success percentage, best score / high run, and recent session trend per drill.
  - Export session history to **CSV** or **JSON** via Android Storage Access Framework (SAF).

### 2.4 Rules & Foul Quick Reference
- **Offline Rulebook Content:**
  - Bundled locally inside the app (no network required), organized by discipline (**8-Ball**, **9-Ball**, **10-Ball**, **Straight Pool 14.1**, **General / Equipment & Fouls**).
  - Covers Break Requirements, Legal Shots, Common Fouls (scratch, wrong ball first, no rail after contact, push shot, double hit, jump shot), Ball-in-Hand rules, Three-Foul rule, and Rack Setup rules.
- **Navigation & Search:**
  - Filter by discipline chip/tab and search by keyword (e.g., `"three foul"`, `"safety"`, `"8-ball break"`, `"push out"`).
  - Expandable rule cards for concise at-a-glance answers during friendly or league play.

### 2.5 General App Capabilities
- **Help / About:** Displays app name (`Billiard ToolBox`), version + build number (`v<version>+<buildNumber>`), copyright & MIT license, GitHub repository link, open-source license notices, quick-help tips, and rotating diagnostic log viewer/share (`logs/billiardtoolbox.log`).
- **Settings:** Light / Dark / System theme toggle, Keep Screen On toggle during Match/Shot Clock, shot clock sound/vibration toggles, default shot-clock preset, and local backup/clear-data controls.

## 3. Non-Functional Requirements & Platform Constraints
- **Platform:** Android only (`minSdk 26` / Android 8.0+, `targetSdk 34` / Android 14).
- **Language & UI Toolkit:** **Java 17** with **Android Views** + Material Components (`Theme.Material3.DayNight`), matching Checklist's Gradle quality gates.
- **Theme & Visual Design:** Single centralized `@color/accent` entry in `res/values/colors.xml` (default **Tournament Felt Green `#1F6F54`**) supporting **Light**, **Dark**, and **System** modes across all screens.
- **Persistence & Reliability:** Atomic JSON file writes (`*.tmp` + `.bak` backup) stored in app-private storage (`Context.getFilesDir()/billiardtoolbox/`). All active match and timer state must survive configuration changes (screen rotation) and process death.
- **Privacy & Offline Guarantee:** Zero internet permission required in v1 (`android.permission.INTERNET` omitted unless strictly needed later), zero telemetry, zero ads, zero user accounts.
- **Usability:** Large, high-contrast touch targets for Match Scorekeeper and Shot Clock so controls are easy to read and tap beside a pool table.
