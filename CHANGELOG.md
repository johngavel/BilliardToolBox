<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# Changelog

All notable changes to **Billiard ToolBox** (`com.gavel.billiardtoolbox`) are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project uses version + build stamping (`<appVersion>+<buildNumber>`).

---

## [Unreleased]
- Physical Android device verification (`docs/TEST_PLAN.md`) and `v1.0.0` promotion.
- **Template Backports (`minSdk 26` Core Safety, M3 Surface Tokens & Backup Guard):** Replaced Android API 33/34 `Files.readString`/`writeString`/`Path.of` and 21 `Stream#toList()` calls across `:toolbox-core` with API 26 equivalents, added `JsonStore.backupIfSafe` & `recoverFromBackup` suppressed error chaining, added Material 3 `colorSurfaceContainer*`/`colorOutline*`/`colorError` tokens and `@color/accent_text` for Light/Dark dialogs and outlined controls, and added injectable `Clock` support to `DiagnosticLogManager`.

---

## [0.1.9] — 2026-12-30

### Added
- **Third-Party Open-Source Licenses (`BUG-115`, `BUG-124`):** Added verbatim `config/licenses/APACHE-2.0.txt`, `THIRD_PARTY_NOTICES.md`, and `:android-app:generateThirdPartyNotices` + `:android-app:verifyThirdPartyNotices` resolving real runtime JAR/AAR artifacts (`56` libraries) from `releaseRuntimeClasspath`, verifying each Maven POM license offline, and bundling `assets/third_party_notices.txt` with an **Open-Source Licenses** viewer in `AboutAndLogsDialog`.
- **Automated Regression Tests (`121` Total Passing):** Added `ReviewRound3CoreTest` (`5` core tests) and `ReviewRound3UiTest` (`7` Android UI tests) (`60` `:toolbox-core` + `61` `:android-app` tests).

### Changed
- **Shot Clock Refinements (`BUG-116`, `BUG-117`, `BUG-137`):** Removed `Match Elapsed: MM:SS` and `Reset Match Timer` from the Shot Clock tab (keeping elapsed match timing in Scorekeeper), added per-second audio and haptic countdown ticks at `5, 4, 3, 2, 1` seconds remaining across both Shot Clock and `60s` Coaching Timeout, updated the Shot Clock Cue Alerts readout to show both Sound and Vibrate state, and updated the Settings sound label.
- **9-Ball Pocketed Ball Readability & Inline Undo (`BUG-118`, `BUG-119`, `BUG-127`):** Dimmed pocketed 9-ball bodies (`35%` opacity) while keeping the highlight ring bright, added color-matched `P1` (green) / `P2` (blue) ball labels with `Ball <N>` captions, placed an inline `Undo` button next to `Next Turn (<Opponent>)` in Standard 8-Ball and 9-Ball Scorekeeper, and synchronized `TimerController` on Scorekeeper Undo (canceling undone `60s` timeouts and resetting shot clock on player change).

### Fixed
- **Full 4-Layer Audit Fixes (`BUG-120`–`BUG-137`):** Synchronized `LocalRepository.saveTimerState(null)` via `JsonStore.deleteWithBackup`, made `BilliardToolBoxApp.PendingExport` token/payload updates atomic with async cache cleanup and Activity lifecycle guards on `MainActivity.launchExport`, flushed unlogged 9-Ball TPA balls on early archive, fixed `ShotClockStateMachine.updateConfig` mid-shot `shotDurationSeconds` retention and `TimerController.start()` pause/resume cue skipping, disabled `Dry Break` whenever balls are counted and locked Standalone TPA `Break Balls`/`Dry Break` to opening break turns, unified `MatchHistoryDialog` `Win %` side attribution via `PracticeAnalyticsService.resolveTrackedMatchSide` (excluding `generic` and Ghost slots), enforced `nextEligibleStepUpSkillLevel` completion/winner guards and `StepUpMilestone` `toSl > fromSl`, padded 1-char `JsonStore` temp prefixes, fixed `android-app/build.gradle` release signing fallback, dimmed disabled `Undo Turn` and `BallStepper` bounds, converted `GeometryDiagramViews` to `dp`/`sp` scaling, strictly validated 9-Ball TPA Break Balls input, and synced `REQUIREMENTS.md`, `DESIGN.md`, `TEST_PLAN.md`, `TRACEABILITY_MATRIX.md`, `TODO.md`, `IMPLEMENTATION_PLAN.md`, `CODING_STANDARDS.md`, and `README.md`.

---

## [0.1.8] — 2026-12-28

