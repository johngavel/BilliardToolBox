<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Architecture & Design

> Status: **Draft (Pre-Phase 1)** — Architecture and module boundaries defined; implementation begins after GitHub setup and Phase 1 skeleton.

---

## 1. System Architecture

Multi-module Gradle Java 17 Android project separating pure-Java domain/storage logic from Android Views UI:

### 1.1 Repository Layout *(Planned)*
```text
BilliardToolBox/
├── .github/workflows/
│   ├── ci.yml                  # Mirrors local ./ci.sh checks on every push to main
│   └── release.yml             # Tag-triggered (v*) build for signed release APK
├── docs/
│   ├── CHEATSHEET.md
│   ├── CODING_STANDARDS.md
│   ├── DESIGN.md
│   ├── IMPLEMENTATION_PLAN.md
│   ├── PLAY_STORE_RELEASE.md   # Google Play Store (.aab) publishing guide
│   ├── PRIVACY_POLICY.md       # Offline-first privacy policy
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
│       │   ├── model/          # Discipline, MatchState, RackRecord, ShotClockConfig, Drill, DrillSession, RuleEntry, AppSettings
│       │   ├── service/        # MatchScoringService, StraightPoolEngine, ShotClockStateMachine, DrillStatsService, RulesCatalog, StatsExporter
│       │   └── storage/        # JsonStore (atomic writes + .bak), LocalRepository, SeedData, SchemaEnvelope
│       └── test/java/com/gavel/billiardtoolbox/core/   # JUnit 5 unit + ArchUnit boundary tests
├── android-app/
│   ├── build.gradle            # AGP (applicationId "com.gavel.billiardtoolbox", minSdk 26, targetSdk 34), signing config, Android Lint
│   └── src/
│       ├── main/AndroidManifest.xml
│       ├── main/java/com/gavel/billiardtoolbox/android/
│       │   ├── MainActivity.java       # Single-activity or bottom-nav shell across Scorekeeper, Clock, Drills, Rules
│       │   ├── app/            # BilliardToolBoxApp, AndroidPaths, AndroidPreferences, DiagnosticLogManager
│       │   ├── service/        # TimerController (main-thread / Handler countdown + Sound/Vibration cues)
│       │   └── ui/             # Fragments/Views + RecyclerView adapters + dialogs (Scorekeeper, ShotClock, Drills, Rules, Settings, HelpAbout)
│       ├── main/res/           # layouts, menus, vector drawables, raw rules JSON (or Java catalog), values/ + values-night/ colors & DayNight theme, mipmap-*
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

All persisted records use UUID strings for `id`, UTC ISO-8601 timestamps (`Instant`), and immutable snapshots / validation helpers (`ToolboxConstants`, `ValidationUtils`).

### 2.1 `Discipline` (Enum)
- `EIGHT_BALL` ("8-Ball")
- `NINE_BALL` ("9-Ball")
- `TEN_BALL` ("10-Ball")
- `STRAIGHT_POOL` ("14.1 Straight Pool")

### 2.2 `MatchRecord` & `MatchAction`
| Field | Type | Notes |
| :--- | :--- | :--- |
| `id` | `String` (UUID) | Primary key |
| `discipline` | `Discipline` | Game format |
| `playerOneName` | `String` | Non-blank, trimmed, ≤ 80 chars |
| `playerTwoName` | `String` | Non-blank, trimmed, ≤ 80 chars |
| `targetScore` | `int` | Race-to racks (8/9/10-Ball) or target points (14.1) |
| `playerOneScore` | `int` | Current racks or points |
| `playerTwoScore` | `int` | Current racks or points |
| `activePlayer` | `int` (`1` or `2`) | Current shooter / turn indicator |
| `breakerPlayer` | `int` (`1` or `2`) | Opening or current rack breaker |
| `inningCount` | `int` | Completed innings |
| `playerOneHighRun` | `int` | Used primarily in 14.1 Straight Pool |
| `playerTwoHighRun` | `int` | Used primarily in 14.1 Straight Pool |
| `playerOneConsecutiveFouls` | `int` | Triggers 3-foul `-15` alert in 14.1 |
| `playerTwoConsecutiveFouls` | `int` | Triggers 3-foul `-15` alert in 14.1 |
| `objectBallsRemaining` | `int` | `1..15` for 14.1 rack management |
| `elapsedMillis` | `long` | Accumulated match timer duration |
| `completed` | `boolean` | True once target score reached or match finalized |
| `winnerPlayer` | `int` (`0`, `1`, `2`) | `0` while active |
| `startedAt` / `updatedAt` | `Instant` | UTC timestamps |

### 2.3 `ShotClockConfig` & `ShotClockState`
| Field | Type | Notes |
| :--- | :--- | :--- |
| `defaultShotSeconds` | `int` | e.g., `30`, `35`, `45`, `60` (`10..180`) |
| `breakOrPushSeconds` | `int` | Optional longer first-shot limit (`10..180`) |
| `extensionSeconds` | `int` | Added when Extension is tapped (default `30`) |
| `extensionsPerRack` | `int` | Allowed extensions per player per rack (default `1`) |
| `warningSeconds` | `int` | Amber visual/cue threshold (default `10`) |
| `criticalSeconds` | `int` | Red urgent cue threshold (default `5`) |
| `soundEnabled` | `boolean` | Audio alert toggle |
| `hapticEnabled` | `boolean` | Vibration pulse toggle |

`ShotClockStateMachine` computes exact remaining milliseconds from injected `Clock` / monotonic elapsed ticks cleanly in pure Java so countdown transitions, extensions, warning states (`NORMAL`, `WARNING`, `CRITICAL`, `EXPIRED`), and pause/resume behavior are deterministic under unit tests.

### 2.4 `Drill` & `DrillSession`
| Entity | Key Fields | Notes |
| :--- | :--- | :--- |
| `Drill` | `id`, `name`, `skillArea`, `instructions`, `targetAttempts`, `builtIn`, `updatedAt` | Default library seeded via deterministic UUIDs (`SeedData`); custom drills editable/deletable |
| `DrillSession` | `id`, `drillId`, `drillNameSnapshot`, `successCount`, `attemptCount`, `highRun`, `notes` (≤ 500 chars), `completedAt` | Stores historical attempts and calculates success % and personal bests |

### 2.5 `RuleEntry`
| Field | Type | Notes |
| :--- | :--- | :--- |
| `id` | `String` | Stable identifier |
| `discipline` | `RuleTopic` | `EIGHT_BALL`, `NINE_BALL`, `TEN_BALL`, `STRAIGHT_POOL`, `GENERAL` |
| `title` | `String` | Concise rule or foul title |
| `summary` | `String` | Clear at-the-table ruling & ball-in-hand consequence |
| `keywords` | `List<String>` | Search terms for instant offline filtering |

---

## 3. Local Persistence (`toolbox-core.storage`)

All user state lives strictly on device inside `Context.getFilesDir()/billiardtoolbox/` with `SchemaEnvelope<T>` (`schemaVersion = 1`) and `JsonStore` atomic writes (`*.tmp` + `.bak` recovery):
```text
Context.getFilesDir()/billiardtoolbox/
├── active-match.json       # Current in-progress match state & undo history
├── match-history.json      # Completed match summaries
├── drills.json             # Built-in + user-defined drills
├── drill-sessions.json     # Logged practice sessions
├── app-settings.json       # Theme, keep-screen-on, default shot-clock config
└── logs/billiardtoolbox.log  # Rotating diagnostic log (max 1 MB × 3 files)
```
- **Memory & Bounds:** Undo stack capped at **50 entries**; match history retains up to **500** saved matches cleanly; notes capped at **500 characters**; player/drill names capped at **80 / 120 characters**.

---

## 4. Android UI Design (`android-app` — Java 17 + Android Views)

### 4.1 Theme & Navigation
- **Centralized Accent Color:** Default **Tournament Felt Green (`#1F6F54`)** defined once as `<color name="accent">#1F6F54</color>` in `res/values/colors.xml` paired with `Theme.Material3.DayNight.NoActionBar` (`Light`, `Dark`, and `System` modes persisted in preferences).
- **Primary Navigation:** Bottom Navigation bar with 4 primary destinations so every tool is one tap away at the pool table:
  1. **Scorekeeper** (Active match board, +1 / Foul / Rack Won / Undo, embedded compact shot clock toggle, New Match, Match History)
  2. **Shot Clock** (Full-screen high-visibility countdown display, `Start/Pause`, `Reset`, `+Extension`, preset selector, audio/haptic controls)
  3. **Drills** (Drill catalog + custom drill editor, interactive hit/miss counter, per-drill summary stats, session log, CSV/JSON SAF export)
  4. **Rules** (Discipline filter chips `All | 8-Ball | 9-Ball | 10-Ball | 14.1 | General`, search input, expandable rule cards)
