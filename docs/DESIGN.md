<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Architecture & Design

> Authoritative software architecture and technical design for **Billiard ToolBox** (`com.gavel.billiardtoolbox`), satisfying `REQ-2.1.1` through `REQ-3.2` in [REQUIREMENTS.md](REQUIREMENTS.md) and traced in [TRACEABILITY_MATRIX.md](TRACEABILITY_MATRIX.md). Live phase progress is tracked in [TODO.md](TODO.md) and [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md).

---

## 1. System Architecture (`REQ-3.1`, `REQ-3.2`)

### 1.1 Architecture Overview
Billiard ToolBox follows an **offline-first, layered two-module Java 21 Android architecture** with zero network permissions, zero accounts, and strict separation between domain rules and Android UI code:

- **Android Presentation & Platform Layer (`android-app`):** Renders the Portrait/Landscape Material 3 DayNight UI (`@color/accent` `SteelBlue` `#4682B4`, adaptive **8-Ball + 9-Ball pair** launcher icon, color-coded `1–9` rack balls) across 5 bottom-navigation tabs (**Scorekeeper**, **Shot Clock**, **TPA & Analytics**, **Drills & Lab**, **Rules**) plus **Settings** and **Help / About**. `MainActivity` owns tab routing, `FLAG_KEEP_SCREEN_ON` wake-lock management, and SAF file pickers (with `MainActivitySafHelper` staging export payloads asynchronously in `cacheDir/pending-export.tmp`, keyed by an atomic `BilliardToolBoxApp.PendingExport` token, and saving only the filename key in `SavedInstanceState` to avoid `TransactionTooLargeException`). `TimerController` drives main-thread countdown ticks, non-interrupting audio/haptic cues, and atomic timer persistence. `BilliardToolBoxApp` wires `LocalRepository`, `AndroidPaths`, `DiagnosticLogManager`, and all pure-Java services.
- **Shared Pure-Java Domain & Storage Core (`toolbox-core`):** Pure Java 21 library with zero `android.*`, `androidx.*`, Swing, or UI dependencies (enforced by ArchUnit). Owns all APA 8-Ball/9-Ball and Play-the-Ghost state machines (`MatchScoringService`, `ApaEightBallEngine`, `ApaNineBallEngine`, `GhostMatchEngine`), Accu-Stats 5-error TPA math and session management (`TpaCalculatorEngine`, `TpaSessionService`), Saved Player Profiles (`PlayerProfileService`), analytics aggregation (`PracticeAnalyticsService`), `ShotClockStateMachine`, `BreakLogService`, `DrillStatsService`, `GeometryCalculatorService`, `RulesCatalog`, `StatsExporter`, `MatchSummaryFormatter`, `BackupRestoreService`, and atomic JSON persistence (`LocalRepository`, `JsonStore`, `SeedData`).
- **100% Local Persistence & User Exports:** All state (`active-match`, `match-history`, `tpa-active`, `tpa-history`, `timer-state`, `break-logs`, `drills`, `drill-sessions`, `players`, `app-settings`) writes atomically (`*.tmp` + `.bak`) to `Context.getFilesDir()/billiardtoolbox/` with `SchemaEnvelope` (`schemaVersion = 1`) and unlimited full-history retention.

### 1.2 System Architecture Diagram

```mermaid
flowchart TB
    subgraph AndroidUI["Android Application (android-app — Java 21 + Views + Material 3)"]
        Nav["MainActivity (5 Tabs, FLAG_KEEP_SCREEN_ON, Toolbar, SAF Launchers)"]
        UI["Modular View Controllers & Dialogs (Scorekeeper, Clock, TPA, Drills, Rules, Settings, About)"]
        Timer["TimerController (Main-Thread Ticks, Non-Interrupting Audio, Haptics)"]
        App["BilliardToolBoxApp, AndroidPaths & DiagnosticLogManager"]
        SAF["Android SAF Document Pickers & Text Share"]
    end

    subgraph Core["Pure-Java Domain & Persistence Core (toolbox-core — Zero Android Imports)"]
        Scoring["MatchScoringService (APA 8-Ball, APA 9-Ball, Play-the-Ghost)"]
        TPA["TpaSessionService, TpaCalculatorEngine & PracticeAnalyticsService"]
        ClockSM["ShotClockStateMachine"]
        Practice["DrillStatsService, BreakLogService, GeometryCalculatorService, RulesCatalog"]
        Profiles["PlayerProfileService"]
        Format["StatsExporter, MatchSummaryFormatter, BackupRestoreService"]
        Repo["LocalRepository & JsonStore (Atomic .tmp/.bak + SeedData)"]
    end

    Disk[("Device Private Storage (Context.getFilesDir()/billiardtoolbox/*.json & logs/)")]
    External[("User-Chosen SAF Exports (CSV / JSON / Timestamped Backup .json)")]

    Nav --> UI
    Nav --> App
    Nav --> SAF
    UI --> Scoring
    UI --> TPA
    UI --> Practice
    UI --> Profiles
    UI --> Format
    UI --> Timer
    Timer --> ClockSM
    Timer --> Repo
    App --> Repo
    App --> Disk
    SAF <--> Format

    Scoring --> Repo
    Scoring --> Profiles
    TPA --> Repo
    TPA --> Profiles
    Practice --> Repo
    Practice --> Profiles
    Profiles --> Repo
    Format --> Repo
    Repo <--> Disk
```