### Added
- **Extended Headless Mockup Suite (`UiExtendedMockupTest`):** Expanded visual regression coverage to **37** `1080×2400` PNG mockups covering Dark Mode, post-break turns, 9-Ball completion + SL Step-Up, expanded TPA modifiers, Geometry/Charts/Analytics/Settings dialogs, and Shot Clock Warning/Critical/60s Timeout states.
- **Automated Regression Tests (`106` Total Passing):** Added `ReviewRound2CoreTest` (`3` core tests) and `ReviewRound2UiTest` (`3` Android UI tests), plus expanded `ScorekeeperAndTpaUxRegressionTest` (`55` `:toolbox-core` + `51` `:android-app` tests).

### Changed
- **Active-Shooter-Only Scorekeeper & Turn vs Rack Separation (`BUG-081`–`BUG-088`):** Removed `Credit Opponent` tap mode in 9-Ball, separated `End Turn` vs `End Rack` sections with dividers across Standard and Combined TPA modes, scoped scoring/safety/timeout actions to the active shooter, hid break-only tags (`8OB`/`B&R`/`Scratch on 8OB`/9-Ball tags) after opening break, consolidated Standard 8-Ball foul losses into a single danger-styled `8-Ball Loss` picker, added the `SHOOTING` accent pill badge, compacted the Scorekeeper header with `48dp` inning steppers, and removed the duplicate bottom `Undo` button.
- **UI Polish & Consistency (`BUG-089`–`BUG-096`, `BUG-110`, `BUG-112`–`BUG-113`):** Themed Material 3 `BottomNavigationView` active pill with `@color/accent_pill_bg` (`SteelBlue`), added `End Turn`/`End Rack` separation + `SHOOTING` pill badge to Standalone TPA, disabled and dimmed Shot Clock `+Extension` when unavailable and Scorekeeper `TO` at `0` remaining timeouts, dimmed disabled inning steppers, removed duplicate `Save & Archive` on completed matches, fixed `Snap (9OS)` label and danger button styling across all Discard/Delete/Clear actions, fixed Geometry Lab `"Aim"`/`"Cue"` label offsets and TalkBack descriptions, prevented `SL 7` clipping in the 8-Ball Race Chart, added persistent labels and singular/plural formatting across Analytics/Scorekeeper/TPA, and aligned spinner layouts.

### Fixed
- **Core, Lifecycle, Persistence & Build Audit (`BUG-097`–`BUG-109`, `BUG-111`, `BUG-114`):** Fixed `TimerController.addListener()` to resume ticking after Activity relaunch, replaced `packageApk` `Copy` task with `DefaultTask` so `-PrequireReleaseSigning=true` cannot be bypassed by `@SkipWhenEmpty`, synchronized `JsonStore` with unique temp files and a modal restore progress lock, offloaded full backup export & SAF cache staging off the Main Thread with token-guarded cleanup, disabled `Break Balls` on non-break Combined APA 8-Ball TPA turns, preserved default Player 1 saved profile in Play-the-Ghost setup, guarded `DialogLifecycleHelper` against finishing/destroyed Activities and tracked all remaining dialogs (with `ScrollView` + validation retention on all 8 edit/save dialogs), updated 9-Ball SL Step-Up to jump to the lowest SL whose official target exceeds custom-target scores, fixed `recordCombinedTpaTurn` `newRack` detection and `TpaTurnRequest`/`TpaInningEntry` `rackWon` invariant, fixed `UiSupport.formatTpa` rounding near `1.000`, enforced strict numeric validation in `MatchSetupDialog`, fixed `MatchHistoryDialog` Win % attribution for filtered/Primary-User matches, added negative `elapsedMillis` / Ghost `Break Scratch` / `StatsExporter` null-list guards, and synced all documentation.

---

## [0.1.7] — 2026-12-27

### Added
- **Headless Visual UI Mockup Suite (`UiMockupTest`):** Added Robolectric Native Graphics (`1080×2400`, `w360dp-h800dp-xxhdpi`) layout mockups generating 19 PNG previews into `android-app/build/mockups/`.
- **Complete HTML Javadoc Generation (`generateJavadoc`):** Wired per-module (`:toolbox-core:javadoc`, `:android-app:javadoc`) and unified complete HTML Javadoc (`build/docs/javadoc/index.html`, `-Xdoclint:all,-missing`, `-Werror`) into `./ci.sh`, `.github/workflows/ci.yml`, and `.github/workflows/release.yml`.
- **Regression Tests (`90` Total Passing, `72.8%` JaCoCo Line Coverage):** Added `ScorekeeperAndTpaUxRegressionTest`, `CodeReviewV2RegressionTest`, and `CodeReviewV2UiRegressionTest` (`52` `:toolbox-core` + `38` `:android-app` tests).

