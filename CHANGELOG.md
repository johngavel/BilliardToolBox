<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# Changelog

All notable changes to **Billiard ToolBox** (`com.gavel.billiardtoolbox`) are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project uses version + build stamping (`<appVersion>+<buildNumber>`).

---

## [Unreleased]
- Physical Android device verification (`docs/TEST_PLAN.md`) and `v1.0.0` promotion.

---

## [0.1.5] — 2026-12-22

### Changed
- **JDK 21 & Android 36 Platform Toolchain:** Upgraded build toolchain and GitHub Actions workflows to **OpenJDK 21**, **Checkstyle `14.5.0`**, `compileSdk 36` (`platforms;android-36`), **JUnit `6.1.3`**, **Robolectric `4.18.1`**, **AppCompat `1.8.0`**, **Material `1.14.0`**, **Gson `2.15.0`**, **ArchUnit `1.5.1`**, and **`io.github.ben-manes.versions` `0.67.0`** (zero deprecation warnings).

---

## [0.1.4] — 2026-12-22

### Changed
- **Direct APA Race & `20-0` Charts:** Replaced the interactive dropdowns, inputs, and lookup buttons in `RulesTabView.showApaChartDialog` with direct scrollable **APA 8-Ball Race (`SL 2–7`)** and **APA 9-Ball Targets & `20-0` Split (`SL 1–9`)** tables (`APA Race & 20-0 Charts`).
- **Tests & Documentation Sync:** Added Robolectric `MainActivityTest#apaRaceChartsDialog_showsDirectChartsWithoutSpinnersOrLookupButtons` (`27` tests passing), removed unused string resources, and synchronized all project docs (`README.md`, `REQUIREMENTS.md`, `DESIGN.md`, `IMPLEMENTATION_PLAN.md`, `TRACEABILITY_MATRIX.md`, `TEST_PLAN.md`, `TODO.md`, `CHEATSHEET.md`, `PRIVACY_POLICY.md`).

---

## [0.1.3] — 2026-12-22

### Added
- **Lag for First Break (APA 8-Ball & 9-Ball):** Added pre-match lag workflow across requirements, design, rules catalog, `:toolbox-core` (`MatchSetupRequest.toInitialRecord`, `MatchRecord.withLagWinner`, `MatchScoringService.resolveLagWinner`), and Android UI (`MatchSetupAndHistoryDialogs` and `ScorekeeperTabView.renderLagCard`). Closest to the head rail wins the lag and goes/breaks first in Rack 1 (reversible with Undo).
- **Tests:** Added `ApaRaceChartsAndScoringTest#lagPending_resolvesOpeningBreakerAndFirstTurn_andSupportsUndo`, `ClockDrillsGeometryRulesTest` lag rule search assertion, and Robolectric `MainActivityTest#pendingLagMatch_showsLagWinnerPromptAndStartsFirstRackOnSelection` (`26` total tests passing).

---

## [0.1.2] — 2026-12-22

### Changed
- **Match Setup Simplification:** Removed **Custom Target P1 / P2** fields from **New Practice Match** setup so targets always use the APA Skill Level race/point charts (synced with `docs/REQUIREMENTS.md` and `docs/TRACEABILITY_MATRIX.md`).
- **Signed GitHub Release:** Published using the repository release keystore secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`) matching local `dist/` signing.

---

## [0.1.1] — 2026-12-22

### Changed
- **Persistent Field Labels Across Forms:** Added `makeFieldLabel`, `makeLabeledField`, and `addLabeledField` in `UiSupport`, adding persistent labels above pre-filled and hint-based fields in **Add / Edit Player Profile** (`Player Name`, `APA 8-Ball SL (2-7)`, `APA 9-Ball SL (1-9)`), New Match setup, TPA sessions, Scorekeeper inline turns, Drills, Geometry & Break Log, APA 9-Ball Lookup, Shot Clock custom duration, and session notes dialogs.
- **Play-the-Ghost Setup Visibility:** Grouped Player 2 Profile selector with its label so Play-the-Ghost hides both together.

### Added
- **Robolectric UI Verification:** Added `MainActivityTest#addPlayerProfileDialog_displaysPersistentLabelsForAllFields` (`24` total tests passing).

---

## [0.1.0] — 2026-12-22

### Added
- **Phase 1 — Gradle Skeleton & CI/CD:** Gradle `9.6.0` + AGP `9.5.3` wrapper, Spotless (MIT headers + Google Java Format), Checkstyle, PMD, SpotBugs, ArchUnit boundary verification, Android Lint (`warningsAsErrors = true`), `codespell`, `./ci.sh`, `./update-deps.sh`, and GitHub Actions CI/Release workflows.
- **Phase 2 — Pure-Java `:toolbox-core`:** APA 8-Ball (`SL 2–7`) & 9-Ball (`SL 1–9`, `20-0` splits, Winner Breaks, 9-ball foul spotting, Winner SL step-up milestones, and 10-point rack audit), Play-the-Ghost mode, Accu-Stats TPA calculator/service (verified against `docs/AS-inst.pdf`), Practice Analytics dashboard, Geometry/Diamond Lab math, Break Log, Drills CRUD & CSV/JSON export, offline Rules catalog, Player Profiles, atomic JSON storage, and Full Backup/Restore.
- **Phase 3 — Android Views `:android-app`:** 5-tab Material 3 DayNight UI (`#4682B4` `SteelBlue` accent), 8-Ball + 9-Ball adaptive icon & vector ball drawables, interactive 1–9 rack grid, inline Scorekeeper clock & Shot Clock + 60s timeout alerts/haptics, TPA & Equalizer analytics UI, Drills/Break/Geometry Canvas lab, offline Rules lookup, SAF export/backup/restore dialogs, `docs/TRACEABILITY_MATRIX.md`, and Robolectric SDK 34 UI/storage tests.