### 1.3 Repository Layout
```text
BilliardToolBox/
├── .github/workflows/
│   ├── ci.yml                  # Mirrors local ./ci.sh checks on every push to main
│   └── release.yml             # Tag-triggered (v*) build for signed release APK
├── docs/
│   ├── AS-inst.pdf             # Accu-Stats TPA scoring & 5-error reference instructions
│   ├── BUGS.md                 # Local bug, specification, and design review issue tracker
│   ├── CHEATSHEET.md
│   ├── CODING_STANDARDS.md
│   ├── DESIGN.md
│   ├── IMPLEMENTATION_PLAN.md
│   ├── PLAY_STORE_RELEASE.md   # Google Play Store (.aab) publishing guide
│   ├── PRIVACY_POLICY.md       # Local-only privacy policy
│   ├── REQUIREMENTS.md         # Normative REQ-2.1.1 .. REQ-3.2 specification
│   ├── TEST_PLAN.md            # Manual end-to-end device acceptance checklist
│   ├── TODO.md
│   └── TRACEABILITY_MATRIX.md  # Requirements -> Design -> Code -> Test verification matrix
├── gradle/wrapper/             # Pinned Gradle 9.6.0 Wrapper (gradle-wrapper.jar + properties)
├── config/
│   ├── checkstyle/checkstyle.xml
│   ├── checkstyle/suppressions.xml
│   ├── licenses/APACHE-2.0.txt
│   ├── pmd/ruleset.xml
│   └── spotbugs/exclude.xml
├── toolbox-core/
│   ├── build.gradle
│   └── src/
│       ├── main/java/com/gavel/billiardtoolbox/core/
│       │   ├── BuildInfo.java
│       │   ├── model/          # Discipline, TableSize, PlayerProfile, PlayerSlot, ApaRaceCharts, ActiveMatchState, RackBaseline, MatchRecord, MatchAction, MatchSetupRequest, RackRecord, StepUpMilestone, NineBallRackState, GhostMatchState, BreakLogEntry, TpaMatchRecord, TpaInningEntry, TpaErrorCounts, TpaTurnRequest, TpaAction, ShotClockConfig, ShotClockPersistedState, Drill, DrillSession, RuleEntry, BackupBundle, AppSettings
│       │   ├── service/        # MatchScoringService, ApaEightBallEngine, ApaNineBallEngine, GhostMatchEngine, TpaSessionService, TpaCalculatorEngine, PracticeAnalyticsService, PlayerProfileService, GeometryCalculatorService, BreakLogService, BackupRestoreService, MatchSummaryFormatter, ShotClockStateMachine, DrillStatsService, RulesCatalog, StatsExporter
│       │   └── storage/        # JsonStore (atomic writes + .bak), LocalRepository, SeedData, SeedDataRules, SchemaEnvelope, SchemaVersionException
│       └── test/java/com/gavel/billiardtoolbox/core/   # JUnit 6 (Jupiter) unit + ArchUnit boundary tests
├── android-app/
│   ├── build.gradle            # AGP (applicationId "com.gavel.billiardtoolbox", minSdk 26, compileSdk 36, targetSdk 34), signing config, Android Lint, Checkstyle/PMD/SpotBugs, generateThirdPartyNotices/verifyThirdPartyNotices
│   └── src/
│       ├── main/AndroidManifest.xml
│       ├── main/java/com/gavel/billiardtoolbox/android/
│       │   ├── MainActivity.java       # Bottom-nav shell, wake lock, toolbar, SAF launchers
│       │   ├── MainActivitySafHelper.java
│       │   ├── app/            # BilliardToolBoxApp, AndroidPaths, DiagnosticLogManager
│       │   ├── service/        # TimerController (main-thread countdown ticks, audio/haptic cues, timer-state persistence)
│       │   └── ui/             # Modular Android View controllers, Canvas views & dialogs (each <= 400 LOC per §4.1)
│       ├── main/res/           # layouts, menus, vector drawables, values/ + values-night/ colors & DayNight theme, mipmap-*
│       └── test/java/com/gavel/billiardtoolbox/        # UiMockupTest, UiExtendedMockupTest & Robolectric (SDK 34, JUnit 4) tests
├── build.gradle                # Root Gradle config (Spotless, Checkstyle, PMD, SpotBugs, -Xlint, Java 21 toolchain)
├── settings.gradle             # Includes :toolbox-core, :android-app
├── gradle.properties           # JVM args, AndroidX flags, single-source appVersion & versionCode
├── gradlew / gradlew.bat       # Gradle Wrapper scripts
├── build-number.properties     # Gitignored local auto-incrementing buildNumber counter
├── ci.sh                       # Local CI/CD entry point (checks + dist/ APK build)
├── update-deps.sh              # Local CI/CD maintenance script (Android SDK + Gradle/library update check)
├── .codespellrc                # Spellcheck config / ignore words
├── .gitignore
├── CHANGELOG.md                # Release notes for GitHub Releases
├── LICENSE                     # MIT License
├── THIRD_PARTY_NOTICES.md      # POM-verified runtime dependency attributions (checked in CI)
├── README.md
└── dist/                       # Gitignored local APK build output (billiardtoolbox-android.apk)
```

### 1.4 Dependency Rules (`REQ-3.1`, `REQ-3.2`)
- `android-app` → depends on `toolbox-core`.
- `toolbox-core` → **zero** Android SDK (`android.*`, `androidx.*`), Swing, or JavaFX dependencies (100% JVM unit-testable, enforced by ArchUnit), with concise **Javadoc** on all public service/storage classes.

### 1.5 External Toolset & Local Environment Locations (Outside Repo)
- **OpenJDK 21:** `/usr/lib/jvm/java-21-openjdk-amd64` (`java`, `javac`, `jar`, `keytool`, `jarsigner`)
- **Gradle:** Pinned via `./gradlew` (`9.6.0`)
- **Android SDK (`ANDROID_HOME`):** `~/Android/Sdk` (`platform-tools/adb`, `platforms/android-34` & `android-36`, `build-tools;34.0.0`, `build-tools;36.0.0`), referenced via gitignored `local.properties` (`sdk.dir=/home/user/Android/Sdk`)
- **Spellcheck (`codespell`):** `/usr/bin/codespell`
- **Local Signing Secrets (never committed):**
  - Android persistent keystore: `~/.config/billiardtoolbox-signing/release.jks` + gitignored `keystore.properties`

---

## 2. Domain Data Model & Core Services (`toolbox-core`)

All persisted records use UUID strings for `id`, UTC ISO-8601 timestamps (`Instant`), `LocalDate` for user-editable session dates, and boundary validation helpers (`ToolboxConstants`, `ValidationUtils`). All UI-bound enums (`Discipline`, `TableSize`, `ThemePreference`, `StartupTab`, `BreakControl`) expose `.label()` and override `toString()` to return `.label()` so Android `ArrayAdapter` / `Spinner` widgets never display raw enum constant names (`REQ-3.1`).

### 2.1 `Discipline` & `ApaRaceCharts` (`REQ-2.1.1`, `REQ-2.1.2`, `REQ-2.1.4`, `REQ-2.5.1`)
- **`Discipline`:** `APA_EIGHT_BALL` ("APA 8-Ball"), `APA_NINE_BALL` ("APA 9-Ball"), `PLAY_THE_GHOST` ("Play the Ghost" — `6`, `8`, `9`, or `10` balls).
- **APA 8-Ball Skill Levels (`SL 2–7`):** `ApaRaceCharts.eightBallRace(sl1, sl2)` returns `[p1TargetRacks, p2TargetRacks]` from the official APA Equalizer race matrix (`SL 2..7 × SL 2..7`).
- **APA 9-Ball Skill Levels (`SL 1–9`):** `ApaRaceCharts.nineBallTargetPoints(sl)` returns `[14, 19, 25, 31, 38, 46, 55, 65, 75]`.
- **APA 9-Ball Match Points (`20-0` to `12-8` Table):** `ApaRaceCharts.nineBallMatchPoints(loserSkillLevel, loserBallPoints)` resolves the official `[winnerMatchPoints, loserMatchPoints]` split (`20-0` through `12-8`, summing to `20`) from the losing player's **final Skill Level** and accumulated ball points via `NINE_BALL_LOSER_THRESHOLDS`.
- **Timeouts Per Rack:** `ApaRaceCharts.timeoutsForSkillLevel(sl)` returns `2` when `sl <= 3` and `1` when `sl >= 4`.

### 2.2 `PlayerSlot`, `MatchRecord`, `ActiveMatchState`, `RackRecord`, `NineBallRackState` & Match State Machine (`REQ-2.1.1` – `REQ-2.1.7`)

