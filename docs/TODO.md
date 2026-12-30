<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — TODO & Change Tracker

Local task list and backlog for the **Billiard ToolBox** Android project.

## Next Up — Setup & GitHub Initialization
*(Already installed on Ubuntu: `git`, OpenJDK 21, `codespell`, `gradle`, and Android SDK `~/Android/Sdk` with `platforms;android-34` / `android-36` & `build-tools;34.0.0` / `36.0.0`)*

- [x] **Create GitHub Repository (`johngavel/BilliardToolBox`):** Created remote repository, connected `origin`, and pushed `main`.
- [x] **Update `/home/user/local/bin/repository.sh`:** Added `BilliardToolBox` entry (`$HOME/Android/BilliardToolBox`).
- [x] **Create persistent Android signing keystore:** Generated `~/.config/billiardtoolbox-signing/release.jks`.
- [x] **Create gitignored local config files:** `/home/user/Android/BilliardToolBox/local.properties` and `keystore.properties` (`chmod 600`).

## Phase 1 — Gradle Skeleton & CI/CD
- [x] Initialize Gradle 9.6.0 multi-module build (`settings.gradle` with `:toolbox-core` & `:android-app`, `build.gradle`, `gradle.properties`, `CHANGELOG.md`).
- [x] Configure Spotless + MIT `licenseHeader`, Checkstyle, PMD, SpotBugs, ArchUnit (`ModuleBoundaryTest`), Android Lint, and `codespell`.
- [x] Create `./ci.sh`, `./update-deps.sh`, `.github/workflows/ci.yml`, and `.github/workflows/release.yml`.

## Phase 2 — `toolbox-core` (Pure Java 21)
- [x] Implement domain models (`Discipline`, `TableSize`, `PlayerProfile`, `ApaRaceCharts`, `MatchRecord`, `RackRecord`, `StepUpMilestone`, `NineBallRackState`, `GhostMatchState`, `BreakLogEntry`, `TpaMatchRecord`, `TpaInningEntry`, `TpaErrorCounts`, `ShotClockConfig`, `Drill`, `DrillSession`, `RuleEntry`, `AppSettings`).
- [x] Implement `JsonStore` (atomic `*.tmp` + `.bak`), `LocalRepository`, and `SeedData` (default drills + embedded offline APA/TPA rulebook).
- [x] Implement services (`MatchScoringService`, `ApaEightBallEngine`, `ApaNineBallEngine`, `GhostMatchEngine`, `TpaCalculatorEngine`, `PracticeAnalyticsService`, `GeometryCalculatorService`, `BreakLogService`, `BackupRestoreService`, `MatchSummaryFormatter`, `ShotClockStateMachine`, `DrillStatsService`, `StatsExporter`, `RulesCatalog`) with Javadoc and `Clock` injection.
- [x] Add full JUnit 6 unit test suite (including `AS-inst.pdf` sample TPA match `.776` / `.563`, Ghost, Break, Diamond math, Backup/Restore Replace & Merge, `@TempDir`, fixed `Clock`) and ArchUnit verification.

## Phase 3 — `android-app` (Java 21 + Android Views)
- [x] Configure Material 3 DayNight Light/Dark theme (`#4682B4` `SteelBlue` `@color/accent`), adaptive **8-Ball + 9-Ball pair** launcher icons, and billiard-ball vector drawables (`8`-ball, `9`-ball, `1–9` rack balls, and tab icons).
- [x] Build **Scorekeeper** tab (Saved Player Profiles quick-pick, Table Size `7ft/8ft/9ft`, **Lag for First Break** table prompt + **Winner Breaks** tracking, auto-increment Inning on lag-loser bottom-of-inning turn end + `+1/-1` manual adjust, APA 8-Ball `SL 2–7` rack-only scoring & shooter's-own-group combined TPA, APA 9-Ball `SL 1–9` with rack-tap-linked TPA and `Push Out (p)` hidden in APA combined modes, 9-Ball winner SL step-up milestones, **Play-the-Ghost** solo mode, quick break tags, dead balls, defensive shots, timeouts, inline & toolbar Undo, **Copy / Share Summary**, full Match History, and persistent field labels across dialogs).
- [x] Build **Shot Clock** tab (high-contrast countdown, `60s` timeout mode, `10s`/`5..1s`/`0s` cues, `1`-extension/rack default w/ unlimited practice toggle, `autoResetOnTurnChange` on turn advance, non-interrupting audio + haptic alerts, wake lock).
- [x] Build **TPA & Analytics** tab (separate inning-by-inning Accu-Stats 1P/2P scorer & 5-error calculator per `AS-inst.pdf`, Undo, **Practice Analytics / Equalizer Trends Dashboard** w/ Table Size filter, **Copy / Share Summary**, unified lifetime TPA match history, SAF CSV/JSON export).
- [x] Build **Drills & Lab** tab (built-in 8/9-ball & custom drills, live hit/miss counter, **Break Performance Log**, **Diamond System & Cut-Angle Calculator**, trend stats, SAF CSV/JSON export).
- [x] Build **Rules & Foul Quick Reference** tab (offline APA 8-Ball / 9-Ball filters, direct **APA Race & `20-0` Charts**, & keyword search).
- [x] Build **Settings** (incl. **Saved Player Profiles**, default Table Size, & **Full Local Backup & Restore** via SAF) and **Help / About** (MIT license, version+build, rotating `logs/billiardtoolbox.log` viewer) + Robolectric SDK 34 test suite.

## Phase 4 — Release & Polish
- [x] Publish signed prerelease test tags (`v0.1.0`–`v0.1.9`) via `.github/workflows/release.yml` with GitHub Actions signing secrets configured.
- [ ] Execute [TEST_PLAN.md](TEST_PLAN.md) on a physical Android device.
- [ ] Cut `v1.0.0` release tag via `.github/workflows/release.yml` (signed `billiardtoolbox-android.apk`).
- [ ] *(Optional Public Release)* Publish `.aab` to Google Play Store per [PLAY_STORE_RELEASE.md](PLAY_STORE_RELEASE.md).

## Ideas / Future
- *(None pending — all requested practice tools are included in v1.)*

## Done
- [x] Create `/home/user/Android/BilliardToolBox` directory structure and initial documentation suite modeled on `Checklist`
