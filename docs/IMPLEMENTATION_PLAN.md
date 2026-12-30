<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Implementation Plan

Phased execution plan from environment & CI/CD setup through core logic, Android Views UI, device testing, and GitHub Release deployment.

---

## Phase 0 — Environment, Signing & Local Config Setup
**Goal:** Reuse the machine's pre-installed Android/Java toolchain and create project-specific signing credentials and GitHub remote.

### Step 0.1 — Verify Shared Toolchain on Ubuntu *(Already Installed)*
- OpenJDK 21 (`java`, `javac`, `jar`, `keytool`, `jarsigner`)
- `codespell`, `gradle` (bootstraps Gradle `9.6.0` wrapper)
- Android SDK (`~/Android/Sdk` with `platform-tools`, `platforms;android-34`, `platforms;android-36`, `build-tools;34.0.0`, `build-tools;36.0.0`)

### Step 0.2 — Create Persistent Android Signing Keystore & Local Config Files
1. Generate a dedicated release keystore **outside** the repository:
   ```bash
   mkdir -p ~/.config/billiardtoolbox-signing
   keytool -genkeypair -v \
     -keystore ~/.config/billiardtoolbox-signing/release.jks \
     -alias billiardtoolbox \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
   *(Back up `~/.config/billiardtoolbox-signing/release.jks` and its password—in-place APK upgrades and Google Play uploads depend on it.)*
2. Create `/home/user/Android/BilliardToolBox/local.properties` *(gitignored)*:
   ```properties
   # Copyright (c) 2026 John J. Gavel
   # SPDX-License-Identifier: MIT

   sdk.dir=/home/user/Android/Sdk
   ```
3. Create `/home/user/Android/BilliardToolBox/keystore.properties` *(gitignored, `chmod 600`)*:
   ```properties
   # Copyright (c) 2026 John J. Gavel
   # SPDX-License-Identifier: MIT

   storeFile=/home/user/.config/billiardtoolbox-signing/release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=billiardtoolbox
   keyPassword=YOUR_KEY_PASSWORD
   ```
4. Connect GitHub repository `johngavel/BilliardToolBox` and add `BilliardToolBox` to `/home/user/local/bin/repository.sh`. *(Completed)*

---

## Phase 1 — Gradle Multi-Module Skeleton & CI/CD Pipeline — **Completed**
**Goal:** Stand up the pinned Gradle 9.6.0 wrapper, formatting, coding-standard enforcement, static analysis, spellcheck, APK packaging, and GitHub Actions workflows as the foundation for feature development.

1. **Gradle Wrapper & Root Configs:**
   - `settings.gradle` (`:toolbox-core`, `:android-app`), `./gradlew` (`9.6.0`), `gradle.properties` (`appVersion=0.1.0`, `versionCode=1`, AndroidX flags), `CHANGELOG.md`, `.codespellrc`.
   - Local auto-incrementing `build-number.properties` (gitignored) paired with `GITHUB_RUN_NUMBER` in GitHub Actions.
2. **Static Analysis & Quality Gates:**
   - Root `build.gradle`: Java 21 toolchain, **Spotless** (`8.12.0`, Google Java Format + `licenseHeader`), **Checkstyle** (`14.5.0`, `≤ 40` method LOC, `≤ 400` file LOC, `≤ 5` params, Javadoc on `toolbox-core`, no magic numbers), **PMD** (`7.8.0`, cyclomatic complexity `≤ 10`, nesting `≤ 3`), **SpotBugs** (`6.5.15`), **JUnit** (`6.1.3`), and **Gradle Versions Plugin** (`io.github.ben-manes.versions` `0.67.0`).
   - **Zero-Warning / Zero-Deprecation Gate:** `:android-app` enforces `lint { warningsAsErrors = true }` (explicitly disabling only `OldTargetApi` and `GradleDependency`), and both modules build cleanly with zero Gradle 10 deprecation warnings.
3. **Compilable Skeleton Modules:**
   - **`:toolbox-core`:** `BuildInfo`, `BuildInfoTest`, and ArchUnit (`1.5.1`) `ModuleBoundaryTest` enforcing zero Android/UI imports.
   - **`:android-app`:** AGP `9.5.3` (`applicationId "com.gavel.billiardtoolbox"`, `compileSdk 36`, `minSdk 26`, `targetSdk 34`), release signing via `keystore.properties` or `ANDROID_KEYSTORE_*` env vars, `packageApk`, `colors.xml` (`#4682B4`), `themes.xml`, `res/xml/data_extraction_rules.xml`, `res/xml/backup_rules.xml`, `MainActivity`, Android Lint (`warningsAsErrors = true`), and **Robolectric** (`4.18.1`) `MainActivityTest` (SDK 34).
