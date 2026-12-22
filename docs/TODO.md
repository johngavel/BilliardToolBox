<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — TODO & Change Tracker

Local task list and backlog for the **Billiard ToolBox** Android project.

## Next Up — Setup & GitHub Initialization
*(Already installed on Ubuntu: `git`, OpenJDK 17, `codespell`, `gradle`, and Android SDK `~/Android/Sdk` with `platforms;android-34` & `build-tools;34.0.0`)*

- [x] **Create GitHub Repository (`johngavel/BilliardToolBox`):** Created remote repository, connected `origin`, and pushed `main`.
- [x] **Update `/home/user/local/bin/repository.sh`:** Added `BilliardToolBox` entry (`$HOME/Android/BilliardToolBox`).
- [ ] **Create persistent Android signing keystore:** Generate `~/.config/billiardtoolbox-signing/release.jks` (`alias: billiardtoolbox`).
- [ ] **Create gitignored local config files:** `/home/user/Android/BilliardToolBox/local.properties` (`sdk.dir=/home/user/Android/Sdk`) and `keystore.properties` (`chmod 600`).

## Phase 1 — Gradle Skeleton & CI/CD
- [ ] Initialize Gradle 8.10.2 multi-module build (`settings.gradle` with `:toolbox-core` & `:android-app`, `build.gradle`, `gradle.properties`, `CHANGELOG.md`).
- [ ] Configure Spotless + MIT `licenseHeader`, Checkstyle, PMD, SpotBugs, ArchUnit (`ModuleBoundaryTest`), Android Lint, and `codespell`.
- [ ] Create `./ci.sh`, `./update-deps.sh`, `.github/workflows/ci.yml`, and `.github/workflows/release.yml`.

## Phase 2 — `toolbox-core` (Pure Java 17)
- [ ] Implement domain models (`Discipline`, `TableSize`, `PlayerProfile`, `ApaRaceCharts`, `MatchRecord`, `RackRecord`, `StepUpMilestone`, `NineBallRackState`, `GhostMatchState`, `BreakLogEntry`, `TpaMatchRecord`, `TpaInningEntry`, `TpaErrorCounts`, `ShotClockConfig`, `Drill`, `DrillSession`, `RuleEntry`, `AppSettings`).
- [ ] Implement `JsonStore` (atomic `*.tmp` + `.bak`), `LocalRepository`, and `SeedData` (default drills + embedded offline APA/TPA rulebook).
- [ ] Implement services (`MatchScoringService`, `ApaEightBallEngine`, `ApaNineBallEngine`, `GhostMatchEngine`, `TpaCalculatorEngine`, `PracticeAnalyticsService`, `GeometryCalculatorService`, `BreakLogService`, `BackupRestoreService`, `MatchSummaryFormatter`, `ShotClockStateMachine`, `DrillStatsService`, `StatsExporter`, `RulesCatalog`) with Javadoc and `Clock` injection.
- [ ] Add full JUnit 5 unit test suite (including `AS-inst.pdf` sample TPA match `.776` / `.563`, Ghost, Break, Diamond math, Backup/Restore Replace & Merge, `@TempDir`, fixed `Clock`) and ArchUnit verification.

## Phase 3 — `android-app` (Java 17 + Android Views)
- [ ] Configure Material 3 DayNight Light/Dark theme (`#4682B4` `SteelBlue` `@color/accent`), adaptive **8-Ball + 9-Ball pair** launcher icons, and billiard-ball vector drawables (`8`-ball, `9`-ball, `1–9` rack balls, and tab icons).
- [ ] Build **Scorekeeper** tab (Saved Player Profiles quick-pick, Table Size `7ft/8ft/9ft`, **Winner Breaks** tracking, auto-increment Inning on Player 2 turn end + `+1/-1` manual adjust, APA 8-Ball `SL 2–7` rack-only scoring & shooter's-own-group combined TPA, APA 9-Ball `SL 1–9` with rack-tap-linked TPA and `Push Out (p)` hidden in APA combined modes, 9-Ball winner SL step-up milestones, **Play-the-Ghost** solo mode, quick break tags, dead balls, defensive shots, timeouts, Undo stack, **Copy / Share Summary**, full Match History).
- [ ] Build **Shot Clock & Match Timer** tab (high-contrast countdown, `60s` timeout mode, `10s`/`5s` cues, `1`-extension/rack default w/ unlimited practice toggle, `autoResetOnTurnChange` on turn advance, non-interrupting audio + haptic alerts, wake lock).
- [ ] Build **TPA & Analytics** tab (separate inning-by-inning Accu-Stats 1P/2P scorer & 5-error calculator per `AS-inst.pdf`, Undo, **Practice Analytics / Equalizer Trends Dashboard** w/ Table Size filter, **Copy / Share Summary**, unified lifetime TPA match history, SAF CSV/JSON export).
- [ ] Build **Drills & Lab** tab (built-in 8/9-ball & custom drills, live hit/miss counter, **Break Performance Log**, **Diamond System & Cut-Angle Calculator**, trend stats, SAF CSV/JSON export).
- [ ] Build **Rules & Foul Quick Reference** tab (offline APA 8-Ball / 9-Ball filters, **Interactive APA Race & `20-0` Lookup Card**, & keyword search).
- [ ] Build **Settings** (incl. **Saved Player Profiles**, default Table Size, & **Full Local Backup & Restore** via SAF) and **Help / About** (MIT license, version+build, rotating `logs/billiardtoolbox.log` viewer) + Robolectric SDK 34 test suite.

## Phase 4 — Release & Polish
- [ ] Execute [TEST_PLAN.md](TEST_PLAN.md) on a physical Android device.
- [ ] Cut `v1.0.0` release tag via `.github/workflows/release.yml` (signed `billiardtoolbox-android.apk`).
- [ ] *(Optional Public Release)* Publish `.aab` to Google Play Store per [PLAY_STORE_RELEASE.md](PLAY_STORE_RELEASE.md).

## Ideas / Future
- *(None pending — all requested practice tools are included in v1.)*

## Done
- [x] Create `/home/user/Android/BilliardToolBox` directory structure and initial documentation suite modeled on `Checklist`