- **Top App Bar Actions:** Settings & Help / About (`Billiard ToolBox v<appVersion>+<buildNumber>`, MIT License, Open Source Licenses, Quick Help, Diagnostic Log viewer/share).

### 4.2 Hardware & Lifecycle Behavior
- **Wake Lock (`FLAG_KEEP_SCREEN_ON`):** Automatically held when the user enables "Keep screen on during match/clock" and a match or running shot clock is foregrounded.
- **Rotation & Background Safety:** Shot clock stores target end-timestamp / remaining delta so rotating the phone or briefly backgrounding never drifts the timer; active match state writes atomically on every action.

---

## 5. Build, Tooling & CI/CD

### 5.1 Build & Quality Plugins
- **JDK:** OpenJDK 17
- **Build & Quality:** Gradle Wrapper (`8.10.2`), **Spotless** (`6.25.0`, Google Java Format + `licenseHeader`), **Checkstyle** (`10.20.2`), **PMD** (`7.8.0`), **SpotBugs** (`6.0.26`), **Gradle Versions Plugin** (`dependencyUpdates`), **ArchUnit** (`1.3.0`)
- **Libraries (`toolbox-core`):** Gson (pretty-printed JSON), JUnit 5, ArchUnit
- **Libraries (`android-app`):** AGP (`8.7.3`, `applicationId "com.gavel.billiardtoolbox"`, `minSdk 26`, `targetSdk 34`), AndroidX (`AppCompat`, `RecyclerView`, `Material`), Robolectric (`4.14.1`)

### 5.2 Local CI/CD (`./ci.sh`) & GitHub Actions
- **`./ci.sh`:** Increments `buildNumber` in gitignored `build-number.properties`, runs `codespell`, verifies MIT copyright headers on non-Java files, runs `spotlessCheck`, `checkstyleMain`/`Test`, `pmdMain`/`Test`, `spotbugsMain`/`Test`, `:android-app:lint`, and `check` (including ArchUnit and Robolectric tests), and packages signed `dist/billiardtoolbox-android.apk`.
- **`./update-deps.sh`:** Updates Android CLI/SDK packages (`android update`, `android sdk update`) and checks Gradle/library updates (`./gradlew dependencyUpdates`).
- **`.github/workflows/ci.yml`:** Mirrors local `./ci.sh` verification on every `push` to `main` using `GITHUB_RUN_NUMBER`.
- **`.github/workflows/release.yml`:** Triggered on `v*` tags; builds and attaches signed `billiardtoolbox-android.apk` (via `ANDROID_KEYSTORE_*` secrets) to the GitHub Release.
