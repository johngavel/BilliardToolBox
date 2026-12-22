<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Architecture & Design

> Status: **Draft (Pre-Phase 1)** — Architecture and APA 8-Ball/9-Ball domain model defined; ready for Phase 1 Gradle skeleton.

---

## 1. System Architecture

Multi-module Gradle Java 17 Android project separating pure-Java APA rules/scoring/storage logic from Android Views UI:

### 1.1 Repository Layout *(Planned)*
```text
BilliardToolBox/
├── .github/workflows/
│   ├── ci.yml                  # Mirrors local ./ci.sh checks on every push to main
│   └── release.yml             # Tag-triggered (v*) build for signed release APK
├── docs/
│   ├── AS-inst.pdf             # Accu-Stats TPA scoring & 5-error reference instructions
│   ├── CHEATSHEET.md
│   ├── CODING_STANDARDS.md
│   ├── DESIGN.md
│   ├── IMPLEMENTATION_PLAN.md
│   ├── PLAY_STORE_RELEASE.md   # Google Play Store (.aab) publishing guide
│   ├── PRIVACY_POLICY.md       # Local-only privacy policy
│   ├── REQUIREMENTS.md
│   ├── TEST_PLAN.md            # Manual end-to-end device acceptance checklist
│   └── TODO.md
├── gradle/wrapper/             # Pinned Gradle 8 Wrapper (gradle-wrapper.jar + properties)
├── config/
│   ├── checkstyle/checkstyle.xml
│   ├── checkstyle/suppressions.xml
│   ├── pmd/ruleset.xml
│   └── spotbugs/exclude.xml
├── toolbox-core/
│   ├── build.gradle
│   └── src/
│       ├── main/java/com/gavel/billiardtoolbox/core/
│       │   ├── model/          # Discipline, ApaRaceCharts, MatchRecord, RackRecord, NineBallRackState, GhostMatchState, BreakLogEntry, TpaMatchRecord, TpaInningEntry, TpaErrorCounts, ShotClockConfig, Drill, DrillSession, RuleEntry, AppSettings
│       │   ├── service/        # MatchScoringService, ApaEightBallEngine, ApaNineBallEngine, GhostMatchEngine, TpaCalculatorEngine, PracticeAnalyticsService, GeometryCalculatorService, BreakLogService, BackupRestoreService, ShotClockStateMachine, DrillStatsService, RulesCatalog, StatsExporter
│       │   └── storage/        # JsonStore (atomic writes + .bak), LocalRepository, SeedData, SchemaEnvelope
│       └── test/java/com/gavel/billiardtoolbox/core/   # JUnit 5 unit + ArchUnit boundary tests
├── android-app/
│   ├── build.gradle            # AGP (applicationId "com.gavel.billiardtoolbox", minSdk 26, targetSdk 34), signing config, Android Lint
│   └── src/
│       ├── main/AndroidManifest.xml
│       ├── main/java/com/gavel/billiardtoolbox/android/
│       │   ├── MainActivity.java       # Bottom-nav shell across Scorekeeper, Clock, Drills, Rules
│       │   ├── app/            # BilliardToolBoxApp, AndroidPaths, AndroidPreferences, DiagnosticLogManager
│       │   ├── service/        # TimerController (main-thread / Handler countdown + Sound/Vibration cues)
│       │   └── ui/             # Fragments/Views + RecyclerView adapters + dialogs (Scorekeeper, ShotClock, Drills, Rules, Settings, HelpAbout)
│       ├── main/res/           # layouts, menus, vector drawables, values/ + values-night/ colors & DayNight theme, mipmap-*
│       └── test/java/com/gavel/billiardtoolbox/android/  # Robolectric UI & storage tests
├── build.gradle                # Root Gradle config (Spotless, Checkstyle, PMD, SpotBugs, Java 17 toolchain)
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
├── README.md
└── dist/                       # Gitignored local APK build output (billiardtoolbox-android.apk)
```

### 1.2 Dependency Rules
- `android-app` → depends on `toolbox-core`
- `toolbox-core` → **zero** Android SDK (`android.*`, `androidx.*`), Swing, or JavaFX dependencies (100% JVM unit-testable, enforced by ArchUnit), with concise **Javadoc** on all public service/storage classes.