#### Match Lifecycle State Machine
```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> LagPending : "startApaMatch (lag at table)"
    Idle --> ActiveRack : "startApaMatch (preset lag) / startGhostMatch"
    LagPending --> ActiveRack : "resolveLagWinner(1 or 2)"
    ActiveRack --> LagPending : "undoLastAction (reverts lag)"
    ActiveRack --> ActiveRack : "rack / ball / stalemate / turn / defense / timeout / undo"
    ActiveRack --> CompletedPendingArchive : "player reaches target (scoring locked)"
    CompletedPendingArchive --> ActiveRack : "undoLastAction OR 9-Ball promoteNineBallWinnerAndContinue"
    ActiveRack --> Idle : "archiveActiveMatch(endedEarly=true) / discard"
    CompletedPendingArchive --> Idle : "archiveActiveMatch(endedEarly=false) / discard"
```
- **Completed (Pending Archive) Lock:** When `match.completed() == true`, `MatchScoringService` rejects further rack/ball/turn/defense/timeout mutations (and UI hides/disables scoring controls while displaying a completion banner for APA 8-Ball, APA 9-Ball, and Play-the-Ghost) until the user chooses **Undo**, **Step Up SL -> `<nextSl>` & Continue** (9-Ball, when `nextEligibleStepUpSkillLevel > 0`), or **Save & Archive** (`REQ-2.1.2`, `REQ-2.1.4`, `REQ-2.1.6`, `REQ-2.1.7`).

#### `PlayerSlot` (Embedded Value Record)
| Field (`PlayerSlot`) | Type | Notes |
| :--- | :--- | :--- |
| `profileId` | `String` (nullable UUID or `"generic"`) | Links to `players.json` (dynamically resolves renamed profiles), or reserved built-in `"generic"` for untracked opponents (`REQ-2.6.1`); unlinked if edited manually; `p1.profileId != p2.profileId` (including `"generic"` vs `"generic"`) in 1v1 |
| `name` | `String` | Non-blank fallback snapshot, trimmed, single-line, ≤ 80 chars |
| `skillLevel` | `int` | `2..7` (8-Ball), `1..9` (9-Ball), or `1` (Ghost) |
| `target` | `int` | Racks to win (8-Ball / Ghost) or ball points target (9-Ball) |
| `score` | `int` | Racks won (8-Ball / Ghost) or accumulated ball points (9-Ball; intentionally retains `target + 1` on a 2-pt 9-ball overflow as a documented practice-mode deviation from APA scoresheet capping so SL Step-Up preserves every pocketed point) |
| `matchPoints` | `int` | Official `20-0` to `12-8` APA 9-Ball match points on completion (`0` otherwise) |
| `defenses` | `int` | Defensive shots (safeties) recorded (never overloaded for Ghost break scratches) |
| `breakAndRuns` | `int` | Break & Run achievements |
| `snapWins` | `int` | `8OB` (8-Ball), `9OS` (9-Ball), or `Snap` money-ball break win (Ghost) |
| `timeoutsUsedThisRack` | `int` | Resets to `0` at the start of each new rack |

#### `MatchRecord` & `ActiveMatchState`
| Field (`MatchRecord`) | Type | Notes |
| :--- | :--- | :--- |
| `id` | `String` (UUID) | Primary key |
| `discipline` | `Discipline` | `APA_EIGHT_BALL`, `APA_NINE_BALL`, or `PLAY_THE_GHOST` |
| `ghostBallCount` | `Integer` (nullable) | Strictly `6`, `8`, `9`, or `10` when `PLAY_THE_GHOST`; `null` for APA matches |
| `ghostBreakScratches` | `int` | Dedicated Play-the-Ghost break scratch counter (`0` for APA matches; keeps `defenses` clean per `REQ-2.1.6`) |
| `tableSize` | `TableSize` (nullable) | `SEVEN_FOOT`, `EIGHT_FOOT`, `NINE_FOOT`, or `null` (all UI views must guard `null`) |
| `playerOne` / `playerTwo` | `PlayerSlot` | Embedded per-player scorecard state |
| `activePlayer` / `breakerPlayer` | `int` (`1` or `2`) | Current turn & rack breaker (`lagWinnerPlayer` for Rack 1, then **Winner Breaks** across subsequent racks) |
| `lagWinnerPlayer` / `lagPending` | `int` (`0..2`) / `boolean` | Opening lag winner (`0` while pending or Ghost; `1` or `2` once resolved); `lagPending = true` blocks Rack 1 scoring until resolved |
| `currentRackNumber` | `int` | Starts at `1`; increments when a rack finishes (including when stepping up SL after winning on the 9-ball) |
| `inningCount` | `int` | Total match innings (`>= 0`) |
| `nineBallRackState` | `NineBallRackState` | Nullable; `1..8` = 1pt (`UNPOCKETED`, `PLAYER_ONE`, `PLAYER_TWO`, `DEAD`), `9` = 2pts (never `DEAD` — always spots to `UNPOCKETED` on foul) |
| `rackHistory` | `List<RackRecord>` | Ordered completed and stalemated rack log (`rackNumber`, `winnerPlayer` [`0` for Stalemate, `1`/`2` for winner], `p1RackPoints`, `p2RackPoints`, `deadPoints`, `runningP1Score`, `runningP2Score`, `outcomeTag`, `recordedAt`) |
| `stepUpMilestones` | `List<StepUpMilestone>` | Ordered checkpoints (`winnerPlayer`, `fromSl`, `toSl`, `fromTarget`, `toTarget`, `p1ScoreAtStepUp`, `p2ScoreAtStepUp`, `inningCount`, `recordedAt`) |
| `tpaEnabled` / `shotClockEnabled` / `tpaInnings` | `boolean` / `boolean` / `List<TpaInningEntry>` | Optional Accu-Stats TPA turn log combined into APA 8-Ball or APA 9-Ball, and optional inline Shot Clock toggle (`false` by default) |
| `elapsedMillis` | `long` | Elapsed match duration |
| `completed` / `endedEarly` | `boolean` | Target reached vs saved early (`endedEarly = true` forces `completed = false`, `winnerPlayer = 0`) |
| `winnerPlayer` | `int` | `1` or `2` when `completed`, `0` while active or ended early |
| `notes` | `String` | Optional practice session notes (≤ 500 chars) |
| `sessionDate` | `LocalDate` | User-editable session date (`YYYY-MM-DD`, defaults to today; primary history sort key) |
| `startedAt` / `updatedAt` | `Instant` | UTC audit timestamps |

- **`ActiveMatchState` (`active-match.json`):** Stores `activeMatch` (`MatchRecord`), `undoStack` (`List<MatchAction>`, max 50 entries, where each `MatchAction` snapshots `previousMatch`, `previousTurnStartRackState`, `previousBreakTurnOfCurrentRack`, and `previousRackBaseline`), `turnStartRackState` (`NineBallRackState`, nullable), `breakTurnOfCurrentRack` (`boolean`), and `rackBaseline` (`RackBaseline`, defaulting to `RackBaseline.ZERO` in legacy JSON). Persisting `turnStartRackState`, `breakTurnOfCurrentRack`, and `RackBaseline` guarantees that Combined APA 9-Ball + TPA turn balls and APA 8-Ball stalemate rollbacks survive Undo, screen rotation, and process death (`REQ-2.1.2`, `REQ-2.1.5`, `REQ-2.1.7`, `REQ-3.1`).