4. **Local & GitHub CI/CD:**
   - **`ci.sh`:** Runs `codespell`, non-Java MIT header check, `./gradlew spotlessCheck checkstyleMain checkstyleTest pmdMain pmdTest spotbugsMain spotbugsTest :android-app:lint check`, and builds signed `dist/billiardtoolbox-android.apk`.
   - **`update-deps.sh`:** Runs `android update`, `android sdk update`, and `./gradlew dependencyUpdates`.
   - **`.github/workflows/ci.yml`:** Mirrors `./ci.sh` on every `push` to `main`.
   - **`.github/workflows/release.yml`:** Tag-triggered (`v*`) workflow building and publishing signed `billiardtoolbox-android.apk` to GitHub Releases.
   - **`docs/TRACEABILITY_MATRIX.md`:** Maps every requirement in `REQUIREMENTS.md` to design components, source files, and automated test cases.

---

## Phase 2 — `toolbox-core` (Domain Models, Rules, Timers, Storage & Core Tests) — **Completed**
**Goal:** Implement 100% of business logic and local JSON persistence in pure Java 21 with full JUnit 6 & ArchUnit unit test coverage.

1. **Models & Validation (`com.gavel.billiardtoolbox.core.model`):**
   - `ToolboxConstants`, `ValidationUtils`, `Discipline` (`APA_EIGHT_BALL`, `APA_NINE_BALL`, `PLAY_THE_GHOST`), `TableSize` (`SEVEN_FOOT`, `EIGHT_FOOT`, `NINE_FOOT`), `PlayerProfile`, `ApaRaceCharts`, `MatchRecord`, `MatchAction`, `RackRecord`, `StepUpMilestone`, `NineBallRackState`, `GhostMatchState`, `BreakLogEntry`, `TpaMatchRecord`, `TpaInningEntry`, `TpaErrorCounts`, `ShotClockConfig`, `ShotClockAlertLevel`, `Drill`, `DrillSession`, `RuleTopic`, `RuleEntry`, `AppSettings`.
2. **Local Storage & Seed Data (`com.gavel.billiardtoolbox.core.storage`):**
   - `SchemaEnvelope<T>` (`schemaVersion = 1`) + `SchemaVersionException`, Gson adapters for `Instant`/`LocalDate`.
   - `JsonStore` (atomic `*.tmp` + `.bak` recovery, UTF-8 pretty-printed JSON).
   - `SeedData` (deterministic UUIDs for built-in drills & embedded rules catalog) and `LocalRepository`.
3. **Core Services (`com.gavel.billiardtoolbox.core.service`, with Javadoc & `Clock` injection):**
   - `MatchScoringService`, `ApaEightBallEngine`, `ApaNineBallEngine`, `GhostMatchEngine` (official APA 8-Ball `SL 2–7` race matrix, APA 9-Ball `SL 1–9` targets & `20-0` match-point conversion, Play-the-Ghost `6/8/9/10`-Ball solo mode, integrated `TpaCalculatorEngine` turn tracking on 8/9-Ball, optional 9-Ball winner SL step-up & continue flow with milestone history, 9-ball rack `1–8` + `9` = `10` pt dead-ball audit, innings, defensive shots, timeouts, B&R / 8OB / 9OS, 50-entry undo stack, full match persistence & history).
   - `TpaCalculatorEngine` & `PracticeAnalyticsService` (Accu-Stats TPA formula & 5-error engine per `docs/AS-inst.pdf`, unit-tested against `.776` / `.563`, plus Equalizer trend metrics across full Match, TPA, Ghost, and Break histories).
   - `GeometryCalculatorService`, `BreakLogService`, `BackupRestoreService` & `MatchSummaryFormatter` (Corner-5 / Mirror / Plus-2 & cut-angle calculators, break performance stats, full local `.json` backup/restore with Replace or Merge-by-ID modes, and formatted Match/TPA summary text sharing).
   - `ShotClockStateMachine` (deterministic countdown, pause/resume, `Warning`/`Critical`/`Expired` thresholds, per-rack Extension accounting).
   - `DrillStatsService` & `StatsExporter` (drill CRUD, session logging, hit-rate & personal-best aggregation, RFC 4180 CSV & JSON export).
   - `RulesCatalog` (offline category filtering + keyword search across APA 8-Ball, APA 9-Ball, Fouls & BIH, Scoring/Timeouts, and TPA Reference).
4. **Testing Gate:** Comprehensive JUnit 6 unit tests (`@TempDir` + fixed `Clock`) and ArchUnit boundary tests passing `./ci.sh` locally and green on GitHub Actions.

---

## Phase 3 — `android-app` (Java 21 + Android Views) — **Completed**
**Goal:** Build the touch-friendly Android interface sharing `:toolbox-core`, verified with Robolectric JVM UI tests and Android Lint.

1. **App Shell, Theme & Utilities (`com.gavel.billiardtoolbox.android.app`):**
   - `BilliardToolBoxApp`, `AndroidPaths`, `AppSettings` (persisted via `LocalRepository`), and rotating `DiagnosticLogManager` (`logs/billiardtoolbox.log`).
   - Light (`values/colors.xml`) + Dark (`values-night/colors.xml`) palettes with centralized `#4682B4` (`SteelBlue`) accent, `Theme.Material3.DayNight.NoActionBar`, adaptive **8-Ball + 9-Ball pair** launcher icons (`mipmap-anydpi/` with `<monochrome>` layer, `mipmap-*`), and crisp billiard-ball vector drawables (`8`-ball, `9`-ball, color-coded `1–9` rack balls, and UI icons).