### Changed
- **Scorekeeper & Linked TPA UX (`BUG-063`–`BUG-069`):** Made inline Shot Clock optional in Match Setup (unchecked by default, hidden during match when off), replaced `"* "` prefixes on 9-Ball mode/rack-tag buttons with filled accent highlights, replaced the `"Reset Ball"` mode with direct second-tap ball reset, replaced numeric Break/Run Ball inputs with tactile `48dp` `-` / `+` steppers (greyed out when auto-filled in 9-Ball), replaced stacked TPA modifier checkboxes with a collapsible 2-column chip panel + `?` guide dialog, moved 8-Ball `Stalemate Rack (X)` underneath `Won Rack (*)` in Combined TPA mode, and tightened button padding to prevent mid-word wraps on `360dp` phones.

### Fixed
- **Code Review Audit (`BUG-070`–`BUG-080`):** Started the elapsed match timer automatically on match start even when inline Shot Clock is disabled, stripped legacy `"generic"` / `"Generic"` profiles prior to `BackupBundle` deserialization, auto-credited unlogged Combined 9-Ball TPA pocketed balls with `0` errors on Stalemate Rack, omitted `"Generic"` from Player 1 in Play-the-Ghost setup, preserved in-progress Combined TPA draft inputs across Scorekeeper re-renders, released `ToneGenerator` cleanly in lifecycle hooks, offloaded SAF I/O / backup restore / rotated log reads off the Main Thread, prevented `WindowLeaked` dialogs and preserved 9-Ball mode/tag & live Drill counter drafts across rotation, kept invalid form dialogs open on validation error, added explicit null-stream SAF errors and `Replace All` confirmation, fixed neutral win-rate labeling in Match History, and aligned release CI and documentation.

---

## [0.1.6] — 2026-12-25

### Added
- **Official 2026 APA Stalemate Rack Scoring:** Added confirmation-guarded **Stalemate (`X`)** rack scoring for APA 8-Ball (excludes stalemated rack innings & defenses via persisted `RackBaseline`, keeps same breaker) and APA 9-Ball (preserves earned points/innings/defenses, marks remaining balls Dead totaling `10` pts, keeps same breaker) with full Undo and summary/CSV support.
- **Built-In `generic` Untracked Opponent ID:** Reserved built-in `generic` (`Generic`) option in 1v1 Match Setup and 2P TPA Setup so personal match/TPA history is preserved while excluding generic opponents from saved profiles, solo modes, Break Logs, player search filters, and default Analytics attribution.
- **Comprehensive Regression Test Suite & Tracker:** Added `BUGS.md` (resolving and verifying `BUG-001` through `BUG-062`) and expanded automated coverage from `27` to **`71` passing tests** (`47` `:toolbox-core` JUnit 6/ArchUnit + `24` `:android-app` Robolectric SDK 34 tests).

### Changed
- **2026 Official APA Rulebook & Defaults Alignment:** Updated offline rulebook (`SeedDataRules`) to match the 2026 APA Game Rules Booklet & Team Manual (8-Ball "take what you make" break, any-order racking, all 7 8-Ball losses vs table scratch & coaster marking, exclusive `§15` BIH fouls, cue-ball-fouls-only rules, frozen balls/push shots, break/jump-break cue limits, lagging, coaching & defensive-shot rules); aligned Shot Clock default to APA **`20s`** Average Shot (`+25s` extension = **`45s`** Special Shooting Situation, `60s` timeout) and new-profile default Skill Level to APA **`SL 3`**; documented retaining `target + 1` in 9-Ball as an intentional practice deviation for SL Step-Up.
- **Specifications, Design & CI Gates:** Normalized all 21 requirements (`REQ-2.1.1`–`REQ-3.2`) in `docs/REQUIREMENTS.md` and `docs/DESIGN.md`; wired Checkstyle, PMD, SpotBugs, `-Xlint:deprecation` / `-Xlint:unchecked` / `-Werror` across **both** `:toolbox-core` and `:android-app`, plus required release signing enforcement and header checks in `release.yml`.

### Fixed
- **Scoring, TPA, Analytics, Storage, Clock & UI Audits (`BUG-001`–`BUG-062`):** Fixed official APA 9-Ball SL 2 `20-0` thresholds, lag-loser bottom-of-inning auto-innings, mid-rack 9-Ball Combined TPA & SL Step-Up state, Accu-Stats 5-error engine & orthogonal end+foul/dry-break/8-Ball loss UI, Play-the-Ghost Snap/B&R/break-scratch separation, Cut-Angle `1 - sin(θ)` & natural-roll/diamond diagrams, pre-deserialization `schemaVersion` & `.bak` recovery, Backup/Restore profile-ID remapping & built-in drill protection, SAF truncate/cache staging, timer reload/persistence/cleanup, race-free profile spinner swap, WCAG AA contrast & Light Mode status bar icons, `48dp` touch targets, dead-ball alpha, cutout icons, and confirmation-guarded deletes.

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
