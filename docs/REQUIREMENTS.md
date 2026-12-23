<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Requirements

> Normative functional and non-functional specification for **Billiard ToolBox** (`com.gavel.billiardtoolbox`). Requirement IDs (`REQ-*`) map 1:1 to [TRACEABILITY_MATRIX.md](TRACEABILITY_MATRIX.md); live implementation and release status is tracked in [TODO.md](TODO.md) and [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md).

---

## 1. Overview & Goals
- **Problem Statement:** Players practicing solo or head-to-head need an easy, reliable way at the table to track individual practice matches under APA 8-Ball and 9-Ball rules and scoring (skill-level races, ball points, dead balls, innings, safeties, and timeouts), pace shots/timeouts, log practice drills, and verify rules/fouls without network access.
- **Purpose:** **Billiard ToolBox** — a personal, **Android-only** (`com.gavel.billiardtoolbox`) cue-sports practice utility written in **Java 21** with **Android Views**, built for **practice sessions** (including **individual 1v1 matches** scored with **APA 8-Ball and 9-Ball rules**), with 100% local on-device storage. This app is **not** intended for official league play or team match management.
- **Main Repository:** GitHub — [https://github.com/johngavel/BilliardToolBox](https://github.com/johngavel/BilliardToolBox) (`git@github.com:johngavel/BilliardToolBox.git`).
- **Goals:**
  - **Individual Practice Match Scorekeeping & Play the Ghost:** Score 1v1 head-to-head practice matches using **APA 8-Ball** (`SL 2–7` race matrix, racks, innings, defensive shots, timeouts, B&R / 8OB) and **APA 9-Ball** (`SL 1–9` point targets `14–75`, 1-pt balls `1–8` + 2-pt `9`-ball, dead-ball tracking with 10-point rack audit, innings, defensive shots, timeouts, B&R / 9OS, `20-0` to `12-8` breakdown, and optional winner SL step-up), plus **Solo Play-the-Ghost** run-out scoring (`6/8/9/10`-Ball).
  - **Shot Clock & Coaching Timeout Timer:** Track shot pace (`20s` / `30s` / `45s` / `60s`), `60s` APA coaching timeouts, audio/haptic cues, and elapsed match time.
  - **Practice Drills, Break Log & Geometry Lab:** Offer built-in/custom 8-Ball & 9-Ball drills, a **Break Performance Log** (wet break %, ball count, cue-ball park vs scratch), and an interactive **Diamond System & Bank/Kick / Cut-Angle Calculator**.
  - **Accu-Stats TPA & Practice Analytics Dashboard:** Track inning-by-inning balls pocketed and the five Accu-Stats error types per [AS-inst.pdf](AS-inst.pdf) to compute live and lifetime **TPA**, plus an **Equalizer Trends Dashboard** (Avg Innings/Rack, Points/Inning, Defenses/Match, Ghost Run-Out %, Break Wet / Center-Park / Scratch %, and 5-Error Breakdown).
  - **Instant Offline Rulebook:** Deliver a searchable, concise APA-based Rules & Foul Quick Reference usable without internet access.
  - **Clean Pure-Java Core:** Keep all APA scoring state machines, race/point tables, timer rules, drill statistics, rules catalog, and JSON storage in `:toolbox-core` (pure Java 21) separated from `:android-app` UI code.
  - **100% Local & Private:** Store all data strictly on the device with zero accounts, zero backend servers, and zero network dependencies.
- **Non-Goals (v1):**
  - League play, official league scorekeeping/submission, and full team match play (no team rosters, 5-match team lineups, team bonus/forfeit points, or team scorecards—individual 1v1 practice matches only).
  - Desktop (Linux/Windows), Web, or iOS clients (Android-only project).
  - Cloud sync or multi-device networking (all data stays 100% local).
  - Camera-based computer vision ball tracking or external hardware integrations.

---

## 2. Functional Requirements

### 2.1 Individual Practice Match Scorekeeper (APA 8-Ball & 9-Ball)
- **Scope:** Tracks **individual 1v1 practice matches** (head-to-head two-player scoring; no team play or multi-match team sheets) plus a **Solo Play-the-Ghost** run-out mode.

#### `REQ-2.1.1` Match Setup
- Select discipline: **APA 8-Ball**, **APA 9-Ball**, or **Play the Ghost** (`6-Ball`, `8-Ball`, `9-Ball`, or `10-Ball` Ghost solo mode).
- Select **Player 1** and **Player 2** from **Saved Player Profiles** (1-tap preset populating default 8-Ball/9-Ball `SL` and primary "Me" profile so names stay consistent across history and Career TPA) or enter names manually (`1–80` characters, single-line) with a quick **Swap P1 ↔ P2** control (hidden in Play-the-Ghost mode). Switching disciplines updates SL inputs automatically when a profile is selected, and selecting the same `profileId` for both players in a 1v1 match is rejected.
- Optionally tag **Table Size** (`7ft Bar Box`, `8ft`, `9ft Regulation`, default configurable in Settings; nullable for imported/unspecified records) so Matches, TPA, and Break stats can be compared by table size.
- Select each player's **Skill Level** (`SL 2–7` for 8-Ball; `SL 1–9` for 9-Ball), automatically computing official APA **race-to racks** (8-Ball) or **ball-point targets** (`14–75` for 9-Ball), with an inline **APA Race & `20-0` Charts** button inside Match Setup.
- **Lag for Break & Winner Breaks:** For **APA 8-Ball** and **APA 9-Ball** practice matches, the match normally starts by **lagging the ball** (both players lag toward the head rail; whoever gets closest to the rail wins the lag and shoots/breaks first in Rack 1). Support recording the lag winner either directly in Match Setup (`Player 1` / `Player 2`) or via an on-screen **Lag for First Break** prompt at the table before Rack 1 scoring begins (undoable via Undo). The lag winner becomes the **top-of-inning player** and the lag loser (`opponent(lagWinnerPlayer)`) becomes the **bottom-of-inning player** for the duration of the match, while **Winner Breaks** transfers the opening break of each subsequent rack to the previous rack's winner.

#### `REQ-2.1.2` APA 8-Ball Scoring
- Rack-by-rack scoreboard tracking games won vs each player's official APA `SL 2–7` race target.
- **Innings, Defenses & Timeouts:**
  - **Auto-Inning Rule:** Automatically increment **Innings** by `+1` whenever the **bottom-of-inning player (the lag loser)** ends a turn without winning the rack or match (including on subsequent racks after Winner Breaks transfers the break to the lag loser). Break & Runs and `8OB` wins add `0` innings. Provide manual `+1 / -1` adjustment controls (floored at `0`).
  - Track **Defensive Shots (Safeties)** per player and **Timeouts Used** per rack (`2` allowed for `SL <= 3`; `1` allowed for `SL >= 4`, resetting at the start of each new rack).
- **Special Rack Outcomes:** Clearly separate **Shooter Rack Wins** (`Standard Win`, `Break & Run (B&R)`, `8-on-the-Break (8OB)`) from **Shooter Rack Losses / Opponent Wins** (`Early 8-Ball`, `Scratch on 8-Ball`, `Wrong / Unmarked Pocket on 8`, `Scratch on 8-on-the-Break`), with explicit confirmation and attribution to the winning player.
- **Match Completion:** Once either player reaches their race-to rack target, lock further rack mutations (while still permitting **Undo** before archival) and display a completion banner with the final **Rack Score** (e.g., `4–2`; no league 3-point conversion needed for practice matches) and **Archive Match** action.

#### `REQ-2.1.3` APA 8-Ball + Combined Accu-Stats TPA
- Toggle **"Track Accu-Stats TPA"** during APA 8-Ball match setup (or use the standalone **TPA** tab separately). When combined:
  - Each player turn logs the Accu-Stats TPA frame (`Break Balls` made and legal `Run Balls` from the shooter's own group + 8-ball — excluding opponent balls unintentionally pocketed and any balls pocketed on a foul — plus end outcome `Won Rack` / `M` / `K` / `S` / `NONE`, optional foul `P` / `N`, and modifiers `n` / `x` / `q` / first-ball & mid-run `Kick-In`; `Push Out (p)` is hidden in APA modes).
  - **Scoreboard & Error Sync:** All 5 Accu-Stats error types (`REQ-2.4.1`) are evaluated against the shooter's target group / 8-ball. Logging a turn updates **both** the APA 8-Ball scoreboard (`S` Safety increments Defensive Shots; ending the bottom-of-inning player's non-winning turn increments Innings per `REQ-2.1.2`; `Won Rack` credits the shooter with the rack win and optional `B&R` / `8OB` tag) **and** live 3-decimal **TPA** + 5-error totals side by side.
  - **Shooter 8-Ball Loss Turns:** Recording an opponent rack win caused by a shooter foul (`Early 8`, `Scratch on 8`, `Wrong / Unmarked Pocket on 8`, or `Scratch on 8OB`) records the shooter's turn with `rackWon = false` and applicable `M` / `P` error markers while awarding the APA rack win to the **opponent** (never crediting `Won Rack` to the fouling shooter).
  - Archiving the match attaches the TPA breakdown and inning scoresheet to **Practice Match History** and links the result into **TPA History & Career TPA Trends** (`APA 8-Ball + TPA`) without double-counting Career TPA.

#### `REQ-2.1.4` APA 9-Ball Scoring & Skill-Level Step-Up
- Interactive rack ball tracker (`1–8` = **1 point** each; **9-ball** = **2 points**; **10 points** total per rack).
- **Dead Balls & 10-Point Audit:** Mark balls `1–8` pocketed on a foul as **Dead Balls** (`0` points); under official APA rules, the **9-ball always spots** on a foul (`UNPOCKETED`, `2` points still live — only balls `1–8` can become `Dead`).
  - For every **completed rack** (where the 9-ball is pocketed), enforce `Player 1 rack points + Player 2 rack points + dead ball points == 10`.
  - When a player hits their SL target **mid-rack** (before the 9-ball is pocketed), the match completes immediately and the deciding partial rack retains `P1 + P2 + dead + unplayed == 10` (preserving its points in Match Summary without marking unplayed balls dead).
- **`9-on-the-Snap (9OS)` & `Break & Run (B&R)`:** Support marking `9OS` and `B&R`. When the 9-ball is legally pocketed on the break (`9OS`) or early via combination/carom, the shooter scores `2` points for the 9-ball plus `1` point for each other object ball legally pocketed in that rack; all remaining unpocketed balls become **Dead Balls (`0` points — never credited to either player)** so completed rack points sum to `10`.
- **Innings, Defenses & Timeouts:** Follow the identical **Auto-Inning Rule** as `REQ-2.1.2` (auto-increment `+1` when the bottom-of-inning / lag-loser player ends a non-winning turn, plus manual `+1 / -1` floored at `0`), Defensive Shots per player, and Timeouts Used per rack (`2` for `SL <= 3`; `1` for `SL >= 4`, resetting on each new rack).
- **Match Victory & `20-0` Match Points:** Automatically detect victory when a player reaches their `SL` target (`14, 19, 25, 31, 38, 46, 55, 65, 75`) and display the official individual **`20-0` to `12-8` APA 9-Ball match-point split** looked up from the losing player's **final SL** and final ball points. Lock further rack/ball mutations while completed (still permitting **Undo**, **SL Step-Up & Continue**, or **Archive Match**). If a 2-point 9-ball pushes a player from `target - 1` to `target + 1`, retain the actual accumulated ball points so continuing via SL Step-Up preserves every pocketed point accurately.
- **Skill-Level Step-Up & Continue:** When a player reaches their current `SL` target in APA 9-Ball (and `SL < 9`), display a completion prompt offering **Increase Winner's Skill Level (+1 SL) & Continue** (e.g., `SL 4 (31)` → `SL 5 (38)`) or **Finish & Archive Match**. Choosing **Continue** records a `StepUpMilestone` checkpoint (winner, `fromSl -> toSl`, `fromTarget -> toTarget`, both scores, innings, timestamp), increments the winner's SL by `+1` and updates their target, advances `currentRackNumber` by `+1` if the winning point finalized the rack on the 9-ball (or keeps the in-progress rack intact if won mid-rack), and resumes play (reversible via Undo). On final completion, `20-0` match points are calculated using the **final stepped-up Skill Levels**; if saved early after a step-up before reaching the new target, the match archives as `endedEarly = true`, `completed = false`, `winnerPlayer = 0` while preserving all `StepUpMilestone` checkpoints. At `SL 9` (`75` pts), no further step-up is permitted.

#### `REQ-2.1.5` APA 9-Ball + Combined Accu-Stats TPA
- Toggle **"Track Accu-Stats TPA"** during APA 9-Ball match setup (or use the standalone **TPA** tab separately). When combined:
  - Total legal balls pocketed by the active shooter during the current turn are **auto-filled directly from the shooter's `1–9` rack ball taps since turn start** (excluding opponent, dead, and spotted balls on a foul, with `turnStartRackState` persisted atomically in `ActiveMatchState` across Undo, rotation, and process death).
  - On the **opening (break) turn of a rack**, the user may specify how many of those pocketed balls were **Break Balls** (`0..turnBalls`, exempt from `5b` Position Error) and **Run Balls** auto-computes as `turnBalls - breakBalls`; on non-break turns, `Break Balls = 0` and `Run Balls = turnBalls`.
  - Ending a turn selects the end category (`Won Rack` / `M` / `K` / `S` / `NONE`), optional foul (`NONE` / `P` / `N`), and modifiers (`n` / `x` / `q` / first-ball & mid-run `Kick-In`; `Push Out (p)` hidden in APA mode). Tapping ball `9` to win a rack captures the turn's balls into a `Won Rack` TPA turn attributed to that finished rack before advancing to the next rack.
  - Updates **both** the APA 9-Ball scoreboard (`S` Safety increments Defensive Shots, bottom-of-inning non-winning turn increments Innings, pocketed/9OS balls update APA points and SL target checks) **and** live 3-decimal **TPA** + 5-error totals side by side, linking into **TPA History** (`APA 9-Ball + TPA`) on archival without double-counting Career TPA.

#### `REQ-2.1.6` Play-the-Ghost Scoring (Solo Run-Out Mode)
- Configure ghost game format (**6-Ball**, **8-Ball**, **9-Ball**, or **10-Ball Ghost**), race-to target (`>= 1`, e.g., `5`, `7`, `9`), optional **Saved Player Profile** or manual Player Name (`1–80` chars), optional **Table Size** (`7ft` / `8ft` / `9ft`), and user-editable **Session Date**.
- After each break (standard Ghost rules give ball-in-hand after a legal break):
  - **Break Scratch:** Instant rack win for **The Ghost** (`+1 Ghost`, increments Break Scratch count — stored distinctly and never mislabeled as Defenses).
  - **Snap (Money Ball on Break):** Cleanly pocketing the format's money ball (`6`, `8`, `9`, or `10`) on the break without scratching scores an instant rack win for **Player** (`+1 Player`, increments `Snap` count).
  - **Player Run-Out:** `+1 Player`, with an optional **Break & Run (`B&R`)** flag for clean run-outs achieved without taking Ghost ball-in-hand.
  - **Ghost Win:** `+1 Ghost` when the player misses or fouls during the run-out.
  - All rack outcomes support **Undo**.
- Displays live **Run-Out %** (`(Player Racks Won / Total Racks Played) × 100`, counting both Snaps and Run-Outs as player wins), **Break & Run** count, **Snap** count, and **Break Scratch** count. Reaching the race target locks further rack scoring, shows a completion banner, and archives (or allows early save) to **Practice Match History** (`PLAY_THE_GHOST`).

#### `REQ-2.1.7` Live Match Controls & Practice Match History
- **Live Controls:** Large touch targets (`≥ 48dp`) for rack/ball taps, `+1 / -1 Inning`, `+Safety`, `Use Timeout` (optionally launching the `60s` timeout timer), and **Undo Last Action** (session undo stack up to `50` actions).
- **Screen Wake Lock option:** Keep display awake (`FLAG_KEEP_SCREEN_ON`) when enabled in Settings while using the app at the table for live matches or timers.
- **Crash & Rotation Safety:** Persist active in-progress match state (including undo stack and 9-Ball `turnStartRackState`) atomically after every scoring action so switching apps, rotating the screen, or process death never loses state.
- **History Retention & Archival:** Retain full local **Match History** (`Context.getFilesDir()/billiardtoolbox/`) with zero truncation of older games. Completed matches transition to a **Completed (Pending Archive)** banner state allowing final **Undo**, **9-Ball SL Step-Up**, or **Save & Archive** (preventing accidental duplicate records); unfinished matches may be saved early (explicitly marked `endedEarly = true`, `completed = false`).
- **Recorded Details:** User-editable **Session Date** (defaults to today; editable at setup, archive, or later in history), UTC timestamps, optional **Table Size** (`7ft` / `8ft` / `9ft`), discipline (`APA 8-Ball`, `APA 9-Ball`, or `Play the Ghost`), Player 1 & 2 profile IDs/names and Skill Levels (`SL`), final score vs target, APA 9-Ball `20-0` point split and `StepUpMilestone` checkpoints, total innings, defensive shots, Break & Runs, `8OB`/`9OS`/Snap counts, Ghost break scratches, elapsed match duration, linked TPA stats (when enabled), and optional session notes (`≤ 500` characters).
- **Browse, Filter, Review & Delete:** Browse saved games newest-first by Session Date, edit Session Date or notes (syncing linked TPA records bidirectionally), filter by **Discipline** (`All`, `APA 8-Ball`, `APA 9-Ball`, `Play the Ghost`), **Table Size** (`All`, `7ft`, `8ft`, `9ft`), **Player Name**, and **Date Range**, view **summary stats across filtered games** plus a **Copy / Share Summary** button, and delete entries **only on explicit user confirmation** (also removing any linked TPA record).
- **Local Export:** Export Match History as flat 1-row-per-match **CSV** (including formatted **Rack Summary** and **Step-Up Milestone Summary** columns) or full nested **JSON** via Android Storage Access Framework (SAF).

---

### 2.2 Shot Clock, Timeout & Match Timer

#### `REQ-2.2.1` Per-Shot, Coaching Timeout & Elapsed Match Timers
- Shot clock presets aligned with practice and tournament pacing (**20s**, **30s**, **45s**, **60s**) plus custom duration (`10–180s`).
- Dedicated **`60s` Coaching Timeout** mode/button (matching APA 1-minute coaching timeouts: `2`/rack for `SL <= 3`, `1`/rack for `SL >= 4`).
- Large high-contrast countdown readout visible at arm's length on a table rail, plus an overall **Elapsed Match Timer** (visible on the Shot Clock tab and compact Scorekeeper bar) that continues ticking smoothly while active, resets cleanly when starting/archiving/discarding a match, and includes a manual **Reset Match Timer** control on the Shot Clock tab.

#### `REQ-2.2.2` Warnings, Extensions & Turn/Rack Auto-Reset
- Visual color transition + optional transient audio cue (mixing cleanly without pausing background music) and vibration at **10 seconds** (amber `WARNING`) and **5 seconds** (red `CRITICAL`) remaining, plus expiration alert (`0s` `EXPIRED`).
- **Extension Button:** Grants extra seconds (configurable in Settings `5–180s`, default **`+25s`**); disabled during `60s` Coaching Timeout and enforces **1 extension per player per rack** by default (resetting each rack via **New Rack** or rack win), with a Settings toggle to allow **unlimited practice extensions**. Tapping `+Extension` when unavailable displays clear user feedback.
- Controls for **Start / Pause**, **Reset Shot**, **Next Turn / Swap Player**, **60s Timeout**, **+Extension**, **New Rack (Reset Extensions)**, and **Reset Match Timer**. When **Auto-Reset on Turn Change** is enabled (`true` by default), advancing a turn resets the shot clock back to the configured shot duration in a **paused/ready** state across both Scorekeeper and Shot Clock views.

---

### 2.3 Practice Drills, Break Performance Log & Geometry Lab

#### `REQ-2.3.1` Practice Drills & Session Stats
- **Built-In Drill Library & Custom Drills:** Seeded default drills targeting 8-Ball & 9-Ball fundamentals (*Straight-In Stop Shot*, *Center-Ball Follow & Draw*, *3-Ball Run-Out*, *6-Ball Ghost*, *9-Ball Ghost*, *Safety & Speed Control*). Create, edit, and delete custom drills (`Name` `≤ 120` chars, `Skill Focus`, `Target Attempts >= 1`, `Instructions`); built-in drills cannot be modified or deleted, and custom drill/session deletion requires explicit confirmation.
- **Logging Practice Sessions:** Interactive live counter with **`+ Hit`**, **`+ Miss`**, and **`Reset`** controls plus **`High Run`** (auto-tracking consecutive `+ Hit` streaks and editable for manual count entry, enforcing `attemptCount >= 1`, `0 <= successCount <= attemptCount`, `0 <= highRun <= successCount`), user-editable **Session Date** (defaults to today; editable at creation or later in history), and short `Notes` (`≤ 500` characters).
- **Drill Analytics, Full History & Export:** Display total sessions, attempts, overall success percentage, best high run, and recent hit-rate trend per drill; allow browsing/editing/deleting the full drill session history (not truncated to 10 entries), and export drill sessions as **CSV** or **JSON** via SAF.

#### `REQ-2.3.2` Break Performance Log
- Log standalone or match-linked (`linkedMatchId`) rack-by-rack break entries recording optional **Saved Player Profile** / Player Name (`1–80` chars, dynamically renamed via `profileId`), **Discipline** (`APA 8-Ball`, `APA 9-Ball`, or `Play the Ghost`), optional **Table Size** (`7ft` / `8ft` / `9ft`), **Balls Made Count** (`>= 0`), **Instant Money-Ball Win** (`8OB` / `9OS` / `Snap`), **Cue-Ball Control** (`Center Park`, `Drift`, `Scratch`), user-editable **Session Date** (editable at creation or later in history), and notes (`≤ 500` chars).
- **Normative Break Metrics:** Define a **Wet Break** as `ballsMade > 0 && cueBallControl != SCRATCH` (a scratch on the break is a foul, not a wet break). Compute **Wet Break %**, **Average Balls Made**, **Center-Park %**, and **Break Scratch %** across full saved break history. Support confirmation-guarded deletion and **CSV** / **JSON** export via SAF.

#### `REQ-2.3.3` Diamond System & Cut-Angle / Bank Calculator
- Interactive calculator with **tap-to-pick / slider table-diamond controls** and a **visual Cut-Angle / Ghost-Ball / Tangent-Line diagram**, implementing normative pure-Java formulas:
  - **Corner-5 (`0–80`):** $\text{FirstRailAim} = \text{clamp}(\text{CueNumber} - \text{ArrivalTrack},\; 0,\; 80)$.
  - **Plus-2 (`0–8` diamonds):** $\text{FirstRailAim} = \text{clamp}\!\left(\frac{\text{CueDiamond} + \text{TargetDiamond}}{2} + 1.0,\; 0,\; 8\right)$ with labeled cue/target diamond rail visualization.
  - **Mirror / Double-the-Distance:** $\text{AimOffset} = \text{SpanDiamonds} \times \frac{\text{CueToRail}}{\text{CueToRail} + \text{ObjectToRail}}$ (with explicit user inputs for cue-to-rail distance, object-to-rail distance, and along-rail diamond span; `0` when denominator `<= 0`).
  - **Cut-Angle / Ghost-Ball / Tangent-Line (`0°–90°`):** Visual ball-overlap **Hit Fraction** $= (1 - \sin(\theta)) \times 100\%$ (`0°` = `100%` full ball, `14.5°` = `75%` 3/4 ball, `30°` = `50%` 1/2 ball, `48.6°` = `25%` 1/4 ball, `90°` = `0%`), **`90°` stun tangent line**, and **`30°` natural roll separation reference** ($\min(\theta, 30^\circ)$).

---

### 2.4 Accu-Stats TPA Match Tracker & Practice Analytics (`AS-inst.pdf`)

#### `REQ-2.4.1` Accu-Stats TPA Formula, Notation & 5-Error Calculation Engine
- **Reference Formula ([AS-inst.pdf](AS-inst.pdf)):**
  $$\text{TPA} = \frac{\text{Balls Pocketed}}{\text{Balls Pocketed} + \text{Errors}}$$
  formatted to three decimal places (e.g., `.776`, `1.000`; returns `.000` when `Balls Pocketed + Errors == 0`), evaluated deterministically from scratch across the full ordered inning list so Undo and edits never drift.
- **Inning / Turn Notation (`AS-inst.pdf`):**
  - Record per-turn **Break Balls Pocketed** (`top-left` break count), **Legal Run Balls Credited**, and **Rack Won** marker (including 3-foul / concession rack wins with `0` run balls in Standalone TPA). Balls pocketed on a break scratch (`AS-inst.pdf` Inning 3) or any foul shot (`AS-inst.pdf` Inning 4) are **excluded** from `Balls Pocketed`.
  - Allow combining any main end-of-turn category (**Won Rack**, **`M` Miss**, **`K` Kick** [rail-first, massé, or jump when unable to see target], **`S` Safety**, or **`NONE`** [break/mid-run scratch]) **together with** an optional foul (**`NONE`**, **`P` Pocket Foul / Cue Ball Off Table**, or **`N` No Hit Foul**) in a single turn entry so frames such as `K + N`, `M + P`, `S + P`, `K + P`, and intentional fouls (`AS-inst.pdf` Inning 11) are all representable.
  - Support required `AS-inst.pdf` modifiers: **`n` (No Reason)** — miss easier than a spot shot (`M^n`), **`x` (Preplanned Safety)** (`S^x`), **`p` (Push Out)** (`S^p` in **Standalone TPA** only, hidden in APA combined modes; declined push-out is logged as a standard safety `S`), **`q` (Miscue)** (`M^q`), and **Kick-In** tracking (**first-ball circled kick-in** vs mid-run kick-in).
- **Automated 5-Error Calculation Engine (verified against `AS-inst.pdf` `.776` / `.563` sample match):**
  - **1. Miss Error:** `1` error for a standard miss (`M`) or miscue (`M^q`); **`2` errors** when marked easier than a spot shot (`M^n`).
  - **2. Break Error:** `1` error when breaking and scratching or jumping the cue ball off the table (`Break + P` with `NONE` main category and `0` run balls); break balls made on that scratch are not credited.
  - **3. Kick Error:** `1` error when forced to kick/massé/jump (`K`) and failing to make a legal hit (`N`) (`K + N`).
  - **4. Safety Error:** In 2-player matches, `1` error when a player plays a standard safety (`S`, **exempt when `Push Out` `S^p` is marked**) and on the opponent's immediate next turn **within the same rack** the opponent legally pockets a credited ball OR misses a shot easier than a spot shot (`M^n`) — **exempt** if the opponent immediately kicks the first ball in without scratching. In **1-Player Solo TPA**, the user marks the safety directly as **Successful (`0` errors)** or **Unsuccessful (`1` Safety Error)**.
  - **5. Position Error:**
    - **5a:** `1` error when scratching (`P`), excluding kicks (`K`) and break scratches.
    - **5b:** `1` error when pocketing at least one credited non-break ball and failing to win the rack — **exempt** when `n` (easier than spot shot) or `x` (preplanned safety) applies, OR when the player's **only** credited non-break ball of the turn was a first-shot circled kick-in (`runBallsCredited == 1` with `kickInFirstBall`; if additional non-break balls are pocketed after the kick-in, `runBallsCredited >= 2`, `5b` still applies per `AS-inst.pdf` Inning 20). Miscue (`q`) does **not** exempt `5b`.
    - **Stacking (`5a` + `5b`):** `5a` and `5b` stack (`2` Position Errors) when a player pockets non-break balls, fails to win without exemption, ends with a main category (`M` or `S`), and scratches (`P`) in the same turn (`AS-inst.pdf` Inning 14). Scratching while pocketing a ball with no main end category (`NONE + P`, `AS-inst.pdf` Inning 4) counts as **`1`** Position Error (`5a` only).

#### `REQ-2.4.2` Standalone TPA Scorer & Unified TPA History
- **Session Setup & Modes:** Remains available as a standalone tool in the **TPA** tab alongside Combined APA 8-Ball / 9-Ball + TPA modes. Supports **1-Player Solo Practice** and **2-Player Head-to-Head** TPA sessions with optional discipline label (`8-Ball` / `9-Ball` / `General`), optional **Table Size** (`7ft` / `8ft` / `9ft`), **Saved Player Profiles** quick-pick or manual names (`1–80` chars), user-editable **Session Date** (defaults to today), optional **Starting Breaker** (`Player 1` / `Player 2` in 2P mode), optional **Race-to Target** (empty = open-ended), and match notes (`≤ 500` chars).
- **Inning Tracking, Undo & Live Display:** Track inning-by-inning frames (advancing inning number on second-shooter non-winning turn ends AND on rack wins per `AS-inst.pdf`) with **Undo Last Turn** (up to `50` entries) and atomic active-session persistence across rotation and process death. Display live **Balls Pocketed**, all **5 Error Category Counts** (`Miss`, `Break`, `Kick`, `Safety`, `Position`), **Total Errors**, live 3-decimal **TPA**, rack-by-rack score, and the **full scrollable inning-by-inning scoresheet log** (`[2] 4 | P`, `7Mn`, `3Sx`, etc., without truncating older turns).
- **Archival & Unified History:**
  - Open-ended standalone TPA sessions are explicitly archived by the user as **Completed** or **Ended Early**; standalone sessions with a race target prompt to archive (or Undo) upon reaching target. Linked APA 8/9-Ball + TPA sessions archive automatically into TPA History when the parent match is archived.
  - Retain full local history of all standalone (`Standalone Solo`, `Standalone 1v1`) and linked (`APA 8-Ball + TPA`, `APA 9-Ball + TPA`) TPA sessions newest-first by Session Date without duplicates.
  - Support editing `Session Date` / notes (syncing bidirectionally with parent `MatchRecord` when linked), filtering by **Player Name**, **Source / Discipline**, **Table Size** (`All`, `7ft`, `8ft`, `9ft`), and **Date Range** (`All Time`, `Last 30/90 Days`, `This Year`, or custom range), viewing **Career / Cumulative TPA Across Filtered History** (`sum(Balls) / (sum(Balls) + sum(Errors))`) plus cumulative 5-error totals and chronological progression, **Copy / Share Summary**, confirmation-guarded deletion (cleaning/detaching linked match state cleanly), and **CSV** (with formatted **Rack Summary** column) / **JSON** SAF export.

#### `REQ-2.4.3` Practice Analytics & Equalizer Trends Dashboard
- Aggregates full **Match History**, **TPA History**, and **Break Performance Logs** filterable by **Player Name**, **Discipline** (`All`, `APA 8-Ball`, `APA 9-Ball`, `Play the Ghost`, `Standalone TPA`), **Table Size** (`All`, `7ft`, `8ft`, `9ft`), and **Date Range** (`All Time`, `Last 30/90 Days`, `This Year`, or custom From/To with clearable labels).
- **Default Player Attribution:** When `Player Name` filter is blank (`All`), attribute each 2-player match/TPA session to the **Primary ("Me") Player Profile** if that profile participated (even as Player 2); otherwise default to Player 1.
- **Reported Personal Benchmarks:**
  - **APA 8-Ball Metrics:** **Average Innings per Rack**, **Win %** (over completed matches only, excluding `endedEarly`), **Defensive Shots / Match**, **Break & Runs**, and **8OB** totals.
  - **APA 9-Ball Metrics:** **Points per Inning (PPI)**, **Win %** (completed matches only), **Average `20-0` Match Points** (completed matches only), **Defensive Shots / Match**, **Break & Runs**, and **9OS** totals.
  - **Solo & Break Metrics:** **Ghost Run-Out %**, **Break Wet %**, **Center-Park %**, and **Break Scratch %**.
  - **TPA & Error Focus:** Cumulative **Career TPA** progression over time plus percentage share across the **5 Error Categories** (`Miss`, `Break`, `Kick`, `Safety`, `Position`).

---

### 2.5 APA-Based Rules & Foul Quick Reference

#### `REQ-2.5.1` Offline Rulebook, Search & Direct APA Race / `20-0` Charts
- **Offline Rulebook Content:** Bundled locally inside the app, modeled on **APA 8-Ball** and **APA 9-Ball** rules plus an **Accu-Stats TPA Notation & 5-Error Reference** per [AS-inst.pdf](AS-inst.pdf):
  - **APA 8-Ball:** Open vs Closed table after break, 8-on-the-Break & Scratch on 8OB, Early 8 / Scratch on 8 / Wrong-Pocket 8 losses, legal hit & rail requirement, ball-in-hand fouls (and behind-the-head-string break scratch rule), timeouts (`2` for `SL 2–3`, `1` for `SL 4–7`).
  - **APA 9-Ball:** Lowest-numbered ball first, explicit APA vs BCA/WPA distinction (**APA 9-Ball has NO push-out rule and NO 3-foul loss rule**), 9-on-the-Snap wins, spotting the 9-ball on a foul, ball-in-hand fouls, dead balls (`0` pts) vs made balls, point targets (`SL 1–9`), timeouts (`2` for `SL 1–3`, `1` for `SL 4–9`).
  - **General / Scoring, Fouls & TPA:** Rack setup (8-ball & 9-ball), Lagging for Break, double-hit / frozen-ball rail rules, jump/massé cue rules (APA requires full playing cue; no separate jump cues), safety/defensive shot logging, coaching etiquette, and complete Accu-Stats `M/K/S/P/N/n/x/p/q` + Kick-In + 5-error definitions.
- **Navigation, Search & Charts:**
  - Filter by category (`All`, `APA 8-Ball`, `APA 9-Ball`, `Fouls & BIH`, `Scoring & Timeouts`, `TPA Reference`) with visible active-chip state and instant offline keyword search, displaying expandable/collapsible rule cards.
  - Open **APA Race & `20-0` Charts** displaying the full official APA 8-Ball `SL 2–7 × SL 2–7` race matrix and APA 9-Ball `SL 1–9` targets & `20-0` through `12-8` loser ball-point split chart directly without dropdowns or extra lookup buttons.

---

### 2.6 General App Capabilities

#### `REQ-2.6.1` Saved Player Profiles & Dynamic Rename
- Create, edit, and delete (with confirmation) local player profiles (`Name` `1–80` chars single-line with case-insensitive uniqueness, default 8-Ball `SL 2–7`, default 9-Ball `SL 1–9`, `isPrimaryUser` with at most one primary profile active at a time).
- Matches, TPA sessions, and Break Logs selected from a Saved Player Profile store its `profileId` alongside a fallback name snapshot so **renaming a profile always updates dynamically across past Match History, TPA History, Break Logs, and Career TPA** (while falling back cleanly to the saved name snapshot if the profile is deleted). Manually editing the player name field in Setup away from the selected profile unlinks `profileId`.

#### `REQ-2.6.2` One-Tap Summary Share & Custom Session Dates
- **Copy / Share Summary:** Copy or share a formatted plain-text recap of any **in-progress** or **finished** Match, Play-the-Ghost, or TPA session (from live scoreboards or history details), including overall current/final scores vs targets, **Lag Winner** (when applicable), APA 9-Ball `20-0` split & `StepUpMilestone` checkpoints, **Ghost Run-Out % / B&R / Snap / Break Scratches**, `TPA` / `B&R` / 5-error totals when tracked, and a **rack-by-rack summary of the current score** (each completed rack's winner/points/special tag and running match score, plus any active or match-ending partial 9-Ball rack points).
- **Custom Session Dates Across All History Tools:** Match History, Drill Session History, Break Logs, and TPA Match History all default **Session Date** to Today (`LocalDate`) while allowing users to pick or edit a custom date at creation, archive, or later in history, sorting all histories newest-first by Session Date.

#### `REQ-2.6.3` Settings, Full Local Backup & Restore, and Help / About
- **Settings:**
  - Light / Dark / System theme toggle, **Default Startup Tab** (`Remember Last Used` by default, or fixed tab), **Default Table Size** (`7ft` / `8ft` / `9ft`), **Keep Screen On** toggle, shot clock **Default Duration** (`10–180s`, default `30s`), **Extension Duration** (`5–180s`, default `25s`), **Sound / Vibration** alert toggles (non-interrupting audio mixing), **Auto-Reset Shot Clock on Turn Change** toggle (`true` by default), **Unlimited Practice Shot-Clock Extensions** toggle (`false` by default = `1`/player/rack), **Saved Player Profiles** manager, and confirmation-guarded **Clear All Local Data** control (clearing all user stores cleanly while re-seeding built-in drills).
  - **Full Local Backup & Restore (SAF):** Export a single timestamped `.json` archive bundle (`billiardtoolbox-backup-YYYYMMDD-HHMMSS.json`) containing all local stores (Match History, TPA History, Break Logs, Drills & Sessions, Player Profiles, Settings — excluding active in-progress sessions) via SAF. Dismiss Settings cleanly before running Restore so stale preferences never overwrite restored settings. Validate schema version (`schemaVersion > supported` rejected with `SchemaVersionException`; malformed/incomplete JSON rejected cleanly without mutating existing stores) and support:
    - **Replace All:** Clears active in-progress match/TPA sessions and atomically replaces all local stores with the archive contents.
    - **Merge by ID (`newer updatedAt wins`):** Preserves active in-progress sessions, merges each store by record `id` keeping the strictly newer `updatedAt`, resolves duplicate case-insensitive profile names across distinct UUIDs cleanly, and enforces the single-`isPrimaryUser` invariant (keeping the most recently updated primary).
- **Help / About:** Displays app name (`Billiard ToolBox`), version + build number (`v<version>+<buildNumber>`), copyright & MIT license, GitHub repository link, open-source license notices, quick-help tips, and rotating diagnostic log viewer (`logs/billiardtoolbox.log`, max `1 MB × 3 files`, recording operational diagnostics without unnecessary sensitive notes) with **Copy** and **Share** actions.

---

## 3. Non-Functional Requirements & Platform Constraints

### `REQ-3.1` Platform, Visual Design, Persistence, Privacy, Usability & Scalability
- **Platform:** Android only (`minSdk 26` / Android 8.0+, `compileSdk 36`, `targetSdk 34` / Android 14 for local/GitHub v1 releases; bump `targetSdk` to Google Play's active annual API level prior to Play Store submission per [PLAY_STORE_RELEASE.md](PLAY_STORE_RELEASE.md)). Supports **both Portrait and Landscape** orientations cleanly across all tabs.
- **Language & UI Toolkit:** **Java 21** with **Android Views** + Material Components (`Theme.Material3.DayNight`). Human-readable labels must be displayed in all Spinners and dropdowns (never raw Java enum constant names).
- **Theme & Visual Design:** Single centralized `@color/accent` entry in `res/values/colors.xml` (default **Tournament Cloth Blue / `SteelBlue` `#4682B4`**, inherited by `values-night` and referenced by vector drawables rather than duplicated hex literals) supporting **Light**, **Dark**, and **System** modes.
- **Billiard Ball Iconography:** Crisp **billiard ball icons** (vector drawables & launcher icon) across the app UI — adaptive app launcher icon (**8-Ball + 9-Ball pair** over `@color/accent`), APA 8-Ball (`8` ball) & APA 9-Ball (`9` ball) discipline badges, color-coded numbered `1–9` billiard ball buttons in the 9-Ball rack tracker (`Unpocketed`, `Made P1`, `Made P2`, `Dead`), and billiard-ball tab/section icons across the navigation bar and tool views.
- **Persistence, Lifecycle & Recovery:** Atomic UTF-8 JSON writes (`*.tmp` + `.bak` recovery, falling back to `.bak` on corrupt syntax, malformed timestamps, or validation failures while still rejecting future `schemaVersion` files) inside app-private storage (`Context.getFilesDir()/billiardtoolbox/`). Active match, active TPA session, SAF export payloads, and shot/match timer state survive screen rotation and process death cleanly (persisting timer state/timestamps so elapsed and remaining time restore accurately).
- **Privacy & Local-Only Guarantee:** Zero internet permission (`android.permission.INTERNET` omitted in v1), zero telemetry, zero ads, zero user accounts.
- **Usability & Accessibility:** Primary table-side scoring and timer buttons meet minimum `48dp × 48dp` touch targets; Light and Dark themes maintain WCAG AA contrast (`≥ 4.5:1` for body text, `≥ 3:1` for large scores/timers); interactive icons and rack balls provide TalkBack `contentDescription` labels; text scales cleanly with system `sp` settings.
- **Performance & Scalability:** Full unlimited local history retention must remain responsive across hundreds to thousands of saved records, keeping heavy SAF export/restore file I/O safe and non-destructive.

### `REQ-3.2` CI/CD & Zero-Warning / Zero-Deprecation Gate
- Single local verification entrypoint (`./ci.sh` / `./gradlew check`) mirrored by GitHub Actions (`.github/workflows/ci.yml`), running:
  - **Repo-wide:** `codespell`, non-Java MIT copyright header checks, and Spotless (`Google Java Format` + MIT headers).
  - **`:toolbox-core`:** Checkstyle (`maxWarnings = 0`), PMD, SpotBugs, ArchUnit (`ModuleBoundaryTest`), **JUnit 6** (Jupiter) unit tests, and zero `-Xlint:deprecation` / `-Xlint:unchecked` compiler warnings.
  - **`:android-app`:** Checkstyle (`maxWarnings = 0`, Javadoc optional via `suppressions.xml`), PMD, SpotBugs, Android Lint (`warningsAsErrors = true`, exempting only `OldTargetApi` and `GradleDependency` monitored via `./update-deps.sh`), **Robolectric (SDK 34, JUnit 4)** UI/storage tests, and zero `-Xlint:deprecation` / `-Xlint:unchecked` compiler warnings.
- **Build Scripts:** Gradle Groovy build scripts must avoid deprecated DSL syntax (zero Gradle 10 assignment deprecations under `--warning-mode all`).