#### Core Scoring Engine Invariants (`ApaEightBallEngine`, `ApaNineBallEngine`, `GhostMatchEngine`)
- **Bottom-of-Inning Auto-Inning Rule (`REQ-2.1.2`, `REQ-2.1.4`):** Define `bottomPlayer = (match.lagWinnerPlayer() == 2) ? 1 : 2`. Both standard `advanceTurn()` and combined TPA turn recording increment `inningCount` by `+1` if and only if `!rackWon && shooter == bottomPlayer`. Rack wins via Break & Run, `8OB`, or `9OS` add `0` innings. Logging a Defensive Shot (`recordDefense`) does not force a turn end, matching APA's rule that an accidental legal pocket on a Defensive Shot continues the shooter's turn while still marking the defense.
- **APA 8-Ball Outcomes, Stalemates & Combined TPA (`REQ-2.1.2`, `REQ-2.1.3`):**
  - **Shooter Rack Wins:** `Standard Win`, `B&R`, `8OB` credit `shooter` (`rackWon = true` in Combined TPA).
  - **Shooter Rack Losses (Opponent Wins Rack):** `Early 8` (including 8-ball on floor or pocketed with last group ball), `Scratch on 8` (immediate loss even when the 8-ball is not pocketed; table scratch without pocketing 8 is BIH only), `Wrong / Unmarked Pocket on 8`, and `Scratch on 8OB` credit `opponent(shooter)` with the APA rack win while logging `rackWon = false` + the shooter's actual `M`/`P` TPA frame in Combined TPA.
  - **8-Ball Stalemate (`ApaEightBallEngine.recordStalemate`):** On mutual agreement, logs a `RackRecord` (`winnerPlayer = 0`, `outcomeTag = "Stalemate"`), awards no rack win, rolls back `inningCount`, `playerOneDefenses`, and `playerTwoDefenses` to `min(current, rackStart*)` so the stalemated rack's innings and defenses do not count, resets per-rack timeouts to `0`, increments `currentRackNumber`, and keeps `breakerPlayer` unchanged (`activePlayer = breakerPlayer`). In Combined TPA, advancing `currentRackNumber` isolates any turns already logged in the stalemated rack from the re-break.
- **APA 9-Ball Rack Completion, Stalemates, Mid-Rack Win, Step-Up & Combined TPA (`REQ-2.1.4`, `REQ-2.1.5`):**
  - On completed racks (9-ball pocketed, including `9OS` or early 9-ball), all remaining unpocketed object balls become dead (`deadTotal = rack.deadPoints() + rack.remainingPoints()` -> `p1 + p2 + deadTotal == 10`; remaining balls score `0` points).
  - **9-Ball Stalemate & Early Archive (`ApaNineBallEngine.recordStalemate`, `NineBallTpaHelper.flushPendingUnfinishedTurnsIfNeeded`):** Stalemate ends the rack with a `RackRecord` (`winnerPlayer = 0`, `p1RackPoints`, `p2RackPoints`, `deadPoints = rack.deadPoints() + rack.remainingPoints()` totaling `10`, `outcomeTag = "Stalemate"`), preserves all earned player ball points, `inningCount`, and Defensive Shots, resets per-rack timeouts to `0`, resets `nineBallRackState` to fresh, increments `currentRackNumber`, and keeps `breakerPlayer` unchanged (`activePlayer = breakerPlayer`). Both Stalemate and early-archived Combined 9-Ball matches flush unlogged current-turn pocketed balls as `NONE` (`0` errors) so no pocketed balls are lost from TPA history.
  - On mid-rack match victory (target reached on balls `1–8`), `nineBallRackState` retains the deciding partial rack (`p1 + p2 + dead + unplayed == 10`) and `MatchSummaryFormatter` renders that partial rack even when `completed == true`.
  - When `MatchScoringService.promoteNineBallWinnerAndContinue(winnerPlayer)` -> `ApaNineBallEngine.promoteWinnerSkillLevel(match, winnerPlayer, now)` is called, it queries `ApaNineBallEngine.nextEligibleStepUpSkillLevel(match, winnerPlayer)` (returning the lowest SL `currentSl + 1 .. 9` whose official target strictly exceeds `winnerScore`, or `-1` if `winnerScore >= 75`, lag-pending, or incomplete), records `StepUpMilestone`, promotes SL & target, resets `completed = false` / `winnerPlayer = 0`, and increments `currentRackNumber` by `+1` **if** the winning point finalized the rack on the 9-ball (detected via `rackHistory` already containing `currentRackNumber`), keeping `currentRackNumber` unchanged when won mid-rack. Final `20-0` match points use the final (stepped-up) Skill Levels; retaining `target + 1` on a 2-pt 9-ball overflow is a documented practice-mode deviation from official APA scoresheet point capping to preserve every point during SL Step-Up. Saving early after a milestone keeps `endedEarly = true`, `completed = false`, `winnerPlayer = 0` while preserving all milestones.
  - In **Combined APA 9-Ball + TPA**, `totalTurnBalls = countNewBallsPocketed(turnStartRackState, currentRackState, activePlayer)`. When `breakTurnOfCurrentRack == true`, the UI lets the shooter enter `breakBalls` (`0..totalTurnBalls`) and auto-computes `runBalls = totalTurnBalls - breakBalls`; otherwise `breakBalls = 0`, `runBalls = totalTurnBalls`. Tapping ball `9` (or a match-clinching mid-rack ball `1–8`) in Combined TPA captures the winning turn's balls (plus break split if on break turn and any Kick-In modifier) into a `Won Rack` TPA turn attributed to the finished rack **before** resetting `nineBallRackState` and advancing `currentRackNumber`.
- **Play-the-Ghost (`REQ-2.1.6`):** Accepts `ghostBallCount` in `{6, 8, 9, 10}`. Distinct actions for **Player Run-Out** (`"Run-Out"`), **Player B&R** (`"B&R"` -> increments `breakAndRuns`), **Snap** (`"Snap"` -> money ball `6/8/9/10` on break, increments `snapWins`), **Ghost Won** (`""`), and **Break Scratch** (`"Break Scratch"` -> `+1 Ghost`, increments `ghostBreakScratches`). `GhostMatchEngine.summarize` computes `runOutPercent = (playerRacksWon * 100.0) / totalRacks` (counting both Snaps and Run-Outs).