### 1.3 External Toolset & Local Environment Locations (Outside Repo)
- **OpenJDK 17:** `/usr/lib/jvm/java-17-openjdk-amd64` (`java`, `javac`, `jar`, `keytool`, `jarsigner`)
- **Gradle:** Pinned via `./gradlew` (`8.10.2`)
- **Android SDK (`ANDROID_HOME`):** `~/Android/Sdk` (`platform-tools/adb`, `platforms/android-34`, `build-tools;34.0.0`), referenced via gitignored `local.properties` (`sdk.dir=/home/user/Android/Sdk`)
- **Spellcheck (`codespell`):** `/usr/bin/codespell`
- **Local Signing Secrets (never committed):**
  - Android persistent keystore: `~/.config/billiardtoolbox-signing/release.jks` + gitignored `keystore.properties`

---

## 2. Domain Data Model (`toolbox-core`)

All persisted records use UUID strings for `id`, UTC ISO-8601 timestamps (`Instant`), and validation helpers (`ToolboxConstants`, `ValidationUtils`).

### 2.1 `Discipline` & `ApaRaceCharts`
- **`Discipline`:** `APA_EIGHT_BALL` ("APA 8-Ball"), `APA_NINE_BALL` ("APA 9-Ball"), `PLAY_THE_GHOST` ("Play the Ghost" — `6`, `8`, `9`, or `10` balls)
- **APA 8-Ball Skill Levels (`SL 2–7`):** `ApaRaceCharts.eightBallRace(sl1, sl2)` returns `[p1TargetRacks, p2TargetRacks]` from the official APA Equalizer race matrix (`SL 2..7 × SL 2..7`).
- **APA 9-Ball Skill Levels (`SL 1–9`):** `ApaRaceCharts.nineBallTargetPoints(sl)` returns `[14, 19, 25, 31, 38, 46, 55, 65, 75]`.
- **Skill-Level Step-Up & Continue (`ApaNineBallEngine`):** When a player reaches their current target (`playerScore >= target`) with `skillLevel < 9`, the UI prompts **Finish & Save Match** vs **Bump to SL+1 & Continue** (`promoteWinnerSkillLevel(player)` records a `StepUpMilestone` remembering who reached target and won at that point along with both players' scores, `fromSl -> toSl`, `fromTarget -> toTarget`, `inningCount`, and `timestamp`, increments `skillLevel` by `+1`, updates target to `nineBallTargetPoints(sl + 1)`, preserves all match stats/current rack state, records an undoable action, and recalculates `20-0` match points using the final skill levels upon match completion).
- **APA 9-Ball Match Points (`20-0` Table):** `ApaRaceCharts.nineBallMatchPoints(winnerSl, winnerPts, loserSl, loserPts)` resolves the `20-0` .. `10-10` point split from the loser's accumulated points vs their SL threshold chart.
- **Timeouts Per Rack:** `ApaRaceCharts.timeoutsForSkillLevel(sl)` returns `2` when `sl <= 3` and `1` when `sl >= 4`.

### 2.2 `MatchRecord`, `RackRecord` & `NineBallRackState`
| Field (`MatchRecord`) | Type | Notes |
| :--- | :--- | :--- |
| `id` | `String` (UUID) | Primary key |
| `discipline` | `Discipline` | `APA_EIGHT_BALL`, `APA_NINE_BALL`, or `PLAY_THE_GHOST` |
| `tableSize` | `TableSize` | Nullable (`SEVEN_FOOT`, `EIGHT_FOOT`, `NINE_FOOT`) |
| `playerOneProfileId` / `playerTwoProfileId` | `String` (nullable UUID) | Links to `players.json` so profile renames propagate dynamically across history |
| `playerOneName` / `playerTwoName` | `String` | Non-blank fallback snapshot, trimmed, ≤ 80 chars |
| `playerOneSkillLevel` / `playerTwoSkillLevel` | `int` | `2..7` (8-Ball) or `1..9` (9-Ball) |
| `playerOneTarget` / `playerTwoTarget` | `int` | Racks to win (8-Ball) or target ball points (9-Ball); editable for casual overrides |
| `playerOneScore` / `playerTwoScore` | `int` | Current racks won (8-Ball) or ball points (9-Ball) |
| `playerOneMatchPoints` / `playerTwoMatchPoints` | `int` | Calculated `20-0` match points on APA 9-Ball completion (`0` for 8-Ball rack-score-only matches) |
| `activePlayer` / `breakerPlayer` | `int` (`1` or `2`) | Current turn & rack breaker |
| `currentRackNumber` | `int` | Starts at `1` |
| `inningCount` | `int` | Total match innings (or innings per rack summed) |
| `playerOneDefenses` / `playerTwoDefenses` | `int` | Defensive shots (safeties) recorded |
| `playerOneBreakAndRuns` / `playerTwoBreakAndRuns` | `int` | B&R achievements |
| `playerOneSnapWins` / `playerTwoSnapWins` | `int` | 8-on-the-Break (8-Ball) or 9-on-the-Snap (9-Ball) |
| `timeoutsUsedThisRackP1` / `P2` | `int` | Resets at the start of each new rack |
| `nineBallRackState` | `NineBallRackState` | Nullable; tracks status (`UNPOCKETED`, `PLAYER_ONE`, `PLAYER_TWO`, `DEAD` for `1..8` only — `9` spots back to `UNPOCKETED` on fouls) so rack points always satisfy `p1 + p2 + dead == pocketedValue` (`10` max/rack) |
| `rackHistory` | `List<RackRecord>` | Ordered per-rack log (`rackNumber`, `winnerPlayer`, `p1RackPts`, `p2RackPts`, `deadPts`, `runningP1Score`, `runningP2Score`, `outcomeTag`) powering rack-by-rack summaries |
| `stepUpMilestones` | `List<StepUpMilestone>` | Ordered checkpoints recording who hit target / won each time SL step-up & continue was chosen (`winnerPlayer`, `fromSl`, `toSl`, `p1Score`, `p2Score`, `inningCount`, `timestamp`) |
| `tpaEnabled` / `tpaInnings` | `boolean` / `List<TpaInningEntry>` | Optional Accu-Stats TPA turn log combined directly into an APA 8-Ball (counts shooter's group + 8-ball) or APA 9-Ball (auto-fills turn balls directly from `1..9` rack taps) match |
| `elapsedMillis` | `long` | Match elapsed time |
| `completed` / `endedEarly` | `boolean` | Winner reached target vs manually saved early |
| `winnerPlayer` | `int` | `1` or `2` (`0` while active or ended early) |
| `notes` | `String` | Optional short practice session notes (≤ 500 chars) |
| `sessionDate` | `LocalDate` | User-editable session date (`YYYY-MM-DD`, defaults to today; primary history sort key) |
| `startedAt` / `updatedAt` | `Instant` | UTC audit timestamps |

### 2.3 `ShotClockConfig` & `ShotClockStateMachine`
| Field | Type | Notes |
| :--- | :--- | :--- |
| `defaultShotSeconds` | `int` | Default `30` (presets `20`, `30`, `45`, `60`, custom `10..180`) |
| `timeoutSeconds` | `int` | Coaching timeout preset (default `60`, matching APA 1-minute coaching timeout) |
| `extensionSeconds` | `int` | Added when Extension is tapped (default `25` or `30`) |
| `unlimitedPracticeExtensions` | `boolean` | `false` by default (enforces `1` extension/player/rack); `true` unlocks unlimited practice extensions |
| `autoResetOnTurnChange` | `boolean` | `true` by default (auto-resets compact Scorekeeper shot clock when ending/advancing a turn) |
| `warningSeconds` | `int` | Amber visual/cue threshold (default `10`) |
| `criticalSeconds` | `int` | Red urgent cue threshold (default `5`) |
| `soundEnabled` / `hapticEnabled` | `boolean` | Audio & vibration alert toggles |

`ShotClockStateMachine` computes exact remaining milliseconds from injected `Clock` ticks cleanly in pure Java so countdown transitions, timeout switching, extensions, warning levels (`NORMAL`, `WARNING`, `CRITICAL`, `EXPIRED`), and pause/resume are deterministic under unit tests.

### 2.4 `Drill`, `DrillSession` & `RuleEntry`
| Entity | Key Fields | Notes |
| :--- | :--- | :--- |
| `Drill` | `id`, `name`, `skillArea`, `instructions`, `targetAttempts`, `builtIn`, `updatedAt` | Seeded 8-Ball/9-Ball practice library (`SeedData`); custom drills editable/deletable |
| `DrillSession` | `id`, `drillId`, `drillNameSnapshot`, `successCount`, `attemptCount`, `highRun`, `notes` (≤ 500 chars), `sessionDate` (`LocalDate`), `completedAt` | Tracks historical practice stats (sorted by `sessionDate` desc) and exports to CSV/JSON |
| `RuleEntry` | `id`, `topic` (`APA_EIGHT_BALL`, `APA_NINE_BALL`, `FOULS_AND_BIH`, `SCORING_AND_TIMEOUTS`, `TPA_REFERENCE`), `title`, `summary`, `keywords` | Bundled offline APA-based rules, foul reference, and TPA notation guide |

### 2.5 Accu-Stats TPA Model (`TpaMatchRecord`, `TpaInningEntry`, `TpaCalculatorEngine`)
Implements the official Accu-Stats scoring rules from `docs/AS-inst.pdf`:
- **Per-Turn Frame (`TpaInningEntry`):** `inningNumber`, `player` (`1` or `2`), `rackNumber`, `breakBallsMade`, `runBallsCredited`, `rackWon`, `endCategory` (`NONE`, `MISS`, `KICK`, `SAFETY`), `soloSafetySuccessful` (nullable `Boolean` used in 1-Player Solo TPA so `false` = `1` Safety Error and `true` = `0`), `foulCategory` (`NONE`, `POCKET_FOUL`, `NO_HIT_FOUL`), flags (`easierThanSpotShot` `n`, `preplannedSafety` `x`, `pushOut` `p`, `miscue` `q`, `kickInFirstBall`, `kickInMidRun`).
- **5-Error Engine & Analytics (`TpaCalculatorEngine`, `PracticeAnalyticsService`):** Evaluates a `List<TpaInningEntry>` cleanly from scratch (so Undo and editing never drift) to produce per-player `TpaErrorCounts` (`missErrors` `[1 or 2]`, `breakErrors`, `kickErrors`, `safetyErrors` via next-turn opponent inspection or `soloSafetySuccessful` in solo mode, and stacked `positionErrors` `5a`/`5b` respecting `n`, `x`, and circled kick-in exemptions) and exact `TPA = ballsPocketed / (ballsPocketed + totalErrors)`. `CareerTpaSummary` & `PracticeAnalyticsService` aggregate cumulative TPA (combining Solo + 1v1 + APA 8/9-Ball TPA by default, filterable by source), chronological progression, 5-error category shares, **8-Ball Avg Innings/Rack**, **9-Ball Points/Inning**, **Defenses/Match**, **Ghost Run-Out %**, and **Break Performance (`Wet %`, `Center-Park %`, `Scratch %`)** across any filtered player/source/date range over the full history of play.
- **Geometry, Export & Backup Services (`GeometryCalculatorService`, `BreakLogService`, `StatsExporter`, `BackupRestoreService`):** Pure-Java **Corner-5 (`0–80`) / Plus-2 / Mirror** bank-and-kick aim computation + **Cut-Angle / Tangent-Line** math; rack-by-rack break performance history (`BreakLogEntry`); flat 1-row-per-session CSV (incl. formatted rack/milestone summaries) + full nested JSON export via SAF; and full schema-validated JSON archive serialization/deserialization (`BackupBundle` supporting **Replace** or **Merge-by-ID** where **newer `updatedAt` wins**).
- **`TpaMatchRecord`:** `id`, `linkedMatchId` (nullable UUID pointing to a combined `MatchRecord` so Career TPA deduplicates cleanly), `sourceLabel` (`STANDALONE_SOLO`, `STANDALONE_1V1`, `APA_EIGHT_BALL`, `APA_NINE_BALL`), `disciplineLabel`, `tableSize` (`TableSize`), `playerOneProfileId` / `playerTwoProfileId` (nullable UUIDs), `playerOneName`, optional `playerTwoName` (supports solo 1-player or 2-player), `playerOneScore` / `playerTwoScore`, ordered `innings`, `endedEarly`, `completed`, `notes` (`≤ 500` chars), `sessionDate` (`LocalDate`, user-editable, defaults to today), `startedAt` / `updatedAt`.
- **Player Profiles & Text Summary (`PlayerProfile`, `MatchSummaryFormatter`):** `PlayerProfile` (`id`, `name`, `eightBallSl`, `nineBallSl`, `primaryPlayer`, `updatedAt`) persisted in `players.json` for 1-tap match/TPA setup; matches, TPA logs, and break logs linked by `profileId` dynamically resolve the profile's current `name` on rename (falling back to the stored name snapshot if the profile is deleted). `MatchSummaryFormatter` formats concise shareable plain-text recaps (live mid-match or saved) including a **rack-by-rack summary of the current score** across Match, Ghost, and TPA sessions.

---

## 3. Local Persistence (`toolbox-core.storage`)

All state lives strictly on device inside `Context.getFilesDir()/billiardtoolbox/` with `SchemaEnvelope<T>` (`schemaVersion = 1`) and `JsonStore` atomic writes (`*.tmp` + `.bak` recovery):
```text
Context.getFilesDir()/billiardtoolbox/
├── active-match.json       # Current in-progress match state & undo stack
├── match-history.json      # Completed and early-saved practice match summaries incl. Play-the-Ghost (CSV/JSON exportable via SAF)
├── tpa-active.json         # Current in-progress Accu-Stats TPA match & undo stack
├── tpa-history.json        # Saved TPA match logs & inning histories (CSV/JSON exportable via SAF)
├── break-logs.json         # Standalone & match-linked break performance log entries
├── drills.json             # Built-in + custom drills
├── drill-sessions.json     # Logged practice sessions
├── players.json            # Saved Player Profiles (names + default 8/9-Ball SLs)
├── app-settings.json       # Theme, wake lock, default table size, shot/timeout clock config
└── logs/billiardtoolbox.log  # Rotating diagnostic log (max 1 MB × 3 files)
```
- **Bounds & Full History Retention:** Undo stack capped at **50 entries**; `match-history.json`, `tpa-history.json`, `break-logs.json`, and `drill-sessions.json` retain **full local history without truncation** (only removed on explicit user delete); full JSON backup bundle exported/imported via Android SAF; notes capped at **500 characters**; player/drill names capped at **80 / 120 characters**.

---

## 4. Android UI Design (`android-app` — Java 17 + Android Views)

- **Centralized Accent Color:** Default **Tournament Cloth Blue (`SteelBlue` `#4682B4`)** defined once as `<color name="accent">#4682B4</color>` in `res/values/colors.xml` with `Theme.Material3.DayNight.NoActionBar` (`Light`, `Dark`, and `System` modes).
- **Billiard Ball Iconography (`res/drawable/` & `mipmap-*`):**
  - Adaptive launcher icon & app bar emblem featuring a crisp **8-Ball + 9-Ball pair** over Tournament Cloth Blue (`SteelBlue` `#4682B4`).
  - Vector billiard ball icons for discipline badges (solid black `8`-ball for APA 8-Ball; yellow-striped `9`-ball for APA 9-Ball), bottom-navigation/header accents, and custom `BilliardBallDrawable` / color-coded vector assets for balls `1–9` in the interactive 9-Ball rack grid (`1` Yellow, `2` Blue, `3` Red, `4` Purple, `5` Orange, `6` Green, `7` Maroon, `8` Black, `9` Yellow Stripe) with distinct `Unpocketed`, `Made P1`, `Made P2`, and `Dead` visual states.
- **Bottom Navigation (5 Primary Tabs):**
  1. **Scorekeeper:** Active APA 8-Ball, APA 9-Ball, or **Play-the-Ghost** (`6/8/9/10`-Ball) practice match board (1-tap **Saved Player Profile** picker, **Table Size** `7ft/8ft/9ft` tag, big scorecards, skill levels & race/point targets with **Interactive APA Race & `20-0` Lookup**, optional combined Accu-Stats TPA turn entry & live TPA strip for APA 8-Ball and 9-Ball, optional quick **Break Performance** tag, interactive `1–9` ball rack bar in 9-Ball, `+Inning`, `+Safety`, `Timeout`, `Undo`, compact Shot/Timeout clock strip, New Match, Save Early, **Copy / Share Summary**, and full Match History with discipline/table-size/player/date filters & CSV/JSON export).
  2. **Shot Clock:** Full-screen high-visibility countdown display (`NORMAL` / `10s Amber` / `5s Red` / `EXPIRED`), `Start/Pause`, `Reset`, `60s Timeout` mode, `+Extension`, and presets (`20s`, `30s`, `45s`, `60s`).
  3. **TPA & Analytics:** Live standalone Accu-Stats TPA match scorer (`Break Balls`, `Run Balls`, `M/K/S/Won`, `P/N`, `n/x/p/q`, Kick-In toggles), real-time 3-decimal TPA & 5-error breakdown, scrollable inning scoresheet, Undo, **Practice Analytics & Equalizer Trends Dashboard** (filterable by Player, Discipline, Table Size `7ft/8ft/9ft`, and Date Range), **Copy / Share Summary**, and full TPA History (filters + SAF CSV/JSON export).
  4. **Drills & Lab:** Drill library + custom drill editor, live hit/miss counter, high-run entry, **Break Performance Log** (standalone break tracker & stats), **Diamond System & Cut-Angle Calculator** (interactive `0–80` Corner-5 / Mirror / Plus-2 tap-to-pick sliders/diagram & `90°`/`30°` tangent guides), and flat CSV / nested JSON export.
  5. **Rules:** Discipline/topic filter chips (`All`, `APA 8-Ball`, `APA 9-Ball`, `Fouls & BIH`, `Scoring & Timeouts`, `TPA Reference`), **Interactive APA Race & `20-0` Lookup Card**, keyword search, and expandable rule cards.
- **Top App Bar Actions:** Settings (incl. **Saved Player Profiles**, default **Table Size**, **Default Startup Tab / Remember Last Tab**, and **Full Backup & Restore** `.json` via SAF) & Help / About (`Billiard ToolBox v<appVersion>+<buildNumber>`, MIT License, Open Source Licenses, Quick Help, Diagnostic Log viewer/share).
- **Lifecycle & Audio Resilience:** Supports both **Portrait and Landscape** responsive layouts (`SavedInstanceState` + atomic save after every match action), remembers last active tab cleanly across launches, holds `FLAG_KEEP_SCREEN_ON` when enabled during active match/clock, mixes Shot Clock cues cleanly without pausing background music, and uses monotonic target timestamps so countdowns never drift across rotation.

---

## 5. Build, Tooling & CI/CD

- **JDK & Build:** OpenJDK 17, Gradle Wrapper (`8.10.2`), **Spotless** (`6.25.0`, Google Java Format + `licenseHeader`), **Checkstyle** (`10.20.2`), **PMD** (`7.8.0`), **SpotBugs** (`6.0.26`), **Gradle Versions Plugin**, **ArchUnit** (`1.3.0`), **AGP** (`8.7.3`, `minSdk 26`, `targetSdk 34`), **Robolectric** (`4.14.1`).
- **Local CI/CD (`./ci.sh`) & `./update-deps.sh`:** Runs `codespell`, MIT header checks, Spotless, Checkstyle, PMD, SpotBugs, `:android-app:lint`, JUnit 5 + Robolectric tests, and builds signed `dist/billiardtoolbox-android.apk`.
- **GitHub Actions:** `.github/workflows/ci.yml` mirrors `./ci.sh` on every `push` to `main`; `.github/workflows/release.yml` builds and attaches signed `billiardtoolbox-android.apk` on `v*` tags.
