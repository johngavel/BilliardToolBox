<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — TODO & Change Tracker

Local task list and backlog for the **Billiard ToolBox** Android project.

## Next Up — Setup & GitHub Initialization
*(Already installed on Ubuntu: `git`, OpenJDK 17, `codespell`, `gradle`, and Android SDK `~/Android/Sdk` with `platforms;android-34` & `build-tools;34.0.0`)*

- [x] **Create GitHub Repository (`johngavel/BilliardToolBox`):** Created remote repository; connecting `origin` and updating `/home/user/local/bin/repository.sh`.
- [x] **Update `/home/user/local/bin/repository.sh`:** Added `BilliardToolBox` entry (`$HOME/Android/BilliardToolBox`).
- [ ] **Create persistent Android signing keystore:** Generate `~/.config/billiardtoolbox-signing/release.jks` (`alias: billiardtoolbox`).
- [ ] **Create gitignored local config files:** `/home/user/Android/BilliardToolBox/local.properties` (`sdk.dir=/home/user/Android/Sdk`) and `keystore.properties` (`chmod 600`).

## Phase 1 — Gradle Skeleton & CI/CD
- [ ] Initialize Gradle 8.10.2 multi-module build (`settings.gradle` with `:toolbox-core` & `:android-app`, `build.gradle`, `gradle.properties`, `CHANGELOG.md`).
- [ ] Configure Spotless + MIT `licenseHeader`, Checkstyle, PMD, SpotBugs, ArchUnit (`ModuleBoundaryTest`), Android Lint, and `codespell`.
- [ ] Create `./ci.sh`, `./update-deps.sh`, `.github/workflows/ci.yml`, and `.github/workflows/release.yml`.

## Phase 2 — `toolbox-core` (Pure Java 17)
- [ ] Implement domain models (`Discipline`, `ApaRaceCharts`, `MatchRecord`, `NineBallRackState`, `ShotClockConfig`, `Drill`, `DrillSession`, `RuleEntry`, `AppSettings`).
- [ ] Implement `JsonStore` (atomic `*.tmp` + `.bak`), `LocalRepository`, and `SeedData` (default drills + embedded offline APA rulebook).
- [ ] Implement services (`MatchScoringService`, `ApaEightBallEngine`, `ApaNineBallEngine`, `ShotClockStateMachine`, `DrillStatsService`, `StatsExporter`, `RulesCatalog`) with Javadoc and `Clock` injection.
- [ ] Add full JUnit 5 unit test suite (`@TempDir`, fixed `Clock`) and ArchUnit verification.

## Phase 3 — `android-app` (Java 17 + Android Views)
- [ ] Configure Material 3 DayNight Light/Dark theme (`@color/accent`), adaptive launcher icons, and vector drawables.
- [ ] Build **Scorekeeper** tab (APA 8-Ball `SL 2–7` & 9-Ball `SL 1–9`, dead balls, innings, defensive shots, timeouts, Undo stack, Match History).
- [ ] Build **Shot Clock & Match Timer** tab (high-contrast countdown, `60s` timeout mode, `10s`/`5s` cues, Extension, haptic/audio alerts, wake lock).
- [ ] Build **Drills & Session Stats** tab (built-in 8/9-ball & custom drills, live hit/miss counter, trend stats, SAF CSV/JSON export).
- [ ] Build **Rules & Foul Quick Reference** tab (offline APA 8-Ball / 9-Ball filters & keyword search).
- [ ] Build **Settings** and **Help / About** (MIT license, version+build, rotating `logs/billiardtoolbox.log` viewer) + Robolectric SDK 34 test suite.

## Phase 4 — Release & Polish
- [ ] Execute [TEST_PLAN.md](TEST_PLAN.md) on a physical Android device.
- [ ] Cut `v1.0.0` release tag via `.github/workflows/release.yml` (signed `billiardtoolbox-android.apk`).
- [ ] *(Optional Public Release)* Publish `.aab` to Google Play Store per [PLAY_STORE_RELEASE.md](PLAY_STORE_RELEASE.md).

## Ideas / Future
- [ ] 5-match APA team match lineup / total team point sheet tracker (local-only).
- [ ] Aiming / cut-angle / throw geometry calculator tool.
- [ ] Local JSON backup archive export/restore across app reinstalls (via Android Storage Access Framework).

## Done
- [x] Create `/home/user/Android/BilliardToolBox` directory structure and initial documentation suite modeled on `Checklist`