### 2.3 `ShotClockConfig`, `ShotClockPersistedState` & `ShotClockStateMachine` (`REQ-2.2.1`, `REQ-2.2.2`, `REQ-3.1`)
| Field (`ShotClockConfig`) | Type | Notes |
| :--- | :--- | :--- |
| `defaultShotSeconds` | `int` | Default **`20`** matching APA Average Shot (presets `20`, `30`, `45`, `60`, custom `10..180`) |
| `timeoutSeconds` | `int` | Coaching timeout preset (default `60`, matching APA 1-minute coaching timeout) |
| `extensionSeconds` | `int` | Configurable in Settings (`5..180`, default **`25`**, yielding APA's `45s` Special Shooting Situation on top of `20s`) |
| `unlimitedPracticeExtensions` | `boolean` | `false` by default (enforces `1` extension/player/rack); `true` unlocks unlimited practice extensions |
| `autoResetOnTurnChange` | `boolean` | `true` by default (resets shot clock to configured shot duration in a **paused/ready** state across both Scorekeeper and Shot Clock tabs when advancing turn) |
| `warningSeconds` | `int` | Amber visual/cue threshold (default `10`) |
| `criticalSeconds` | `int` | Red urgent cue threshold (default `5`) |
| `soundEnabled` / `hapticEnabled` | `boolean` | Non-interrupting audio & vibration alert toggles |

- **`ShotClockPersistedState` (`timer-state.json`):** Stores `shotDurationSeconds`, `remainingMillisAtAnchor`, `running`, `timeoutMode`, `shotAnchorInstant`, `activePlayer`, `p1ExtensionsUsed`, `p2ExtensionsUsed`, `matchElapsedMillisAtAnchor`, `matchTimerRunning`, and `matchAnchorInstant`. On startup after process death, `ShotClockStateMachine.restore(persistedState)` computes elapsed delta from `clock.instant()` against the stored UTC anchors (clamping expired countdowns cleanly to `00:00`), guaranteeing rotation and process-death survival (`REQ-3.1`).
- **Lifecycle & Controls (`TimerController`):**
  - Exposes `resetMatchTimer()` (invoked when starting, archiving, or discarding a match so Scorekeeper's elapsed match timer starts clean).
  - Keeps `tickRunnable` ticking whenever `snap.running() || snap.matchTimerRunning()` so the **Elapsed Match Timer** updates smoothly even while the shot clock is paused (`REQ-2.2.1`).
  - `grantExtension()` returns `false` when in `timeoutMode` or when the active player's `1/rack` extension is exhausted; UI displays clear toast feedback (`REQ-2.2.2`).

### 2.4 `Drill`, `DrillSession`, `BreakLogEntry` & `RuleEntry` (`REQ-2.3.1`, `REQ-2.3.2`, `REQ-2.5.1`)
| Entity | Key Fields | Validation & Behavior |
| :--- | :--- | :--- |
| `Drill` | `id`, `name` (≤ 120), `skillArea`, `instructions`, `targetAttempts` (`>= 1`), `builtIn`, `updatedAt` | Seeded 8-Ball/9-Ball practice library (`SeedData`); custom drills editable/deletable with confirmation; built-in drills immutable |
| `DrillSession` | `id`, `drillId`, `drillNameSnapshot`, `successCount`, `attemptCount`, `highRun`, `notes` (≤ 500), `sessionDate` (`LocalDate`), `completedAt`, `updatedAt` | Enforces `attemptCount >= 1`, `0 <= successCount <= attemptCount`, `0 <= highRun <= successCount`; live counter supports `+ Hit`, `+ Miss`, `Reset`, auto-tracking consecutive hits into `highRun`; `DrillStatsService` computes overall accuracy, best high run, and recent hit-rate trend (last 5 vs overall); full history accessible (not capped at 10) and exportable to CSV & JSON |
| `BreakLogEntry` | `id`, `linkedMatchId` (nullable), `playerProfileId` (nullable), `playerName` (≤ 80), `discipline`, `tableSize` (nullable), `ballsMade` (`>= 0`), `wetBreak`, `instantMoneyBallWin`, `cueBallControl` (`CENTER_PARK`, `DRIFT`, `SCRATCH`), `notes` (≤ 500), `sessionDate` (`LocalDate`), `recordedAt`, `updatedAt` | **`wetBreak = ballsMade > 0 && cueBallControl != SCRATCH`**; `BreakLogService` resolves live profile names in `listLogs()`, supports `updateMetadata(id, sessionDate, notes)`, links active `linkedMatchId` / breaker profile when launched from Scorekeeper, guards deletes with confirmation, and exports CSV & JSON |
| `RuleEntry` | `id`, `topic` (`APA_EIGHT_BALL`, `APA_NINE_BALL`, `FOULS_AND_BIH`, `SCORING_AND_TIMEOUTS`, `TPA_REFERENCE`), `title`, `summary`, `keywords` | Complete offline 2026 APA rulebook (`Rules-Booklet-English.pdf` & `Team-Manual-English.pdf`): 8-ball racking (any order except center 8) & illegal-break/head-string rules, APA "take what you make" 8-ball break, `8OB` & all 7 8-ball losses (incl. scratch on 8 without pocketing 8 vs table scratch & coaster pocket marking), 8-ball/9-ball stalemates (`X`), APA vs BCA/WPA/Masters 9-ball (no push-out, no 3-foul loss), `9OS`/dead/spotting/coin-op substitution, exclusive `§15 a–k` BIH fouls & cue-ball-fouls-only accidental movement, declared frozen balls (ball-to-rail & cue-to-object), floor balls, wrong-ball/late calls, hanging/wedged balls, close hits, non-foul sportsmanship rules, full playing-cue equipment rule (no jump or break/jump-break cues for jump/massé; no breaking down cue), lagging, defensive-shot categories/accidental pocket, timeouts/coaching/APA `20s/45s/60s` Time Guidelines, new-player `SL 3` & cross-format SL rules, and complete Accu-Stats `M/K/S/P/N/n/x/p/q` + Kick-In + 5-error definitions |

### 2.5 Accu-Stats TPA, Analytics, Geometry, Exports, Profiles & Backup (`REQ-2.3.3`, `REQ-2.4.1` – `REQ-2.4.3`, `REQ-2.6.1` – `REQ-2.6.3`)
- **Per-Turn Frame (`TpaInningEntry`):** `inningNumber`, `player` (`1` or `2`), `rackNumber`, `breakBallsMade`, `runBallsCredited`, `rackWon`, `endCategory` (`NONE`, `WON_RACK`, `MISS`, `KICK`, `SAFETY`), `foulCategory` (`NONE`, `POCKET_FOUL`, `NO_HIT_FOUL`), `soloSafetySuccessful` (nullable `Boolean` for 1P Solo), flags (`easierThanSpotShot` `n`, `preplannedSafety` `x`, `pushOut` `p` [Standalone TPA only], `miscue` `q`, `kickInFirstBall`, `kickInMidRun`).
- **5-Error Engine (`TpaCalculatorEngine` — verified against `docs/AS-inst.pdf` `.776` / `.563`):**
  - Evaluates `List<TpaInningEntry>` cleanly from scratch; returns `.000` when `balls + errors == 0`.
  - **Ball Credit Exclusion:** Break balls made on a Break Error (`NONE + 0 run balls + POCKET_FOUL`) are excluded from `ballsPocketed`; foul-shot balls are not credited in `runBallsCredited`.
  - **1. Miss:** `MISS` = `1` error (`M` or `M^q`); `MISS + n` (`M^n`) = `2` errors.
  - **2. Break:** `isOpeningTurnOfRack && endCategory == NONE && runBalls == 0 && foulCategory == POCKET_FOUL` = `1` Break Error (excluded from Position Error; non-break `0`-ball `Foul Only` scratches score `5a` instead).
  - **3. Kick:** `KICK + NO_HIT_FOUL` (`K + N`) = `1` Kick Error.
  - **4. Safety:** `SAFETY` with `!pushOut`: in Solo mode, `Boolean.FALSE.equals(soloSafetySuccessful)` = `1`; in 2P mode, inspect immediate next opponent turn **in the same rack** — `1` Safety Error if opponent pockets `> 0` credited balls OR misses `M^n`, exempt if `opponentTurn.kickInFirstBall()`.
  - **5. Position:** `5a` = `1` if `POCKET_FOUL && endCategory != KICK` (excluding break errors); `5b` = `1` if `!rackWon && !(endCategory == NONE && (posFiveA || foulCategory == NONE)) && !n && !x && (runBallsCredited - (kickInFirstBall ? 1 : 0)) > 0`. `5a` and `5b` stack (`2` errors) for `M/S + P` with non-exempt run balls (`AS-inst.pdf` Inning 14), while `NONE + P` (`AS-inst.pdf` Inning 4) counts as `1`, `NONE + NONE` (Dry Break / unfinished-turn flush) counts `0`, and `kickInFirstBall` exempts only the single kicked-in ball (`AS-inst.pdf` Inning 20).
- **`TpaMatchRecord` & `TpaSessionService` (`REQ-2.4.2`):**
  - Fields: `id`, `linkedMatchId` (nullable), `sourceType` (`STANDALONE_SOLO`, `STANDALONE_1V1`, `APA_EIGHT_BALL`, `APA_NINE_BALL`), `disciplineLabel`, `tableSize` (nullable), `playerOneProfileId` / `playerTwoProfileId`, `playerOneName`, `playerTwoName`, `playerOneScore` / `playerTwoScore`, `raceTarget` (nullable `Integer`; `null` = open-ended), `startingBreakerPlayer` (`1` or `2`), `activePlayer`, `currentRackNumber`, `currentInningNumber`, `innings`, `soloMode`, `endedEarly`, `completed`, `notes`, `sessionDate`, `startedAt`, `updatedAt`.
  - **Inning & Completion Rules:** Advances `currentInningNumber` by `+1` whenever `rackWon == true` OR (in Solo mode / when `shooter == opponent(startingBreakerPlayer)` ends a non-winning turn). Open-ended standalone sessions archive explicitly as Completed or Ended Early; target-based standalone sessions prompt to archive on reaching `raceTarget`.
  - **Bidirectional Linked APA+TPA Sync:** Editing `sessionDate` or `notes` in either `MatchScoringService` or `TpaSessionService` updates the paired record when `linkedMatchId != null`. Deleting a `MatchRecord` deletes its linked `TpaMatchRecord`; deleting a linked `TpaMatchRecord` clears `tpaEnabled` (or detaches link) on the parent `MatchRecord` so edits never resurrect deleted TPA rows.
- **Practice Analytics (`PracticeAnalyticsService` — `REQ-2.4.3`):**
  - `computeDashboard(playerQuery, disciplineFilter, tableSize, fromDate, toDate)` supports `AnalyticsDisciplineFilter` (`ALL`, `APA_EIGHT_BALL`, `APA_NINE_BALL`, `PLAY_THE_GHOST`, `STANDALONE_TPA`).
  - **Default Player Attribution & `generic` Exclusion:** Player queries ignore `"The Ghost"` and any slot with `profileId = "generic"` (`PlayerProfile.isGenericId`). When `playerQuery` is blank, `EqualizerMetricsHelper.resolveDefaultSide` attributes each 2-player match/TPA session to the `primaryUser` profile if present (even as Player 2), otherwise skips a `generic` side (attributing to Player 2 when Player 1 is `generic`), otherwise defaults to Player 1; records where both sides are `generic` return `0` and are excluded from player averages and Career TPA.
  - **Completed-Match Denominators:** `Win %` (8-Ball & 9-Ball) and 9-Ball `Average 20-0 Match Points` divide strictly by **completed** matches (`m.completed() && !m.endedEarly()`), preventing unfinished early-saved sessions from diluting stats. Displays `Break Scratch %` alongside `Wet Break %` and `Center-Park %`.
- **Geometry Calculator (`GeometryCalculatorService` — `REQ-2.3.3`):**
  - `calculateCornerFive(cue, track)`: $\text{aim} = \text{clamp}(\text{cue} - \text{track},\; 0,\; 80)$.
  - `calculatePlusTwoRailAim(cue, target)`: $\text{aim} = \text{clamp}((\text{cue} + \text{target}) / 2 + 1.0,\; 0,\; 8)$.
  - `calculateMirrorAimOffset(cueToRail, objectToRail, spanDiamonds)`: $\text{offset} = \text{span} \times \frac{\text{cueToRail}}{\text{cueToRail} + \text{objectToRail}}$ (`0` when denominator `<= 0`).
  - `calculateCutAngleGuide(cutAngleDegrees)`: $\text{hitFractionPercent} = (1 - \sin(\theta)) \times 100\%$ (`0°` = `100%`, `30°` = `50%`, `90°` = `0%`), `stunTangentAngleDegrees = 90°`, `naturalRollSeparationDegrees = min(θ, 30°)`.
- **Exports & Summary Formatting (`StatsExporter`, `MatchSummaryFormatter` — `REQ-2.1.7`, `REQ-2.3.1`, `REQ-2.3.2`, `REQ-2.4.2`, `REQ-2.6.2`):**
  - `exportMatchesCsv`: Includes both `RacksSummary` and `StepUpMilestones` columns, plus Ghost `BreakScratches` cleanly separated from `Defenses`.
  - `exportTpaCsv`: Includes `RacksSummary` column formatted per rack (`R1(4-2); ...`).
  - `exportJson`: Available across Match History, TPA History, Drill Sessions, and Break Logs.
  - `MatchSummaryFormatter`: Includes **Lag Winner**, 9-Ball `20-0` split & `StepUpMilestone` checkpoints, **Ghost Run-Out % / B&R / Snap / Break Scratches**, TPA & 5-error totals, and rack-by-rack breakdown including active or match-ending partial 9-Ball racks (omitting break-scratch uncredited balls in TPA rack counts).
- **Player Profiles & Built-In `generic` Player ID (`PlayerProfile`, `PlayerProfileService` — `REQ-2.6.1`):** Case-insensitive unique names (`1–80` chars single-line), single-`primaryUser` enforcement, reserved built-in sentinel `ToolboxConstants.GENERIC_PLAYER_ID = "generic"` (`"Generic"`) rejected from `players.json` (both ID `"generic"` and name `"Generic"` case-insensitively) and rejected in solo modes (`GhostMatchEngine`, `1P Solo TPA`) and `BreakLogEntry`. `PlayerProfileService.resolveName` returns `"Generic"` for `"generic"` without profile lookup, while dynamically resolving saved `profileId -> name` across `MatchScoringService`, `TpaSessionService`, `BreakLogService`, and `PracticeAnalyticsService` (falling back to stored name snapshots if deleted). `MatchHistoryHelper` and `TpaHistoryHelper` skip `generic` slots during player-name filtering.

---

## 3. Local Persistence & Backup Architecture (`toolbox-core.storage` — `REQ-2.6.3`, `REQ-3.1`)

All state lives strictly on device inside `Context.getFilesDir()/billiardtoolbox/` with `SchemaEnvelope<T>` / `ObjectEnvelope<T>` (`schemaVersion = 1`) and `JsonStore` atomic writes (`*.tmp` → copy primary to `.bak` → atomic move `*.tmp` to primary):
```text
Context.getFilesDir()/billiardtoolbox/
├── active-match.json       # Current in-progress MatchRecord, 50-entry undo stack, turnStartRackState, breakTurn flag
├── match-history.json      # Full practice match history incl. Play-the-Ghost (CSV/JSON exportable via SAF)
├── tpa-active.json         # Current in-progress standalone TPA session & 50-entry undo stack
├── tpa-history.json        # Full standalone + linked TPA history (CSV/JSON exportable via SAF)
├── timer-state.json        # Persisted ShotClockPersistedState (UTC anchors for rotation & process-death survival)
├── break-logs.json         # Standalone & match-linked break performance logs (CSV/JSON exportable via SAF)
├── drills.json             # Built-in + custom drill templates
├── drill-sessions.json     # Full drill practice session history (CSV/JSON exportable via SAF)
├── players.json            # Saved Player Profiles (names + default 8/9-Ball SLs + primaryUser)
├── app-settings.json       # Theme, wake lock, default startup tab, default table size, shot/extension/timeout clock config
└── logs/billiardtoolbox.log  # Rotating diagnostic log (max 1 MB × 3 files: active + .1 + .2)
```
- **Corrupt File Recovery & Atomic Deletes (`JsonStore`):** `decodeFile` validates `schemaVersion` via `parseAndValidateSchemaHeader` (rethrowing `SchemaVersionException` directly when `schemaVersion > ToolboxConstants.SCHEMA_VERSION`) and wraps any malformed JSON / date / validation `RuntimeException` in `IOException`. `readWithBackup` calls `recoverFromBackup`, logging `.bak` recovery and chaining any backup read failure via `addSuppressed` onto the primary `IOException`. `writeAtomic` uses API 26-safe `Paths.get`/`Files.write` (`Files.readAllBytes` in `decodeFile`; `:toolbox-core` also avoids `Stream#toList()` for `minSdk 26` safety), skips overwriting a healthy `.bak` with a `0`-byte primary file (`backupIfSafe`), pads short temp-file prefixes, and suppresses cleanup errors onto any primary failure, while `deleteWithBackup` clears `timer-state.json` + `.bak` under `JsonStore`'s lock.
- **Full Backup & Restore (`BackupRestoreService`):**
  - Export suggests timestamped filename `billiardtoolbox-backup-YYYYMMDD-HHMMSS.json` and excludes active in-progress sessions (`active-match`, `tpa-active`, `timer-state`).
  - **Pre-Mutation Validation:** Parses and validates the entire `BackupBundle` (schema version, non-null settings, valid records) before writing any store so malformed backups leave local data untouched.
  - **Replace All:** Clears `active-match.json`, `tpa-active.json`, and `timer-state.json`, then writes all restored stores cleanly and reloads in-memory services via `BilliardToolBoxApp.reloadAfterRestore()`.
  - **Merge by ID (`newer updatedAt wins`):** Preserves active in-progress sessions, merges each history/drill/profile store by `id` keeping strictly newer `updatedAt`, strips any reserved `"generic"` entry from `players.json` while preserving `profileId = "generic"` references on restored matches/TPA records, deduplicates case-insensitive duplicate `PlayerProfile` names across distinct UUIDs (keeping the newer entry while remapping or preserving snapshots cleanly), and enforces the single-`primaryUser` invariant (keeping the most recently updated primary profile).
- **Bounds & Full History Retention:** Undo stacks capped at **50 entries**; history stores (`match-history`, `tpa-history`, `break-logs`, `drill-sessions`) retain **unlimited full history**; notes capped at **500 chars**; player/drill names capped at **80 / 120 chars**.

---

## 4. Android UI Design (`android-app` — Java 21 + Android Views — `REQ-2.5.1`, `REQ-2.6.2`, `REQ-2.6.3`, `REQ-3.1`, `REQ-3.2`)

### 4.1 Modular UI Decomposition (`≤ 400` LOC / File, `≤ 40` LOC / Method, `≤ 5` Params)
To satisfy Checkstyle and PMD across `:android-app` (`REQ-3.2`) without monolithic classes, `com.gavel.billiardtoolbox.android.ui` decomposes by responsibility:
- **Shared Helpers:** `UiSupport` (cards, labeled fields, compact horizontal button padding for `360dp` phones, highlighted selectable small buttons, `confirmDelete(context, title, message, onConfirm)` mandatory for every delete action, date picker, share dialog, human-readable spinners), `TpaUiWidgets` (`-` / `+` ball count steppers with disabled/greyed-out state and collapsible 2-column TPA shot-modifier chip panel with `?` plain-English help dialog), `TpaCardSupport` (shared foul-label mapping, standalone break-turn detection, dimmed enablement helper), `DialogLifecycleHelper` (`isFinishing()`/`isDestroyed()` guard + rotation tracking), `DateFilterBar`, `BilliardBallDrawable`.
- **Scorekeeper Tab:** `ScorekeeperTabView` (orchestration, header with conditional inline Shot Clock shown only when `match.shotClockEnabled()` is true, lag card, completion banner, action card, unified `performUndo()` syncing `TimerController`), `ScorekeeperCardsHelper` (player cards with `+Safe` / `TO` enabled only for the active shooter and greyed out for the non-shooter), `ScorekeeperEightBallControls` (separated `End Turn` [with 70/30 `Next Turn (<Opponent>)` + inline `Undo`] and `End Rack` sub-sections scoped to the active shooter, hiding break-only `8OB`/`B&R`/`Scratch on 8OB` after the break turn, plus confirmation-guarded `Stalemate (X)`), `ScorekeeperNineBallControls` (1–9 ball grid with any-tap reset on marked balls, 2 highlighted tap modes `Credit Shooter`/`Mark Dead`, break-only highlighted rack tags, separated `End Turn` [with inline `Undo`] and `End Rack` sub-sections, atomic TPA rack/mid-rack wins with strict Break Balls validation, confirmation-guarded `Stalemate Rack`), `ScorekeeperGhostControls`, `ScorekeeperCombinedTpaCard` (shared `-`/`+` steppers, non-break `Break Balls` lock & break-only tag hiding, `Dry Break` disabled/dimmed when balls > 0, collapsible `?`-help modifiers, separated `End Turn` and `End Rack` sub-sections, and 8-Ball `Stalemate Rack (X)` positioned directly under `Won Rack (*)` / `8-Ball Loss`), `MatchSetupDialog` + `MatchSetupProfileSync` (with optional `"Use Shot Clock"` toggle defaulting off), `MatchHistoryDialog` (shared `PracticeAnalyticsService.resolveTrackedMatchSide` Win % attribution).
- **Shot Clock Tab:** `ShotClockTabView` (shot clock & `60s` coaching timeout countdown defaulting to APA `20s` + `+25s` extension = `45s`, presets, `60s Timeout`, disabled/dimmed `+Extension` when unavailable, `Next Turn`, `New Rack (Reset Ext)`, sound/haptic Cue Alerts status — omitting overall match elapsed time/reset, which stays in Scorekeeper).
- **TPA & Analytics Tab:** `TpaTabView` (idle/active shell, full scrollable scoresheet), `TpaTurnEntryCard` (`-`/`+` ball steppers with `Break Balls` & `Dry Break` locked to opening break turn and `Dry Break` disabled when balls > 0, orthogonal end-category + foul selector, collapsible `?`-help shot modifiers), `TpaSetupAndSaveDialogs`, `TpaHistoryDialog` (all filters + filtered Career TPA header), `AnalyticsDashboardDialog` (Discipline/Player/Table/Date filters + Break Scratch %).
- **Drills & Lab Tab:** `DrillsTabView`, `DrillDialogs` (drill cards with trend + live `+ Hit`/`+ Miss`/`Reset` counter + full history dialog + CSV/JSON export), `BreakLogDialogs`, `BreakLogFormDialog` (profile picker, match link, Edit Date, confirmation delete, CSV/JSON export), `GeometryLabDialog` (interactive tap-to-pick/slider `DiamondRailGuideView` + visual `CutAngleGuideView` Canvas using `dp`/`sp` scaling).
- **Rules Tab:** `RulesTabView` (`WRAP_CONTENT` topic chips with active-state highlight inside `HorizontalScrollView`, expandable/collapsible rule cards, direct **APA Race & `20-0` Charts** dialog).
- **Settings & About:** `SettingsDialog` (dismissed cleanly before triggering Restore; includes Default Table Size, Default Shot Clock `20s`, & Extension Seconds `5–180s`), `PlayerProfilesDialog` (new profiles default to APA starting `SL 3`, confirmation delete + refresh callback), `AboutAndLogsDialog` (`v<appVersion>+<buildNumber>`, MIT license, **Open-Source Licenses** viewer reading bundled `assets/third_party_notices.txt`, Diagnostic Log viewer with **Copy** and **Share**).

### 4.2 Visual Design, Theme Centralization & Accessibility (`REQ-3.1`)
- **Single Centralized `@color/accent` & Material 3 Surface Tokens:** Defined once as `<color name="accent">#4682B4</color>` in `res/values/colors.xml` (omitted from `values-night/colors.xml` so dark theme inherits it automatically, and referenced via `@color/accent` in `ic_launcher_background.xml` and `ic_brand_emblem.xml` — zero hardcoded `#4682B4` duplicates), paired with `@color/accent_text` (`#4682B4` light / `#60A5FA` dark) for readable outlined/text controls and explicit Material 3 `colorSurfaceContainer*` / `colorOutline*` / `colorError` tokens in `themes.xml` (`values/` & `values-night/`) so dialogs and menus never render default M3 lavender tints. `DiagnosticLogManager` accepts an injectable `Clock` for deterministic log timestamps.
- **WCAG AA Light/Dark Contrast:** Active player scores and big TPA cards use `@color/accent_pill_fg` (`#2B5B84` light / `#93C5FD` dark) over `@color/accent_pill_bg` (`#E0ECF7` light / `#233A50` dark) — never dark `@color/accent_dark` on dark card backgrounds.
- **Touch Targets & TalkBack:** Primary table-side scoring and timer buttons maintain `≥ 48dp × 48dp` minimum touch targets; interactive icons and `1–9` billiard ball buttons carry descriptive `contentDescription` strings; all text uses `sp` units for system font-scaling accessibility.
- **Billiard Ball Iconography (`res/drawable/` & `mipmap-*`):** Adaptive launcher icon (**8-Ball + 9-Ball pair** over `@color/accent`), `8`-ball & `9`-ball badges, and color-coded `BilliardBallDrawable` (`1–9` with `Unpocketed`, dimmed `Made P1`/`Made P2` with color-matched `P1`/`P2` badge + `Ball <N>` caption, and `Dead` states).
- **Lifecycle, SAF & Audio Resilience:**
  - `MainActivity` applies `FLAG_KEEP_SCREEN_ON` based on `AppSettings.keepScreenOn()`, remembers last active tab (`StartupTab.REMEMBER_LAST`), tracks all dialogs via `DialogLifecycleHelper`, and delegates SAF export/restore to `MainActivitySafHelper` (staging payloads asynchronously in `cacheDir/pending-export.tmp` with only the filename key in `SavedInstanceState` and locking UI during background restore).
  - `TimerController` mixes `ToneGenerator` chimes on `STREAM_NOTIFICATION` (10s `WARNING`, per-second `5..1` `CRITICAL` ticks, and `0s` `EXPIRED` tone/haptics across Shot Clock and `60s` Timeout) without interrupting background music and persists `ShotClockPersistedState` to `timer-state.json` on every start/pause/reset/timeout/extension/turn transition.

---

## 5. Build, Tooling & CI/CD (`REQ-3.1`, `REQ-3.2`)

- **JDK & Dependencies:** OpenJDK 21, Gradle Wrapper (`9.6.0`), **Spotless** (`8.12.0`, Google Java Format + `licenseHeader`), **Checkstyle** (`14.5.0`), **PMD** (`7.8.0`), **SpotBugs** (`6.5.15`), **Gradle Versions Plugin** (`0.67.0`), **JUnit 6** (`6.1.3` Jupiter on `:toolbox-core`), **ArchUnit** (`1.5.1`), **Gson** (`2.15.0`), **AGP** (`9.5.3`, `compileSdk 36`, `minSdk 26`, `targetSdk 34` for local/GitHub v1 releases; bump `targetSdk` to Google Play's active annual API level prior to Play Store upload per `docs/PLAY_STORE_RELEASE.md`), **AppCompat** (`1.8.0`), **Material** (`1.14.0`), **JUnit 4** (`4.13.2`) + **Robolectric** (`4.18.1`, SDK 34 on `:android-app`).
- **Compiler & Static Analysis Wiring Across Both Modules:**
  - Root `build.gradle` configures `tasks.withType(JavaCompile)` across **all subprojects** (`:toolbox-core` and `:android-app`) with `-Xlint:deprecation`, `-Xlint:unchecked`, and `-Werror` (zero compiler warnings).
  - Checkstyle (`maxWarnings = 0`, using `config/checkstyle/suppressions.xml` to keep Javadoc optional on `:android-app`), PMD (`config/pmd/ruleset.xml`), and SpotBugs (`config/spotbugs/exclude.xml`) run on **both** `:toolbox-core` (via `JavaPlugin` tasks) and `:android-app` (via explicit Android source/variant Checkstyle, PMD, and SpotBugs tasks wired into `:android-app:check` alongside `:android-app:lint` with `warningsAsErrors = true`, exempting only `OldTargetApi` and `GradleDependency`).
- **Local & GitHub CI/CD:** `./ci.sh` and `.github/workflows/ci.yml` execute `codespell`, non-Java MIT copyright header checks, Spotless, Checkstyle, PMD, SpotBugs, `:android-app:lint`, `:toolbox-core` JUnit 6 + ArchUnit tests, `:android-app` Robolectric SDK 34 tests, JaCoCo coverage badge generation (`generateCoverageBadge`), complete HTML Javadoc generation (`generateJavadoc` → `build/docs/javadoc/index.html`, plus per-module Javadocs with `-Xdoclint:all,-missing` and `-Werror`), POM-verified third-party runtime notice bundling & CI sync verification (`:android-app:generateThirdPartyNotices` → `assets/third_party_notices.txt`, `:android-app:verifyThirdPartyNotices` checking `THIRD_PARTY_NOTICES.md`), and signed APK packaging (`dist/billiardtoolbox-android.apk`). `.github/workflows/release.yml` publishes the signed APK on `v*` tags (`-PrequireReleaseSigning=true`).