2. **Timer & Hardware Feedback (`com.gavel.billiardtoolbox.android.service`):**
   - `TimerController` driving live UI countdown ticks, ToneGenerator/sound cues, `Vibrator` pulse alerts, and optional `FLAG_KEEP_SCREEN_ON`.
3. **Primary Views & Dialogs (`com.gavel.billiardtoolbox.android.ui`):**
   - **Scorekeeper Screen (`ScorekeeperTabView`, `MatchSetupDialog`, `MatchHistoryDialog`):** Large player scorecards with **Saved Player Profile** quick-pick, **P1/P2 Swap**, **Lag for First Break** (`Lag at Table` prompt card or setup choice), **Table Size** (`7ft/8ft/9ft`) tag, Skill Level (`SL`) targets with **APA Race & `20-0` Charts**, **Play-the-Ghost** solo mode (`6/8/9/10`-Ball), optional combined TPA turn bar & quick break tag, breaker/turn indicator, interactive 9-ball rack grid (Made P1 / Made P2 / Dead) with `9OS`/`B&R` tags or 8-ball rack controls (`Rack Won`, `B&R`, `8OB`, `Early 8`, `Scratch on 8`), `+Inning`, `+Safety`, `Timeout`, `Undo`, compact inline Shot/Timeout clock strip, New Match setup, **Copy / Share Summary**, and full Match History. All form/dialog inputs use persistent field labels (`UiSupport.addLabeledField` / `makeLabeledField`).
   - **Shot Clock Screen:** Full-screen high-contrast countdown (`NORMAL` / `10s Amber` / `5s Red` / `EXPIRED`), `Start/Pause`, `Reset`, `60s Timeout` mode, `+Extension`, and preset pills (`20s`, `30s`, `45s`, `60s`).
   - **TPA & Analytics Screen:** Inning-by-inning Accu-Stats entry (`Break Balls`, `Run Balls`, `M/K/S/Won`, `P/N`, `n/x/p/q`, Kick-In), live 5-error & 3-decimal TPA card, scoresheet table, Undo, **Practice Analytics / Equalizer Trends Dashboard** (filterable by Player, Discipline, Table Size `7ft/8ft/9ft`, Date Range), **Copy / Share Summary**, and full TPA History (filters + SAF export).
   - **Drills & Lab Screen:** Drill list + custom drill editor, interactive hit/miss/high-run session logger, **Break Performance Log** (standalone break stats), **Diamond System & Cut-Angle Calculator**, and SAF CSV/JSON export.
   - **Rules Quick Reference Screen:** Discipline filter chips, direct **APA Race & `20-0` Charts**, live search bar, and expandable rule/foul cards.
   - **Settings & Help / About:** Theme selector (`Light/Dark/System`), **Saved Player Profiles** manager, default **Table Size**, Wake Lock, sound/haptics, shot-clock defaults, **Full Local Backup & Restore (SAF `.json`)**, `v<appVersion>+<buildNumber>`, MIT License, open-source notices, and Diagnostic Log viewer/share.
4. **Testing Gate — *Completed*:**
   - All automated tests (`:toolbox-core` JUnit 6/ArchUnit tests + `:android-app` Robolectric SDK 34 tests — see [TRACEABILITY_MATRIX.md](TRACEABILITY_MATRIX.md) for current counts), `:android-app:lint` (`warningsAsErrors = true`), Spotless, Checkstyle `14.5.0`, PMD, SpotBugs, `-Werror`, `codespell`, `verifyThirdPartyNotices`, `generateJavadoc`, and signed `dist/billiardtoolbox-android.apk` pass cleanly in `./ci.sh` and `.github/workflows/ci.yml`.

---

## Phase 4 — Physical Device Acceptance & `v1.0.0` GitHub Release — **In Progress (`v0.1.9` Test Release Published)**
**Goal:** Verify all features on a physical Android device and publish the first official release APK.

1. **Test Release Baseline (`v0.1.0`–`v0.1.9`) — *Completed*:** Tagged and pushed `v0.1.9` (`appVersion=0.1.9`, `versionCode=10`, `CHANGELOG.md`) triggering `.github/workflows/release.yml` for signed GitHub Release testing.
2. Complete `docs/TEST_PLAN.md` on a physical Android device (`adb install -r dist/billiardtoolbox-android.apk`).
3. Bump `appVersion` (`1.0.0`) & `versionCode` in `gradle.properties`, update `CHANGELOG.md`, commit & push (`ci.yml` green).
4. Tag `v1.0.0` and push to trigger `.github/workflows/release.yml` publishing `billiardtoolbox-android.apk`.

---

## Phase 5 — Google Play Store Release *(Optional Public Distribution)*
**Goal:** Publish `Billiard ToolBox` (`com.gavel.billiardtoolbox`) on Google Play following `docs/PLAY_STORE_RELEASE.md`.
