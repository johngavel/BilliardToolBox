<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Requirements

> Status: **Implemented (Phases 1–3 Complete; Ready for Phase 4 Device Verification)** — Core engine, Android Views UI, and automated JVM/Robolectric tests passing.

## 1. Overview & Goals
- **Problem Statement:** Players practicing solo or head-to-head need an easy, reliable way at the table to track individual practice matches under APA 8-Ball and 9-Ball rules and scoring (skill-level races, ball points, dead balls, innings, safeties, and timeouts), pace shots/timeouts, log practice drills, and verify rules/fouls without network access.
- **Purpose:** **Billiard ToolBox** — a personal, **Android-only** (`com.gavel.billiardtoolbox`) cue-sports practice utility written in **Java 21** with **Android Views**, built for **practice sessions** (including **individual 1v1 matches** scored with **APA 8-Ball and 9-Ball rules**), with 100% local on-device storage. This app is **not** intended for official league play or team match management.
- **Main Repository:** GitHub — [https://github.com/johngavel/BilliardToolBox](https://github.com/johngavel/BilliardToolBox) (`git@github.com:johngavel/BilliardToolBox.git`).
- **Goals:**
  - **Individual Practice Match Scorekeeping & Play the Ghost:** Score 1v1 head-to-head practice matches using **APA 8-Ball** (`SL 2–7` race matrix, racks, innings, defensive shots, timeouts, B&R / 8OB) and **APA 9-Ball** (`SL 1–9` point targets `14–75`, 1-pt balls `1–8` + 2-pt `9`-ball, dead-ball tracking with 10-point rack audit, innings, defensive shots, timeouts, B&R / 9OS, `20-0` breakdown, and optional winner SL step-up), plus **Solo Play-the-Ghost** run-out scoring (`6/8/9/10`-Ball).
  - **Shot Clock & Coaching Timeout Timer:** Track shot pace (`20s` / `30s` / `45s` / `60s`), `60s` APA coaching timeouts, audio/haptic cues, and elapsed match time.
  - **Practice Drills, Break Log & Geometry Lab:** Offer built-in/custom 8-Ball & 9-Ball drills, a **Break Performance Log** (wet break %, ball count, cue-ball park vs scratch), and an interactive **Diamond System & Bank/Kick / Cut-Angle Calculator**.
  - **Accu-Stats TPA & Practice Analytics Dashboard:** Track inning-by-inning balls pocketed and the five Accu-Stats error types per [AS-inst.pdf](AS-inst.pdf) to compute live and lifetime **TPA**, plus an **Equalizer Trends Dashboard** (Avg Innings/Rack, Points/Inning, Defenses/Match, Ghost Run-Out %, Break Wet %, and 5-Error Breakdown).
  - **Instant Offline Rulebook:** Deliver a searchable, concise APA-based Rules & Foul Quick Reference usable without internet access.
  - **Clean Pure-Java Core:** Keep all APA scoring state machines, race/point tables, timer rules, drill statistics, rules catalog, and JSON storage in `:toolbox-core` (pure Java 21) separated from `:android-app` UI code.
  - **100% Local & Private:** Store all data strictly on the device with zero accounts, zero backend servers, and zero network dependencies.
- **Non-Goals (v1):**
  - League play, official league scorekeeping/submission, and full team match play (no team rosters, 5-match team lineups, team bonus/forfeit points, or team scorecards—individual 1v1 practice matches only).
  - Desktop (Linux/Windows), Web, or iOS clients (Android-only project).
  - Cloud sync or multi-device networking (all data stays 100% local).
  - Camera-based computer vision ball tracking or external hardware integrations.

## 2. Functional Requirements

### 2.1 Individual Practice Match Scorekeeper (APA 8-Ball & 9-Ball)
- **Scope:** Tracks **individual 1v1 practice matches** (head-to-head two-player scoring; no team play or multi-match team sheets) plus a **Solo Play-the-Ghost** run-out mode.

#### Match Setup
- Select discipline: **APA 8-Ball**, **APA 9-Ball**, or **Play the Ghost** (`6-Ball`, `8-Ball`, `9-Ball`, or `10-Ball` Ghost solo mode).
- Select **Player 1** and **Player 2** from **Saved Player Profiles** (1-tap preset with default 8-Ball/9-Ball `SL` and primary "Me" profile so names stay consistent across history and Career TPA) or enter names manually (with quick swap).
- Optionally tag **Table Size** (`7ft Bar Box`, `8ft`, `9ft Regulation`, default configurable in Settings) so Matches, TPA, and Break stats can be compared by table size.
- Select each player's **Skill Level** (`SL 2–7` for 8-Ball; `SL 1–9` for 9-Ball), automatically computing APA **race-to racks** (8-Ball) or **ball-point targets** (`14–75` for 9-Ball), with an inline **APA Race & `20-0` Charts** button.
- **Lag for Break & Winner Breaks:** For **APA 8-Ball** and **APA 9-Ball** practice matches, the match usually starts by **lagging the ball** (both players lag toward the head rail; whoever gets closest to the rail wins the lag and goes/breaks first in Rack 1). Support recording the lag winner either directly in Match Setup (`Player 1` / `Player 2`) or via an on-screen **Lag for First Break** prompt at the table before Rack 1 starts (undoable via Undo), then automatically track **Winner Breaks** across subsequent racks.

#### APA 8-Ball Scoring
- Rack-by-rack scoreboard tracking games won vs each player's race target.
- Track **Innings** (automatically incremented when the bottom/second player ends their turn without winning, plus manual `+1 / -1` adjustment controls), **Defensive Shots (Safeties)** per player, and **Timeouts Used** per rack (`2` allowed for `SL <= 3`; `1` allowed for `SL >= 4`).
- Record special rack outcomes: **Break & Run (B&R)**, **8-on-the-Break (8OB)**, **Early 8-Ball**, and **Scratch on 8-Ball** (with confirmation/clear attribution to the winning player).
- **Optional Combined Accu-Stats TPA Tracking:** Toggle **"Track Accu-Stats TPA"** during APA 8-Ball match setup (or use the standalone **TPA** tab separately). When combined:
  - Each player turn logs the TPA frame (`Break Balls` made and legal `Run Balls` from the shooter's own group + 8-ball — excluding opponent balls unintentionally pocketed — plus end outcome `Won Rack` / `M` / `K` / `S`, fouls `P` / `N`, and modifiers `n` / `x` / `q` / Kick-In, evaluating all 5 Accu-Stats errors against the shooter's target group / 8-ball). This updates **both** the APA 8-Ball scoreboard (`S` Safety increments Defensive Shots, completing both turns increments Innings, and winning the rack updates the APA rack score & `B&R` / `8OB` / `Scratch on 8` / `Early 8`) **and** live 3-decimal **TPA** + 5-error totals side by side.
  - Saving/archiving the match attaches the TPA breakdown and inning scoresheet to **Practice Match History** and links the result into **TPA History & Career TPA Trends** (tagged as `APA 8-Ball + TPA` vs standalone TPA sessions so Career TPA includes both without double-counting).
- Display the final **Rack Score** (e.g., `4–2`) once a player reaches their race-to rack target (no league 3-point conversion needed for practice matches).

#### APA 9-Ball Scoring
- Interactive rack ball tracker (`1–8` = **1 point** each; **9-ball** = **2 points**; **10 points** total per rack).
- Mark balls `1–8` made on a foul as **Dead Balls** (`0` points); under official APA rules, the **9-ball always spots** on a foul (`UNPOCKETED`, `2` points still live — only balls `1–8` can become `Dead`). Enforce/audit that `Player 1 rack points + Player 2 rack points + dead ball points == 10` on rack completion.
- Auto-detect or manually mark **9-on-the-Snap (9OS)** (dead balls credited / remaining rack resolved per APA scoring) and **Break & Run (B&R)**.
- Track **Innings** (automatically incremented when the bottom/second player ends their turn without winning, plus manual `+1 / -1` controls), **Defensive Shots (Safeties)** per player, and **Timeouts Used** per rack (`2` for `SL <= 3`; `1` for `SL >= 4`).
- Automatically detect match victory when a player hits their `SL` target (`14, 19, 25, 31, 38, 46, 55, 65, 75`) and display the individual **20-0 APA 9-Ball match point split** (e.g., `20-0`, `15-5`, `12-8`) for practice feedback.
- **Optional Combined Accu-Stats TPA Tracking:** Toggle **"Track Accu-Stats TPA"** during APA 9-Ball match setup (or use the standalone **TPA** tab separately). When combined:
  - During each turn, **Break Balls** / **Run Balls** are **auto-filled directly from the player's `1–9` rack ball taps** (excluding opponent/dead/spotted balls on a foul), so ending a turn only asks for the turn outcome (`Won Rack` / `M` / `K` / `S`, optional foul `P`/`N`, and modifiers `n`/`x`/`q`/Kick-In). This automatically updates **both** the APA 9-Ball scoreboard (`S` Safety increments Defensive Shots, completing both turns increments Innings, pocketed/9OS balls advance APA points and `SL` target checks with `10`-pt rack audit) **and** live 3-decimal **TPA** + 5-error totals side by side without duplicate entry.
  - Saving/archiving the match attaches the TPA breakdown and inning scoresheet to **Practice Match History** and links the result into **TPA History & Career TPA Trends** (tagged as `APA 9-Ball + TPA` so Career TPA includes it without double-counting).
- **Skill-Level Step-Up & Continue:** When a player reaches their current `SL` target in APA 9-Ball (and `SL < 9`), prompt whether to **Increase Winner's Skill Level (+1 SL)** to the next point target (e.g., `SL 4 (31)` → `SL 5 (38)`) and continue playing the current match with accumulated points, innings, and rack state intact (or **Finish & Save Match** to Match History). Each time **Continue** is chosen, record a checkpoint remembering **who won at that point**, the scores of both players at that milestone, the `SL` step (`SL X → SL X+1`), and innings so the milestone history is preserved in Match History and exports (and reverts cleanly on Undo). If a player reaches `SL 9` (`75` pts), finish and archive the match (no further step-up beyond APA `SL 9`).

#### Play-the-Ghost Scoring (Solo Run-Out Mode)
- Configure ghost game format (**6-Ball**, **8-Ball**, **9-Ball**, or **10-Ball Ghost**), race-to target (e.g., race to `5`, `7`, `9`), Player Name, and user-editable **Session Date**.
- After each break (player gets ball-in-hand in standard Ghost rules): **scratch on the break** scores an instant rack win for **The Ghost**, **cleanly pocketing the money ball** (`8`/`9`/`10`) on the break without scratching scores an instant win for **Player** (`Snap / B&R`), otherwise record **Player Run-Out** (`+1 Player`, optional `Break & Run` flag) or **Ghost Win** (`+1 Ghost`), with **Undo** support.
- Automatically tracks **Run-Out %**, **Break & Run count**, and saves completed or early-ended Ghost matches to **Practice Match History** (`PLAY_THE_GHOST`).

#### Live Match Controls
- Large touch targets for rack/ball taps, `+1 Inning`, `+Safety`, `Use Timeout` (optionally launching the `60s` timeout timer), and **Undo Last Action** (session undo stack up to 50 actions).
- **Screen Wake Lock option:** Keep display awake while a live match or timer is active.
- **Crash & Rotation Safety:** Persist the active in-progress match atomically after every scoring action so switching apps or rotating the screen never loses state.

#### Practice Match History
- **Full History Retention & Archival:** Automatically save every completed practice match (with zero truncation of older games) to local **Match History** (`Context.getFilesDir()/billiardtoolbox/`), and allow ending/saving an unfinished practice session early (clearly marked as ended early vs completed).
- **Recorded Details:** Store user-editable **Session Date** (defaults to today; editable for backdated matches), timestamp, optional **Table Size** (`7ft` / `8ft` / `9ft`), discipline (`APA 8-Ball`, `APA 9-Ball`, or `Play the Ghost`), Player 1 & 2 names and Skill Levels (`SL`), final score vs target, APA 9-Ball `20-0` point split and `StepUpMilestone` checkpoints, total innings, defensive shots, Break & Runs, `8OB`/`9OS` counts, elapsed match duration, linked TPA stats (when enabled), and optional short session notes (`≤ 500` characters).
- **Browse, Filter & Review:** View the full history of saved games newest-first by Session Date, edit Session Date or notes if needed, filter by **Discipline** (`All`, `APA 8-Ball`, `APA 9-Ball`, `Play the Ghost`), **Table Size** (`All`, `7ft`, `8ft`, `9ft`), **Player Name**, or **Date Range**, open a match detail summary (including summary stats across filtered games and a **Copy / Share Summary** button generating a clean text recap), and delete entries only on explicit user confirmation.
- **Local Export:** Export Match History as flat 1-row-per-match **CSV** (including formatted Rack & Step-Up Milestone summary columns) or full nested **JSON** via Android Storage Access Framework (SAF).

### 2.2 Shot Clock, Timeout & Match Timer
- **Per-Shot & Timeout Countdowns:**
  - Shot clock presets aligned with practice and tournament pacing (**20s**, **30s**, **45s**, **60s**) plus custom duration (`10–180s`).
  - Dedicated **`60s` Coaching Timeout** mode/button (since APA allows one 1-minute timeout per rack for `SL 4+`, two for `SL <= 3`).
  - Large high-contrast countdown readout visible at arm's length on a table rail.
- **Warnings & Controls:**
  - Visual color transition + optional transient audio cue (mixing cleanly without pausing background music) and vibration at **10 seconds** (amber) and **5 seconds** (red) remaining, plus expiration alert (`0s`).
  - **Extension Button:** Grants extra seconds (configurable, default `+25s` / `+30s`); enforces **1 extension per player per rack** by default (resetting each rack), with a Settings toggle to allow **unlimited practice extensions**.
  - Controls for **Start**, **Pause**, **Reset Shot**, **Next Turn / Swap Player** (auto-resetting the compact Scorekeeper shot clock by default, configurable in Settings), **Timeout Timer**, and overall **Elapsed Match Timer** (standalone tab or compact bar inside Scorekeeper).

### 2.3 Practice Drills & Session Stats
- **Built-In Drill Library & Custom Drills:**
  - Seeded default drills targeting 8-Ball & 9-Ball fundamentals (e.g., *Straight-In Stop Shot*, *Center-Ball Follow & Draw*, *3-Ball Run-Out*, *6-Ball Ghost*, *9-Ball Ghost*, *Safety & Speed Control*).
  - Create, edit, and delete custom drills (`Name`, `Skill Focus`, `Target Attempts` or `Target Score`, `Instructions`).
- **Logging Practice Sessions:**
  - Interactive live hit/miss counter (`+ Hit`, `+ Miss`, `Reset`) plus `High Run`, user-editable **Session Date** (defaults to today; pick or enter a custom date when logging or editing a past session), and short `Notes` (`≤ 500` characters).
- **Session Stats, Break Performance Log & Geometry Calculator:**
  - **Drill Session Analytics & Export:** Summary view showing total sessions, attempts, overall success percentage, best score / high run, and recent trend per drill, plus local **CSV** or **JSON** export via SAF.
  - **Break Performance Log:** Log rack-by-rack break sessions (or attach break diagnostics during Scorekeeper / Ghost matches) recording **Discipline / Table Size**, **Outcome** (`Dry Break`, `Balls Made Count`, `8OB` / `9OS`), **Cue-Ball Control** (`Center Park`, `Drift`, `Scratch`), **Session Date**, and notes (`≤ 500` chars). Computes **Wet Break %**, **Average Balls Made**, **Center-Park %**, and **Break Scratch %** across full saved break history.
  - **Diamond System & Cut-Angle / Bank Calculator:** Interactive calculator and tap-to-pick table-diamond slider/diagram using standard **Corner-5 (`0–80`)** and **Plus-2 / Mirror** numbering for bank-and-kick shots, plus a visual **Cut-Angle / Ghost-Ball / Tangent-Line** guide (`90°` stun line vs `30°` natural roll angle reference).

### 2.4 Accu-Stats TPA Match Tracker & Calculator (`AS-inst.pdf`)
- **Reference Specification:** Implements the Accu-Stats **Total Performance Average (TPA)** scoring and error methodology defined in [AS-inst.pdf](AS-inst.pdf):
  $$\text{TPA} = \frac{\text{Balls Pocketed}}{\text{Balls Pocketed} + \text{Errors}}$$
  formatted to three decimal places (e.g., `.776`), computed live across every inning over the life of a match.
- **Session Setup & Modes (Standalone or Linked):**
  - Remains available as a **separate standalone TPA tool** in the **TPA** tab (for solo 1-player practice, 2-player matches without APA scoring, or transcribing paper scoresheets) alongside the optional **Combined APA 8-Ball / 9-Ball + TPA** modes inside the Scorekeeper.
  - Support **1-Player Solo Practice** and **2-Player Head-to-Head** TPA match tracking (optional discipline label `8-Ball` / `9-Ball` / `General`, **Table Size** `7ft` / `8ft` / `9ft`, **Saved Player Profiles** quick-pick or manual Player 1 & 2 names, user-editable **Session Date** defaulting to today, optional starting breaker, and match notes `≤ 500` characters).
  - Track inning-by-inning frames with **Undo Last Turn** (up to 50 undo entries) and atomic active-session persistence so matches survive screen rotation and app switching.
- **Inning / Turn Notation (`AS-inst.pdf`):**
  - Record per-turn **Break Balls Pocketed** (`top-left` break count), **Legal Run Balls Credited**, and **Rack Won** marker (incrementing match rack score).
  - Record end-of-turn outcome: **Won Rack**, **`M` (Miss)**, **`K` (Kick)** (rail-first, massé, or jump shot when unable to see the target ball), or **`S` (Safety)**.
  - Record foul markers when applicable: **`P` (Pocket Foul / Cue Ball Off Table)** or **`N` (No Hit Foul)**.
  - Support required modifiers from `AS-inst.pdf`: **`n` (No Reason)** — miss easier than a spot shot (`M^n`), **`x` (Preplanned Safety)** (`S^x`), **`p` (Push Out)** (`S^p` in **Standalone TPA** only, hidden in APA combined modes since APA 9-Ball has no Push-Out rule; declined push-out counts as a safety), **`q` (Miscue)** (`M^q`), and **Kick-In** tracking (**first-ball circled kick-in** vs mid-run kick-in).
- **Automated 5-Error Calculation Engine:**
  - **1. Miss Error:** `1` error for a standard miss (`M`); **`2` errors** when marked easier than a spot shot (`M^n`).
  - **2. Break Error:** `1` error when breaking and scratching or jumping the cue ball off the table (`Break + P`).
  - **3. Kick Error:** `1` error when forced to kick/massé/jump (`K`) and failing to make a legal hit (`N`).
  - **4. Safety Error:** In 2-player matches, `1` error when a player plays a safety (`S`) and on the opponent's immediate next turn the opponent pockets a ball OR misses a shot easier than a spot shot (`M^n`) — **exempt** if the opponent immediately kicks the first ball in without scratching. In **1-Player Solo TPA** (where there is no opponent turn), the user marks the safety directly as **Successful (`0` errors)** or **Unsuccessful (`1` Safety Error)**.
  - **5. Position Error:**
    - **5a:** `1` error when scratching (`P`), excluding kicks (`K`) and break shots.
    - **5b:** `1` error when pocketing at least one non-break ball and failing to win the rack — **exempt** when `n` (easier than spot shot), `x` (preplanned safety), or first-shot circled `kick-in` applies.
    - *(Note: `5a` and `5b` stack if a player pockets non-break balls, fails to win the rack without an exemption, and scratches in the same turn.)*
- **Live Breakdown & Quick-Calculator Inspection:**
  - Display live **Balls Pocketed**, each of the **5 Error Category Counts** (`Miss`, `Break`, `Kick`, `Safety`, `Position`), **Total Errors**, live **TPA**, rack-by-rack score, and scrollable inning-by-inning scoresheet log (`2 4 | P`, `7Mn`, `3Sx`, etc.).
- **TPA Match History & Trends:**
  - **Automatic & Early Save:** Automatically archive completed TPA matches locally (`Context.getFilesDir()/billiardtoolbox/`), and allow saving unfinished sessions early (marked as ended early vs completed).
  - **History, Lifetime TPA & Trends:** Retain the full local history of all standalone TPA sessions (both **Standalone Solo** and **Standalone 1v1**) alongside combined **APA 8-Ball + TPA** and **APA 9-Ball + TPA** matches newest-first by Session Date (all aggregated together into Career TPA by default and tagged cleanly by source so cumulative TPA sums all matches once without duplicates). Edit Session Date or notes on saved entries (so transcribed paper scoresheets preserve their actual match date), filter by **Player Name**, **Source / Discipline** (`All`, `Standalone Solo`, `Standalone 1v1`, `APA 8-Ball + TPA`, `APA 9-Ball + TPA`), **Table Size** (`All`, `7ft`, `8ft`, `9ft`), and **Date Range** (`All Time`, `Last 30/90 Days`, `This Year`, or custom range), view **Career / Cumulative TPA Across Filtered History** (`sum(Balls Pocketed) / (sum(Balls Pocketed) + sum(Errors))`), cumulative 5-error totals, and match-by-match TPA progression over time, use **Copy / Share Summary** to export a formatted match recap, delete entries only on confirmation, and export TPA history as flat 1-row-per-session **CSV** (with rack summary column) or full nested **JSON** via Android Storage Access Framework (SAF).
- **Practice Analytics & Equalizer Trends Dashboard:**
  - Aggregates full **Match History**, **TPA History**, and **Break Performance Logs** (filterable by **Player Name**, **Discipline**, **Table Size** `7ft` / `8ft` / `9ft`, and **Date Range**) into personal benchmarks:
    - **APA 8-Ball Metrics:** **Average Innings per Rack**, **Win %**, **Defensive Shots / Match**, **Break & Runs**, and **8OB** totals.
    - **APA 9-Ball Metrics:** **Points per Inning (PPI)**, **Win %**, **Average Margin / Match Points**, **Defensive Shots / Match**, **Break & Runs**, and **9OS** totals.
    - **Solo & Break Metrics:** **Ghost Run-Out %**, **Break Wet %**, **Center-Park %**, and **Break Scratch %**.
    - **TPA & Error Focus:** Cumulative **Career TPA** progression over time plus percentage share across the **5 Error Categories** (`Miss`, `Break`, `Kick`, `Safety`, `Position`) to highlight what to drill next.

### 2.5 APA-Based Rules & Foul Quick Reference
- **Offline Rulebook Content:**
  - Bundled locally inside the app, modeled on **APA 8-Ball** and **APA 9-Ball** rules (plus a quick **Accu-Stats TPA Notation & 5-Error Reference** per [AS-inst.pdf](AS-inst.pdf)):
    - **APA 8-Ball:** Open vs Closed table after the break, 8-on-the-Break, Early 8 / Scratch on 8 losses, legal hit & rail requirement, ball-in-hand fouls, timeouts (`2` for `SL 2–3`, `1` for `SL 4–7`).
    - **APA 9-Ball:** Lowest-numbered ball first, push-out (if applicable / APA note: APA 9-Ball has *no* push-out rule — clarify APA vs BCA/WPA distinction cleanly!), 9-on-the-Snap wins, spotting the 9-ball on a foul, ball-in-hand fouls, dead balls vs made balls, point targets (`SL 1–9`), timeouts (`2` for `SL 1–3`, `1` for `SL 4–9`).
    - **General / Scoring, Fouls & TPA:** Rack setup, double-hit / frozen ball rules, jump/masse cue rules, safety/defensive shot logging, coaching etiquette, and Accu-Stats `M/K/S/P/N/n/x/p/q` + 5-error definitions.
- **Navigation, Search & APA Race / `20-0` Charts:**
  - Filter by category (`All`, `APA 8-Ball`, `APA 9-Ball`, `Fouls & BIH`, `Scoring & Timeouts`, `TPA Reference`) and instant keyword search offline.
  - Open **APA Race & `20-0` Charts** displaying the full APA 8-Ball `SL 2–7 × SL 2–7` race matrix and APA 9-Ball `SL 1–9` targets & `20-0` loser ball-point split chart directly without dropdowns or extra lookup buttons.

### 2.6 General App Capabilities
- **Saved Player Profiles:** Create, edit, and delete local player profiles (`Name`, default 8-Ball `SL`, default 9-Ball `SL`, `isPrimaryUser`) for 1-tap setup and consistent spelling across history and Career TPA. Matches, TPA sessions, and Break Logs selected from a Saved Player Profile store its `profileId` alongside a fallback name snapshot so **renaming a profile always updates dynamically across past history and Career TPA** (while falling back cleanly to the saved name snapshot if the profile is deleted).
- **One-Tap Summary Share (`Copy / Share Summary`):** Copy or share a formatted plain-text recap of any **in-progress** or **finished** Match, Play-the-Ghost, or TPA session (directly from the live scoreboard or history detail views), including overall current/final scores vs targets, `StepUpMilestone` checkpoints, `TPA` / `B&R` / error totals when tracked, and a **rack-by-rack summary of the current score** (each completed rack's winner/points/special tag and running match score, plus any in-progress rack points so far).
- **Custom Session Dates Across All History Tools:** Match History, Drill Session History, Break Logs, and TPA Match History all default **Session Date** to Today (`LocalDate`) while allowing users to input or pick a custom date (at creation, save, or later edit in history) and sorting history newest-first by Session Date.
- **Help / About:** Displays app name (`Billiard ToolBox`), version + build number (`v<version>+<buildNumber>`), copyright & MIT license, GitHub repository link, open-source license notices, quick-help tips, and rotating diagnostic log viewer/share (`logs/billiardtoolbox.log`).
- **Settings:** Light / Dark / System theme toggle, **Default Startup Tab** (`Remember Last Used` by default, or fixed tab), Keep Screen On toggle during Match/Shot Clock, shot clock sound/vibration toggles (non-interrupting audio alerts), default shot-clock preset, **Auto-Reset Scorekeeper Shot Clock on Turn Change** toggle (on by default), optional **Unlimited Practice Shot-Clock Extensions** toggle (off by default = 1/rack), **Full Local Backup & Restore** (export a single timestamped `.json` archive bundle of all local stores — Match History, TPA History, Drills & Sessions, Break Logs, Player Profiles, and Settings — via SAF, and restore with schema validation either replacing existing data or merging by ID with **newer `updatedAt` timestamp wins**), and local clear-data controls.

## 3. Non-Functional Requirements & Platform Constraints
- **Platform:** Android only (`minSdk 26` / Android 8.0+, `compileSdk 36`, `targetSdk 34` / Android 14). Supports **both Portrait and Landscape** orientations cleanly across all tabs.
- **Language & UI Toolkit:** **Java 21** with **Android Views** + Material Components (`Theme.Material3.DayNight`).
- **Theme & Visual Design:** Single centralized `@color/accent` entry in `res/values/colors.xml` (default **Tournament Cloth Blue / `SteelBlue` `#4682B4`**) supporting **Light**, **Dark**, and **System** modes.
- **Billiard Ball Iconography:** Use crisp **billiard ball icons** (vector drawables & launcher icon) across the app UI — including the adaptive app launcher icon (**8-Ball + 9-Ball pair** over `SteelBlue` `#4682B4`), APA 8-Ball (`8` ball) & APA 9-Ball (`9` ball) discipline badges, color-coded numbered `1–9` billiard ball buttons in the 9-Ball rack tracker (`Unpocketed`, `Made P1`, `Made P2`, `Dead`), and billiard-ball tab/section icons across the navigation bar and tool views.
- **Persistence & Reliability:** Atomic JSON file writes (`*.tmp` + `.bak` backup) stored in local app-private storage (`Context.getFilesDir()/billiardtoolbox/`). Active match and timer state survive rotation and process death.
- **Privacy & Local-Only Guarantee:** Zero internet permission (`android.permission.INTERNET` omitted in v1), zero telemetry, zero ads, zero user accounts.
- **Usability:** Large, high-contrast touch targets for table-side Match Scorekeeping and Shot/Timeout Clock viewing.
- **CI/CD & Zero-Warning / Zero-Deprecation Gate:**
  - Single local verification entrypoint (`./ci.sh` / `./gradlew check`) mirrored by GitHub Actions (`.github/workflows/ci.yml`), running Spotless, Checkstyle (`maxWarnings = 0`), PMD, SpotBugs, ArchUnit boundary verification, JUnit 5, Robolectric SDK 34, Android Lint, `codespell`, and non-Java MIT copyright header checks.
  - **Build scripts & compiler:** Gradle Groovy build scripts must avoid deprecated DSL syntax (e.g., Gradle 10 assignment deprecations under `--warning-mode all`), and all modules must compile cleanly with zero `-Xlint:deprecation`, `-Xlint:unchecked`, PMD, SpotBugs, Checkstyle, or actionable Android Lint warnings (`warningsAsErrors = true`, intentionally exempting only `OldTargetApi` and `GradleDependency` where SDK/library versions are pinned to the repository's target Android SDK and monitored via `./update-deps.sh`).
