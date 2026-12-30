<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Bugs & Issues Tracker

Local tracker for bugs, regressions, and UI/UX issues found during development, requirements audits, and physical device testing (`docs/TEST_PLAN.md`) for **Billiard ToolBox** (`com.gavel.billiardtoolbox`).

---

## Conventions

- **Severity:**
  - `Critical` — Crash, data loss, or corrupt persistence/backup
  - `High` — Broken core workflow or incorrect APA / TPA / Ghost scoring math
  - `Medium` — Degraded UX or layout issue with a workaround
  - `Low` — Minor visual polish, wording, or edge-case annoyance
- **Status:** `Open` | `In Progress` | `Fixed (Unverified)` | `Verified` | `Won't Fix`
- **Area:** `Scorekeeper (8-Ball)` | `Scorekeeper (9-Ball)` | `Play-the-Ghost` | `Shot Clock` | `TPA & Analytics` | `Drills & Lab` | `Rules & Charts` | `Settings / Backup` | `Help / About` | `Core / Persistence` | `Build / CI` | `Requirements / Spec` | `Design / Architecture`

---

## Summary

| ID | Status | Severity | Area | Summary | Found In | Fixed In |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| [BUG-001](#bug-001--tpa-ui-cannot-combine-end-categories-mks-with-fouls-pn-and-combined-tpa-omits-kick-in--5-error-display) | Verified | High | TPA & Analytics | TPA UI cannot combine `M`/`K`/`S` with fouls `P`/`N`; combined TPA omits Kick-In & 5-error totals | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-002](#bug-002--combined-apa-9-ball--tpa-wipes-winning-turn-balls-mislogs-rack-number-and-has-no-won-rack-button) | Verified | High | Scorekeeper (9-Ball) | Combined APA 9-Ball + TPA wipes winning-turn balls, lacks `Won Rack`, and loses `turnStartRackState` on undo/restart | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-003](#bug-003--auto-inning-increment-hardcodes-player-2-instead-of-lag-loser-and-standalone-tpa-does-not-advance-inning-on-rack-win) | Verified | High | Scorekeeper (8-Ball) | Auto-inning increment hardcodes Player 2 instead of lag loser; standalone TPA does not advance inning on rack win | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-004](#bug-004--9-ball-sl-step-up-after-winning-on-the-9-ball-duplicates-rack-number-mid-rack-wins-omit-deciding-rack-in-summary) | Verified | High | Scorekeeper (9-Ball) | 9-Ball SL step-up after winning on the 9-ball duplicates rack number; mid-rack wins omit final rack from summary | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-005](#bug-005--combined-8-ball--tpa-awards-early-8--scratch-on-8-to-fouling-shooter-completed-matches-remain-editable) | Verified | High | Scorekeeper (8-Ball) | Combined 8-Ball + TPA awards `Early 8` / `Scratch on 8` to fouling shooter; completed matches remain editable | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-006](#bug-006--play-the-ghost-ui-omits-snap-win-and-br-tracking-and-reports-break-scratches-as-defenses) | Verified | High | Play-the-Ghost | Play-the-Ghost UI omits Snap win & B&R tracking; break scratches exported/displayed as Defenses | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-007](#bug-007--geometry-lab-uses-cos-instead-of-1---sin-for-cut-angle-hit-fraction-hardcodes-mirror-distances-and-lacks-interactive-diagrams) | Verified | High | Drills & Lab | Cut-Angle Hit Fraction uses `cos(angle)` instead of `1 - sin(angle)`; Mirror distances hardcoded; no tap/cut diagrams | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-008](#bug-008--destructive-delete-actions-execute-immediately-without-user-confirmation) | Verified | High | Core / Persistence | Match, TPA, Drill, Drill Session, Break Log, and Player Profile deletes execute with zero confirmation | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-009](#bug-009--null-tablesize-crashes-ui-saf-export-payload-lost-on-activity-recreation-and-jsonstore-skips-bak-on-parse-errors) | Verified | High | Core / Persistence | Null `tableSize` crashes UI; SAF export payload lost on Activity recreation; `JsonStore` misses `.bak` fallback on date/validation errors | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-010](#bug-010--break-performance-log-ignores-player-profiles-omits-linkedmatchid-and-cannot-edit-session-dates) | Verified | High | Drills & Lab | Break Log ignores Saved Player Profiles (no dynamic rename), drops `linkedMatchId`, and cannot edit saved dates/notes | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-011](#bug-011--csv-exports-omit-required-step-up-milestones-and-tpa-rack-summary-columns-drills-json-export-missing) | Verified | High | Core / Persistence | Match CSV omits Step-Up Milestones column; TPA CSV omits Rack Summary column; Drills JSON export missing | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-012](#bug-012--missing-history-and-analytics-filters-filtered-summaries-break-scratch--and-linked-tpa-sync) | Verified | Medium | TPA & Analytics | Missing History/Analytics filters & summaries, Break Scratch %, primary-user default side, early-ended dilution, and linked TPA edit sync | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-013](#bug-013--rules-all-chip-collapses-in-horizontalscrollview-and-offline-rulebook-omits-required-topics) | Verified | Medium | Rules & Charts | Rules `All` filter chip collapses to `0px` inside `HorizontalScrollView`; rule cards not expandable; missing rulebook topics | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-014](#bug-014--elapsed-match-timer-never-resets-between-matches-freezes-when-paused-extension-denials-silent-and-extension-seconds-unconfigurable) | Verified | Medium | Shot Clock | Elapsed Match Timer never resets between matches & freezes when paused; `+Extension` fails silently; extension seconds not configurable | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-015](#bug-015--match-setup-and-tpa-setup-dialog-gaps-and-12-turn-scoresheet-truncation) | Verified | Medium | Scorekeeper (8-Ball) | Match Setup missing inline APA Charts, Ghost hides fail on Swap, Swap/Discipline SL sync bugs; TPA Setup missing starter, Save Early, & full scoresheet | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-016](#bug-016--drills-live-counter-missing-reset-button-and-history-capped-at-10-sessions) | Verified | Medium | Drills & Lab | Live drill counter lacks `Reset` button; drill session history capped at 10 recent entries | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-017](#bug-017--spinners-show-raw-enum-names-dark-mode-score-contrast-is-low-miscue-e-typo-and-settings-restore-dialog-pitfalls) | Verified | Medium | Settings / Backup | Spinners show raw enum names; dark-mode active score low contrast; `Miscue (e)` typo; Settings stays open over Restore; log copy missing | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-018](#bug-018--checkstyle-pmd-and-spotbugs-skipped-on-android-app-and--xlint-compiler-warnings-not-enabled) | Verified | Medium | Build / CI | Checkstyle, PMD, and SpotBugs do not run on `:android-app`; `-Xlint:deprecation` / `-Xlint:unchecked` flags not enabled | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-019](#bug-019--hardcoded-accent-hex-in-drawables-and-minor-documentation-drift) | Verified | Low | Help / About | Hardcoded `#4682B4` in vector drawables & duplicated in night colors; `DESIGN.md` / `README.md` / `TODO.md` / `TRACEABILITY_MATRIX.md` drift | `v0.1.5` | `v0.1.5+` (2026-12-23) |
| [BUG-020](#bug-020--requirementsmd-24-tpa-5-error-rules-contradict-as-instpdf-and-omit-key-scoring-rules) | Verified | High | Requirements / Spec | `REQUIREMENTS.md §2.4` TPA rules contradict `AS-inst.pdf` on `5b` kick-in & `5a+5b` stacking and omit break-foul credit, `q`, `S^p`, and `0/0` rules | `v0.1.5` | `docs/REQUIREMENTS.md` |
| [BUG-021](#bug-021--requirementsmd-21-has-conflicting-and-ambiguous-apa-auto-inning-rules) | Verified | High | Requirements / Spec | `REQUIREMENTS.md §2.1` contradicts itself on auto-inning trigger ("bottom/second player" vs "completing both turns") and lag-loser mapping | `v0.1.5` | `docs/REQUIREMENTS.md` |
| [BUG-022](#bug-022--requirementsmd-21-apa-9-ball-spec-contradicts-dead-ball-rules-omits-mid-rack-cap--step-up-20-0-rules-and-has-ambiguous-tpa-auto-fill) | Verified | High | Requirements / Spec | `REQUIREMENTS.md §2.1` 9-Ball spec has contradictory `9OS` dead-ball wording, omits mid-rack score-cap/step-up `20-0` rules, and cannot separate break vs run taps | `v0.1.5` | `docs/REQUIREMENTS.md` |
| [BUG-023](#bug-023--requirementsmd-21-apa-8-ball-combined-tpa-spec-conflates-foul-rack-losses-with-rack-wins-and-omits-8-ball-outcomes) | Verified | High | Requirements / Spec | `REQUIREMENTS.md §2.1` 8-Ball spec lumps `Scratch on 8` / `Early 8` under shooter winning rack and omits wrong-pocket 8 & scratch on 8OB | `v0.1.5` | `docs/REQUIREMENTS.md` |
| [BUG-024](#bug-024--requirementsmd-24-requires-auto-archiving-completed-standalone-tpa-matches-without-a-completion-criterion) | Verified | High | Requirements / Spec | `REQUIREMENTS.md §2.4` mandates auto-archiving completed standalone TPA matches but defines no race target or completion condition | `v0.1.5` | `docs/REQUIREMENTS.md` |
| [BUG-025](#bug-025--requirementsmd-21-play-the-ghost-spec-omits-6-ball-money-ball-conflates-snap--br-and-omits-tableprofile-setup) | Verified | Medium | Requirements / Spec | `REQUIREMENTS.md §2.1` Ghost spec omits 6-Ball money ball on break, conflates `Snap` with `B&R` / `Run-Out %`, and omits Table Size & Profile setup | `v0.1.5` | `docs/REQUIREMENTS.md` |
| [BUG-026](#bug-026--requirementsmd-21-24-history-and-analytics-specs-conflict-on-auto-save-and-leave-aggregations-underspecified) | Verified | Medium | Requirements / Spec | `REQUIREMENTS.md §2.1, §2.4` conflict on auto-save vs 9-Ball step-up and leave default player side, Discipline scope, margin/early-end math, and linked TPA sync undefined | `v0.1.5` | `docs/REQUIREMENTS.md` |
| [BUG-027](#bug-027--requirementsmd-22-26-3-shot-clock-settings-and-process-death-timer-specs-are-ambiguous-or-incomplete) | Verified | Medium | Requirements / Spec | `REQUIREMENTS.md §2.2, §2.6, §3` give ambiguous `+25s/+30s` default, omit Settings items, and leave turn auto-reset, wake-lock scope, and process-death timer behavior undefined | `v0.1.5` | `docs/REQUIREMENTS.md` |
| [BUG-028](#bug-028--requirementsmd-23-drills-break-log-and-geometry-lab-specs-omit-normative-formulas-and-edge-case-rules) | Verified | Medium | Requirements / Spec | `REQUIREMENTS.md §2.3` omits normative Geometry formulas, Break Log wet-break scratch / profile / export rules, and Drill score-vs-attempt & High Run rules | `v0.1.5` | `docs/REQUIREMENTS.md` |
| [BUG-029](#bug-029--requirementsmd-26-backuprestore-player-profiles-and-share-summary-specs-omit-conflict-and-boundary-rules) | Verified | Medium | Requirements / Spec | `REQUIREMENTS.md §2.6` omits active-session restore handling, merge-by-ID profile name/primary collisions, schema migration rules, profile constraints, and Lag Winner in Share Summary | `v0.1.5` | `docs/REQUIREMENTS.md` |
| [BUG-030](#bug-030--requirementsmd-3-nfrs-lack-measurable-usabilityscalability-criteria-and-contain-stale-junit--ambiguous-static-analysis-gates) | Verified | Medium | Requirements / Spec | `REQUIREMENTS.md §3` lacks measurable usability/accessibility/scalability NFRs, cites stale `JUnit 5`, leaves `:android-app` Checkstyle/PMD/SpotBugs & `targetSdk 34` policy unclear | `v0.1.5` | `docs/REQUIREMENTS.md` |
| [BUG-031](#bug-031--requirementsmd-lacks-stable-requirement-ids-and-embeds-point-in-time-implementation-status) | Verified | Low | Requirements / Spec | `REQUIREMENTS.md` has no unique Requirement IDs for traceability and embeds implementation status in the spec header | `v0.1.5` | `docs/REQUIREMENTS.md` |
| [BUG-032](#bug-032--designmd-1-omits-tpasessionservice--playerprofileservice-misassigns-wake-lock--ui-structure-and-omits-timer-persistence) | Verified | High | Design / Architecture | `DESIGN.md §1` omits `TpaSessionService` & `PlayerProfileService`, misassigns Wake Lock & UI layout, cites `JUnit 5`, and omits timer persistence | `v0.1.5` | `docs/DESIGN.md` |
| [BUG-033](#bug-033--designmd-2122-omits-activematchstate--turnstartrackstate-ghost-breakscratches-lag-loser-innings-8-ball-loss-turns-and-9-ball-step-up--break-vs-run-tpa-design) | Verified | High | Design / Architecture | `DESIGN.md §2.1–§2.2` omits `PlayerSlot`/`ActiveMatchState` (`turnStartRackState`), Ghost `breakScratches`, lag-loser innings, 8-Ball losses, 9-Ball step-up/mid-rack/TPA split, and completion lock | `v0.1.5` | `docs/DESIGN.md` |
| [BUG-034](#bug-034--designmd-25-omits-won_rack-combined-endfoul-ui-design-as-instpdf-error-invariants-and-standalone-tpa-racetarget--startingbreakerplayer) | Verified | High | Design / Architecture | `DESIGN.md §2.5` omits `TpaEndCategory.WON_RACK`, combined end+foul entry design, `AS-inst.pdf` `5a`/`5b`/kick-in/foul-credit invariants, and `TpaMatchRecord.raceTarget` / `startingBreakerPlayer` | `v0.1.5` | `docs/DESIGN.md` |
| [BUG-035](#bug-035--designmd-23--3-omit-process-death-timer-persistence-schema-elapsed-match-timer-reset-and-unambiguous-25s-extension-design) | Verified | High | Design / Architecture | `DESIGN.md §2.3 & §3` omit `timer-state.json` schema, continuous elapsed-timer ticking/reset lifecycle, unambiguous `+25s` (`5–180s`) default, and extension-denial feedback | `v0.1.5` | `docs/DESIGN.md` |
| [BUG-036](#bug-036--designmd-24--25-omit-breaklogentry-schema-drillsession-invariants-and-normative-geometry-lab-formulas--interactive-views) | Verified | High | Design / Architecture | `DESIGN.md §2.4 & §2.5` omit `BreakLogEntry` schema & profile/edit/export design, `DrillSession.updatedAt` & `High Run` invariants, and normative Geometry formulas ($1 - \sin(\theta)$) & interactive views | `v0.1.5` | `docs/DESIGN.md` |
| [BUG-037](#bug-037--designmd-25-omits-analytics-discipline-filter-primary-user-attribution-completed-match-denominators-linked-tpa-sync-and-required-csv-columns) | Verified | High | Design / Architecture | `DESIGN.md §2.5` omits Analytics `Discipline` filter, `primaryUser` default side, completed-only win/point denominators, bidirectional linked TPA sync, and required CSV/JSON exports | `v0.1.5` | `docs/DESIGN.md` |
| [BUG-038](#bug-038--designmd-3-omits-jsonstore-parsevalidation-bak-recovery-backuprestore-conflict-rules-profile-invariants-and-saf-lifecycle-design) | Verified | High | Design / Architecture | `DESIGN.md §3` omits `JsonStore` non-syntax `.bak` recovery, Replace vs Merge active-session & profile-collision rules, Profile invariants, and SAF `pendingExportPayload` survival | `v0.1.5` | `docs/DESIGN.md` |
| [BUG-039](#bug-039--designmd-4-lacks-modular-ui-decomposition-for-checkstyle-compliance-wcag-dark-contrast--touch-rules-delete-confirmations-and-spinnerchip-patterns) | Verified | Medium | Design / Architecture | `DESIGN.md §4` lacks modular `≤ 400` LOC UI class split, single `@color/accent` / Dark-Mode contrast & `48dp` accessibility specs, mandatory delete confirmations, enum spinner labels, and Rules/Log UI patterns | `v0.1.5` | `docs/DESIGN.md` |
| [BUG-040](#bug-040--designmd-5-cites-stale-junit-5-and-omits-android-app-checkstylepmdspotbugs-wiring--xlint-flags-and-play-store-targetsdk-policy) | Verified | Medium | Design / Architecture | `DESIGN.md §5` cites stale `JUnit 5` and omits `:android-app` Checkstyle/PMD/SpotBugs registration, `-Xlint:deprecation`/`-Xlint:unchecked` compiler flags, and Play Store `targetSdk` upgrade policy | `v0.1.5` | `docs/DESIGN.md` |
| [BUG-041](#bug-041--designmd-header-embeds-stale-implementation-status-and-omits-req--cross-references) | Verified | Low | Design / Architecture | `DESIGN.md` embeds a point-in-time Phase 1–3 status callout and omits `REQ-*` requirement cross-references across design sections | `v0.1.5` | `docs/DESIGN.md` |
| [BUG-042](#bug-042--mid-rack-apa-9-ball-win-with-combined-tpa-drops-winning-turn-balls-and-corrupts-turnstartrackstate-on-sl-step-up) | Verified | Critical | Scorekeeper (9-Ball) | Mid-rack APA 9-Ball match win with Combined TPA drops winning-turn balls/safety errors and wipes `turnStartRackState` on SL Step-Up | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-043](#bug-043--combined-apa-9-ball--tpa-ball-9-tap-in-opponent-mode-previews-wrong-balls-misattributes-break-and-accepts-invalid-ninestatus) | Verified | Critical | Scorekeeper (9-Ball) | Combined 9-Ball + TPA ball-9 tap in `OPPONENT` mode previews wrong player's balls, misattributes break turn, accepts invalid `nineStatus`, and defaults `9OS` break balls to `0` | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-044](#bug-044--apa-9-ball-20-0-match-point-chart-has-three-wrong-loser-thresholds-for-skill-level-2) | Verified | High | Scorekeeper (9-Ball) | Official APA 9-Ball `20-0` chart has 3 off-by-1 loser thresholds for SL 2 (`12/14/16` instead of `13/15/17`) | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-045](#bug-045--missing-state-guards-in-matchscoringservice-and-apanineballengine-plus-scorekeeper-ui-state-leaks) | Verified | High | Scorekeeper (8-Ball) | Missing `completed` / `lagPending` / Ghost / `player` guards in `MatchScoringService` & `ApaNineBallEngine`, plus Ghost innings buttons, pre-lag highlight, TalkBack enum names, and leaked 9-Ball tap state | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-046](#bug-046--tpacalculatorengine-misclassifies-non-break-scratches-and-unscoped-nx-ui-blocks-dry-breaks-and-mislogs-scratch-on-8ob) | Verified | High | TPA & Analytics | Non-break first-ball scratches charged as Break Errors; unscoped `n`/`x` flags corrupt `5b`; UI blocks dry breaks (`AS-inst.pdf` Inning 6) and mislogs `Scratch on 8OB` without confirmation | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-047](#bug-047--tpasessionservicesaveandarchive-marks-unfinished-target-sessions-completed-and-tpamatchrecord-skips-p2-name-limits) | Verified | Medium | TPA & Analytics | Target-based TPA sessions can be archived as Completed before reaching `raceTarget` (or Saved Early after finishing); `TpaMatchRecord` skips single-line / 80-char check on `playerTwoName` | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-048](#bug-048--analytics-matches-the-ghost-and-breaks-dual-match-tie-breaking-history-exports-ignore-filters-and-omit-spinner-refresh--progression) | Verified | Medium | TPA & Analytics | Analytics matches `"The Ghost"` in player queries & breaks dual-match tie-breaks; History dialogs export unfiltered lists, omit spinner auto-refresh, distort Ghost Avg Innings, and omit TPA progression | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-049](#bug-049--summary-and-export-gaps-missing-5-error-totals-8ob9os-0-ball-final-tpa-racks-partial-9-ball-csv-racks-and-dual-kick-in-notation) | Verified | Medium | Core / Persistence | `MatchSummaryFormatter` omits 5-error totals, `8OB`/`9OS`, race target/status, and 0-ball final TPA racks; `StatsExporter` omits partial 9-Ball racks; `TpaInningEntry` drops mid-run `KI` with `(KI)` | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-050](#bug-050--backuprestoreservice-orphans-profileids-drops-settings-on-fresh-merge-crashes-on-duplicate-ids-and-can-wipe-or-mutate-built-in-drills) | Verified | High | Settings / Backup | Backup deduplication orphans `profileId` refs; fresh-install `MERGE_BY_ID` drops incoming `AppSettings`; duplicate profile IDs crash `nameMap()`; restore can wipe or mutate immutable built-in drills | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-051](#bug-051--jsonstore-and-backuprestoreservice-skip-schemaversion-minimum-checks-and-deserialize-before-rejecting-future-schemas) | Verified | High | Core / Persistence | `JsonStore` & `BackupRestoreService` omit `schemaVersion >= 1` validation and deserialize full payloads before inspecting `schemaVersion`, masking `SchemaVersionException` | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-052](#bug-052--mainactivity-saf-export-omits-truncate-mode-leaks-payload-on-cancel-and-risks-transactiontoolargeexception) | Verified | Medium | Core / Persistence | SAF export uses `"w"` instead of `"wt"` (trailing bytes on overwrite), never clears canceled payloads, and puts full export strings into `onSaveInstanceState` | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-053](#bug-053--settingsdialog-remains-open-after-clear-all-local-data-allowing-stale-settings-to-overwrite-reset-defaults) | Verified | Medium | Settings / Backup | Confirming "Clear All Local Data" leaves `SettingsDialog` open with stale pre-clear widgets that overwrite defaults if Save Settings is tapped | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-054](#bug-054--diagnosticlogmanagerreadall-ignores-rotated-log-files-and-lacks-size-cap) | Verified | Low | Help / About | `DiagnosticLogManager.readAll()` skips rotated `.2`/`.1` logs and can overflow `AlertDialog`/Intent limits on large logs | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-055](#bug-055--timercontroller-and-shotclockstatemachine-stale-reload-clobbered-paused-shots-duplicate-turn-cues-and-unreleased-tonegenerator) | Verified | High | Shot Clock | `reloadFromStorage()` leaves stale shot duration/cue/ticker; `updateConfig()` clobbers paused shots; `onTurnAdvanced()` fires duplicate cues when auto-reset is off; `ToneGenerator` never released | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-056](#bug-056--geometry-lab-wrong-natural-roll-angle-unreadable-light-stun-line-unlabeleddesynced-diamond-diagram-and-unguarded-mirror-math) | Verified | High | Drills & Lab | `CutAngleGuideView` plots `30°` roll line at wrong angle & low-contrast stun line in Light Mode; `DiamondRailGuideView` lacks labels & desyncs sliders/taps; `calculateMirrorAimOffset` lacks NaN/negative-span guards | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-057](#bug-057--break-log-invariant-and-standalone-profile-link-gaps-plus-unsorted-drillstatsservicesummarize-trend) | Verified | Medium | Drills & Lab | Break Log allows `instantMoneyBallWin` on 0 balls/scratch, omits `wetBreak` invariant in `BreakLogEntry`, standalone `BreakLogFormDialog` fails to link `playerProfileId`, and `DrillStatsService.summarize()` assumes caller pre-sorted newest-first | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-058](#bug-058--matchsetupprofilesyncswap-race-condition-and-manual-edit-spinner-desync-overwrite-custom-names-and-re-link-profiles) | Verified | High | Scorekeeper (8-Ball) | `MatchSetupProfileSync.swap()` async layout race and manual-edit spinner desync revert custom names/SLs and silently re-link unlinked profiles (also in TPA & Break setup forms) | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-059](#bug-059--wcag-aa-contrast-and-light-mode-status-bar-visibility-failures-in-shot-clock-and-active-cards) | Verified | High | Shot Clock | `ShotClockTabView` alert states render unreadable `1.71:1` Light / `2.68:1` Dark text; Light Mode status bar renders white-on-white system icons; Light Mode active-card muted text is `3.97:1` | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-060](#bug-060--touch-targets-below-48dp-negated-dead-ball-dimming-flattened-navmonochrome-icons-and-unwrapped-landscape-dialogs) | Verified | High | Scorekeeper (9-Ball) | Primary table-side buttons use `40dp` height (`< 48dp`); `BilliardBallDrawable` `setColor()` negates `DEAD_ALPHA`; bottom-nav `ic_ball_8` & monochrome launcher icon flatten to discs; unwrapped dialogs clip in Landscape | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-061](#bug-061--rulescatalog-search-is-accent-sensitive) | Verified | Low | Rules & Charts | `RulesCatalog.search()` is accent-sensitive (`"masse"` misses `rule:tpa-notation`) | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-062](#bug-062--release-signing-ignores-android_key_password-release-ci-omits-header-check-and-allows-debug-fallback-and--werror-not-enabled) | Verified | High | Build / CI | `android-app/build.gradle` ignores `ANDROID_KEY_PASSWORD`; `release.yml` omits header check and can silently publish debug APK; `-Werror` not enabled on Java compilation | `v0.1.5+` (`43aec6f`) | `v0.1.5+` (2026-12-25) |
| [BUG-063](#bug-063--mid-word-button-text-wrapping-on-360dp-phones-in-9-ball-scorekeeper-and-shot-clock) | Verified | Low | Scorekeeper (9-Ball) | Mid-word button text wrapping (`Credit Opponent`, `60s Timeout`, `+Extension`, `Share Summary`, `Player Run-Out`) on `360dp` portrait phones | `v0.1.6` (`93f4478`) | `v0.1.6+` (2026-12-27) |
| [BUG-064](#bug-064--make-inline-shot-clock-optional-at-match-setup-and-hide-during-match-when-not-selected) | Verified | Medium | Scorekeeper / Shot Clock | Inline Shot Clock strip is always shown during matches; make Shot Clock optional in Match Setup (APA & Ghost, off by default) and hide during match when unselected | `v0.1.6` (`93f4478`) | `v0.1.6+` (2026-12-27) |
| [BUG-065](#bug-065--highlight-selected-9-ball-mode-and-rack-tag-buttons-instead-of-prefixing-with-) | Verified | Low | Scorekeeper (9-Ball) | 9-Ball tap-mode and rack-tag buttons prefix the active selection with `"* "` instead of visually highlighting the selected button | `v0.1.6` (`93f4478`) | `v0.1.6+` (2026-12-27) |
| [BUG-066](#bug-066--replace-9-ball-reset-ball-mode-with-second-tap-toggle-to-reset-ball) | Verified | Low | Scorekeeper (9-Ball) | Remove separate `"Reset Ball"` tap mode in APA 9-Ball and reset any marked ball back to `Open` on tap | `v0.1.6` (`93f4478`) | `v0.1.6+` (2026-12-27) |
| [BUG-067](#bug-067--replace-linked-tpa-break-balls-and-runturn-balls-text-inputs-with-plusminus-stepper-buttons) | Verified | Medium | TPA & Analytics | Replace numeric text inputs for Break Balls and Run/Turn Balls in Linked & Standalone TPA with `-` / `+` stepper buttons (greyed out when auto-filled in 9-Ball) | `v0.1.6` (`93f4478`) | `v0.1.6+` (2026-12-27) |
| [BUG-068](#bug-068--move-8-ball-stalemate-rack-x-button-underneath-won-rack-in-combined-tpa-mode) | Verified | Low | Scorekeeper (8-Ball) | In APA 8-Ball + Combined TPA, move `Stalemate Rack (X)` underneath `Won Rack (*)` / `8-Ball Loss` instead of rendering a separate top card | `v0.1.6` (`93f4478`) | `v0.1.6+` (2026-12-27) |
| [BUG-069](#bug-069--reword-tpa-turn-modifier-tags-add-inline-help-descriptions-and-compact-vertical-layout) | Verified | Medium | TPA & Analytics | Reword TPA Turn modifier tags, add `?` help dialog, and replace vertical checkbox stack with a collapsible 2-column chip panel | `v0.1.6` (`93f4478`) | `v0.1.6+` (2026-12-27) |
| [BUG-070](#bug-070--elapsed-match-timer-stays-at-0000-and-archives-0-when-shot-clock-is-disabled) | Verified | High | Shot Clock | Elapsed Match Timer stays stuck at `00:00` (and archives `elapsedMillis = 0`) when Shot Clock is disabled or not manually started | `v0.1.6` (`bdad32d`) | `v0.1.6+` (2026-12-27) |
| [BUG-071](#bug-071--backuprestoreservicedecodebundle-rejects-legacy-backups-containing-a-generic-profile-before-stripping-it) | Verified | High | Settings / Backup | `BackupRestoreService.decodeBundle` fails on legacy backups containing a `"generic"` / `"Generic"` profile before `normalizePlayers` can strip it | `v0.1.6` (`bdad32d`) | `v0.1.6+` (2026-12-27) |
| [BUG-072](#bug-072--combined-apa-9-ball--tpa-drops-unlogged-current-turn-balls-on-a-stalemate-rack) | Verified | Medium | Scorekeeper (9-Ball) | Combined APA 9-Ball + TPA silently drops unlogged current-turn pocketed balls when `Stalemate Rack` is recorded | `v0.1.6` (`bdad32d`) | `v0.1.6+` (2026-12-27) |
| [BUG-073](#bug-073--matchsetupdialog-exposes-generic-in-player-1-spinner-during-play-the-ghost-mode) | Verified | Medium | Play-the-Ghost | `MatchSetupDialog` leaves `"Generic (Untracked Opponent)"` selectable in Player 1 spinner in Play-the-Ghost mode | `v0.1.6` (`bdad32d`) | `v0.1.6+` (2026-12-27) |
| [BUG-074](#bug-074--scorekeepercombinedtpacard-wipes-in-progress-turn-inputs-on-scorekeeper-mutations) | Verified | Medium | TPA & Analytics | `ScorekeeperCombinedTpaCard` resets Break Balls, Foul spinner, and Modifier chips whenever a ball, mode/tag, `+Safe`, `TO`, or `±1 Inn` is tapped | `v0.1.6` (`bdad32d`) | `v0.1.6+` (2026-12-27) |
| [BUG-075](#bug-075--timercontrollerrelease-is-never-called-in-production-lifecycle-leaking-tonegenerator) | Verified | Medium | Shot Clock | `TimerController.release()` is never invoked in production lifecycle (`MainActivity.onDestroy`), leaking `ToneGenerator` and `tickRunnable` | `v0.1.6` (`bdad32d`) | `v0.1.6+` (2026-12-27) |
| [BUG-076](#bug-076--synchronous-saf-io-backup-restore-and-rotated-log-reads-run-on-the-main-thread) | Verified | Medium | Core / Persistence | SAF export/restore file I/O, full backup restore, and rotating log reads execute synchronously on the Android Main Thread | `v0.1.6` (`bdad32d`) | `v0.1.6+` (2026-12-27) |
| [BUG-077](#bug-077--screen-rotation-leaks-open-alertdialogs-and-loses-live-drill-counter-and-9-ball-mode-state) | Verified | Medium | Drills & Lab | Screen rotation leaks open `AlertDialog` windows and discards live Drill counter progress and 9-Ball tap-mode / rack-tag selection | `v0.1.6` (`bdad32d`) | `v0.1.6+` (2026-12-27) |
| [BUG-078](#bug-078--form-dialogs-auto-dismiss-on-validation-error-saf-null-streams-fail-silently-and-replace-all-lacks-active-session-warning) | Verified | Low | Settings / Backup | Form dialogs auto-dismiss on validation error; SAF null streams fail silently without clearing staged payloads; `Replace All` wipes active sessions without warning | `v0.1.6` (`bdad32d`) | `v0.1.6+` (2026-12-27) |
| [BUG-079](#bug-079--matchhistorydialog-summary-pill-mislabels-tracked-win-rate-as-p1-win-when-player-1-is-generic) | Verified | Low | TPA & Analytics | `MatchHistoryDialog` summary pill hardcodes `"(P1 Win ...)"` even when Player 1 is `Generic` and Player 2 is the tracked player | `v0.1.6` (`bdad32d`) | `v0.1.6+` (2026-12-27) |
| [BUG-080](#bug-080--release-workflow-omits-generatejavadoc-and-documentation-has-minor-drift-vs-code) | Verified | Low | Build / CI | `.github/workflows/release.yml` omits `generateJavadoc`; `TRACEABILITY_MATRIX.md`, `DESIGN.md`, and `CODING_STANDARDS.md` have minor drift | `v0.1.6` (`bdad32d`) | `v0.1.6+` (2026-12-27) |
| [BUG-081](#bug-081--remove-credit-opponent-tap-mode-from-apa-9-ball-scorekeeper) | Verified | Low | Scorekeeper (9-Ball) | Remove `Credit Opponent` tap mode from APA 9-Ball Scorekeeper so only `Credit Shooter` and `Mark Dead` remain (with second-tap reset) | `v0.1.7` (`48f4586`) | `v0.1.7+` (2026-12-28) |
| [BUG-082](#bug-082--visually-separate-end-turn-actions-from-end-rack-actions-in-8-ball-and-9-ball-scorekeeper-ui) | Verified | Medium | Scorekeeper (8-Ball) | Visually separate turn-ending actions from rack-ending actions across 8-Ball and 9-Ball Scorekeeper (Standard and Combined TPA) | `v0.1.7` (`48f4586`) | `v0.1.7+` (2026-12-28) |
| [BUG-083](#bug-083--show-only-actions-that-apply-to-the-current-active-shooter-in-scorekeeper) | Verified | Medium | Scorekeeper (8-Ball) | Show only scoring, safety, and timeout actions that apply to the current active shooter (remove opponent win/B&R buttons and non-shooter controls) | `v0.1.7` (`48f4586`) | `v0.1.7+` (2026-12-28) |
| [BUG-084](#bug-084--compact-scorekeeper-header-and-hide-break-only-9-ball-tags-after-break-so-next-turn-fits-above-the-fold) | Verified | Medium | Scorekeeper (9-Ball) | Compact Scorekeeper header (single-line Breaker/Time + `48dp` `-`/`+` inning steppers) and hide break-only 9-Ball rack tags after opening break so `Next Turn` fits above the fold | `v0.1.7` (`48f4586`) | `v0.1.7+` (2026-12-28) |
| [BUG-085](#bug-085--color-code-foul-losses-and-discard-with-danger-styling) | Verified | Low | Scorekeeper (8-Ball) | Apply semantic `@color/danger_fg` outline and text styling to 8-Ball foul-loss buttons and `Discard` | `v0.1.7` (`48f4586`) | `v0.1.7+` (2026-12-28) |
| [BUG-086](#bug-086--consolidate-standard-8-ball-foul-losses-into-a-single-8-ball-loss-picker-button) | Verified | Medium | Scorekeeper (8-Ball) | Consolidate Standard APA 8-Ball foul-loss buttons into a single danger-styled `8-Ball Loss (<Opponent> Wins)` button with a 1-tap reason picker | `v0.1.7` (`48f4586`) | `v0.1.7+` (2026-12-28) |
| [BUG-087](#bug-087--upgrade-active-player-shooting-indicator-from-text-asterisk-to-accent-pill-badge) | Verified | Low | Scorekeeper (8-Ball) | Replace `SL X * SHOOTING` plain-text asterisk on the active player card with a high-contrast `SHOOTING` accent pill badge | `v0.1.7` (`48f4586`) | `v0.1.7+` (2026-12-28) |
| [BUG-088](#bug-088--remove-duplicate-bottom-undo-button-from-scorekeeper-match-actions-card) | Verified | Low | Scorekeeper (8-Ball) | Remove duplicate bottom `Undo` button in Scorekeeper Match Actions (`UNDO` is already pinned in the top toolbar) so `Share Summary` and `Log Break` sit cleanly side-by-side | `v0.1.7` (`48f4586`) | `v0.1.7+` (2026-12-28) |
| [BUG-089](#bug-089--bottom-navigation-active-pill-uses-material-3-default-purple-instead-of-centralized-accent-color) | Verified | Medium | Core / Persistence | `BottomNavigationView` active indicator pill renders Material 3 default lavender/purple instead of centralized `@color/accent_pill_bg` (`SteelBlue`) | `v0.1.7+` (`224dbec`) | `v0.1.7+` (2026-12-28) |
| [BUG-090](#bug-090--standalone-tpa-turn-card-mixes-won-rack-with-end-turn-buttons-and-omits-shooting-badge) | Verified | Medium | TPA & Analytics | Standalone `TpaTurnEntryCard` mixes `Won Rack (*)` in the same row as `Miss (M)` / `Safety (S)`, lacks `End Turn` vs `End Rack` separation, and `TpaTabView` omits the `SHOOTING` pill badge | `v0.1.7+` (`224dbec`) | `v0.1.7+` (2026-12-28) |
| [BUG-091](#bug-091--shot-clock-extension-button-appears-active-during-60s-timeout-and-when-exhausted) | Verified | Medium | Shot Clock | `ShotClockTabView` keeps `+Extension` visually full-opacity/enabled during `60s COACHING TIMEOUT` and after a player's 1/rack extension is already used | `v0.1.7+` (`224dbec`) | `v0.1.7+` (2026-12-28) |
| [BUG-092](#bug-092--scorekeeper-lag-pending-inning-steppers-lack-disabled-dimming-and-completion-screen-duplicates-archive-button) | Verified | Low | Scorekeeper (9-Ball) | Disabled `-`/`+` inning steppers stay full-opacity during Lag Pending; completed match screen shows duplicate `Archive Match` and `Save & Archive` primary buttons | `v0.1.7+` (`224dbec`) | `v0.1.7+` (2026-12-28) |
| [BUG-093](#bug-093--play-the-ghost-9-ball-button-says-snap-9ob-instead-of-9os-and-ghost-win-buttons-lack-danger-styling) | Verified | Low | Play-the-Ghost | `ScorekeeperGhostControls` formats 9-Ball Ghost break win as `"Snap (9OB)"` instead of `"Snap (9OS)"`, and `Ghost Won` / `Break Scratch (Ghost Win)` lack danger styling | `v0.1.7+` (`224dbec`) | `v0.1.7+` (2026-12-28) |
| [BUG-094](#bug-094--geometry-lab-diamond-diagram-overlaps-aim-and-cue-labels-on-top-of-rail-numbers) | Verified | Low | Drills & Lab | `DiamondRailGuideView` draws `"Aim"` and `"Cue"` text labels directly over top/bottom diamond numbers (`3` and `5`) | `v0.1.7+` (`224dbec`) | `v0.1.7+` (2026-12-28) |
| [BUG-095](#bug-095--apa-race-charts-dialog-clips-sl-7-column-at-360dp-and-omits-horizontal-scroll-hint) | Verified | Low | Rules & Charts | `RulesTabView.showApaChartDialog` clips the `SL 7` column of the 8-Ball Race Chart at `360dp` and omits a horizontal-scroll hint for the 9-Ball `20-0` chart | `v0.1.7+` (`224dbec`) | `v0.1.7+` (2026-12-28) |
| [BUG-096](#bug-096--analytics-dashboard-dialog-clips-player-filter-hint-omits-persistent-labels-and-uses-1-sessions) | Verified | Low | TPA & Analytics | `AnalyticsDashboardDialog` clips `"Filter player (blank = Primary U"`, omits persistent labels above filter controls, and prints `"1 sessions"` instead of `"1 session"` | `v0.1.7+` (`224dbec`) | `v0.1.7+` (2026-12-28) |
| [BUG-097](#bug-097--timercontroller-ticker-permanently-freezes-after-finishing-and-relaunching-mainactivity-in-same-process) | Verified | High | Shot Clock | `TimerController.addListener()` never calls `syncTicker()`, leaving shot countdown, elapsed timer, and alerts permanently frozen after finishing and relaunching `MainActivity` in the same process | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-098](#bug-098--packageapk-release-signing-guard-is-silently-bypassed-by-gradle-copy-skipwhenempty) | Verified | High | Build / CI | `:android-app:packageApk -PrequireReleaseSigning=true` is a `Copy` task with no `from(...)` when unsigned, so Gradle skips it as `NO-SOURCE` before `doFirst` throws | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-099](#bug-099--unsynchronized-jsonstore-and-fixed-tmp-path-race-with-background-saf-backup-restore) | Verified | High | Core / Persistence | `JsonStore.writeAtomic()` is unsynchronized with a fixed `.tmp` sibling path, racing with concurrent main-thread writes during background SAF restore (`MainActivitySafHelper.executeRestoreAsync`) | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-100](#bug-100--combined-apa-8-ball--tpa-keeps-break-balls-stepper-enabled-and-credits-break-balls-on-non-break-turns) | Verified | High | Scorekeeper (8-Ball) | `ScorekeeperCombinedTpaCard` keeps `Break Balls` enabled and submits break balls on non-break APA 8-Ball turns, exempting non-break balls from `5b` Position Errors | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-101](#bug-101--matchsetupdialog-loses-default-player-1-saved-profile-when-opened-in-play-the-ghost-mode) | Verified | High | Play-the-Ghost | `MatchSetupDialog` resets Player 1 spinner to `(Custom Player)` when opened in Play-the-Ghost mode because `setPlayerOneGenericAllowed` runs before async `onItemSelected` sets `p1ProfileId` | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-102](#bug-102--dialoglifecyclehelper-lacks-activity-finishing-guard-and-27-dialogs-bypass-tracking) | Verified | High | Core / Persistence | `DialogLifecycleHelper` omits `isFinishing()`/`isDestroyed()` guard (async `showDiagnosticLogs` can crash with `BadTokenException`) and 27 dialogs across 16 UI files bypass tracking and leak windows on rotation | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-103](#bug-103--apa-9-ball-sl-step-up-can-resume-invalid-completed-state-when-custom-target-exceeds-next-sl-target) | Verified | Medium | Scorekeeper (9-Ball) | `ApaNineBallEngine.promoteWinnerSkillLevel` allows stepping up to a `nextTarget <= winnerScore`, leaving `completed == false` while score already exceeds target | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-104](#bug-104--matchscoringservicerecordcombinedtpaturn-can-reset-breakturnofcurrentrack-mid-rack-in-apa-9-ball) | Verified | Medium | Scorekeeper (9-Ball) | `MatchScoringService.recordCombinedTpaTurn` computes `newRack` using `rackWon \|\| opponentWonRack` without scoping to 8-Ball, allowing mid-rack `breakTurnOfCurrentRack` reset in 9-Ball | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-105](#bug-105--tpa-rackwon-vs-endcategory-mismatch-and-uisupportformattpa-1000-rounding-bug) | Verified | Medium | TPA & Analytics | `TpaTurnRequest`/`TpaInningEntry` allow contradictory `rackWon` vs `endCategory` (notation vs 5-error divergence); `UiSupport.formatTpa` formats `[0.9995, 1.0)` as `".1000"` instead of `"1.000"` | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-106](#bug-106--saf-export-staging-runs-synchronously-on-main-thread-and-races-on-non-volatile-pendingexportpayload) | Verified | Medium | Settings / Backup | `SettingsDialog.exportBackup()` and `stageExportPayload()` run full backup JSON serialization and cache file write on the Main Thread; non-volatile `pendingExportPayload` can be wiped by overlapping exports | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-107](#bug-107--eight-form-dialogs-auto-dismiss-on-validation-error-and-lack-scrollview-for-landscape) | Verified | Medium | Core / Persistence | 8 form/edit dialogs (`showSaveArchiveDialog`, `promptNineBallTpaWin`, `showSaveDialog`, `showCustomDurationDialog`, `showEditSessionDialog`, `editMatchMetadata`, `editTpaDate`, `showEditDateDialog`) auto-dismiss on error and lack `ScrollView` wrapping | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-108](#bug-108--matchsetupdialog-silently-falls-back-to-default-sl-or-ghost-race-on-blankinvalid-input) | Verified | Medium | Scorekeeper (8-Ball) | `MatchSetupDialog` silently substitutes default SL `3` or Ghost race `5` on blank/invalid numeric input instead of keeping the validated dialog open with an error | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-109](#bug-109--matchhistorydialog-summary-win--ignores-player-filter-and-primary-user-profile) | Verified | Medium | TPA & Analytics | `MatchHistoryDialog.appendSummaryHeader()` ignores `playerSearch` and Primary User profile when Primary played as Player 2, showing Player 1's win rate as Player 2's | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-110](#bug-110--tpatabview-shooting-badge-can-be-pushed-off-screen-by-long-player-names-in-2p-tpa) | Verified | Medium | TPA & Analytics | `TpaTabView.buildPlayerTpaCard()` places `name` (unconstrained) beside `SHOOTING` in a half-width 2P card, pushing `SHOOTING` off-screen on long player names | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-111](#bug-111--core-model-and-export-edge-case-guards-negative-elapsedmillis-ghost-break-scratch-on-p1-win-and-null-csv-lists) | Verified | Low | Core / Persistence | `MatchRecord` / `updateElapsedMillis` accept negative `elapsedMillis`; `GhostMatchEngine` increments `ghostBreakScratches` on `winner == 1`; `StatsExporter` CSV methods throw NPE on `null` input | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-112](#bug-112--scorekeeper-to-button-stays-enabled-at-0-timeouts-and-controlsgeometry-canvases-lack-talkback-descriptions) | Verified | Low | Scorekeeper (8-Ball) | `ScorekeeperCardsHelper` keeps `TO` enabled at `0` remaining timeouts; `+Safe`, `TO`, `DiamondRailGuideView`, and `CutAngleGuideView` lack TalkBack `contentDescription`s | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-113](#bug-113--cross-screen-ui-consistency-danger-buttons-pluralization-9os-label-combined-8-ball-loss-label-and-spinner-layout) | Verified | Low | TPA & Analytics | Destructive actions (`Discard Session`, `Clear All Local Data`, `Delete`) lack danger styling; `"1 matches"`/`"1 Turns"`/`"1 innings"` pluralization; `"%d Snap"` vs `"%d 9OS"`; `"Opp Wins"` vs opponent name; spinner layout mismatch | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-114](#bug-114--documentation-drift-in-traceability_matrixmd-designmd-and-coding_standardsmd) | Verified | Low | Design / Architecture | `TRACEABILITY_MATRIX.md` lists `90` tests instead of `100` (omits `UiExtendedMockupTest`); `DESIGN.md` omits `MainActivitySafHelper` cache-file staging and `-Werror`; `CODING_STANDARDS.md` omits `.yaml`/`.properties`/`.codespellrc` and `UiExtendedMockupTest` | `v0.1.7+` (`f8f3bfc`) | `v0.1.8` (2026-12-28) |
| [BUG-115](#bug-115--bundle-full-third-party-open-source-licenses-and-add-in-app-license-viewer) | Verified | Medium | Help / About | `AboutAndLogsDialog` only prints a 1-line OSS summary and omits bundled Apache 2.0 full license text and transitive runtime dependency attributions required for APK / Play Store distribution | `v0.1.8` (`2418cf2`) | `v0.1.8+` (2026-12-30) |
| [BUG-116](#bug-116--remove-overall-match-elapsed-timer-display-and-reset-button-from-shot-clock-tab) | Verified | Low | Shot Clock | Remove `Match Elapsed: MM:SS` display and `Reset Match Timer` button from `ShotClockTabView` so the Shot Clock tab focuses strictly on shot clock / timeout / extension timing (keeping match elapsed time in Scorekeeper) | `v0.1.8` (`b9f6c4d`) | `v0.1.8+` (2026-12-30) |
| [BUG-117](#bug-117--add-per-second-audio-and-haptic-countdown-ticks-for-5-seconds-and-under) | Verified | Low | Shot Clock | Play a short per-second audio tick and haptic pulse at `5, 4, 3, 2, 1` seconds remaining (plus existing `10s` Warning beep and longer `0s` Expired tone/pulse) across both Shot Clock and `60s` Coaching Timeout | `v0.1.8` (`b9f6c4d`) | `v0.1.8+` (2026-12-30) |
| [BUG-118](#bug-118--dim-pocketed-9-ball-icons-and-show-color-matched-p1p2-label-on-the-ball) | Verified | Low | Scorekeeper (9-Ball) | Dim pocketed 9-ball bodies (`~35%` opacity like Dead balls) while keeping the highlight ring at full brightness, draw bold color-matched `P1` (green) / `P2` (blue) centered on the ball, and show the ball number (`Ball <N>`) below | `v0.1.8` (`b9f6c4d`) | `v0.1.8+` (2026-12-30) |
| [BUG-119](#bug-119--add-inline-undo-button-next-to-next-turn-in-standard-apa-8-ball-and-9-ball-scorekeeper) | Verified | Low | Scorekeeper (8-Ball) | Place a secondary `Undo` button (~30% width, disabled/dimmed when `canUndo()` is false) beside `Next Turn (<Opponent>)` (~70% width) in both Standard APA 8-Ball and Standard APA 9-Ball while keeping the top toolbar `UNDO` action | `v0.1.8` (`b9f6c4d`) | `v0.1.8+` (2026-12-30) |
| [BUG-120](#bug-120--localrepositorysavetimerstatenull-bypasses-jsonstore-synchronization-and-races-with-background-saf-restore) | Open | High | Core / Persistence | `LocalRepository.saveTimerState(null)` bypasses `JsonStore` synchronization and races with background SAF restore (`REPLACE`) | `v0.1.8+` (`daa37bf`) | — |
| [BUG-121](#bug-121--non-atomic-saf-export-payloadtoken-race-can-silently-wipe-staged-export-and-write-a-0-byte-file) | Open | High | Settings / Backup | Non-atomic SAF export payload/token race can silently wipe staged export and write a 0-byte file | `v0.1.8+` (`daa37bf`) | — |
| [BUG-122](#bug-122--requirementsmd-and-test_planmd-have-stale-1-sl-step-up-wrong-auto-inning-player-and-omitted-specverification-clauses) | Open | High | Requirements / Spec | `REQUIREMENTS.md` and `TEST_PLAN.md` have stale `+1 SL` step-up, wrong Auto-Inning player, and omitted spec/verification clauses | `v0.1.8+` (`daa37bf`) | — |
| [BUG-123](#bug-123--designmd-and-project-docs-have-stale-sl-step-up-api-internal-saf-staging-contradiction-and-missing-uitpalayout-documentation) | Open | High | Design / Architecture | `DESIGN.md` and project docs have stale SL Step-Up API, internal SAF staging contradiction, and missing UI/TPA/layout documentation | `v0.1.8+` (`daa37bf`) | — |
| [BUG-124](#bug-124--generatethirdpartynotices-emits-pom-only-boms-misattributes-orgjetbrainsannotations-hardcodes-apache-20-and-drifts-from-third_party_noticesmd) | Open | Medium | Build / CI | `generateThirdPartyNotices` emits POM-only BOMs, misattributes `org.jetbrains:annotations`, hardcodes Apache 2.0 without POM verification, and drifts from `THIRD_PARTY_NOTICES.md` | `v0.1.8+` (`daa37bf`) | — |
| [BUG-125](#bug-125--saving-an-in-progress-combined-apa-9-ball--tpa-match-early-drops-unlogged-current-turn-pocketed-balls) | Open | Medium | Scorekeeper (9-Ball) | Saving an in-progress Combined APA 9-Ball + TPA match early drops unlogged current-turn pocketed balls from linked TPA history | `v0.1.8+` (`daa37bf`) | — |
| [BUG-126](#bug-126--changing-defaultshotseconds-in-settings-while-clock-is-running-paused-mid-shot-or-expired-leaves-shotdurationseconds-stale) | Open | Medium | Shot Clock | Changing `defaultShotSeconds` in Settings while the clock is running, paused mid-shot, or expired leaves `shotDurationSeconds` permanently stale | `v0.1.8+` (`daa37bf`) | — |
| [BUG-127](#bug-127--scorekeeper-undo-desynchronizes-timercontroller-active-player-and-leaves-undone-60s-coaching-timeouts-running) | Open | Medium | Scorekeeper (8-Ball) | Scorekeeper Undo (inline `Undo` and toolbar `UNDO`) desynchronizes `TimerController` active player and leaves undone `60s` coaching timeouts running | `v0.1.8+` (`daa37bf`) | — |
| [BUG-128](#bug-128--dry-break-submits-non-zero-pocketed-balls-with-0-errors-and-standalone-tpa-leaves-break-balls-and-dry-break-unlocked-mid-rack) | Open | Medium | TPA & Analytics | `Dry Break` submits non-zero pocketed balls with 0 errors in Combined and Standalone TPA; Standalone TPA leaves `Break Balls` and `Dry Break` unlocked mid-rack | `v0.1.8+` (`daa37bf`) | — |
| [BUG-129](#bug-129--matchhistorydialogistrackedsidewinner-fails-to-exclude-generic-player-1-and-skips-exactprimary-tie-breaking) | Open | Medium | TPA & Analytics | `MatchHistoryDialog.isTrackedSideWinner()` fails to exclude `generic` Player 1 and skips exact/primary tie-breaking during player search | `v0.1.8+` (`daa37bf`) | — |
| [BUG-130](#bug-130--async-settingsdialogexportbackup-to-mainactivitylaunchexport-lacks-activity-finishingdestroyed-guard) | Open | Medium | Settings / Backup | Async `SettingsDialog.exportBackup()` to `MainActivity.launchExport()` lacks Activity `isFinishing()`/`isDestroyed()` guard | `v0.1.8+` (`daa37bf`) | — |
| [BUG-131](#bug-131--timercontrollerstart-unconditionally-calls-synccuemarkers-skipping-unfired-cues-on-pauseresume-within-200ms) | Open | Low | Shot Clock | `TimerController.start()` unconditionally calls `syncCueMarkers()`, skipping an unfired threshold cue on pause/resume within a `200ms` tick window | `v0.1.8+` (`daa37bf`) | — |
| [BUG-132](#bug-132--apanineballenginenexteligiblestepupskilllevel-falls-back-to-player-2-on-invalid-winner-and-stepupmilestone-allows-tosl--fromsl) | Open | Low | Scorekeeper (9-Ball) | `ApaNineBallEngine.nextEligibleStepUpSkillLevel` falls back to Player 2 on invalid/0 `winnerPlayer` and ignores completion state; `StepUpMilestone` allows `toSl <= fromSl` | `v0.1.8+` (`daa37bf`) | — |
| [BUG-133](#bug-133--jsonstorewriteatomic-throws-illegalargumentexception-on-1-character-filenames-and-finally-cleanup-masks-primary-ioexception) | Open | Low | Core / Persistence | `JsonStore.writeAtomic` throws `IllegalArgumentException` on 1-character filenames and `finally` cleanup can mask primary `IOException` | `v0.1.8+` (`daa37bf`) | — |
| [BUG-134](#bug-134--android-appbuildgradle-release-signing-check-treats-blank-storefile-directory-as-existing-keystore-and-skips-ci-fallback) | Open | Low | Build / CI | `android-app/build.gradle` release signing check treats blank `storeFile` directory as an existing keystore and skips CI fallback when `keystore.properties` exists | `v0.1.8+` (`daa37bf`) | — |
| [BUG-135](#bug-135--disabled-undo-turn-in-tpatabview-and-bound-disabled---buttons-in-tpauiwidgetsballstepper-render-at-full-opacity) | Open | Low | TPA & Analytics | Disabled `Undo Turn` in `TpaTabView` and bound-disabled `-`/`+` buttons in `TpaUiWidgets.BallStepper` render at full opacity | `v0.1.8+` (`daa37bf`) | — |
| [BUG-136](#bug-136--diamondrailguideview-hardcodes-raw-pixel-offsets-and-text-size-instead-of-dpsp) | Open | Low | Drills & Lab | `DiamondRailGuideView` hardcodes raw pixel offsets and text size instead of `dp`/`sp`, inverting `"Cue"`/`"Aim"` labels on `mdpi` and shrinking text on `xxxhdpi` | `v0.1.8+` (`daa37bf`) | — |
| [BUG-137](#bug-137--shotclocktabview-cue-alerts-status-settingsdialog-sound-label-and-scorekeepernineballcontrolstrysubmitwin-break-balls-parsing) | Open | Low | Shot Clock | `ShotClockTabView` shows `"Cue Alerts: Off"` when haptics are enabled, `SettingsDialog` sound label omits countdown ticks, and `ScorekeeperNineBallControls.trySubmitWin()` silently parses invalid Break Balls as `0` | `v0.1.8+` (`daa37bf`) | — |

---

## Open Issues

### BUG-120 — `LocalRepository.saveTimerState(null)` bypasses `JsonStore` synchronization and races with background SAF restore

- **Status:** Open | **Severity:** High | **Area:** Core / Persistence | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/storage/LocalRepository.java:196-204`, `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/storage/JsonStore.java:192, 226-248`, `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/BackupRestoreService.java:182`
- **Problem / Reproduction:**
  - `LocalRepository.saveTimerState(null)` calls `Files.deleteIfExists(path)` and `Files.deleteIfExists(backup)` directly without acquiring `JsonStore`'s monitor (`synchronized`).
  - During background SAF `REPLACE` restore (`BackupRestoreService.restoreBackupJson` -> `saveTimerState(null)`), `TimerController` on the main thread can concurrently call `repository.saveTimerState(...)` -> `jsonStore.writeAtomic(...)`, causing either `NoSuchFileException` in `JsonStore` backup copy or resurrecting stale pre-restore timer state right before `reloadAfterRestore()` reads it.
- **Expected Behavior / Fix:** Add `public synchronized void deleteWithBackup(Path path) throws IOException` to `JsonStore` and call `jsonStore.deleteWithBackup(path)` in `LocalRepository.saveTimerState(null)`.

### BUG-121 — Non-atomic SAF export payload/token race can silently wipe staged export and write a 0-byte file

- **Status:** Open | **Severity:** High | **Area:** Settings / Backup | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `android-app/src/main/java/com/gavel/billiardtoolbox/android/app/BilliardToolBoxApp.java:58-60, 153-168`, `android-app/src/main/java/com/gavel/billiardtoolbox/android/MainActivitySafHelper.java:31-48, 62-69, 97-128`
- **Problem / Reproduction:**
  - `BilliardToolBoxApp.setPendingExportPayload(payload)` assigns `this.pendingExportPayload` before calling `exportToken.incrementAndGet()` without mutual exclusion against `clearPendingExportPayloadIfTokenMatches(token)` on `ioExecutor`. Overlapping exports can wipe `payload2` and write a 0-byte file while reporting `"Export saved"`.
  - Additionally, `MainActivitySafHelper.clearStagedPayload()` deletes `pending-export.tmp` synchronously on the main thread while `stageExportPayload()` may be writing the same file on `ioExecutor`.
- **Expected Behavior / Fix:** Encapsulate `(token, payload)` in an immutable `PendingExport` record stored in an `AtomicReference` (using `compareAndSet`) or synchronize both methods on a private lock, and move `clearStagedPayload()` file deletion onto `app.runIo(...)` guarded by token.

### BUG-122 — `REQUIREMENTS.md` and `TEST_PLAN.md` have stale `+1 SL` step-up, wrong Auto-Inning player, and omitted spec/verification clauses

- **Status:** Open | **Severity:** High | **Area:** Requirements / Spec | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `docs/REQUIREMENTS.md:47, 53, 59, 67, 69-74, 87, 92, 102, 139, 148, 214-218, 234-240`, `docs/TEST_PLAN.md:20, 31-32, 53`, `docs/TRACEABILITY_MATRIX.md:47, 49, 87`, `docs/TODO.md:28`
- **Problem / Reproduction:**
  - `REQ-2.1.4` (`REQUIREMENTS.md:67`), `TRACEABILITY_MATRIX.md:49`, and `TEST_PLAN.md:32` still state unconditional `+1 SL` instead of jumping to the lowest SL (`currentSl + 1 .. 9`) whose official target strictly exceeds `winnerScore` (disabling step-up when `winnerScore >= 75`).
  - `TEST_PLAN.md:31-32` (and `TODO.md:28`) state Auto-Inning increments on "Player 2" turn end instead of the lag loser / bottom-of-inning player, cites tab #3 as `TPA & Stats`, and omits Stalemate and `generic` verification steps claimed by `TRACEABILITY_MATRIX.md:47, 49, 87` (as well as `"Use Shot Clock"` toggle, dimmed `P1`/`P2` 9-ball icons, and inline `Undo`).
  - `REQUIREMENTS.md` omits: non-break `Break Balls` lock & break-only/active-shooter scoping (`REQ-2.1.2`–`2.1.4`), 9-Ball mid-rack match-win & stalemate TPA flush (`REQ-2.1.5`), inline `Undo` beside `Next Turn` & Match History `Win %` attribution (`REQ-2.1.7`), `Replace All` clearing `timer-state.json` & `Clear All` resetting `AppSettings` (`REQ-2.6.3`), and `generateCoverageBadge` / `generateThirdPartyNotices` / `release.yml` signing (`REQ-3.2`).
  - `REQ-2.2.1` says "compact Scorekeeper bar" (confusable with optional Shot Clock strip) rather than the always-visible Scorekeeper header metadata line, and `REQ-2.4.1` omits that `Won Rack` forces `foul = NONE` and `NONE + NONE` turns are exempt from Position `5b`.
- **Expected Behavior / Fix:** Sync `docs/REQUIREMENTS.md`, `docs/TEST_PLAN.md`, `docs/TRACEABILITY_MATRIX.md`, and `docs/TODO.md` with the implemented and verified rules.

### BUG-123 — `DESIGN.md` and project docs have stale SL Step-Up API, internal SAF staging contradiction, and missing UI/TPA/layout documentation

- **Status:** Open | **Severity:** High | **Area:** Design / Architecture | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `docs/DESIGN.md:14, 90-125, 165, 169, 221, 255-260, 300, 314-320`, `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/MatchScoringService.java:259-271`, `README.md:33`, `docs/TODO.md:28-29, 36`, `docs/IMPLEMENTATION_PLAN.md:70, 79, 85, 98, 105, 109, 112`
- **Problem / Reproduction:**
  - `DESIGN.md §2.2` cites stale `promoteWinnerSkillLevel(winnerPlayer)` and `+1 SL` step-up (`MatchScoringService.promoteNineBallWinnerAndContinue` Javadoc & undo label `"Step Up SL (+1)"` are also stale).
  - `DESIGN.md §4.1` omits inline `Undo` beside `Next Turn`, 9-Ball post-break `RackTag` hiding, Combined 8-Ball non-break `Break Balls` lock & break-only tag hiding, and 5 UI helper classes (`DialogLifecycleHelper`, `DateFilterBar`, `MatchSetupProfileSync`, `DrillDialogs`, `BreakLogFormDialog`).
  - `DESIGN.md §2.5` omits `isOpeningTurnOfRack` on Break Error and `!(endCategory == NONE && foulCategory == NONE)` on Position `5b`.
  - `DESIGN.md §1.1:14` contradicts `§4.2:328` on SAF staging (`SavedInstanceState` payload vs `cacheDir/pending-export.tmp`); `§3:300` misdescribes `JsonStore.readWithBackup` exception handling; `§1.3` omits `config/licenses/APACHE-2.0.txt`, `THIRD_PARTY_NOTICES.md`, `MainActivitySafHelper`, `UiMockupTest`/`UiExtendedMockupTest`, `BuildInfo`, `RackBaseline`, and `SeedDataRules`.
  - `README.md`, `docs/TODO.md`, and `docs/IMPLEMENTATION_PLAN.md` have stale release versions (`v0.1.5`–`v0.1.6` vs `v0.1.8`), stale test counts (`19`/`71` vs `109`), `JUnit 5` vs `JUnit 6`, Shot Clock tab title (`Shot Clock & Match Timer`), and deleted class `MatchSetupAndHistoryDialogs`.
- **Expected Behavior / Fix:** Sync `docs/DESIGN.md`, `MatchScoringService.promoteNineBallWinnerAndContinue` Javadoc/undo description, `README.md`, `docs/TODO.md`, and `docs/IMPLEMENTATION_PLAN.md`.

### BUG-124 — `generateThirdPartyNotices` emits POM-only BOMs, misattributes `org.jetbrains:annotations`, hardcodes Apache 2.0, and drifts from `THIRD_PARTY_NOTICES.md`

- **Status:** Open | **Severity:** Medium | **Area:** Build / CI | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `android-app/build.gradle:251-289`, `THIRD_PARTY_NOTICES.md:10-16`, `docs/REQUIREMENTS.md:218`, `docs/CODING_STANDARDS.md:99`, `ci.sh`
- **Problem / Reproduction:**
  - `generateThirdPartyNotices` iterates `resolutionResult.allComponents`, emitting 7 POM-only/BOM entries with 0 JAR/AAR files alongside the 56 real runtime artifacts (`Bundled Runtime Libraries (63)`).
  - Checks `id.group.startsWith('org.jetbrains.')` (trailing dot), so `org.jetbrains:annotations:13.0` is labeled `"Copyright (c) Respective copyright holders"` instead of `"JetBrains s.r.o."`.
  - Hardcodes `Apache License 2.0` on every artifact without reading Maven POM `<licenses>` (or parent POMs) or failing on unapproved non-Apache dependencies.
  - `THIRD_PARTY_NOTICES.md` is hand-maintained and omits `com.google.guava:listenablefuture:1.0`, `org.jetbrains.kotlinx:kotlinx-coroutines-*`, `org.jspecify:jspecify:1.0.0`, and 9 transitive AndroidX modules despite `REQUIREMENTS.md:218` and `CODING_STANDARDS.md:99` stating both are build-generated.
- **Expected Behavior / Fix:** Per user preference: iterate resolved JAR/AAR artifacts via `artifactView`, fix `org.jetbrains` attribution to `JetBrains s.r.o.`, resolve Maven POMs (including parent POMs) to verify licenses and fail on unapproved non-Apache licenses, and keep `THIRD_PARTY_NOTICES.md` synced/verified automatically in CI.

### BUG-125 — Saving an in-progress Combined APA 9-Ball + TPA match early drops unlogged current-turn pocketed balls

- **Status:** Open | **Severity:** Medium | **Area:** Scorekeeper (9-Ball) | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/MatchScoringService.java:314-326`, `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/NineBallTpaHelper.java:101-150`
- **Problem / Reproduction:**
  - Start a Combined APA 9-Ball + TPA match, pocket balls `1`–`3` without ending the turn, and tap `Finish / Save Early` (`archiveActiveMatch(true, ...)`).
  - `archiveActiveMatch` only calls `flushPendingWinTurnIfNeeded` when `completed == true`, so unlogged current-turn pocketed balls are omitted from `tpaInnings()` and the archived linked `TpaMatchRecord` even though `nineBallRackState` and `playerOneScore` retain them.
- **Expected Behavior / Fix:** Call `NineBallTpaHelper.flushPendingStalemateTurnsIfNeeded` (renamed to `flushPendingUnfinishedTurnsIfNeeded`) in the `!completed` branch of `MatchScoringService.archiveActiveMatch`.

### BUG-126 — Changing `defaultShotSeconds` in Settings while clock is running, paused mid-shot, or expired leaves `shotDurationSeconds` stale

- **Status:** Open | **Severity:** Medium | **Area:** Shot Clock | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/ShotClockStateMachine.java:74-86`
- **Problem / Reproduction:**
  - `ShotClockStateMachine.updateConfig` gates updating `shotDurationSeconds` on `atFullOldDefault` (`!running && !timeoutMode && remainingMillis == oldDefault * 1000`).
  - If the user changes Default Shot Clock (e.g. `20s` -> `30s`) while the clock is running, paused mid-shot, or expired, `shotDurationSeconds` stays `20` permanently across all future `resetShot()`, `onTurnAdvanced()`, `onNewRack()`, and new matches.
- **Expected Behavior / Fix:** Update `this.shotDurationSeconds = updated.defaultShotSeconds()` whenever `updated.defaultShotSeconds() != oldDefault && shotDurationSeconds == oldDefault`, and only overwrite `remainingMillis` when paused at the full old default.

### BUG-127 — Scorekeeper Undo desynchronizes `TimerController` active player and leaves undone `60s` coaching timeouts running

- **Status:** Open | **Severity:** Medium | **Area:** Scorekeeper (8-Ball) | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ScorekeeperEightBallControls.java:71-83`, `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ScorekeeperTabView.java:147-156`, `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ScorekeeperCardsHelper.java:205-214`, `android-app/src/main/java/com/gavel/billiardtoolbox/android/service/TimerController.java:176-204`
- **Problem / Reproduction:**
  - Undoing via inline `Undo` or toolbar `UNDO` calls `app.matchService().undoLastAction()` without updating `TimerController`.
  - Undoing a `TO` tap reverts the timeout count on the player card while the `60s` coaching timeout continues counting down and firing audio/haptic alerts; undoing `Next Turn` leaves `ShotClockStateMachine.activePlayer` inverted relative to the Scorekeeper's active shooter.
- **Expected Behavior / Fix:** Per user preference: route both inline `Undo` and toolbar `UNDO` through a shared `ScorekeeperTabView.performUndo()` helper; cancel an active coaching timeout via `resetShot()` if a timeout was undone, and when `activePlayer` changes on undo, sync `activePlayer` on `ShotClockStateMachine` and reset the shot clock to paused full duration.

### BUG-128 — `Dry Break` submits non-zero pocketed balls with 0 errors and Standalone TPA leaves `Break Balls` and `Dry Break` unlocked mid-rack

- **Status:** Open | **Severity:** Medium | **Area:** TPA & Analytics | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ScorekeeperCombinedTpaCard.java:246-256, 287-292`, `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/TpaTurnEntryCard.java:96-103, 146-184`
- **Problem / Reproduction:**
  - Tapping `Dry Break` in Combined or Standalone TPA submits whatever non-zero `Break Balls`, `Run Balls`, or 9-Ball `Turn Balls (Auto)` are currently set with `0` errors.
  - Standalone `TpaTurnEntryCard` also keeps `Break Balls` and `Dry Break` enabled on non-break turns of a rack.
- **Expected Behavior / Fix:** Per user preference: disable and dim `Dry Break` whenever any balls are counted (`breakBalls > 0 || runBalls > 0`, or `autoBalls > 0` in 9-Ball) and reject on submit; in Standalone TPA, detect the opening break turn (`innings.isEmpty() || last.rackNumber() != currentRackNumber`) and disable `Break Balls` and hide `Dry Break` on non-break turns.

### BUG-129 — `MatchHistoryDialog.isTrackedSideWinner()` fails to exclude `generic` Player 1 and skips exact/primary tie-breaking

- **Status:** Open | **Severity:** Medium | **Area:** TPA & Analytics | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/MatchHistoryDialog.java:206-221`
- **Problem / Reproduction:**
  - In a match where Player 1 is `Generic` (`profileId = "generic"`) and Player 2 is `"Eric"` (winner), filtering Match History by `"er"` matches both `"generic"` and `"eric"` in `isTrackedSideWinner()`, leaving `trackedSide = 1` and reporting `Win 0%` instead of `Win 100%`.
  - When both non-generic names match a substring, `isTrackedSideWinner()` always picks Player 1 instead of exact-match -> Primary User -> Player 1 tie-breaking.
- **Expected Behavior / Fix:** Exclude `PlayerProfile.isGenericId(...)` (and Play-the-Ghost Player 2) when matching `playerQuery` and align tie-breaking with `EqualizerMetricsHelper.resolveQueriedSide()`.

### BUG-130 — Async `SettingsDialog.exportBackup()` to `MainActivity.launchExport()` lacks Activity finishing/destroyed guard

- **Status:** Open | **Severity:** Medium | **Area:** Settings / Backup | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/SettingsDialog.java:151-162`, `android-app/src/main/java/com/gavel/billiardtoolbox/android/MainActivity.java:318-321`
- **Problem / Reproduction:**
  - `SettingsDialog.exportBackup()` serializes JSON on `ioExecutor` and posts `exportHandler.accept(...)` to `MainActivity.launchExport()`, which launches `exportLauncher` without checking `isFinishing() || isDestroyed()`. Rotating or closing the Activity mid-export can throw `IllegalStateException` and orphan `pending-export.tmp`.
- **Expected Behavior / Fix:** Guard `MainActivity.launchExport(...)` with `if (isFinishing() || isDestroyed()) { return; }`.

### BUG-131 — `TimerController.start()` unconditionally calls `syncCueMarkers()`, skipping unfired cues on pause/resume within `200ms`

- **Status:** Open | **Severity:** Low | **Area:** Shot Clock | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `android-app/src/main/java/com/gavel/billiardtoolbox/android/service/TimerController.java:138-143, 242-246, 254-279`
- **Problem / Reproduction:**
  - If the user pauses immediately after crossing `10s` or `5..1s` (within the `200ms` tick interval before `tickRunnable` runs) and resumes, `TimerController.start()` calls `syncCueMarkers(snapshot)` and marks that threshold as already fired, silently skipping the cue.
- **Expected Behavior / Fix:** Only call `syncCueMarkers(...)` in `start()` when starting fresh/from expired (`remainingMillis <= 0L` or at full duration), preserving `lastCueLevel` / `lastCueSecond` across mid-countdown pause/resume.

### BUG-132 — `ApaNineBallEngine.nextEligibleStepUpSkillLevel` falls back to Player 2 on invalid winner and `StepUpMilestone` allows `toSl <= fromSl`

- **Status:** Open | **Severity:** Low | **Area:** Scorekeeper (9-Ball) | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/ApaNineBallEngine.java:150-161, 194-203`, `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/model/StepUpMilestone.java:25-33`
- **Problem / Reproduction:**
  - Passing `winnerPlayer = 0` (or an incomplete/lag-pending match or losing player) to `ApaNineBallEngine.nextEligibleStepUpSkillLevel(match, winnerPlayer)` silently evaluates Player 2's SL/score and returns a positive SL instead of `-1`.
  - `StepUpMilestone` validates `fromSl` and `toSl` ranges independently without requiring `toSl > fromSl`.
- **Expected Behavior / Fix:** Return `-1` from `nextEligibleStepUpSkillLevel` unless `winnerPlayer` is `1` or `2`, `!lagPending()`, `completed()`, and `match.winnerPlayer() == winnerPlayer`; enforce `toSl > fromSl` in `StepUpMilestone`.

### BUG-133 — `JsonStore.writeAtomic` throws `IllegalArgumentException` on 1-character filenames and `finally` cleanup masks primary `IOException`

- **Status:** Open | **Severity:** Low | **Area:** Core / Persistence | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/storage/JsonStore.java:232-247`
- **Problem / Reproduction:**
  - `JsonStore.writeAtomic` builds `prefix = fileName + "."`, throwing `IllegalArgumentException` on 1-character filenames (`Files.createTempFile` requires `prefix.length() >= 3`).
  - Its `finally { Files.deleteIfExists(tmp); }` block can throw and mask a primary write `IOException`.
- **Expected Behavior / Fix:** Pad temp-file prefixes to at least 3 characters and attach any cleanup `IOException` via `primary.addSuppressed(cleanupEx)`.

### BUG-134 — `android-app/build.gradle` release signing check treats blank `storeFile` directory as existing keystore and skips CI fallback

- **Status:** Open | **Severity:** Low | **Area:** Build / CI | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `android-app/build.gradle:24-27, 54-69`
- **Problem / Reproduction:**
  - `file(keystoreProps.getProperty('storeFile', '')).exists()` resolves blank `storeFile` to the `android-app/` directory (`.exists() == true`), falsely setting `hasReleaseSigning = true`.
  - `signingConfigs.release` branches on `keystorePropsFile.exists()` instead of valid local keystore file, skipping `ANDROID_KEYSTORE_PATH` fallback when `keystore.properties` has a missing/blank `storeFile`.
- **Expected Behavior / Fix:** Split into explicit `hasLocalSigning` (`!localStorePath.isEmpty() && file(localStorePath).isFile()`) and `hasCiSigning` (`file(ciKeystorePath).isFile()`), and branch `signingConfigs.release` on `hasLocalSigning`.

### BUG-135 — Disabled `Undo Turn` in `TpaTabView` and bound-disabled `-`/`+` buttons in `TpaUiWidgets.BallStepper` render at full opacity

- **Status:** Open | **Severity:** Low | **Area:** TPA & Analytics | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/TpaTabView.java:318-321`, `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/TpaUiWidgets.java:207-211`
- **Problem / Reproduction:**
  - `UiSupport.makeSecondaryButton()` sets static single-color text/stroke, so `setEnabled(false)` without `setAlpha(UiSupport.DISABLED_ALPHA)` leaves `Undo Turn` (at 0 turns) and `-`/`+` stepper buttons (at `0` or `maxValue`) looking full-opacity active.
- **Expected Behavior / Fix:** Apply `UiSupport.DISABLED_ALPHA` when disabled in `TpaTabView.renderActionCard()` and `TpaUiWidgets.BallStepper.refresh()`.

### BUG-136 — `DiamondRailGuideView` hardcodes raw pixel offsets and text size instead of `dp`/`sp`

- **Status:** Open | **Severity:** Low | **Area:** Drills & Lab | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/GeometryDiagramViews.java:26-43, 117-143`
- **Problem / Reproduction:**
  - `DiamondRailGuideView` uses raw `px` constants (`MARGIN = 16f`, `CUE_OFFSET = 20f`, `AIM_OFFSET = 20f`, `MARKER_LABEL_OFFSET = 34f`, `LABEL_TEXT_PX = 20f`) inside a `dp`-sized container (`124dp`), inverting `"Cue"` above `"Aim"` on `mdpi` (`1x`) and shrinking text to `5dp` on `xxxhdpi` (`4x`).
- **Expected Behavior / Fix:** Convert layout offsets, strokes, radii, and label text sizes in `DiamondRailGuideView` (and `CutAngleGuideView`) to `dp`/`sp` via `DisplayMetrics` / `TypedValue`.

### BUG-137 — `ShotClockTabView` Cue Alerts status, `SettingsDialog` sound label, and `ScorekeeperNineBallControls.trySubmitWin()` Break Balls parsing

- **Status:** Open | **Severity:** Low | **Area:** Shot Clock | **Found In:** `v0.1.8+` (`daa37bf`)
- **Files:** `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ShotClockTabView.java:188-190`, `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/SettingsDialog.java`, `android-app/src/main/res/values/strings.xml:42`, `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ScorekeeperNineBallControls.java:255-264, 334-340`
- **Problem / Reproduction:**
  - `ShotClockTabView.renderSnapshot()` formats `Cue Alerts` using only `cfg.soundEnabled()`, showing `"Cue Alerts: Off"` even when haptic cues are enabled.
  - `SettingsDialog` still labels the sound toggle `"Warning/expire sound cues"` instead of reflecting the `5..1s` countdown ticks added in `BUG-117`.
  - `ScorekeeperNineBallControls.trySubmitWin()` uses `parseNonNeg()` which catches `NumberFormatException` on blank or integer-overflow Break Balls input and silently submits `0` instead of keeping the validated dialog open. (Per user decision, inline `Undo` remains scoped to Standard 8-Ball/9-Ball only.)
- **Expected Behavior / Fix:** Format `ShotClockTabView` Cue Alerts from both `soundEnabled` and `hapticEnabled` (`Sound + Vibrate` / `Sound` / `Vibrate` / `Off`), update the `SettingsDialog` sound label to `"Countdown / warning / expire sound cues"`, and parse Break Balls strictly with `Integer.parseInt(raw.trim())` in `trySubmitWin()`.

---

## Resolved Issues

### BUG-115 — Bundle full third-party open-source licenses and add in-app license viewer

- **Status:** Verified | **Severity:** Medium | **Area:** Help / About | **Fixed In:** `v0.1.8+` (2026-12-30)
- **Resolution:** Added verbatim `config/licenses/APACHE-2.0.txt`, `THIRD_PARTY_NOTICES.md`, and `:android-app:generateThirdPartyNotices` (resolving `releaseRuntimeClasspath` offline into `assets/third_party_notices.txt`), plus the **Open-Source Licenses** viewer in `AboutAndLogsDialog` (removing test-only libraries from the summary). Verified via `ReviewRound2UiTest` and APK asset inspection.

### BUG-116 — Remove overall match elapsed timer display and reset button from Shot Clock tab

- **Status:** Verified | **Severity:** Low | **Area:** Shot Clock | **Fixed In:** `v0.1.8+` (2026-12-30)
- **Resolution:** Removed `Match Elapsed: MM:SS` (`elapsedView` and `clock_elapsed_format`) and `Reset Match Timer` from `ShotClockTabView` while keeping elapsed match timing in Scorekeeper and archived match records. Verified via `ReviewRound2UiTest` and regenerated Shot Clock mockups.

### BUG-117 — Add per-second audio and haptic countdown ticks for 5 seconds and under

- **Status:** Verified | **Severity:** Low | **Area:** Shot Clock | **Fixed In:** `v0.1.8+` (2026-12-30)
- **Resolution:** Updated `TimerController.maybeTriggerCue()` with `lastCueSecond` tracking to emit a short audio tick and haptic pulse once per second at `5, 4, 3, 2, 1` seconds remaining (keeping the `10s` Warning beep and longer `0s` Expired tone/pulse) across both Shot Clock and `60s` Coaching Timeout. Verified via `ReviewRound2UiTest`.

### BUG-118 — Dim pocketed 9-ball icons and show color-matched `P1`/`P2` label on the ball

- **Status:** Verified | **Severity:** Low | **Area:** Scorekeeper (9-Ball) | **Fixed In:** `v0.1.8+` (2026-12-30)
- **Resolution:** Updated `BilliardBallDrawable` to dim pocketed `PLAYER_ONE`/`PLAYER_TWO` ball bodies (`35%` opacity) while keeping the highlight ring at `100%` brightness and drawing bold color-matched `P1` (green) / `P2` (blue) centered on the ball, and updated `ScorekeeperNineBallControls` captions to display `Ball <N>` underneath. Verified via `ReviewRound2UiTest` and regenerated 9-Ball mockups.

### BUG-119 — Add inline `Undo` button next to `Next Turn` in Standard APA 8-Ball and 9-Ball Scorekeeper

- **Status:** Verified | **Severity:** Low | **Area:** Scorekeeper (8-Ball) / Scorekeeper (9-Ball) | **Fixed In:** `v0.1.8+` (2026-12-30)
- **Resolution:** Added `ScorekeeperEightBallControls.buildEndTurnRow()` placing primary `Next Turn (<Opponent>)` (~70% width) beside secondary `Undo` (~30% width, disabled/dimmed when `!canUndo()`) in both Standard APA 8-Ball and Standard APA 9-Ball while preserving the top toolbar `UNDO` action. Verified via `ScorekeeperAndTpaUxRegressionTest`, `ReviewRound2UiTest`, and regenerated Scorekeeper mockups.

### BUG-097 — `TimerController` ticker permanently freezes after finishing and relaunching `MainActivity` in same process

- **Status:** Verified | **Severity:** High | **Area:** Shot Clock | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Added `syncTicker()` inside `TimerController.addListener()` so an active shot countdown or elapsed match timer resumes immediately whenever a UI listener re-attaches after Activity relaunch.

### BUG-098 — `packageApk` release-signing guard is silently bypassed by Gradle `Copy` `@SkipWhenEmpty`

- **Status:** Verified | **Severity:** High | **Area:** Build / CI | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Replaced `tasks.register('packageApk', Copy)` in `android-app/build.gradle` with a plain `DefaultTask` using `Files.copy(...)` in `doLast` so `-PrequireReleaseSigning=true` always throws `GradleException` when signing credentials are absent.

### BUG-099 — Unsynchronized `JsonStore` and fixed `.tmp` path race with background SAF backup restore

- **Status:** Verified | **Severity:** High | **Area:** Core / Persistence | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Synchronized `JsonStore.readWithBackup()` and `writeAtomic()`, switched `writeAtomic()` to unique sibling temp files via `Files.createTempFile(...)`, and added a non-cancelable `"Restoring Backup"` progress dialog in `MainActivitySafHelper.executeRestoreAsync()`.

### BUG-100 — Combined APA 8-Ball + TPA keeps `Break Balls` stepper enabled and credits break balls on non-break turns

- **Status:** Verified | **Severity:** High | **Area:** Scorekeeper (8-Ball) | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Gated `breakEnabled` and `buildRequest` break balls on `isBreakTurnOfCurrentRack()` for both APA 8-Ball and 9-Ball in `ScorekeeperCombinedTpaCard`, labeling non-break turns `"Break (Not Break)"`. Verified via `ReviewRound2UiTest`.

### BUG-101 — `MatchSetupDialog` loses default Player 1 saved profile when opened in Play-the-Ghost mode

- **Status:** Verified | **Severity:** High | **Area:** Play-the-Ghost | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Synchronously seeded `p1ProfileId[0]`, `p1Name`, and `sl1` from `profiles.get(0)` in `MatchSetupDialog.wireBothProfiles()` before `bindDisciplineToggle` runs `setPlayerOneGenericAllowed()`. Verified via `ReviewRound2UiTest`.

### BUG-102 — `DialogLifecycleHelper` lacks Activity finishing guard and 27 dialogs bypass tracking

- **Status:** Verified | **Severity:** High | **Area:** Core / Persistence | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Added `isHostDestroyed(context)` guards to `DialogLifecycleHelper.showTracked`, `showTrackedDialog`, and `showValidated`, and routed all remaining dialogs (including `DatePickerDialog` in `UiSupport.pickDate`) through `DialogLifecycleHelper`. Verified via `ReviewRound2UiTest`.

### BUG-103 — APA 9-Ball SL Step-Up can resume invalid `completed` state when custom target exceeds next SL target

- **Status:** Verified | **Severity:** Medium | **Area:** Scorekeeper (9-Ball) | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Added `ApaNineBallEngine.nextEligibleStepUpSkillLevel()` to jump ahead to the lowest SL (up to SL 9) whose official target strictly exceeds `winnerScore` (or return `-1` / hide Step-Up when already `>= 75`), updating `promoteWinnerSkillLevel()` and `ScorekeeperCardsHelper`. Verified via `ReviewRound2CoreTest`.

### BUG-104 — `MatchScoringService.recordCombinedTpaTurn` can reset `breakTurnOfCurrentRack` mid-rack in APA 9-Ball

- **Status:** Verified | **Severity:** Medium | **Area:** Scorekeeper (9-Ball) | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Derived `newRack` strictly from actual rack progression (`currentRackNumber` or `rackHistory.size()` change) in `MatchScoringService.recordCombinedTpaTurn()`.

### BUG-105 — TPA `rackWon` vs `endCategory` mismatch and `UiSupport.formatTpa` `".1000"` rounding bug

- **Status:** Verified | **Severity:** Medium | **Area:** TPA & Analytics | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Enforced `rackWon == (endCategory == TpaEndCategory.WON_RACK)` in `TpaTurnRequest` and `TpaInningEntry`, and fixed `UiSupport.formatTpa()` to round before checking `>= 1000L`. Verified via `ReviewRound2CoreTest` and `ReviewRound2UiTest`.

### BUG-106 — SAF export staging runs synchronously on Main Thread and races on non-volatile `pendingExportPayload`

- **Status:** Verified | **Severity:** Medium | **Area:** Settings / Backup | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Offloaded `SettingsDialog.exportBackup()` JSON serialization and `MainActivitySafHelper.stageExportPayload()` cache writes onto `app.runIo(...)`, made `pendingExportPayload` `volatile`, and added an `AtomicLong` staging token so overlapping SAF writes cannot wipe a newer payload.

### BUG-107 — Eight form dialogs auto-dismiss on validation error and lack `ScrollView` for Landscape

- **Status:** Verified | **Severity:** Medium | **Area:** Core / Persistence | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Wrapped all 8 form/edit dialogs (`showSaveArchiveDialog`, `promptNineBallTpaWin`, `showSaveDialog`, `showCustomDurationDialog`, `showEditSessionDialog`, `editMatchMetadata`, `editTpaDate`, `showEditDateDialog`) in `ScrollView` and routed them through `DialogLifecycleHelper.showValidated` / validated button listeners.

### BUG-108 — `MatchSetupDialog` silently falls back to default SL or Ghost race on blank/invalid input

- **Status:** Verified | **Severity:** Medium | **Area:** Scorekeeper (8-Ball) | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Replaced silent `parseInt(..., fallback)` with strict `parseRequiredInt(...)` in `MatchSetupDialog` so blank or non-numeric SL/race fields keep the validated dialog open with an error. Verified via `ReviewRound2UiTest`.

### BUG-109 — `MatchHistoryDialog` summary Win % ignores player filter and Primary User profile

- **Status:** Verified | **Severity:** Medium | **Area:** TPA & Analytics | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Updated `MatchHistoryDialog.appendSummaryHeader()` and `isTrackedSideWinner()` to attribute wins to the queried player side, else Primary User side, else non-generic side, else Player 1.

### BUG-110 — `TpaTabView` `SHOOTING` badge can be pushed off-screen by long player names in 2P TPA

- **Status:** Verified | **Severity:** Medium | **Area:** TPA & Analytics | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Constrained player names in `TpaTabView.buildPlayerTpaCard()` with `setMaxLines(1)`, `TextUtils.TruncateAt.END`, and `weightedParams` so the `SHOOTING` pill badge stays visible on `360dp` screens.

### BUG-111 — Core model and export edge-case guards: negative `elapsedMillis`, Ghost break scratch on P1 win, and `null` CSV lists

- **Status:** Verified | **Severity:** Low | **Area:** Core / Persistence | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Added `ValidationUtils.requireNonNegative(long, String)` on `MatchRecord.elapsedMillis` and clamping in `MatchScoringService.updateElapsedMillis()`, guarded `GhostMatchEngine` `ghostBreakScratches` on `winSide == 2`, and null-guarded all four `StatsExporter` CSV methods. Verified via `ReviewRound2CoreTest`.

### BUG-112 — Scorekeeper `TO` button stays enabled at `0` timeouts and controls/Geometry canvases lack TalkBack descriptions

- **Status:** Verified | **Severity:** Low | **Area:** Scorekeeper (8-Ball) | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Disabled and dimmed `toBtn` in `ScorekeeperCardsHelper` when `rem <= 0`, and added descriptive TalkBack `contentDescription`s to `+Safe`, `TO`, `DiamondRailGuideView`, and `CutAngleGuideView`. Verified via `ReviewRound2UiTest`.

### BUG-113 — Cross-screen UI consistency: danger buttons, pluralization, `9OS` label, Combined 8-Ball loss label, and spinner layout

- **Status:** Verified | **Severity:** Low | **Area:** TPA & Analytics | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Added `TpaUiWidgets.makeDangerSmallButton()` and applied danger styling to all Discard/Delete/Clear actions across TPA, Settings, Drills, History, Break Log, and Profiles; fixed singular/plural formatting (`1 match`, `1 Turn`, `1 inning`); changed `"%d Snap"` to `"%d 9OS"` in Analytics; updated Combined 8-Ball loss button to name the opponent; aligned `MatchSetupProfileSync` spinner item layout with `UiSupport.makeSpinner`.

### BUG-114 — Documentation drift in `TRACEABILITY_MATRIX.md`, `DESIGN.md`, and `CODING_STANDARDS.md`

- **Status:** Verified | **Severity:** Low | **Area:** Design / Architecture | **Fixed In:** `v0.1.8` (2026-12-28)
- **Resolution:** Updated `docs/TRACEABILITY_MATRIX.md` (`106` tests: `55` core + `51` Android, including `UiExtendedMockupTest`, `ReviewRound2CoreTest`, `ReviewRound2UiTest`), `docs/DESIGN.md` (`MainActivitySafHelper`, `DialogLifecycleHelper`, `-Werror`), and `docs/CODING_STANDARDS.md` (header extensions and `UiExtendedMockupTest.java`).

### BUG-089 — Bottom Navigation active pill uses Material 3 default purple instead of centralized accent color

- **Status:** Verified
- **Severity:** Medium
- **Area:** Core / Persistence
- **Found In:** `v0.1.7+` (`224dbec`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Added `colorSecondaryContainer` (`@color/accent_pill_bg`) and `colorOnSecondaryContainer` (`@color/accent_pill_fg`) to both `values/themes.xml` and `values-night/themes.xml` so `BottomNavigationView`'s active indicator pill and icon tint match the centralized `SteelBlue` theme in Light and Dark Mode. Verified via regenerated Light and Dark Mode mockups.

### BUG-090 — Standalone TPA turn card mixes `Won Rack (*)` with End Turn buttons and omits `SHOOTING` badge

- **Status:** Verified
- **Severity:** Medium
- **Area:** TPA & Analytics
- **Found In:** `v0.1.7+` (`224dbec`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Separated `TpaTurnEntryCard` actions into **`End Turn`** (`Miss (M)`, `Safety (S)`, `Kick (K)`, `Dry Break`, `Foul Only`) and **`End Rack (<Shooter>)`** (`Won Rack (*)`) using `TpaUiWidgets.addSubSectionHeader()`, reused `ScorekeeperCardsHelper.makeShootingBadge()` on the active player card in `TpaTabView`, and compacted the player stat line to `Racks: N | B:N E:N` to eliminate orphaned wrapping. Verified via `ScorekeeperAndTpaUxRegressionTest` and `tab_tpa_active.png`.

### BUG-091 — Shot Clock `+Extension` button appears active during `60s` timeout and when exhausted

- **Status:** Verified
- **Severity:** Medium
- **Area:** Shot Clock
- **Found In:** `v0.1.7+` (`224dbec`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Updated `ShotClockTabView.renderSnapshot()` to disable (`setEnabled(false)`) and dim (`0.45f` alpha) `+Extension` whenever `snapshot.timeoutMode()` is true or the active player has already used their 1/rack extension (when unlimited practice extensions are disabled), and synced `docs/REQUIREMENTS.md` (`REQ-2.2.2`). Verified via `ScorekeeperAndTpaUxRegressionTest` and `shot_clock_timeout_60s.png`.

### BUG-092 — Scorekeeper lag-pending inning steppers lack disabled dimming and completion screen duplicates Archive button

- **Status:** Verified
- **Severity:** Low
- **Area:** Scorekeeper (9-Ball) / Scorekeeper (8-Ball)
- **Found In:** `v0.1.7+` (`224dbec`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Applied `UiSupport.DISABLED_ALPHA` (`0.45f`) to disabled `-`/`+` inning steppers in `ScorekeeperTabView.addInningStepButton()` and hid the duplicate `Save & Archive` button in `renderMatchActionCard()` when `match.completed()` is true (the green completion banner already provides `Archive Match`). Verified via `ScorekeeperAndTpaUxRegressionTest`, `scorekeeper_lag_prompt.png`, and `scorekeeper_9ball_completed_stepup.png`.

### BUG-093 — Play-the-Ghost 9-Ball button says `"Snap (9OB)"` instead of `"9OS"` and Ghost Win buttons lack danger styling

- **Status:** Verified
- **Severity:** Low
- **Area:** Play-the-Ghost
- **Found In:** `v0.1.7+` (`224dbec`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Updated `ScorekeeperGhostControls` to label 9-Ball Ghost snap wins as `"Snap (9OS)"` and styled `Ghost Won` and `Break Scratch (Ghost Win)` with `TpaUiWidgets.makeDangerSecondaryButton()`. Verified via `ScorekeeperAndTpaUxRegressionTest` and `scorekeeper_start_ghost.png`.

### BUG-094 — Geometry Lab diamond diagram overlaps `"Aim"` and `"Cue"` labels on top of rail numbers

- **Status:** Verified
- **Severity:** Low
- **Area:** Drills & Lab
- **Found In:** `v0.1.7+` (`224dbec`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Increased `DiamondRailGuideView.MARKER_LABEL_OFFSET` from `14f` to `34f` so `"Aim"` and `"Cue"` render cleanly inside the felt area without overlapping the top/bottom diamond numbers. Verified via `dialog_geometry_lab.png`.

### BUG-095 — APA Race Charts dialog clips `SL 7` column at `360dp` and omits horizontal-scroll hint

- **Status:** Verified
- **Severity:** Low
- **Area:** Rules & Charts
- **Found In:** `v0.1.7+` (`224dbec`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Reduced `RulesTabView.CHART_CELL_H_PAD` from `7` to `4` so all columns (`P1\P2` and `SL 2`–`SL 7`) fit cleanly inside `360dp` without clipping, and added `"Swipe table horizontally to view all columns"` above the 9-Ball `20-0` chart. Verified via `dialog_apa_race_charts.png`.

### BUG-096 — Analytics Dashboard dialog clips player filter hint, omits persistent labels, and uses `"1 sessions"`

- **Status:** Verified
- **Severity:** Low
- **Area:** TPA & Analytics
- **Found In:** `v0.1.7+` (`224dbec`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Wrapped the Player Filter input (`"Blank = Primary User"`), Discipline spinner, and Table Size spinner with `UiSupport.addLabeledField(...)` in `AnalyticsDashboardDialog`, and added proper singular/plural formatting (`session`/`sessions`, `ball`/`balls`, `error`/`errors`). Verified via `ScorekeeperAndTpaUxRegressionTest` and `dialog_analytics_dashboard.png`.

### BUG-084 — Compact Scorekeeper header and hide break-only 9-Ball tags after break so `Next Turn` fits above the fold

- **Status:** Verified
- **Severity:** Medium
- **Area:** Scorekeeper (9-Ball) / Scorekeeper (8-Ball)
- **Found In:** `v0.1.7` (`48f4586`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Updated `ScorekeeperTabView.renderHeaderCard()` to show `Breaker: <Name> | Time: MM:SS` on a single full-width line above a compact `Innings: N` + `48dp` `-`/`+` stepper row, and updated `ScorekeeperNineBallControls` to hide the break-only rack-tag row (`Standard Rack` / `Next 9 = B&R` / `Next 9 = 9OS`) after the opening break turn. Verified via `ScorekeeperAndTpaUxRegressionTest` and regenerated `UiMockupTest` PNGs.

### BUG-085 — Color-code foul losses and `Discard` with danger styling

- **Status:** Verified
- **Severity:** Low
- **Area:** Scorekeeper (8-Ball) / Scorekeeper (9-Ball)
- **Found In:** `v0.1.7` (`48f4586`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Added `TpaUiWidgets.makeDangerSecondaryButton()` using `@color/danger_fg` for outline and text and applied it to `8-Ball Loss` (Standard & Combined TPA) and `Discard` in `ScorekeeperTabView`.

### BUG-086 — Consolidate Standard 8-Ball foul losses into a single `8-Ball Loss` picker button

- **Status:** Verified
- **Severity:** Medium
- **Area:** Scorekeeper (8-Ball)
- **Found In:** `v0.1.7` (`48f4586`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Replaced the 4 separate foul-loss buttons in `ScorekeeperEightBallControls` with a single danger-styled `8-Ball Loss (<Opponent> Wins)` button that opens a 1-tap reason picker (`Early 8`, `Scratch on 8`, `Wrong Pocket 8`, plus `Scratch on 8OB` on the break turn only) followed by confirmation.

### BUG-087 — Upgrade active player `SHOOTING` indicator from text asterisk to accent pill badge

- **Status:** Verified
- **Severity:** Low
- **Area:** Scorekeeper (8-Ball) / Scorekeeper (9-Ball)
- **Found In:** `v0.1.7` (`48f4586`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Replaced `SL X * SHOOTING` plain text in `ScorekeeperCardsHelper` with a rounded `@color/accent` `SHOOTING` pill badge with bold white text beside the active player's Skill Level.

### BUG-088 — Remove duplicate bottom `Undo` button from Scorekeeper Match Actions card

- **Status:** Verified
- **Severity:** Low
- **Area:** Scorekeeper (8-Ball) / Scorekeeper (9-Ball)
- **Found In:** `v0.1.7` (`48f4586`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Removed the redundant `Undo` button from `ScorekeeperTabView.renderMatchActionCard()` (retaining toolbar `UNDO`), allowing `Share Summary` and `Log Break` to sit cleanly side-by-side.

### BUG-081 — Remove `Credit Opponent` tap mode from APA 9-Ball Scorekeeper

- **Status:** Verified
- **Severity:** Low
- **Area:** Scorekeeper (9-Ball)
- **Found In:** `v0.1.7` (`48f4586`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Removed `TapMode.OPPONENT` (`Credit Opponent`) from `ScorekeeperNineBallControls.java` (leaving `Credit Shooter` and `Mark Dead`, with second-tap reset on marked balls), removed the stale stalemate guard that blocked `BUG-072`'s auto-flush, and synced `docs/REQUIREMENTS.md`, `docs/DESIGN.md`, `ScorekeeperAndTpaUxRegressionTest`, and `UiMockupTest`.

### BUG-082 — Visually separate End Turn actions from End Rack actions in 8-Ball and 9-Ball Scorekeeper UI

- **Status:** Verified
- **Severity:** Medium
- **Area:** Scorekeeper (8-Ball) / Scorekeeper (9-Ball) / TPA & Analytics
- **Found In:** `v0.1.7` (`48f4586`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Added `TpaUiWidgets.addSubSectionHeader()` (subtle horizontal divider + bold section label) to clearly separate **`End Turn`** from **`End Rack`** across `ScorekeeperEightBallControls`, `ScorekeeperNineBallControls`, and `ScorekeeperCombinedTpaCard`. Verified via `ScorekeeperAndTpaUxRegressionTest` and regenerated `UiMockupTest` PNGs.

### BUG-083 — Show only actions that apply to the current active shooter in Scorekeeper

- **Status:** Verified
- **Severity:** Medium
- **Area:** Scorekeeper (8-Ball) / Scorekeeper (9-Ball)
- **Found In:** `v0.1.7` (`48f4586`)
- **Reported:** 2026-12-28
- **Fixed In:** `v0.1.7+` (2026-12-28)

**Resolution**
Scoped `ScorekeeperEightBallControls` and `ScorekeeperCombinedTpaCard` to the active shooter (showing only `<Shooter> Won Rack` and hiding break-only `Break & Run (B&R)`, `8-on-Break (8OB)`, `Scratch on 8OB`, and `Dry Break` after the opening break turn), and disabled/greyed out (`0.45f` alpha) `+Safe` and `TO` on the non-shooting player's card in `ScorekeeperCardsHelper`. Verified via `ScorekeeperAndTpaUxRegressionTest` and regenerated `UiMockupTest` PNGs.

### BUG-070 — Elapsed Match Timer stays at `00:00` and archives `0` when Shot Clock is disabled

- **Status:** Verified
- **Severity:** High
- **Area:** Shot Clock
- **Found In:** `v0.1.6` (`bdad32d`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Added `ShotClockStateMachine.startMatchTimer()` and `TimerController.startMatchTimer()` and invoked it from `MatchSetupDialog.startMatch()` after `resetMatchTimer()` / `onNewRack()` so elapsed match duration ticks and persists independently of whether the inline per-shot countdown is enabled. Verified via `CodeReviewV2RegressionTest` and `CodeReviewV2UiRegressionTest`.

### BUG-071 — `BackupRestoreService.decodeBundle` rejects legacy backups containing a `"generic"` profile before stripping it

- **Status:** Verified
- **Severity:** High
- **Area:** Settings / Backup
- **Found In:** `v0.1.6` (`bdad32d`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Added `BackupRestoreService.stripReservedGenericPlayers(JsonObject)` prior to `GSON.fromJson(...)` in `decodeBundle()` so legacy `"generic"` / `"Generic"` entries in the raw `players` JSON array are stripped cleanly before `PlayerProfile` validation while preserving `profileId = "generic"` references on matches and TPA sessions. Verified via `CodeReviewV2RegressionTest`.

### BUG-072 — Combined APA 9-Ball + TPA drops unlogged current-turn balls on a Stalemate Rack

- **Status:** Verified
- **Severity:** Medium
- **Area:** Scorekeeper (9-Ball)
- **Found In:** `v0.1.6` (`bdad32d`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Added `NineBallTpaHelper.flushPendingStalemateTurnsIfNeeded()` called inside `MatchScoringService.recordStalemateRack()` to credit any unlogged balls pocketed since `turnStartRackState` as a neutral `NONE` / `NONE` entry for the stalemated rack, and updated `TpaCalculatorEngine.qualifiesForPositionFiveB()` so neutral non-foul stalemate flushes charge `0` errors and undo cleanly. Verified via `CodeReviewV2RegressionTest`.

### BUG-073 — `MatchSetupDialog` exposes `"Generic"` in Player 1 spinner during Play-the-Ghost mode

- **Status:** Verified
- **Severity:** Medium
- **Area:** Play-the-Ghost
- **Found In:** `v0.1.6` (`bdad32d`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Updated `MatchSetupDialog` and `MatchSetupProfileSync.setPlayerOneGenericAllowed()` to dynamically omit `"Generic (Untracked Opponent)"` from `p1Spinner` whenever Play-the-Ghost is selected and restore it in APA modes while preserving any selected saved profile. Verified via `CodeReviewV2UiRegressionTest`.

### BUG-074 — `ScorekeeperCombinedTpaCard` wipes in-progress turn inputs on Scorekeeper mutations

- **Status:** Verified
- **Severity:** Medium
- **Area:** TPA & Analytics
- **Found In:** `v0.1.6` (`bdad32d`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Added `TpaUiWidgets.TurnDraft` held by `ScorekeeperTabView` and wired `ScorekeeperCombinedTpaCard` steppers, spinners, and collapsible `ModifierPanel` to preserve in-progress turn inputs across non-turn-ending Scorekeeper re-renders, resetting only when a turn is submitted, rack changes, or match changes. Verified via `CodeReviewV2UiRegressionTest`.

### BUG-075 — `TimerController.release()` is never called in production lifecycle, leaking `ToneGenerator`

- **Status:** Verified
- **Severity:** Medium
- **Area:** Shot Clock
- **Found In:** `v0.1.6` (`bdad32d`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Released `ToneGenerator` in `TimerController.removeListener()` when no listeners remain attached and called `app.timerController().release()` in `MainActivity.onDestroy()` when finishing.

### BUG-076 — Synchronous SAF I/O, backup restore, and rotated log reads run on the Main Thread

- **Status:** Verified
- **Severity:** Medium
- **Area:** Core / Persistence
- **Found In:** `v0.1.6` (`bdad32d`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Added a shared single-thread background executor (`runIo` / `runOnMain`) in `BilliardToolBoxApp` and offloaded SAF export writes, SAF backup reads/restores (`MainActivitySafHelper`), and rotated diagnostic log reads (`AboutAndLogsDialog`) off the Android Main Thread.

### BUG-077 — Screen rotation leaks open `AlertDialog`s and loses live Drill counter and 9-Ball mode state

- **Status:** Verified
- **Severity:** Medium
- **Area:** Drills & Lab
- **Found In:** `v0.1.6` (`bdad32d`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Added `DialogLifecycleHelper` (`showTracked`, `showValidated`, `dismissAll`) called from `MainActivity.onDestroy()`, persisted `nineBallUiState` (`TapMode` + `RackTag`) through `MainActivity.onSaveInstanceState`, and backed `DrillDialogs` live counters with per-drill drafts in `BilliardToolBoxApp` so reopening resumes where you left off. Verified via `CodeReviewV2UiRegressionTest`.

### BUG-078 — Form dialogs auto-dismiss on validation error, SAF null streams fail silently, and `Replace All` lacks active-session warning

- **Status:** Verified
- **Severity:** Low
- **Area:** Settings / Backup
- **Found In:** `v0.1.6` (`bdad32d`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Wired all 6 form dialogs (`MatchSetupDialog`, `SettingsDialog`, `PlayerProfilesDialog`, `TpaSetupAndSaveDialogs`, `DrillDialogs`, `BreakLogFormDialog`) through `DialogLifecycleHelper.showValidated()` so invalid forms remain open; added explicit error reporting and staged-payload cleanup on null SAF streams; and added an explicit confirmation dialog before `Replace All` wipes active sessions. Verified via `CodeReviewV2UiRegressionTest`.

### BUG-079 — `MatchHistoryDialog` summary pill mislabels tracked win rate as `"P1 Win"` when Player 1 is `Generic`

- **Status:** Verified
- **Severity:** Low
- **Area:** TPA & Analytics
- **Found In:** `v0.1.6` (`bdad32d`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Updated `MatchHistoryDialog` summary pill to display `"(Win %.0f%%)"` instead of `"(P1 Win %.0f%%)"`. Verified via `CodeReviewV2UiRegressionTest`.

### BUG-080 — Release workflow omits `generateJavadoc` and documentation has minor drift vs code

- **Status:** Verified
- **Severity:** Low
- **Area:** Build / CI
- **Found In:** `v0.1.6` (`bdad32d`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Added `generateJavadoc` to `.github/workflows/release.yml` and aligned `docs/TRACEABILITY_MATRIX.md` (`v0.1.6`, `90/90` tests, `generateJavadoc` / `generateCoverageBadge`), `docs/DESIGN.md` (`shotClockEnabled`, `RackBaseline`), and `docs/CODING_STANDARDS.md` (`DEFAULT_SHOT_SECONDS = 20`).

### BUG-063 — Mid-word button text wrapping on `360dp` phones in 9-Ball Scorekeeper and Shot Clock

- **Status:** Verified
- **Severity:** Low
- **Area:** Scorekeeper (9-Ball) / Shot Clock
- **Found In:** `v0.1.6` (`93f4478`)
- **Device / OS:** Headless Robolectric Native Graphics mockup (`1080×2400`, `w360dp-h800dp-xxhdpi`, SDK 34)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Tightened horizontal padding in `UiSupport` (`makePrimaryButton` `12dp`, `makeSecondaryButton` `10dp`, `makeSmallButton` `8dp`) while preserving `48dp` minimum touch height, and paired with reducing the 9-Ball mode row from 4 to 3 buttons (`BUG-066`). Visually verified via `UiMockupTest` (`tab_shot_clock.png`, `tab_scorekeeper_active_9ball*.png`, `tab_scorekeeper_active_8ball_tpa*.png`, `scorekeeper_start_ghost.png`) that `Credit Opponent`, `60s Timeout`, `+Extension`, `Share Summary`, and `Player Run-Out` render with zero mid-word breaks at `360dp`.

### BUG-064 — Make inline Shot Clock optional at match setup and hide during match when not selected

- **Status:** Verified
- **Severity:** Medium
- **Area:** Scorekeeper / Shot Clock
- **Found In:** `v0.1.6` (`93f4478`)
- **Device / OS:** UI Review (`MatchSetupDialog` & `ScorekeeperTabView`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Added `shotClockEnabled` (default `false`, backward-compatible with legacy JSON) to `MatchRecord`, `MatchSetupRequest`, `GhostMatchEngine.GhostSetupRequest`, and all scoring engines; added unchecked-by-default `"Use Shot Clock during match"` (`R.string.setup_use_shot_clock`) in `MatchSetupDialog` across APA 8-Ball, APA 9-Ball, and Play-the-Ghost; updated `ScorekeeperTabView.renderHeaderCard()` to show the inline Shot Clock bar only when `match.shotClockEnabled()` is true; updated `REQUIREMENTS.md` and `DESIGN.md`; verified with `ApaOfficialRulesAndStalemateTest.shotClockEnabled_defaultsFalseAndPersistsAcrossMutations`, `ScorekeeperAndTpaUxRegressionTest.shotClockOption_defaultsOffInSetupAndHidesStripWhenDisabled`, and `UiMockupTest`.

### BUG-065 — Highlight selected 9-Ball mode and rack-tag buttons instead of prefixing with `*`

- **Status:** Verified
- **Severity:** Low
- **Area:** Scorekeeper (9-Ball)
- **Found In:** `v0.1.6` (`93f4478`)
- **Device / OS:** Headless Robolectric Native Graphics mockup (`tab_scorekeeper_active_9ball.png`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Removed the `"* "` text prefix from `ScorekeeperNineBallControls` tap-mode and rack-tag buttons and applied `TpaUiWidgets.makeSelectableSmallButton(...)` (filled `@color/accent` background, white text, `setSelected(true)` when active; outlined when inactive). Verified via `ScorekeeperAndTpaUxRegressionTest` and `tab_scorekeeper_active_9ball.png`.

### BUG-066 — Replace 9-Ball "Reset Ball" mode with second-tap toggle to reset ball

- **Status:** Verified
- **Severity:** Low
- **Area:** Scorekeeper (9-Ball)
- **Found In:** `v0.1.6` (`93f4478`)
- **Device / OS:** UI Review (`ScorekeeperNineBallControls` / `tab_scorekeeper_active_9ball.png`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Removed `TapMode.RESET` (`"Reset Ball"`) from `ScorekeeperNineBallControls` (leaving 3 modes: `Credit Shooter`, `Credit Opponent`, `Mark Dead`) and updated `handleBallTap()` so tapping any already-marked ball (`status != UNPOCKETED`) immediately resets it to `Open` (`BallStatus.UNPOCKETED`) regardless of active mode. Verified via `ScorekeeperAndTpaUxRegressionTest` and `tab_scorekeeper_active_9ball.png`.

### BUG-067 — Replace Linked TPA Break Balls and Run/Turn Balls text inputs with plus/minus stepper buttons

- **Status:** Verified
- **Severity:** Medium
- **Area:** TPA & Analytics / Scorekeeper
- **Found In:** `v0.1.6` (`93f4478`)
- **Device / OS:** UI Review (`ScorekeeperCombinedTpaCard`, `TpaTurnEntryCard`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Implemented reusable `TpaUiWidgets.BallStepper` (`48dp` `-` / `[count]` / `+` touch targets with disabled/greyed-out alpha styling) and wired it into both `ScorekeeperCombinedTpaCard` (APA 8-Ball & 9-Ball Linked TPA, with 9-Ball `Turn Balls (Auto)` and non-break `Break Balls` disabled & greyed out) and standalone `TpaTurnEntryCard` (`TPA` tab). Verified via `ScorekeeperAndTpaUxRegressionTest` and `UiMockupTest` (`tab_scorekeeper_active_9ball_mid.png`, `tab_scorekeeper_active_8ball_tpa.png`, `tab_tpa_active.png`).

### BUG-068 — Move 8-Ball "Stalemate Rack (X)" button underneath "Won Rack" in Combined TPA mode

- **Status:** Verified
- **Severity:** Low
- **Area:** Scorekeeper (8-Ball) / TPA & Analytics
- **Found In:** `v0.1.6` (`93f4478`)
- **Device / OS:** UI Review (`tab_scorekeeper_active_8ball_tpa.png` & `tab_scorekeeper_active_8ball_tpa_bottom.png`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Removed the redundant top `"APA 8-Ball Rack N"` card when `match.tpaEnabled()` is true (`ScorekeeperTabView.appendScoringControls` & `ScorekeeperEightBallControls.build`) and placed `Stalemate Rack (X)` directly underneath `Won Rack (*)` / `8-Ball Loss (Opp Wins)` inside `ScorekeeperCombinedTpaCard.addEightBallOutcomeButtons()`. Verified via `ScorekeeperAndTpaUxRegressionTest`, `MainActivityDialogsTest`, and `tab_scorekeeper_active_8ball_tpa*.png`.

### BUG-069 — Reword TPA Turn modifier tags, add inline help descriptions, and compact vertical layout

- **Status:** Verified
- **Severity:** Medium
- **Area:** TPA & Analytics / Scorekeeper
- **Found In:** `v0.1.6` (`93f4478`)
- **Device / OS:** UI Review (`ScorekeeperCombinedTpaCard`, `TpaTurnEntryCard`)
- **Reported:** 2026-12-27
- **Fixed In:** `v0.1.6+` (2026-12-27)

**Resolution**
Reworded `R.string.tpa_*` modifier labels into concise plain-English tags (`Planned Safety`, `Easy Miss`, `Miscue`, `Kicked 1st Ball`, `Kicked Mid-Run`, `Push Out`, `Safety Worked`) and replaced the tall vertical checkbox stack in both `ScorekeeperCombinedTpaCard` and `TpaTurnEntryCard` with `TpaUiWidgets.ModifierPanel`: a single-row collapsible `"Shot Modifiers (0) ▾"` bar + `?` Help button (opening `"TPA Shot Modifiers Guide"` explaining every modifier and its Accu-Stats error rule) expanding to a compact 2-column selectable chip grid. Verified via `ScorekeeperAndTpaUxRegressionTest`, `MainActivityDialogsTest`, and `UiMockupTest`.

### BUG-001 — TPA UI cannot combine end categories (`M`/`K`/`S`) with fouls (`P`/`N`), and Combined TPA omits Kick-In & 5-error display

- **Status:** Verified
- **Severity:** High
- **Area:** TPA & Analytics
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
Both the Standalone TPA scorer (`TpaTabView`) and Combined APA + TPA turn bar (`ScorekeeperTabView`) force the user to pick either a main end-of-turn category (`M`, `K`, `S`) OR a foul (`P`, `N`), making it impossible to submit combined main+foul frames required by `docs/AS-inst.pdf` and `REQUIREMENTS.md §2.1 / §2.4`. Combined TPA in `ScorekeeperTabView` also omits Kick-In toggles and live 5-error totals.

**Steps to Reproduce**
1. Start a Standalone TPA session (`TPA` tab) or an APA 8-Ball/9-Ball match with **Include Accu-Stats TPA Tracking** enabled.
2. Attempt to log a Kick + No-Hit Foul (`K + N`, Kick Error), Miss + Scratch (`M + P`, stacked `5a` + `5b` position errors), Safety + Scratch (`S + P`), or Kick + Scratch (`K + P`).
3. In Combined APA + TPA, look for **Kick-In First Ball** / **Kick-In Mid-Run** toggles and the live 5-error breakdown.

**Expected Behavior**
- Users can combine an end-of-turn category (`M`, `K`, `S`, or `NONE` for break/mid-run scratch) with an optional foul (`NONE`, `P`, `N`) in a single turn entry so all 5 Accu-Stats error types (`AS-inst.pdf` pp. 2, 5) can be logged accurately.
- Combined APA + TPA includes Kick-In toggles (`first-ball circled` & `mid-run`) and displays live 3-decimal TPA plus 5-error totals side by side (`REQUIREMENTS.md §2.1`).

**Actual Behavior**
- `TpaTabView.java` (`lines 294–420`) and `ScorekeeperTabView.java` (`lines 817–914`) hardcode `TpaFoulCategory.NONE` on `Miss (M)` / `Safety (S)` / `Kick (K)` buttons, and hardcode `TpaEndCategory.NONE` on `Pocket Foul` / `No-Hit Foul` buttons. Because `TpaCalculatorEngine.computeKickErrors` requires `KICK + NO_HIT_FOUL`, Kick Errors can never be logged from the UI.
- `ScorekeeperTabView.java` (`lines 956–957`) hardcodes `kickInFirstBall = false` and `kickInMidRun = false`, and lines `767–777` show only the 3-decimal TPA without the 5-error category breakdown.

**Logs / Screenshots / Notes**
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/TpaTabView.java` (`renderTurnEntryCard`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ScorekeeperTabView.java` (`renderCombinedTpaCard`, `submitCombinedTpaTurn`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/TpaCalculatorEngine.java` (`computeKickErrors`, `computePositionErrors`)

**Root Cause & Resolution**
- **Root cause:** Separate one-shot action buttons for end category and foul category instead of selectable foul modifier (e.g., radio/toggle/spinner for `No Foul` / `Pocket Foul (P)` / `No-Hit Foul (N)`) paired with end-of-turn submission; missing Kick-In checkboxes and error breakdown text in `ScorekeeperTabView`.
- **Fix:** Added orthogonal Foul Modifier selector (`No Foul`, `Pocket / Scratch Foul (P)`, `No-Hit Foul (N)`) paired with end-of-turn submission (`Miss (M)`, `Safety (S)`, `Kick (K)`, `Foul Only`, `Won Rack (*)`) in `TpaTurnEntryCard` and `ScorekeeperCombinedTpaCard`; added Kick-In First Ball & Mid-Run checkboxes and live side-by-side 5-error totals (`M/B/K/S/P`) in Combined TPA.
- **Verification:** `TpaCalculatorEngineTest.combinedEndAndFoulFrames_computeAllFiveAccuStatsErrorCategories` and `MainActivityDialogsTest.combinedEightBallTpa_rendersFoulSelectorKickInAndMiscueQ` pass under `./ci.sh`.

---

### BUG-002 — Combined APA 9-Ball + TPA wipes winning-turn balls, mislogs rack number, and has no `Won Rack` button

- **Status:** Verified
- **Severity:** High
- **Area:** Scorekeeper (9-Ball)
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
In Combined APA 9-Ball + TPA mode (`REQUIREMENTS.md §2.1`), tapping the `9`-ball immediately finalizes the rack and wipes the turn's auto-filled ball count to `0` before the TPA turn can be logged, increments `currentRackNumber`, and provides no `"Won Rack"` button in the 9-Ball TPA card. Furthermore, `turnStartRackState` is in-memory only and is overwritten on Undo or process restart.

**Steps to Reproduce**
1. Start an APA 9-Ball match with **Include Accu-Stats TPA Tracking** enabled.
2. Tap balls `1`, `2`, `3` for Player 1 — note `Run Balls (Auto)` shows `3`.
3. Tap **Undo** (e.g., to undo an accidental tap) or background/kill and reopen the app: observe `Run Balls (Auto)` drops to `0` even though balls `1` and `2` are still pocketed in this turn.
4. Now tap ball `9` to win Rack 1: observe the rack immediately resets to Rack 2, `Run Balls (Auto)` resets to `0`, and there is no `"Won Rack"` button in the Linked Accu-Stats TPA card.

**Expected Behavior**
- Auto-filled legal balls pocketed in the active turn survive Undo and process death (`turnStartRackState` persisted in `ActiveMatchState` and snapshotted in undo stack).
- Winning a rack by pocketing the `9`-ball either prompts/records the winning turn's TPA frame with the full count of balls made in that turn (attributed to the finished rack) or provides a `"Won Rack"` turn flow in APA 9-Ball + TPA without losing the run balls.

**Actual Behavior**
- `ApaNineBallEngine.setBallStatus` (`lines 76–82`) + `finalizeCompletedRack` (`lines 219–258`) immediately replaces `nineBallRackState` with `freshRack()` and increments `currentRackNumber`, and `MatchScoringService.setNineBallStatus` (`lines 157–160`) resets `turnStartRackState` to `freshRack()`, clearing `previewCurrentNineBallTurnBalls()` to `0`.
- `ScorekeeperTabView.renderCombinedTpaCard` (`line 898`) hides `"Won Rack"` unless `discipline == APA_EIGHT_BALL`.
- `MatchScoringService.turnStartRackState` (`lines 73, 88, 251`) is not persisted in `ActiveMatchState` and resets to `restored.nineBallRackState()` on `undoLastAction()`.

**Logs / Screenshots / Notes**
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/MatchScoringService.java` (`lines 73, 88, 153–172, 251`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/ApaNineBallEngine.java` (`lines 68–82, 219–258`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ScorekeeperTabView.java` (`lines 779–792, 898–915`)

**Root Cause & Resolution**
- **Root cause:** Rack completion on 9-ball tap is decoupled from combined TPA turn logging, `Won Rack` is gated to 8-Ball only, and `turnStartRackState` is transient instead of part of `ActiveMatchState`.
- **Fix:** Persisted `turnStartRackState` and `breakTurnOfCurrentRack` in `ActiveMatchState` and `MatchAction`; added `MatchScoringService.completeNineBallRackWithTpa` / `NineBallTpaHelper` and `ScorekeeperNineBallControls.promptNineBallTpaRackWin` so pocketing the `9`-ball in Combined APA 9-Ball + TPA atomically captures break-vs-run turn balls and Kick-In modifiers attributed to the finished rack before resetting.
- **Verification:** `ApaRaceChartsAndScoringTest.combinedNineBallRackWin_persistsTurnStartAcrossReload_andRecordsBreakRunSplit` passes under `./ci.sh`.

---

### BUG-003 — Auto-inning increment hardcodes Player 2 instead of lag loser, and standalone TPA does not advance inning on rack win

- **Status:** Verified
- **Severity:** High
- **Area:** Scorekeeper (8-Ball)
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
APA 8-Ball, APA 9-Ball, and Standalone 2P TPA all hardcode `shooter == 2` / `activePlayer == 2` to increment the inning counter. When Player 2 wins the lag (or starts first), innings increment on Player 2's opening turn before Player 1 has shot. Additionally, Standalone TPA does not increment `currentInningNumber` when a rack is won.

**Steps to Reproduce**
1. Start an APA 8-Ball or 9-Ball match and select **Player 2 Won Lag (Breaks 1st)** (either in Match Setup or on the Lag card).
2. End Player 2's opening turn via **Next Turn** (or a non-winning Combined TPA turn).
3. Observe `Innings` increments from `0` to `1` even though Player 1 has not come to the table yet; then end Player 1's turn and observe `Innings` stays `1`.
4. In Standalone 2P TPA, log Player 1 winning Rack 1 (`Won Rack (*)`), then log Player 1's break of Rack 2: observe both turns are recorded under `Inn 1`.

**Expected Behavior**
- In APA 8-Ball and 9-Ball (`REQUIREMENTS.md §2.1`), an inning completes when the **second shooter in match order** (the lag loser: `lagWinnerPlayer == 2 ? 1 : 2`) ends their turn without winning.
- In Standalone TPA (`docs/AS-inst.pdf` pp. 4–5), completing a rack advances to the next inning number (e.g., Inning 2 P1 wins rack → Rack 2 begins on Inning 3), and non-winning inning transitions honor the actual second shooter when `startingPlayer == 2`.

**Actual Behavior**
- `MatchScoringService.advanceTurn` (`line 193`), `ApaEightBallEngine.computeNextInnings` (`line 198`), `ApaNineBallEngine.recordCombinedTurn` (`line 124`), and `TpaSessionService.resolveNextInning` (`line 288`) all check `shooter == 2` instead of the second player in order.
- `TpaSessionService.resolveNextInning` (`lines 285–287`) returns `active.currentInningNumber()` unchanged when `rackWon == true`.

**Logs / Screenshots / Notes**
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/MatchScoringService.java` (`line 193`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/ApaEightBallEngine.java` (`line 198`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/ApaNineBallEngine.java` (`line 124`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/TpaSessionService.java` (`lines 284–292`)

**Root Cause & Resolution**
- **Root cause:** Hardcoded assumption that Player 1 always breaks first (`shooter == 2` is bottom of inning), and missing inning advance on `rackWon` in `TpaSessionService`.
- **Fix:** Added `MatchRecord.bottomInningPlayer()` (`lagWinnerPlayer == 2 ? 1 : 2`) used across `ApaEightBallEngine`, `ApaNineBallEngine`, `NineBallTpaHelper`, and `MatchScoringService.advanceTurn`; added `TpaMatchRecord.startingBreakerPlayer` and updated `TpaSessionService.resolveNextInning` to advance innings on `rackWon` and honor Player 2 as starting breaker.
- **Verification:** `ApaRaceChartsAndScoringTest.lagWinnerP2_incrementsInningOnP1Turn_andEightBallLossCreditsOpponent` and `TpaCalculatorEngineTest.standalone2P_advancesInningOnRackWin_honorsP2Starter_andLocksAtRaceTarget` pass under `./ci.sh`.

---

### BUG-004 — 9-Ball SL step-up after winning on the 9-ball duplicates rack number; mid-rack wins omit deciding rack in summary

- **Status:** Verified
- **Severity:** High
- **Area:** Scorekeeper (9-Ball)
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
Two APA 9-Ball rack-tracking defects violate `REQUIREMENTS.md §2.1` (Skill-Level Step-Up & Continue) and `§2.6` (Copy / Share Summary rack-by-rack breakdown):
1. Reaching target points on the `9`-ball appends the finished rack to `rackHistory` and resets `nineBallRackState` to a fresh rack without incrementing `currentRackNumber`; choosing **Step Up SL & Continue** then records the next rack with the same duplicate rack number.
2. Reaching target points mid-rack (on balls `1–8`) sets `completed = true`, causing `MatchSummaryFormatter.appendInProgressNineBallRack` to return early and omit the deciding partial rack from the Rack-by-Rack Summary.

**Steps to Reproduce**
1. Start an APA 9-Ball match (`SL 1` target `14` vs `SL 2` target `19`).
2. Win Rack 1 with 8 points, then reach `14` points in Rack 2 by pocketing the `9`-ball (Rack 2 is appended to `rackHistory`).
3. Tap **Step Up SL -> 2 & Continue**: observe the active rack header still reads `Rack 2`, and completing the next rack appends a second `R2` entry to `rackHistory`.
4. Separately, win an APA 9-Ball match mid-rack on balls `1–4` (reaching `14` without pocketing the `9`-ball) and tap **Share Summary**: observe the final deciding rack's points are missing from **Rack-by-Rack Summary**.

**Expected Behavior**
- Stepping up SL after a match-clinching 9-ball starts cleanly on `currentRackNumber + 1` with no duplicate rack numbers in `rackHistory` or `tpaInnings`.
- When a 9-Ball match completes mid-rack, `MatchSummaryFormatter` includes the final deciding partial rack (P1 pts, P2 pts, Dead pts) in the Rack-by-Rack Summary.

**Actual Behavior**
- `ApaNineBallEngine.finalizeCompletedRack` (`line 232`) sets `int nextRack = won ? m.currentRackNumber() : m.currentRackNumber() + 1;`, and `MatchRecord.withStepUp` (`lines 298–325`) retains `currentRackNumber`.
- `MatchSummaryFormatter.appendInProgressNineBallRack` (`line 188`) exits immediately when `m.completed()` is `true`, even if `m.nineBallRackState()` has non-zero points for the match-winning partial rack.

**Logs / Screenshots / Notes**
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/ApaNineBallEngine.java` (`lines 163–182, 232`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/model/MatchRecord.java` (`lines 298–325`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/MatchSummaryFormatter.java` (`lines 186–205`)

**Root Cause & Resolution**
- **Root cause:** `finalizeCompletedRack` leaves `currentRackNumber` unincremented on `won == true` and `promoteWinnerSkillLevel` does not advance it when the rack was already finalized; `appendInProgressNineBallRack` conflates `completed` with having no partial rack points.
- **Fix:** Updated `ApaNineBallEngine.promoteWinnerSkillLevel` and `MatchRecord.withStepUp` to increment `currentRackNumber` when `rackHistory` already contains the clinching rack (won on 9-ball) while preserving it on mid-rack step-ups; updated `MatchSummaryFormatter.appendPartialNineBallRack` to render deciding `(Final)` partial racks even when `completed == true`.
- **Verification:** `ApaRaceChartsAndScoringTest.nineBallStepUpAfterNineBallWin_advancesRack_andMidRackIncludesFinalInSummary` passes under `./ci.sh`.

---

### BUG-005 — Combined 8-Ball + TPA awards `Early 8` / `Scratch on 8` to fouling shooter; completed matches remain editable

- **Status:** Verified
- **Severity:** High
- **Area:** Scorekeeper (8-Ball)
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
In Combined APA 8-Ball + TPA mode, selecting `Early 8` or `Scratch on 8` and tapping `Won Rack` awards the rack win to the active shooter instead of the opponent. Additionally, across APA 8-Ball, APA 9-Ball, and Play-the-Ghost, reaching the match target leaves all scoring buttons active and shows no race-complete banner for 8-Ball or Play-the-Ghost.

**Steps to Reproduce**
1. Start an APA 8-Ball match with **Include Accu-Stats TPA Tracking** enabled.
2. While Player 1 is shooting, select `Scratch on 8` or `Early 8` in `8-Ball Rack Outcome Tag` and tap **Won Rack**. Observe Player 1 (the fouling shooter) is credited with the rack win instead of Player 2.
3. Finish any APA 8-Ball or Play-the-Ghost race (e.g., reach `2/2`): observe no race-complete banner appears and tapping **Won Rack** / **Player Run-Out** continues incrementing scores past the race target (`3/2`, `4/2`, ...).

**Expected Behavior**
- `Early 8` and `Scratch on 8` clearly attribute the rack win to the opponent (or explicitly prompt/select the winning player while logging the shooter's TPA frame accurately) per `REQUIREMENTS.md §2.1`.
- Reaching a player's race target displays a final completion summary banner (showing final rack score, e.g. `4–2` for 8-Ball, or Run-Out % for Ghost) and disables further rack/ball scoring unless undone or stepped up (9-Ball).

**Actual Behavior**
- `ApaEightBallEngine.recordCombinedTurn` (`line 153`) unconditionally calls `recordRackWin(updated, shooter, breakAndRun, specialTag, now)`.
- `ScorekeeperTabView.renderActiveMatch` (`lines 242–259`) only renders a victory banner for `APA_NINE_BALL` and still renders `renderNineBallRackCard`, `renderEightBallRackControls`, `renderGhostControls`, and `renderCombinedTpaCard` when `match.completed()` is `true`.

**Logs / Screenshots / Notes**
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/ApaEightBallEngine.java` (`lines 115–154`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ScorekeeperTabView.java` (`lines 242–259, 795–798, 898–960`)

**Root Cause & Resolution**
- **Root cause:** `recordCombinedTurn` assumes `rackWon` always credits `shooter`, and `renderActiveMatch` does not gate scoring controls on `!match.completed()` or render completion cards for 8-Ball / Ghost.
- **Fix:** Added `ApaEightBallEngine.CombinedEightBallTurn` (`opponentWonRack`) and separate `Won Rack (*)` vs `8-Ball Loss (Opp Wins)` (`Early 8`, `Scratch on 8`, `Wrong Pocket 8`, `Scratch on 8OB`) flows in `ScorekeeperCombinedTpaCard` and `ScorekeeperEightBallControls`; added `!completed()` guard in `MatchScoringService` and completion banners locking scoring across all 3 disciplines in `ScorekeeperCardsHelper` / `ScorekeeperTabView`.
- **Verification:** `ApaRaceChartsAndScoringTest.lagWinnerP2_incrementsInningOnP1Turn_andEightBallLossCreditsOpponent` and `MainActivityDialogsTest.combinedEightBallTpa_rendersFoulSelectorKickInAndMiscueQ` pass under `./ci.sh`.

---

### BUG-006 — Play-the-Ghost UI omits Snap win and B&R tracking, and reports break scratches as Defenses

- **Status:** Verified
- **Severity:** High
- **Area:** Play-the-Ghost
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
`ScorekeeperTabView.renderGhostControls` is missing the required **Money Ball on Break (`Snap`)** instant-win action, **Break & Run (`B&R`)** option, and live **Run-Out %** display (`REQUIREMENTS.md §2.1`). Because the UI passes `"Run-Out"` as the tag, Ghost B&R and Snap counts are always `0`. Additionally, `GhostMatchEngine` stores break scratches inside `playerTwo.defenses()`, causing summaries and CSV exports to misreport break scratches as defensive shots.

**Steps to Reproduce**
1. Start a **Play the Ghost** (`9-Ball`, race to `5`) match from Scorekeeper.
2. Inspect the rack controls: observe only `Player Run-Out`, `Ghost Won`, and `Break Scratch (Ghost Point)` exist (no `Snap` button, no `B&R` option, no live Run-Out %).
3. Tap `Player Run-Out` and `Break Scratch (Ghost Point)`, then tap **Share Summary** or export Match History CSV.
4. Observe `B&R: 0-0` (never incremented) and `Defenses: 0-1` (break scratch reported under Defenses).

**Expected Behavior**
- UI supports `Player Run-Out`, `Break & Run (B&R)` flag/button, `Snap (Money Ball on Break)`, `Ghost Won`, and `Break Scratch (Ghost Win)`, displaying live Run-Out % and B&R counts.
- `MatchSummaryFormatter` and `StatsExporter` report Ghost Run-Out %, B&R, Snap, and Break Scratches clearly without mislabeling break scratches as `Defenses`.

**Actual Behavior**
- `ScorekeeperTabView.renderGhostControls` (`lines 717–757`) hardcodes `recordRackOutcome(1, true, "Run-Out")`, while `GhostMatchEngine.updatedPlayerSlot` (`lines 159–160`) only increments `breakAndRuns` when tag equals `"B&R"` and `snapWins` when tag equals `"Snap"`.
- `GhostMatchEngine.updatedGhostSlot` (`line 165`) stores `"Break Scratch"` in `playerTwo.defenses()`, which `MatchSummaryFormatter.appendMatchStats` (`line 125`) and `StatsExporter.appendMatchTrailingColumns` (`line 132`) render as `Defenses`.

**Logs / Screenshots / Notes**
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ScorekeeperTabView.java` (`lines 717–757`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/GhostMatchEngine.java` (`lines 155–167`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/MatchSummaryFormatter.java` (`lines 114–133`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/StatsExporter.java` (`lines 126–148`)

**Root Cause & Resolution**
- **Root cause:** Tag mismatch (`"Run-Out"` vs `"B&R"`/`"Snap"`), omitted UI buttons/live Run-Out % readout, and overloading `playerTwo.defenses()` for break scratches without Ghost-aware formatting.
- **Fix:** Added dedicated `MatchRecord.ghostBreakScratches` and `GhostMatchState.snapWins`, strict `{6,8,9,10}` ball validation in `GhostMatchEngine`, `ScorekeeperGhostControls` (`Player Run-Out`, `Player B&R`, `Snap`, `Ghost Won`, `Break Scratch`, live Run-Out % pill), and Ghost-aware formatting in `MatchSummaryFormatter` & `StatsExporter` without polluting `Defenses`.
- **Verification:** `ApaRaceChartsAndScoringTest.ghostValidationAndSummary_separatesBreakScratchesFromDefenses_andRejectsDuplicateProfile` passes under `./ci.sh`.

---

### BUG-007 — Geometry Lab uses `cos` instead of `1 - sin` for Cut-Angle Hit Fraction, hardcodes Mirror distances, and lacks interactive diagrams

- **Status:** Verified
- **Severity:** High
- **Area:** Drills & Lab
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
The Geometry & Cut-Angle Lab (`REQUIREMENTS.md §2.3`) computes the wrong billiard ball overlap / hit fraction formula, hardcodes inputs for Mirror bank/kick calculations, and lacks the required tap-to-pick table-diamond slider/diagram and visual Cut-Angle / Ghost-Ball / Tangent-Line guide.

**Steps to Reproduce**
1. Open **Drills & Lab → Geometry & Aim Lab**.
2. Compute a `30°` Cut Angle (the classic **1/2-ball = 50%** hit in pool): observe it displays `Hit Fraction 86.6%` instead of `50.0%`.
3. Under **Plus-2 & Mirror Bank/Kick**, try entering cue-to-rail distance, object-to-rail distance, and diamond span for a Mirror shot: observe only `Cue Diamond` and `Target/Object Diamond` fields exist and Mirror always uses hardcoded equal distances `2.0` and `2.0`.
4. Tap the top table diamond diagram to pick cue/target diamonds: observe it is non-interactive, there are no sliders, and there is no visual Cut-Angle / Ghost-Ball / Tangent-Line diagram.

**Expected Behavior**
- Cut-Angle ball overlap hit fraction uses $1 - \sin(\theta)$ (`0° -> 100%` full ball, `14.5° -> 75%` 3/4 ball, `30° -> 50%` 1/2 ball, `48.6° -> 25%` 1/4 ball, `90° -> 0%`).
- Mirror bank/kick calculator exposes cue-to-rail distance, object-to-rail distance, and along-rail diamond span inputs.
- Table-diamond diagram supports tap-to-pick / slider input, and Cut-Angle includes a visual Ghost-Ball + `90°` stun tangent / `30°` natural roll diagram.

**Actual Behavior**
- `GeometryCalculatorService.calculateCutAngleGuide` (`line 86`) computes `Math.cos(Math.toRadians(angle)) * PERCENT_SCALE` (`86.6%` at `30°`, `66.1%` at `48.6°`).
- `GeometryAndBreakDialogs.showGeometryLabDialog` (`line 104`) calls `calculateMirrorAimOffset(2.0, 2.0, Math.abs(c - t) + 2.0)` with hardcoded `2.0` distances.
- `DiamondRailGuideView` (`lines 339–387`) has no touch listener, no sliders, and no Cut-Angle / Ghost-Ball / Tangent-Line visualization.

**Logs / Screenshots / Notes**
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/GeometryCalculatorService.java` (`lines 84–89`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/GeometryAndBreakDialogs.java` (`lines 41–147, 339–387`)

**Root Cause & Resolution**
- **Root cause:** Trigonometric formula used `cos(theta)` (object-ball velocity factor) instead of `1 - sin(theta)` (visual ball overlap fraction); UI omitted Mirror distance fields, touch/slider handlers, and a Cut-Angle canvas view.
- **Fix:** Corrected `GeometryCalculatorService.calculateCutAngleGuide` hit fraction to `(1 - sin(θ)) * 100%` (`30° -> 50.0%`); rebuilt `GeometryLabDialog` + `GeometryDiagramViews` with tap-to-pick `DiamondRailGuideView`, `SeekBar` sliders for Corner-5 / Plus-2 / Cut-Angle, explicit Mirror distance inputs, and a visual `CutAngleGuideView` Canvas (`90°` stun & `30°` roll).
- **Verification:** `ClockDrillsGeometryRulesTest.cutAngleFormula_drillInvariants_rulesCoverage_andEnumLabels_matchSpec` and `MainActivityDialogsTest.geometryLabAndSettings_showCorrectedHitFractionExtensionAndRestoreDismiss` pass under `./ci.sh`.

---

### BUG-008 — Destructive delete actions execute immediately without user confirmation

- **Status:** Verified
- **Severity:** High
- **Area:** Core / Persistence
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
`REQUIREMENTS.md §2.1`, `§2.4`, and `TEST_PLAN.md §3.4` explicitly require user confirmation before deleting saved history or custom drills. Currently, tapping **Delete** across Match History, TPA History, Custom Drills, Drill Sessions, Break Logs, and Player Profiles permanently deletes the record on a single accidental tap.

**Steps to Reproduce**
1. Open **Match History**, **TPA History**, **Drills & Lab**, **Break Log**, or **Settings → Saved Player Profiles**.
2. Tap **Delete** on any item.
3. Observe the entry is permanently deleted immediately with no confirmation dialog.

**Expected Behavior**
Every destructive delete action prompts a confirmation dialog (showing what will be deleted, with `Cancel` and `Delete` actions) before removing stored data.

**Actual Behavior**
All six delete buttons execute deletion directly inside their `OnClickListener`:
- `MatchSetupAndHistoryDialogs.java` (`lines 366–379`)
- `TpaDialogsAndAnalytics.java` (`lines 331–342`)
- `DrillsTabView.java` (`lines 139–149` custom drills, `lines 188–198` drill sessions)
- `GeometryAndBreakDialogs.java` (`lines 195–207` break logs)
- `SettingsAndAboutDialogs.java` (`lines 183–194` player profiles)

**Logs / Screenshots / Notes**
*(None — verified directly in UI dialog handlers.)*

**Root Cause & Resolution**
- **Root cause:** Missing `MaterialAlertDialogBuilder` confirmation wrappers around delete actions.
- **Fix:** Added `UiSupport.confirmDelete(context, title, message, onConfirm)` and wrapped all destructive deletes across `MatchHistoryDialog`, `TpaHistoryDialog`, `DrillsTabView`, `DrillDialogs`, `BreakLogDialogs`, and `PlayerProfilesDialog`.
- **Verification:** `MainActivityDialogsTest.playerProfileDelete_promptsConfirmationInsteadOfInstantDelete` passes under `./ci.sh`.

---

### BUG-009 — Null `TableSize` crashes UI, SAF export payload lost on Activity recreation, and `JsonStore` skips `.bak` on parse errors

- **Status:** Verified
- **Severity:** High
- **Area:** Core / Persistence
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
Three reliability and crash-safety defects affect optional fields, SAF exports, and backup recovery:
1. `tableSize` is explicitly nullable (`REQUIREMENTS.md §2.1`, `DESIGN.md §2.2`), yet multiple UI views dereference `tableSize().label()` / `defaultTable.ordinal()` without null guards, throwing `NullPointerException`.
2. `MainActivity.pendingExportPayload` is not saved in `onSaveInstanceState`, so Activity recreation while the Android SAF file picker is open writes an empty 0-byte export file.
3. `JsonStore.readWithBackup` only catches `IOException | JsonParseException`, so a primary file with a corrupt ISO date (`DateTimeParseException`) or invalid field (`IllegalArgumentException` / `NullPointerException`) fails instead of falling back to `.bak`.

**Steps to Reproduce**
1. Create or restore a Match, TPA session, or Break Log with `tableSize == null` (e.g., as allowed by `TpaSessionService` and `MatchRecord`) and render it in Scorekeeper, Match History, TPA tab, or Break Log: observe `NullPointerException`.
2. Trigger any CSV/JSON/Backup SAF export with "Don't keep activities" enabled (or rotate/kill Activity while SAF picker is open) and pick a destination file: observe a 0-byte file is written.
3. Corrupt a timestamp field inside a primary `.json` file (valid JSON syntax, invalid `Instant` string) while a valid `.bak` exists and load it via `JsonStore`: observe `DateTimeParseException` escapes without `.bak` fallback.

**Expected Behavior**
- All UI displays gracefully handle `tableSize == null` (omitting badge or displaying `"Unspecified"` / falling back to `app.settings().defaultTableSize()`).
- SAF export payload survives Activity recreation (saved in `outState` or staged cleanly).
- `JsonStore.readWithBackup` falls back to `.bak` on `DateTimeParseException` / `IllegalArgumentException` / `NullPointerException` (while still rethrowing `SchemaVersionException` for future schemas).

**Actual Behavior**
- Unchecked `.label()` / `.ordinal()` calls at `ScorekeeperTabView.java:264`, `MatchSetupAndHistoryDialogs.java:326`, `TpaTabView.java:171`, `GeometryAndBreakDialogs.java:183, 276`.
- `MainActivity.java:53, 270–284` stores `pendingExportPayload` only in an instance field.
- `JsonStore.java:155` catches only `IOException | JsonParseException`.

**Logs / Screenshots / Notes**
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/MainActivity.java` (`lines 53, 129–133, 270–284`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/storage/JsonStore.java` (`lines 151–167`)

**Root Cause & Resolution**
- **Root cause:** Missing null checks on nullable `TableSize`, transient Activity field across SAF launcher round-trip, and overly narrow exception catch clause in `JsonStore.readWithBackup`.
- **Fix:** Added null-safe `UiSupport.tableLabel(TableSize)` across all UI cards/headers; moved `pendingExportPayload` onto `BilliardToolBoxApp` plus `MainActivity.onSaveInstanceState`; wrapped `JsonStore.decodeFile` parse/date/validation `RuntimeException`s into `IOException` for `.bak` recovery while preserving `SchemaVersionException`, and hardened `BackupRestoreService` Replace/Merge rules.
- **Verification:** `StorageAndAnalyticsTest.jsonStoreInvalidDateRecovery_andBackupReplaceClearsActiveAndDeduplicatesProfiles` passes under `./ci.sh`.

---

### BUG-010 — Break Performance Log ignores Player Profiles, omits `linkedMatchId`, and cannot edit Session Dates

- **Status:** Verified
- **Severity:** High
- **Area:** Drills & Lab
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
Break Performance Logs fail three requirements in `REQUIREMENTS.md §2.3` and `§2.6`:
1. Renaming a Saved Player Profile does not dynamically update Break Log history or exports (`BreakLogService.listLogs()` never resolves `PlayerProfile` names, and the Log Break dialog has no Profile picker and hardcodes `playerProfileId = null`).
2. Launching **Log Break** from an active Scorekeeper match does not pass `linkedMatchId`, does not pre-fill the active player/breaker name, and maps `Play the Ghost` to `APA 9-Ball`.
3. Saved Break Logs cannot have their `sessionDate` or `notes` edited in history (`TEST_PLAN.md §3.1`, `REQUIREMENTS.md §2.6`), and have no JSON export option.

**Steps to Reproduce**
1. Create a Saved Player Profile (`"John"`), then open **Drills & Lab → Break Log → + Log Break** (or tap **Log Break** inside an active Play-the-Ghost match).
2. Observe no Saved Player Profile dropdown exists, player name defaults to `"Player 1"`, and Ghost matches default the discipline spinner to `APA 9-Ball`.
3. Log a break, then open **Break Log** history: observe there is no **Edit Date** button and no **Export JSON** button.
4. Rename profile `"John"` to `"John G."`: observe `BreakLogService.listLogs()` still returns the old snapshot name even for entries linked by `playerProfileId`.

**Expected Behavior**
- `showLogBreakDialog` includes a Saved Player Profile picker, accepts optional `linkedMatchId` and breaker/player pre-fill when launched from Scorekeeper, and selects `PLAY_THE_GHOST` when invoked from a Ghost match.
- `BreakLogService.listLogs()` dynamically resolves live `PlayerProfile` names via `PlayerProfileService.resolveName(...)`, and `BreakLogService` + `showBreakLogListDialog` support editing `sessionDate` & `notes` (plus JSON export).

**Actual Behavior**
- `BreakLogService.java` (`lines 66–68`) returns raw `repository.loadBreakLogs()` with no profile resolution and defines no update method.
- `GeometryAndBreakDialogs.java` (`lines 195–207, 258–316`) has no Edit Date button, no profile picker, hardcodes `linkedMatchId = null` and `playerProfileId = null` (`lines 299–300`), and selects `0` (`8-Ball`) vs `1` (`9-Ball`) ignoring `PLAY_THE_GHOST` (`lines 270–274`).

**Logs / Screenshots / Notes**
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/BreakLogService.java` (`lines 66–113`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/GeometryAndBreakDialogs.java` (`lines 150–321`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ScorekeeperTabView.java` (`lines 991–1000`)

**Root Cause & Resolution**
- **Root cause:** Incomplete service and UI wiring for `BreakLogService` compared to `MatchScoringService` and `TpaSessionService`.
- **Fix:** Updated `BreakLogService` to resolve live profile names in `listLogs()` and added `updateMetadata(id, sessionDate, notes)`; built `BreakLogFormDialog` & `BreakLogDialogs` with Saved Player Profile picker, active Match linking (`linkedMatchId`, breaker pre-fill, `PLAY_THE_GHOST` selection), `Edit Date`, confirmation delete, and CSV/JSON export.
- **Verification:** `StorageAndAnalyticsTest.breakLog_resolvesRenamedPlayerProfile_andEditsMetadata` passes under `./ci.sh`.

---

### BUG-011 — CSV exports omit required Step-Up Milestones and TPA Rack Summary columns; Drills JSON export missing

- **Status:** Verified
- **Severity:** High
- **Area:** Core / Persistence
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
Local exports omit fields and formats explicitly required by `REQUIREMENTS.md §2.1`, `§2.3`, and `§2.4`:
1. Match History CSV (`StatsExporter.exportMatchesCsv`) omits the **Step-Up Milestone summary column**.
2. TPA History CSV (`StatsExporter.exportTpaCsv`) omits the **Rack Summary column**.
3. Drills & Lab (`DrillsTabView`) only provides CSV export and omits the required **JSON export**.

**Steps to Reproduce**
1. Complete an APA 9-Ball match with an SL Step-Up milestone and export **Match History → Export CSV**: inspect the CSV header — `StepUpMilestones` is missing.
2. Export **TPA History → Export CSV**: inspect the CSV header — there is no `RacksSummary` column.
3. Open **Drills & Lab**: observe `"Export Drills CSV"` exists, with no `"Export Drills JSON"` option.

**Expected Behavior**
- Match History CSV includes both `RacksSummary` and `StepUpMilestones` summary columns (`REQUIREMENTS.md §2.1`).
- TPA History CSV includes a formatted `RacksSummary` column (`REQUIREMENTS.md §2.4`).
- Drills & Lab supports exporting drill sessions in both CSV and JSON via SAF (`REQUIREMENTS.md §2.3`).

**Actual Behavior**
- `StatsExporter.java` (`lines 29–38, 126–148`) outputs only `RacksSummary` and `Notes`.
- `StatsExporter.java` (`lines 42–48, 150–188`) has no rack summary column.
- `DrillsTabView.java` (`lines 81–96`) exposes only CSV export.

**Logs / Screenshots / Notes**
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/StatsExporter.java` (`lines 29–48, 126–188`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/DrillsTabView.java` (`lines 81–96`)

**Root Cause & Resolution**
- **Root cause:** Missing CSV columns in `StatsExporter` and missing JSON export button in `DrillsTabView`.
- **Fix:** Added `StepUpMilestones` and `GhostBreakScratches` columns to `StatsExporter.exportMatchesCsv`, `RacksSummary` column (`MatchSummaryFormatter.formatTpaRackColumn`) to `StatsExporter.exportTpaCsv`, and `Export JSON` button in `DrillsTabView`.
- **Verification:** `StorageAndAnalyticsTest.analyticsPrimarySideCompletedDenominator_linkedTpaSync_andCsvColumns` passes under `./ci.sh`.

---

### BUG-012 — Missing History and Analytics filters, filtered summaries, Break Scratch %, and linked TPA sync

- **Status:** Verified
- **Severity:** Medium
- **Area:** TPA & Analytics
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
Several filtering, reporting, and synchronization requirements across Match History, TPA History, and the Equalizer Trends Dashboard (`REQUIREMENTS.md §2.1, §2.4`) are incomplete or inconsistent:
1. **Match History (`MatchSetupAndHistoryDialogs`):** Declares `dateRange = {null, null}` (`line 292`) without any From/To date picker controls, and displays no summary stats across filtered games.
2. **TPA History (`TpaDialogsAndAnalytics.showTpaHistoryDialog`):** Hardcodes `tableSize = null`, `fromDate = null`, `toDate = null` (`lines 269–272`) with no UI controls for Table Size or Date Range (`All Time`, `Last 30/90 Days`, `This Year`, custom), and omits the filtered **Career TPA & cumulative 5-error summary** header.
3. **Analytics Dashboard (`PracticeAnalyticsService` & `TpaDialogsAndAnalytics.showAnalyticsDashboard`):**
   - No **Discipline** filter parameter or UI selector (`REQUIREMENTS.md §2.4`).
   - Omits **Break Scratch %** in the Equalizer & Break Trends card (`lines 187–196`).
   - `From Date` / `To Date` buttons (`lines 93–103`) never update their label to show the chosen date and offer no quick presets or Clear button.
   - `computeEightBallStats` and `computeNineBallStats` (`PracticeAnalyticsService.java:206–251`) include `endedEarly` matches (with `winnerPlayer == 0` and `matchPoints == 0`) in the denominator of `winPercent` and 9-ball `avgMatchPoints`, diluting completed-match statistics.
   - When `playerQuery` is empty, `targetSide` / `pickMatchingPlayerSummary` (`lines 269–295`) always default to Player 1 rather than checking whether a player matches the `primaryUser` profile.
4. **Linked TPA Edit/Delete Sync (`TpaSessionService.java:210–228`):** Editing `sessionDate`/`notes` or deleting a linked APA+TPA record from TPA History does not update/sync the parent `MatchRecord` in `match-history.json`, allowing dates/notes to diverge or deleted entries to reappear when the match is edited.

**Steps to Reproduce**
1. Open **Match History**: look for Date Range pickers and a filtered summary bar.
2. Open **TPA History**: look for Table Size filter, Date Range filter, and filtered Career TPA / 5-error summary.
3. Open **Practice Analytics & Equalizer Trends**: pick a `From Date` (button still says `From Date`), look for a `Discipline` filter and `Break Scratch %` readout.
4. Save a linked APA+TPA match, edit its date in **TPA History**, then inspect the match in **Match History**: dates no longer match.

**Expected Behavior**
All required filters, date-range presets/labels, filtered Career TPA / match summaries, Break Scratch %, primary-user side resolution, completed-match win/match-point denominators, and bidirectional linked-match metadata sync work as specified in `REQUIREMENTS.md §2.1` and `§2.4`.

**Actual Behavior**
Described in Summary above.

**Logs / Screenshots / Notes**
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/MatchSetupAndHistoryDialogs.java` (`lines 270–428`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/TpaDialogsAndAnalytics.java` (`lines 74–387`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/PracticeAnalyticsService.java` (`lines 102–295`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/service/TpaSessionService.java` (`lines 210–228`)

**Root Cause & Resolution**
- **Root cause:** Filter UIs and analytics calculations only partially implemented the full set of filter/summary criteria defined in `REQUIREMENTS.md`.
- **Fix:** Added `DateFilterBar` + filtered summaries across `MatchHistoryDialog`, `TpaHistoryDialog`, and `AnalyticsDashboardDialog`; added `AnalyticsDisciplineFilter`, `Break Scratch %` readout, `primaryUser` default side attribution, and completed-only denominators in `PracticeAnalyticsService` / `EqualizerMetricsHelper`; added bidirectional linked `MatchRecord` metadata sync & detach on edit/delete in `TpaHistoryHelper`.
- **Verification:** `StorageAndAnalyticsTest.analyticsPrimarySideCompletedDenominator_linkedTpaSync_andCsvColumns` passes under `./ci.sh`.

---

### BUG-013 — Rules `All` chip collapses in `HorizontalScrollView`, and offline rulebook omits required topics

- **Status:** Verified
- **Severity:** Medium
- **Area:** Rules & Charts
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
In the **Rules** tab (`RulesTabView`), the `"All"` filter button uses `layout_width = 0dp` with `layout_weight = 1` inside a `HorizontalScrollView`, causing it to collapse to `0px` width on device screens so users cannot reset the topic filter back to `All`. Additionally, active topic chips are not highlighted, rule cards are static rather than expandable/collapsible, and several rulebook topics from `REQUIREMENTS.md §2.5` are absent from `SeedData.rulesCatalog()`.

**Steps to Reproduce**
1. Open the **Rules** tab on a phone screen and inspect the horizontal topic filter row: the `"All"` chip collapses to `0px` width because the five topic buttons exceed screen width.
2. Tap `APA 8-Ball`: no chip highlights as selected, and once filtered, returning to `"All"` is impossible if `"All"` collapsed.
3. Search for `"rack"`, `"jump"`, `"masse"`, `"coaching"`, `"push out"` (`p`), or `"miscue"` (`q`): observe missing or incomplete rule explanations.

**Expected Behavior**
- `"All"` chip uses `WRAP_CONTENT` width (matching sibling topic chips) and visually indicates the active selected topic.
- Rule cards expand/collapse smoothly (`REQUIREMENTS.md §2.5`, `TEST_PLAN.md §3.5`).
- Offline rulebook covers rack setup, frozen-ball rail rules, jump/massé cue rules, coaching etiquette, APA vs BCA/WPA push-out distinction, and full Accu-Stats `M`/`K`/`S`/`P`/`N`/`n`/`x`/`p`/`q` definitions.

**Actual Behavior**
- `RulesTabView.java:85` passes `UiSupport.weightedParams(context, 4)` (`0dp, weight=1`) for `"All"` inside `HorizontalScrollView`, and `renderResults()` (`lines 116–124`) renders always-expanded static cards.
- `SeedData.java` (`lines 114–225`) omits rack setup, frozen-ball rail rule details, jump/massé cue rules, coaching etiquette, and explicit descriptions of `M`, `S`, `p`, and `q` in `rule:tpa-formula`.

**Logs / Screenshots / Notes**
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/RulesTabView.java` (`lines 76–125`)
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/storage/SeedData.java` (`lines 114–225`)

**Root Cause & Resolution**
- **Root cause:** Misuse of `weightedParams` (`0dp + weight`) inside `HorizontalScrollView`; static card rendering; abbreviated rulebook seed data.
- **Fix:** Replaced `weightedParams` on the `All` chip in `RulesTabView` with `WRAP_CONTENT` + active chip highlighting, added expandable/collapsible rule cards, and expanded `SeedData.rulesCatalog()` to cover rack setup, APA vs BCA/WPA (no push-out/3-foul), frozen-ball rail rules, jump/massé full-cue rules, coaching etiquette, and complete Accu-Stats `M/K/S/P/N/n/x/p/q/KI` notation.
- **Verification:** `ClockDrillsGeometryRulesTest.cutAngleFormula_drillInvariants_rulesCoverage_andEnumLabels_matchSpec` and `MainActivityDialogsTest.rulesTab_allChipUsesWrapContentAndRuleCardsExpandOnTap` pass under `./ci.sh`.

---

### BUG-014 — Elapsed Match Timer never resets between matches, freezes when paused, extension denials silent, and extension seconds unconfigurable

- **Status:** Verified
- **Severity:** Medium
- **Area:** Shot Clock
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
Several Shot Clock and Match Timer workflows diverge from `REQUIREMENTS.md §2.2`:
1. `ShotClockStateMachine.resetMatchTimer()` is never exposed on `TimerController` or called when starting/archiving/discarding a match, so elapsed match time accumulates across consecutive matches.
2. When the shot clock is paused, `TimerController.tickRunnable` stops ticking even though `matchTimerRunning` stays `true`, causing the displayed `Match Elapsed` readout to freeze until the shot clock resumes.
3. Tapping `+Extension` when denied (`1/rack` limit reached or during `60s` Timeout) gives zero user feedback.
4. `extensionSeconds` (default `+25s`) cannot be configured in **Settings**.

**Steps to Reproduce**
1. Run the Shot Clock for 1 minute during Match 1, archive Match 1, then start Match 2: observe Match 2 starts with `01:00+` already on the Match Elapsed timer and no way to reset it.
2. Start the Shot Clock, then tap **Start / Pause** to pause it: observe `Match Elapsed` stops updating on screen until Start is tapped again, then jumps forward.
3. With unlimited extensions disabled, tap `+Extension` twice in the same rack: observe the second tap does nothing silently.
4. Open **Settings**: observe no setting exists to configure extension seconds (`+25s` / `+30s`).

**Expected Behavior**
- Starting, archiving, or discarding a match resets the elapsed match timer cleanly (and a Reset Match Timer control is available on the Shot Clock tab).
- Elapsed match timer continues updating visually while active (or pauses/resumes intentionally with a dedicated control).
- Denied `+Extension` shows a clear toast explaining why (`1 extension per player per rack used` or `Unavailable during coaching timeout`).
- **Settings** includes a configurable **Extension Duration (sec)** input (`5–180s`).

**Actual Behavior**
- `TimerController.java` omits `resetMatchTimer()` and stops `tickRunnable` at line `55` whenever `!snap.running()`.
- `ShotClockTabView.java:90–98` catches exceptions around `grantExtension()` instead of checking its `boolean` return value.
- `SettingsAndAboutDialogs.java:53–136` carries forward `clockCfg.extensionSeconds()` without a UI field.

**Logs / Screenshots / Notes**
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/service/TimerController.java` (`lines 50–59, 135–160`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ShotClockTabView.java` (`lines 90–108`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ScorekeeperTabView.java` (`lines 199, 214, 1039–1044`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/SettingsAndAboutDialogs.java` (`lines 53–136`)

**Root Cause & Resolution**
- **Root cause:** Missing `TimerController.resetMatchTimer()` delegation, tick scheduling tied only to `snap.running()`, ignored `boolean` return on `grantExtension()`, and omitted Settings field.
- **Fix:** Added `ShotClockPersistedState` (`timer-state.json`) and `TimerController.resetMatchTimer()`; kept `tickRunnable` running while `matchTimerRunning` is active; updated Scorekeeper header elapsed display live on `onTimerTick`; added toast feedback on denied `+Extension` and a `Reset Match Timer` button in `ShotClockTabView`; added `Extension Duration (5-180 sec)` input in `SettingsDialog`.
- **Verification:** `ClockDrillsGeometryRulesTest.shotClockPersistence_tracksElapsedWhilePaused_andResetsMatchTimer`, `AndroidAppStorageTest.timerControllerPersistsAcrossRecreationAndResetsMatchTimer`, and `MainActivityDialogsTest.geometryLabAndSettings_showCorrectedHitFractionExtensionAndRestoreDismiss` pass under `./ci.sh`.

---

### BUG-015 — Match Setup and TPA Setup dialog gaps and 12-turn scoresheet truncation

- **Status:** Verified
- **Severity:** Medium
- **Area:** Scorekeeper (8-Ball)
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
Both Match Setup (`MatchSetupAndHistoryDialogs`) and Standalone TPA Setup/Scoring (`TpaTabView`) have workflow gaps against `REQUIREMENTS.md §2.1` and `§2.4`:
1. **Match Setup** lacks an inline **APA Race & `20-0` Charts** button, leaves **Swap Player 1 <-> Player 2** visible when `Play the Ghost` is selected, does not update profile-populated SL inputs when switching between 8-Ball and 9-Ball, and swapping players triggers async `Spinner.onItemSelected` callbacks that overwrite custom-edited names/SLs.
2. **TPA Setup** lacks an optional **Starting Breaker** selector (`startingPlayer` hardcoded to `1`), does not sync `p1Name`/`p2Name` inputs when a Saved Player Profile is selected, and `showSaveTpaDialog` hardcodes `endedEarly = false` (no way to mark an unfinished TPA session as ended early).
3. **TPA Inning Scoresheet** (`TpaTabView.renderScoresheetCard:480`) truncates display to the last 12 entries instead of showing the full scrollable inning log.

**Steps to Reproduce**
1. Tap **New Practice Match**: look for an inline **APA Race & `20-0` Charts** button (missing); switch Discipline to `Play the Ghost` (Swap button stays visible); switch between 8-Ball and 9-Ball with a profile selected (SL does not switch between 8B SL and 9B SL); edit a player's SL and tap **Swap** (overwritten on next frame by `onItemSelected`).
2. Tap **New 2P 1v1 TPA**: look for a Starting Breaker picker (missing); select a profile in `Player 2 Profile` (`Player 2 Name` field still says `"Player 2"`); tap **Save & Archive** (no `Ended Early` option).
3. Log more than 12 turns in a TPA session: observe turns older than the last 12 disappear from the Inning Scoresheet.

**Expected Behavior**
- Match Setup includes an inline **APA Race & `20-0` Charts** button, hides Swap in Play-the-Ghost mode, updates SLs on discipline switch when a profile is selected, and suppresses stale `onItemSelected` overwrites during Swap.
- TPA Setup includes a Starting Breaker selector (2P mode), syncs profile name fields cleanly, offers Completed vs Save Early on archive, and displays the full scrollable inning scoresheet.

**Actual Behavior**
Described in Summary above.

**Logs / Screenshots / Notes**
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/MatchSetupAndHistoryDialogs.java` (`lines 40–194`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/TpaTabView.java` (`lines 471–496, 536–634`)

**Root Cause & Resolution**
- **Root cause:** Missing dialog controls, unsynchronized Spinner listeners, hardcoded `startingPlayer`/`endedEarly`, and hardcoded `entries.size() - 12` cutoff.
- **Fix:** Added inline `APA Race & 20-0 Charts` button, Ghost Swap hiding, Ghost ball-count `{6,8,9,10}` spinner, discipline-switch SL refresh, manual-edit unlink, and swap-suppression guard in `MatchSetupDialog`/`MatchSetupProfileSync`; added Starting Breaker, optional Race Target, profile-sync listener, Completed vs Save Early archive options in `TpaSetupAndSaveDialogs`; removed 12-turn cap in `TpaTabView`.
- **Verification:** `MainActivityDialogsTest.matchSetupDialog_showsInlineChartsAndHidesSwapInGhostMode` and `TpaCalculatorEngineTest.standalone2P_advancesInningOnRackWin_honorsP2Starter_andLocksAtRaceTarget` pass under `./ci.sh`.

---

### BUG-016 — Drills live counter missing `Reset` button and history capped at 10 sessions

- **Status:** Verified
- **Severity:** Medium
- **Area:** Drills & Lab
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
The live drill session dialog (`DrillsTabView.showLogDrillDialog`) omits the required `Reset` button alongside `+ Hit` and `+ Miss` (`REQUIREMENTS.md §2.3`), and `renderRecentSessions` caps the visible drill session history at 10 entries (`Math.min(10, sessions.size())`), preventing users from viewing, editing dates on, or deleting older sessions. Drill cards also do not show a recent trend indicator per drill.

**Steps to Reproduce**
1. Open **Drills & Lab** and tap **Log / Run Drill** on any drill.
2. Tap `+ Hit` and `+ Miss`, then look for a `Reset` button to restart the live counter: none exists.
3. Log more than 10 drill sessions: observe sessions beyond the 10 newest are inaccessible in the UI.

**Expected Behavior**
- Live drill counter provides `+ Hit`, `+ Miss`, and `Reset` controls (`REQUIREMENTS.md §2.3`).
- Users can access full drill session history (e.g., via a scrollable "View All Drill Sessions" dialog or unfiltered list) to edit custom dates or delete older entries, plus see recent hit-rate trends per drill.

**Actual Behavior**
- `DrillsTabView.java:234–257` renders only `+ Hit` and `+ Miss`.
- `DrillsTabView.java:167` limits display to `Math.min(10, sessions.size())`.

**Logs / Screenshots / Notes**
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/DrillsTabView.java` (`lines 160–262`)

**Root Cause & Resolution**
- **Root cause:** Missing `Reset` button in `counterRow` and hardcoded 10-item slice without a full-history view.
- **Fix:** Added `Reset` button to live counter in `DrillDialogs`, enforced `highRun <= successCount` in `DrillSession`, added `recentPercent` (last 5 sessions) to `DrillStatsService.DrillSummary`, displayed `Recent(5)` trend per drill in `DrillsTabView`, and added `View All` full-history dialog in `DrillDialogs`.
- **Verification:** `ClockDrillsGeometryRulesTest.cutAngleFormula_drillInvariants_rulesCoverage_andEnumLabels_matchSpec` and full `./ci.sh` pass cleanly.

---

### BUG-017 — Spinners show raw enum names, Dark Mode score contrast is low, `Miscue (e)` typo, and Settings restore dialog pitfalls

- **Status:** Verified
- **Severity:** Medium
- **Area:** Settings / Backup
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
Multiple UI polish, readability, and settings lifecycle defects were found across dialogs and Dark Mode styling:
1. **Raw enum names in Spinners:** `Discipline`, `TableSize`, `ThemePreference`, `StartupTab`, and `BreakControl` define `.label()` but do not override `toString()`, so `UiSupport.makeSpinner` displays `APA_EIGHT_BALL`, `SEVEN_FOOT`, `REMEMBER_LAST`, `CENTER_PARK`, and `SYSTEM` instead of human-readable labels.
2. **Dark Mode low contrast:** `ScorekeeperTabView.buildPlayerCard` (`line 365`) and `TpaTabView.buildPlayerTpaCard` (`line 213`) draw the active player's large score/TPA in `@color/accent_dark` (`#36648B`) on `@color/accent_pill_bg` (`#233A50`), giving ~1.7:1 contrast in Dark Mode (should use `@color/accent_pill_fg` `#93C5FD`).
3. **Accu-Stats notation typo:** `strings.xml:25` defines `tpa_miscue_e` as `"Miscue (e)"` and `ScorekeeperTabView.java:806` uses it instead of `"Miscue (q)"` (`AS-inst.pdf` p. 2, `REQUIREMENTS.md §2.4`).
4. **Settings dialog stays open over Backup Restore:** Tapping **Restore JSON** inside `SettingsAndAboutDialogs.showSettingsDialog` (`line 108`) leaves the Settings dialog open with pre-restore values; tapping **Save Settings** afterwards silently overwrites the restored `AppSettings`. Also, renaming a Player Profile inside Settings does not refresh open tabs if Settings is canceled, the backup filename (`"billiardtoolbox-backup.json"`) is not timestamped (`REQUIREMENTS.md §2.6`), and the **Diagnostic Logs** dialog (`line 322`) omits a **Copy** button (`TEST_PLAN.md §2`).

**Steps to Reproduce**
1. Open **New Practice Match**, **Settings**, or **Log Break** and inspect the dropdowns: raw `UPPER_SNAKE_CASE` enum identifiers appear.
2. Switch **Settings → Theme** to `DARK` and start a match or TPA session: inspect the active player's big score/TPA text contrast.
3. Start a Combined APA + TPA match and inspect the miscue checkbox: reads `Miscue (e)`.
4. Open **Settings**, tap **Restore JSON**, complete a restore with different settings, then tap **Save Settings** on the still-open Settings dialog: restored settings are overwritten.

**Expected Behavior**
- Spinners display human-readable `.label()` strings.
- Active player score/TPA text uses high-contrast `@color/accent_pill_fg` in both Light and Dark modes.
- Miscue checkbox reads `Miscue (q)`.
- Selecting **Restore JSON** dismisses the Settings dialog first; profile edits trigger `onSettingsChanged`; backup exports suggest a timestamped filename (e.g., `billiardtoolbox-backup-YYYYMMDD-HHMMSS.json`); Diagnostic Logs includes a **Copy** button.

**Actual Behavior**
Described in Summary above.

**Logs / Screenshots / Notes**
- `toolbox-core/src/main/java/com/gavel/billiardtoolbox/core/model/{Discipline,TableSize,ThemePreference,StartupTab,BreakControl}.java`
- `android-app/src/main/res/values/strings.xml` (`line 25`)
- `android-app/src/main/res/values-night/colors.xml` (`lines 5, 13, 14`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/ScorekeeperTabView.java` (`lines 365, 806`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/TpaTabView.java` (`line 213`)
- `android-app/src/main/java/com/gavel/billiardtoolbox/android/ui/SettingsAndAboutDialogs.java` (`lines 91–116, 322–346`)

**Root Cause & Resolution**
- **Root cause:** Missing `toString()` overrides (or label mapping) for `ArrayAdapter`, wrong night color token (`accent_dark` vs `accent_pill_fg`), wrong string resource reference, and non-dismissing Settings dialog around restore.
- **Fix:** Overrode `toString()` to return `label()` on all spinner enums (`Discipline`, `TableSize`, `ThemePreference`, `StartupTab`, `BreakControl`, `AnalyticsDisciplineFilter`); switched active score/TPA text to `@color/accent_pill_fg`; removed `tpa_miscue_e` typo in favor of `tpa_miscue_q`; updated `SettingsDialog` to dismiss before Restore, use timestamped backup filenames, and refresh on profile edits; added `Copy Log` in `AboutAndLogsDialog`.
- **Verification:** `ClockDrillsGeometryRulesTest.cutAngleFormula_drillInvariants_rulesCoverage_andEnumLabels_matchSpec`, `MainActivityDialogsTest.combinedEightBallTpa_rendersFoulSelectorKickInAndMiscueQ`, and `MainActivityDialogsTest.geometryLabAndSettings_showCorrectedHitFractionExtensionAndRestoreDismiss` pass under `./ci.sh`.

---

### BUG-018 — Checkstyle, PMD, and SpotBugs skipped on `:android-app`, and `-Xlint` compiler warnings not enabled

- **Status:** Verified
- **Severity:** Medium
- **Area:** Build / CI
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
`REQUIREMENTS.md §3` (CI/CD & Zero-Warning Gate) and `CODING_STANDARDS.md §1, §3` mandate Checkstyle (file LOC ≤ 400, method LOC ≤ 40, params ≤ 5), PMD, SpotBugs, and zero `-Xlint:deprecation` / `-Xlint:unchecked` warnings across all modules. However, root `build.gradle` only configures Checkstyle/PMD/SpotBugs for `JavaPlugin` (which `:android-app` does not apply) and does not enable `-Xlint:deprecation` / `-Xlint:unchecked` on `JavaCompile` tasks.

**Steps to Reproduce**
1. Inspect `build.gradle` (`lines 77–113`) and `android-app/build.gradle`: `:android-app` applies `com.android.application`, not `org.gradle.api.plugins.JavaPlugin`.
2. Inspect `config/checkstyle/suppressions.xml` (`lines 11–13`), which contains a suppression rule specifically targeting `android-app/src/main/java`, confirming Checkstyle was intended to run on `:android-app`.
3. Note `:android-app` currently contains files far exceeding the Checkstyle limits (`ScorekeeperTabView.java`: 1,140 LOC & 11-param methods; `TpaTabView.java`: 655 LOC & 13-param methods; `MatchSetupAndHistoryDialogs.java`: 476 LOC; `TpaDialogsAndAnalytics.java`: 409 LOC) yet `./ci.sh` passes without checking `:android-app`.

**Expected Behavior**
- Either Checkstyle/PMD/SpotBugs are wired to `:android-app` as well (with large UI classes refactored into focused modules adhering to `CODING_STANDARDS.md`), or `REQUIREMENTS.md` / `CODING_STANDARDS.md` explicitly scope those checks to `:toolbox-core` while Android Lint covers `:android-app`.
- `JavaCompile` tasks enable `-Xlint:deprecation` and `-Xlint:unchecked` (and `-Werror`) across both modules per `REQUIREMENTS.md §3`.

**Actual Behavior**
Checkstyle, PMD, and SpotBugs execute only on `:toolbox-core`, and neither module passes `-Xlint:deprecation` or `-Xlint:unchecked` to `javac`.

**Logs / Screenshots / Notes**
- `build.gradle` (`lines 77–113`)
- `android-app/build.gradle` (`lines 32–35`)
- `config/checkstyle/suppressions.xml` (`lines 11–13`)
- `docs/REQUIREMENTS.md` (`§3 CI/CD & Zero-Warning / Zero-Deprecation Gate`)

**Root Cause & Resolution**
- **Root cause:** `sub.plugins.withType(JavaPlugin)` does not trigger for Android Gradle Plugin (`com.android.application`) modules, and `tasks.withType(JavaCompile)` options were never configured.
- **Fix:** Enabled `-Xlint:deprecation` and `-Xlint:unchecked` across all subprojects in `build.gradle`; registered `checkstyleMain`, `checkstyleTest`, `pmdMain`, `pmdTest`, `spotbugsMain`, and `spotbugsTest` on `:android-app` in `android-app/build.gradle` wired into `check`; decomposed monolithic Android UI classes into `≤ 400` LOC / `≤ 40` LOC-method modules.
- **Verification:** `./ci.sh` executes Spotless, Checkstyle (`maxWarnings = 0`), PMD, SpotBugs, `-Xlint`, Android Lint, and tests across both `:toolbox-core` and `:android-app` with zero warnings.

---

### BUG-019 — Hardcoded accent hex in drawables and minor documentation drift

- **Status:** Verified
- **Severity:** Low
- **Area:** Help / About
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements & Code Review
- **Reported:** 2026-12-23
- **Fixed In:** `v0.1.5+` (2026-12-23)

**Summary**
Minor compliance and documentation mismatches against `REQUIREMENTS.md §3` and `CODING_STANDARDS.md §2`:
1. `#4682B4` is hardcoded in `ic_launcher_background.xml` (`line 9`) and `ic_brand_emblem.xml` (`line 9`) instead of referencing `@color/accent`, and duplicated in `values-night/colors.xml` (`line 4`) instead of inheriting from `values/colors.xml`.
2. `docs/DESIGN.md` (`line 125`) documents a 4-parameter `ApaRaceCharts.nineBallMatchPoints(winnerSl, winnerPts, loserSl, loserPts)` signature and `20-0 .. 10-10` range, whereas the actual implementation and official APA 9-Ball rules use `(loserSl, loserPts)` and `20-0 .. 12-8`.
3. `README.md` (`line 18`), `docs/TODO.md` (`line 38`), and `docs/TRACEABILITY_MATRIX.md` (`line 5`) still reference `v0.1.3` instead of the current `v0.1.5` baseline (`gradle.properties` / `CHANGELOG.md`).

**Steps to Reproduce**
1. Run `grep -rn -i 4682B4 android-app/src/` and observe 4 occurrences across drawables and night colors.
2. Compare `docs/DESIGN.md:125` with `ApaRaceCharts.java:81` and compare version strings in `README.md`, `docs/TODO.md`, and `docs/TRACEABILITY_MATRIX.md` with `gradle.properties`.

**Expected Behavior**
- `@color/accent` is defined once in `res/values/colors.xml` and referenced by drawables and night themes.
- Design and project docs match the implemented API signatures and current release version (`v0.1.5`).

**Actual Behavior**
Described in Summary above.

**Logs / Screenshots / Notes**
- `android-app/src/main/res/drawable/ic_launcher_background.xml` (`line 9`)
- `android-app/src/main/res/drawable/ic_brand_emblem.xml` (`line 9`)
- `android-app/src/main/res/values-night/colors.xml` (`line 4`)
- `docs/DESIGN.md` (`line 125`), `README.md` (`line 18`), `docs/TODO.md` (`line 38`), `docs/TRACEABILITY_MATRIX.md` (`line 5`)

**Root Cause & Resolution**
- **Root cause:** Vector drawables and night colors copied hex values directly; docs were not fully refreshed after `v0.1.4`–`v0.1.5`.
- **Fix:** Replaced hardcoded `#4682B4`/`#36648B` in `ic_launcher_background.xml` and `ic_brand_emblem.xml` with `@color/accent` / `@color/accent_dark`; removed duplicated accent colors from `values-night/colors.xml`; updated `README.md`, `docs/TODO.md`, and `docs/TRACEABILITY_MATRIX.md` to `v0.1.5+` and synced test/class inventories.
- **Verification:** `grep -rn -i 4682B4 android-app/src/` matches only `res/values/colors.xml`; `./ci.sh` passes cleanly.

---

### BUG-020 — `REQUIREMENTS.md §2.4` TPA 5-error rules contradict `AS-inst.pdf` and omit key scoring rules

- **Status:** Verified
- **Severity:** High
- **Area:** Requirements / Spec
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements Document Audit (`docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/REQUIREMENTS.md` (2026-12-23)

**Summary**
Several automated TPA calculation rules in `docs/REQUIREMENTS.md §2.4` (`lines 92, 100–107`) directly contradict the referenced authoritative specification (`docs/AS-inst.pdf`) or omit rules needed to compute TPA deterministically.

**Steps to Reproduce**
1. Read `docs/REQUIREMENTS.md §2.4` lines `92` and `100–107`.
2. Cross-check each rule against `docs/AS-inst.pdf` pages `2`, `4`, `5`, and `6` (Tom Fisher `.776` / Paul Clark `.563` sample session).

**Expected Behavior**
`REQUIREMENTS.md §2.4` should match `docs/AS-inst.pdf` accurately and completely across `5b` kick-in exemptions, `5a + 5b` stacking, foul ball-credit exclusion, `M^q` error count, `S^p` safety exemption, rack boundaries, intentional/3-foul frames, and `0 / 0` TPA handling.

**Actual Behavior**
Previously overstated `5b` circled kick-in exemption and `5a + 5b` stacking and omitted the remaining rules.

**Logs / Screenshots / Notes**
- `docs/REQUIREMENTS.md` (`REQ-2.4.1`)
- `docs/AS-inst.pdf` (`pages 2, 4, 5, 6`)

**Root Cause & Resolution**
- **Root cause:** Summarized Accu-Stats prose in `REQUIREMENTS.md` over-generalized the `5a`/`5b` stacking and circled kick-in rules and left edge cases unstated.
- **Fix:** Updated `docs/REQUIREMENTS.md` (`REQ-2.4.1`) to align verbatim with `docs/AS-inst.pdf` (single-ball `runBallsCredited == 1` circled kick-in exemption, `5a + 5b` stacking with main category vs `NONE + P`, foul ball-credit exclusion, `M^q = 1` Miss Error without `5b` exemption, `S^p` exemption + same-rack scope, intentional/3-foul frames, and `.000` for `0 / 0`).
- **Verification:** Cross-checked against `docs/AS-inst.pdf` pages 2–6; `codespell` and header checks pass.

---

### BUG-021 — `REQUIREMENTS.md §2.1` has conflicting and ambiguous APA auto-inning rules

- **Status:** Verified
- **Severity:** High
- **Area:** Requirements / Spec
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements Document Audit (`docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/REQUIREMENTS.md` (2026-12-23)

**Summary**
`docs/REQUIREMENTS.md §2.1` specified two conflicting rules for automatic inning increments and left `"bottom/second player"` ambiguous when Player 2 wins the lag or after Winner-Breaks hands the break to the lag loser.

**Steps to Reproduce**
1. Compare `docs/REQUIREMENTS.md` standard APA inning bullets against combined-TPA inning bullets.
2. Trace a match where Player 2 wins the lag or where the lag loser wins Rack 1 and breaks Rack 2.

**Expected Behavior**
One consistent APA inning rule mapping the bottom-of-inning player unambiguously to the lag loser (`opponent(lagWinnerPlayer)`), with `0` innings on B&R / `8OB` / `9OS` and aligned wording across standard and combined-TPA sections.

**Actual Behavior**
Previously conflicted between `"bottom/second player ends their turn without winning"` and `"completing both turns increments Innings"`.

**Logs / Screenshots / Notes**
- `docs/REQUIREMENTS.md` (`REQ-2.1.1`, `REQ-2.1.2`, `REQ-2.1.3`, `REQ-2.1.4`, `REQ-2.1.5`)

**Root Cause & Resolution**
- **Root cause:** Informal phrasing across standard and combined-TPA bullets without specifying the lag-loser invariant and rack-boundary cases.
- **Fix:** Unified all APA 8-Ball and 9-Ball auto-inning definitions in `docs/REQUIREMENTS.md` (`REQ-2.1.1`–`REQ-2.1.5`) around the lag loser (`opponent(lagWinnerPlayer)`) as the bottom-of-inning player.
- **Verification:** Audited all five subsections in `docs/REQUIREMENTS.md` for consistency.

---

### BUG-022 — `REQUIREMENTS.md §2.1` APA 9-Ball spec contradicts dead-ball rules, omits mid-rack cap / step-up `20-0` rules, and has ambiguous TPA auto-fill

- **Status:** Verified
- **Severity:** High
- **Area:** Requirements / Spec
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements Document Audit (`docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/REQUIREMENTS.md` (2026-12-23)

**Summary**
The APA 9-Ball scoring specification in `docs/REQUIREMENTS.md §2.1` contained contradictory `9OS` dead-ball wording, omitted mid-rack match-completion / score-overflow / SL step-up `20-0` rules, and required impossible break-vs-run TPA auto-fill from plain ball taps alone.

**Steps to Reproduce**
1. Review `docs/REQUIREMENTS.md §2.1` APA 9-Ball and Combined TPA subsections.

**Expected Behavior**
Consistent `9OS` dead-ball (`0` pts) wording, mid-rack partial-rack exemption from the completed-rack `== 10` audit, target-overflow preservation for SL Step-Up, final stepped-up SL for `20-0` calculation (`20-0` to `12-8`), early-save milestone semantics, and explicit opening-turn Break vs Run ball split in Combined 9-Ball + TPA.

**Actual Behavior**
Previously wrote `"dead balls credited"`, omitted partial-rack / step-up `20-0` / early-save rules, and assumed `1–9` ball taps alone distinguish break vs run balls.

**Logs / Screenshots / Notes**
- `docs/REQUIREMENTS.md` (`REQ-2.1.4`, `REQ-2.1.5`)

**Root Cause & Resolution**
- **Root cause:** High-level feature bullets omitted key APA 9-Ball boundary conditions and break-vs-run TPA disambiguation.
- **Fix:** Updated `REQ-2.1.4` and `REQ-2.1.5` in `docs/REQUIREMENTS.md` with exact `9OS` dead-ball, partial-rack, target-overflow, SL step-up `20-0`, and opening-turn break-vs-run TPA specifications.
- **Verification:** Audited against official APA 9-Ball rules and `REQ-2.4.1`.

---

### BUG-023 — `REQUIREMENTS.md §2.1` APA 8-Ball combined TPA spec conflates foul rack losses with rack wins and omits 8-Ball outcomes

- **Status:** Verified
- **Severity:** High
- **Area:** Requirements / Spec
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements Document Audit (`docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/REQUIREMENTS.md` (2026-12-23)

**Summary**
In `docs/REQUIREMENTS.md §2.1`, Combined APA 8-Ball + TPA grouped `Scratch on 8` and `Early 8` under shooter winning the rack and omitted wrong/unmarked pocket 8 and scratch on 8-on-the-Break.

**Steps to Reproduce**
1. Compare `docs/REQUIREMENTS.md §2.1` APA 8-Ball scoring bullets with `§2.5` Rules.

**Expected Behavior**
Explicit separation of Shooter Rack Wins (`Standard Win`, `B&R`, `8OB`) from Shooter Rack Losses / Opponent Wins (`Early 8`, `Scratch on 8`, `Wrong / Unmarked Pocket on 8`, `Scratch on 8OB`) in both standard and Combined TPA modes.

**Actual Behavior**
Previously lumped foul rack losses under `"winning the rack"` on the shooter's turn and omitted wrong-pocket 8 and scratch on 8OB.

**Logs / Screenshots / Notes**
- `docs/REQUIREMENTS.md` (`REQ-2.1.2`, `REQ-2.1.3`, `REQ-2.5.1`)

**Root Cause & Resolution**
- **Root cause:** Rack outcome tags were listed together without separating shooter-win outcomes from opponent-win foul outcomes.
- **Fix:** Separated Shooter Rack Wins from Shooter Rack Losses (Opponent Wins Rack) with explicit TPA `rackWon = false` error logging rules in `REQ-2.1.2` and `REQ-2.1.3`.
- **Verification:** Cross-checked against `REQ-2.5.1` APA 8-Ball rules.

---

### BUG-024 — `REQUIREMENTS.md §2.4` requires auto-archiving "completed" standalone TPA matches without a completion criterion

- **Status:** Verified
- **Severity:** High
- **Area:** Requirements / Spec
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements Document Audit (`docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/REQUIREMENTS.md` (2026-12-23)

**Summary**
`docs/REQUIREMENTS.md §2.4` mandated auto-archiving completed standalone TPA matches while defining no race target or completion condition in Standalone TPA Setup.

**Steps to Reproduce**
1. Compare `docs/REQUIREMENTS.md §2.4` Session Setup & Modes with Automatic & Early Save.

**Expected Behavior**
Explicitly define optional Race-to Target (with open-ended sessions archived manually as Completed or Ended Early) and distinguish automatic linked archival for Combined APA + TPA matches.

**Actual Behavior**
Previously required auto-archiving completed standalone TPA matches with no completion definition.

**Logs / Screenshots / Notes**
- `docs/REQUIREMENTS.md` (`REQ-2.4.2`)

**Root Cause & Resolution**
- **Root cause:** Archival wording was mirrored from Match History (`§2.1`) without defining a completion condition for standalone TPA sessions.
- **Fix:** Updated `REQ-2.4.2` in `docs/REQUIREMENTS.md` to add an optional Race-to Target (empty = open-ended) and specify exact archival triggers for open-ended, target-based, and linked APA + TPA sessions.
- **Verification:** Audited `REQ-2.4.2` for internal consistency.

---

### BUG-025 — `REQUIREMENTS.md §2.1` Play-the-Ghost spec omits 6-Ball money ball, conflates `Snap` / `B&R`, and omits Table/Profile setup

- **Status:** Verified
- **Severity:** Medium
- **Area:** Requirements / Spec
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements Document Audit (`docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/REQUIREMENTS.md` (2026-12-23)

**Summary**
The Play-the-Ghost section omitted the `6`-ball money ball, conflated `Snap` with `Break & Run`, left `Run-Out %` calculation undefined for snaps, and omitted `Table Size` and `Saved Player Profile` from setup.

**Steps to Reproduce**
1. Review `docs/REQUIREMENTS.md §2.1` Play-the-Ghost Scoring against Match Setup and Analytics.

**Expected Behavior**
Include `(6/8/9/10)` money balls, distinct `Snap`, `Run-Out`, `B&R`, and `Break Scratch` outcomes, explicit `Run-Out %` formula, and Saved Player Profile + Table Size setup fields.

**Actual Behavior**
Previously listed only `(8/9/10)`, conflated `Snap / B&R`, and omitted Profile / Table Size setup.

**Logs / Screenshots / Notes**
- `docs/REQUIREMENTS.md` (`REQ-2.1.6`)

**Root Cause & Resolution**
- **Root cause:** Incomplete specification of Ghost setup fields and rack outcome stat formulas.
- **Fix:** Updated `REQ-2.1.6` in `docs/REQUIREMENTS.md` with all four money balls (`6/8/9/10`), Profile/Table Size setup, distinct `Snap` / `B&R` / `Break Scratch` definitions, and exact `Run-Out %` formula.
- **Verification:** Cross-checked against `REQ-2.1.1` and `REQ-2.4.3`.

---

### BUG-026 — `REQUIREMENTS.md §2.1, §2.4` History and Analytics specs conflict on auto-save and leave aggregations underspecified

- **Status:** Verified
- **Severity:** Medium
- **Area:** Requirements / Spec
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements Document Audit (`docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/REQUIREMENTS.md` (2026-12-23)

**Summary**
History and Analytics specs conflicted between automatic archival and 9-Ball SL step-up/Undo, and left default unfiltered player attribution, Analytics `Discipline` options, `Average Margin / Match Points`, `endedEarly` denominators, and bidirectional linked-TPA sync undefined.

**Steps to Reproduce**
1. Review `docs/REQUIREMENTS.md §2.1` Match History and `§2.4` Analytics Dashboard.

**Expected Behavior**
Consistent Completed (Pending Archive) lifecycle, primary-user default attribution, explicit Analytics `Discipline` values, completed-match `Win %` / `Average 20-0 Match Points` denominators, and bidirectional linked Match/TPA edit/delete sync.

**Actual Behavior**
Previously contradictory on auto-save and silent on aggregation denominators, default player side, and linked sync.

**Logs / Screenshots / Notes**
- `docs/REQUIREMENTS.md` (`REQ-2.1.7`, `REQ-2.4.2`, `REQ-2.4.3`)

**Root Cause & Resolution**
- **Root cause:** Feature-level prose omitted exact aggregation denominators, player-side disambiguation, and linked-entity lifecycle rules.
- **Fix:** Resolved archival lifecycle (`REQ-2.1.7`), bidirectional linked TPA edit/delete rules (`REQ-2.1.7`, `REQ-2.4.2`), and exact Analytics filters, attribution, and completed-match denominators (`REQ-2.4.3`).
- **Verification:** Cross-checked `REQ-2.1.4`, `REQ-2.1.7`, `REQ-2.4.2`, and `REQ-2.4.3`.

---

### BUG-027 — `REQUIREMENTS.md §2.2, §2.6, §3` Shot Clock, Settings, and process-death timer specs are ambiguous or incomplete

- **Status:** Verified
- **Severity:** Medium
- **Area:** Requirements / Spec
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements Document Audit (`docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/REQUIREMENTS.md` (2026-12-23)

**Summary**
Shot Clock, Settings, and timer persistence sections had conflicting `+25s / +30s` defaults, omitted `Default Table Size` and `Extension Duration` from `§2.6 Settings`, and left auto-reset state, timeout extension denial, match-timer reset, wake-lock scope, and process-death timer recovery undefined.

**Steps to Reproduce**
1. Cross-check `docs/REQUIREMENTS.md §2.2`, `§2.6`, and `§3`.

**Expected Behavior**
Single default (`+25s`, `5–180s`), complete Settings inventory, clear auto-reset/extension/elapsed-timer rules, and timestamp-based timer persistence across process death.

**Actual Behavior**
Previously ambiguous across all of these behaviors.

**Logs / Screenshots / Notes**
- `docs/REQUIREMENTS.md` (`REQ-2.2.1`, `REQ-2.2.2`, `REQ-2.6.3`, `REQ-3.1`)

**Root Cause & Resolution**
- **Root cause:** Cross-references between `§2.1`, `§2.2`, `§2.6`, and `§3` were not harmonized.
- **Fix:** Standardized `+25s` default (`5–180s`), added `Default Table Size` and `Extension Duration` to `REQ-2.6.3`, and specified elapsed-timer reset, paused-on-turn-auto-reset, timeout extension denial feedback, and timestamped process-death timer persistence across `REQ-2.2.1`, `REQ-2.2.2`, and `REQ-3.1`.
- **Verification:** Audited all Shot Clock & Settings references in `docs/REQUIREMENTS.md`.

---

### BUG-028 — `REQUIREMENTS.md §2.3` Drills, Break Log, and Geometry Lab specs omit normative formulas and edge-case rules

- **Status:** Verified
- **Severity:** Medium
- **Area:** Requirements / Spec
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements Document Audit (`docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/REQUIREMENTS.md` (2026-12-23)

**Summary**
`docs/REQUIREMENTS.md §2.3` left Geometry formulas, Wet Break scratch semantics, Break Log profile/export requirements, and Drill `High Run` / validation constraints unspecified.

**Steps to Reproduce**
1. Review `docs/REQUIREMENTS.md §2.3`.

**Expected Behavior**
Normative formulas for Corner-5, Plus-2, Mirror, and Cut-Angle (`1 - sin(θ)`), unambiguous Wet Break definition (`ballsMade > 0 && cueBallControl != SCRATCH`), Break Log profile + CSV/JSON export rules, and Drill `Target Attempts` / `High Run` invariants.

**Actual Behavior**
Previously omitted normative math and Break Log / Drill invariants.

**Logs / Screenshots / Notes**
- `docs/REQUIREMENTS.md` (`REQ-2.3.1`, `REQ-2.3.2`, `REQ-2.3.3`)

**Root Cause & Resolution**
- **Root cause:** High-level capability descriptions omitted normative mathematical definitions and input/validation contracts.
- **Fix:** Added explicit normative formulas and validation/export rules to `REQ-2.3.1`, `REQ-2.3.2`, and `REQ-2.3.3` in `docs/REQUIREMENTS.md`.
- **Verification:** Verified trigonometry (`0°=100%`, `30°=50%`, `90°=0%`) and break/drill invariants.

---

### BUG-029 — `REQUIREMENTS.md §2.6` Backup/Restore, Player Profiles, and Share Summary specs omit conflict and boundary rules

- **Status:** Verified
- **Severity:** Medium
- **Area:** Requirements / Spec
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements Document Audit (`docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/REQUIREMENTS.md` (2026-12-23)

**Summary**
`docs/REQUIREMENTS.md §2.6` omitted active-session handling during Backup/Restore, Merge-by-ID profile name/primary collisions, schema-error safety, Settings dismissal before Restore, Saved Player Profile validation bounds, and Lag Winner / Ghost Run-Out % in Share Summary.

**Steps to Reproduce**
1. Review `docs/REQUIREMENTS.md §2.6`.

**Expected Behavior**
Explicit contracts for Saved Player Profile invariants, Share Summary fields, and Backup/Restore Replace vs Merge-by-ID conflict resolution and schema safety.

**Actual Behavior**
Previously described happy-path flows without conflict or boundary contracts.

**Logs / Screenshots / Notes**
- `docs/REQUIREMENTS.md` (`REQ-2.6.1`, `REQ-2.6.2`, `REQ-2.6.3`)

**Root Cause & Resolution**
- **Root cause:** General capabilities section omitted conflict-resolution and boundary rules.
- **Fix:** Added profile uniqueness/length/single-primary/unlink rules (`REQ-2.6.1`), Lag Winner & Ghost metrics in Share Summary (`REQ-2.6.2`), and complete Backup/Restore active-session, merge-conflict, schema, and timestamped-filename rules (`REQ-2.6.3`).
- **Verification:** Cross-checked against `docs/TEST_PLAN.md §3.4–§3.5`.

---

### BUG-030 — `REQUIREMENTS.md §3` NFRs lack measurable usability/scalability criteria and contain stale JUnit / ambiguous static-analysis gates

- **Status:** Verified
- **Severity:** Medium
- **Area:** Requirements / Spec
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements Document Audit (`docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/REQUIREMENTS.md` (2026-12-23)

**Summary**
`docs/REQUIREMENTS.md §3` lacked measurable usability/accessibility/scalability/log-rotation bounds, cited stale `JUnit 5`, left `:android-app` Checkstyle/PMD/SpotBugs scope ambiguous, and did not document the `targetSdk 34` Play Store upgrade trigger.

**Steps to Reproduce**
1. Review `docs/REQUIREMENTS.md §3` and `§2.6` Help/About.

**Expected Behavior**
Quantified touch-target (`≥ 48dp`), WCAG AA contrast, TalkBack, scalability, and log-rotation (`1 MB × 3 files`) specs, accurate JUnit 6 / Robolectric JUnit 4 tooling, explicit per-module static-analysis gates, and Play Store `targetSdk` note.

**Actual Behavior**
Previously qualitative/incomplete and referenced `JUnit 5`.

**Logs / Screenshots / Notes**
- `docs/REQUIREMENTS.md` (`REQ-2.6.3`, `REQ-3.1`, `REQ-3.2`)

**Root Cause & Resolution**
- **Root cause:** Non-functional requirements were written qualitatively and not refreshed when JUnit 6 was adopted in `v0.1.5`.
- **Fix:** Updated `REQ-2.6.3`, `REQ-3.1`, and `REQ-3.2` in `docs/REQUIREMENTS.md` with measurable usability/accessibility/scalability/log bounds, human-readable spinner label requirement, accurate JUnit 6 & Robolectric JUnit 4 gates, per-module static analysis scope, and Play Store `targetSdk` upgrade policy.
- **Verification:** Cross-checked against `build.gradle`, `android-app/build.gradle`, `config/checkstyle/suppressions.xml`, and `docs/PLAY_STORE_RELEASE.md`.

---

### BUG-031 — `REQUIREMENTS.md` lacks stable Requirement IDs and embeds point-in-time implementation status

- **Status:** Verified
- **Severity:** Low
- **Area:** Requirements / Spec
- **Found In:** `v0.1.5` (`e2bd857`)
- **Device / OS:** Requirements Document Audit (`docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/REQUIREMENTS.md` (2026-12-23)

**Summary**
`docs/REQUIREMENTS.md` had no stable Requirement IDs (`REQ-*`) and embedded a point-in-time implementation status callout in the spec header.

**Steps to Reproduce**
1. Compare `docs/REQUIREMENTS.md` with `docs/TRACEABILITY_MATRIX.md`.

**Expected Behavior**
Stable `REQ-*` identifiers inside `docs/REQUIREMENTS.md` aligned 1:1 with `docs/TRACEABILITY_MATRIX.md`, with project progress tracked in `docs/TODO.md` / `docs/IMPLEMENTATION_PLAN.md`.

**Actual Behavior**
Previously had unnumbered prose bullets and an inline Phase 1–3 status callout.

**Logs / Screenshots / Notes**
- `docs/REQUIREMENTS.md` (`REQ-2.1.1` through `REQ-3.2`)
- `docs/TRACEABILITY_MATRIX.md`

**Root Cause & Resolution**
- **Root cause:** Requirements were authored before `TRACEABILITY_MATRIX.md` introduced `REQ-*` identifiers.
- **Fix:** Added `REQ-2.1.1` through `REQ-3.2` directly to `docs/REQUIREMENTS.md` matching `docs/TRACEABILITY_MATRIX.md` 1:1 and replaced the point-in-time status callout with a normative header.
- **Verification:** Verified every `REQ-*` ID matches `docs/TRACEABILITY_MATRIX.md`.

---

### BUG-032 — `DESIGN.md §1` omits `TpaSessionService` & `PlayerProfileService`, misassigns Wake Lock & UI structure, and omits timer persistence

- **Status:** Verified
- **Severity:** High
- **Area:** Design / Architecture
- **Found In:** `v0.1.5` (`d21b50c`)
- **Device / OS:** Design Review (`docs/DESIGN.md` vs `docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/DESIGN.md` (2026-12-23)

**Summary**
`docs/DESIGN.md §1.1–§1.3` omitted `TpaSessionService`, `PlayerProfileService`, `timer-state.json`, `DiagnosticLogManager`, and `BUGS.md`; misassigned `FLAG_KEEP_SCREEN_ON` to `TimerController` instead of `MainActivity`; inaccurately described `android-app/ui/` as `Fragments/Views + RecyclerView adapters`; and cited `JUnit 5`.

**Steps to Reproduce**
1. Compare `docs/DESIGN.md §1.1–§1.3` with `docs/REQUIREMENTS.md` (`REQ-2.4.2`, `REQ-2.6.1`, `REQ-3.1`, `REQ-3.2`).

**Expected Behavior**
Accurate architecture overview, Mermaid diagram, and repository layout covering all services, stores, wake-lock ownership, modular UI layout, `BUGS.md`, and JUnit 6.

**Actual Behavior**
Previously omitted services/stores and misassigned Wake Lock and UI architecture.

**Logs / Screenshots / Notes**
- `docs/DESIGN.md` (`§1.1`, `§1.2`, `§1.3`)

**Root Cause & Resolution**
- **Root cause:** Architecture overview and Mermaid diagram were not refreshed as services, UI controllers, and timer persistence requirements evolved.
- **Fix:** Updated `docs/DESIGN.md §1.1–§1.3` with `TpaSessionService`, `PlayerProfileService`, `DiagnosticLogManager`, `timer-state.json`, `MainActivity`-owned `FLAG_KEEP_SCREEN_ON`, accurate Mermaid edges, modular Android View controllers/dialogs, `BUGS.md`, and JUnit 6.
- **Verification:** Cross-checked against `docs/REQUIREMENTS.md` (`REQ-2.4.2`, `REQ-2.6.1`, `REQ-3.1`, `REQ-3.2`).

---

### BUG-033 — `DESIGN.md §2.1–§2.2` omits `ActiveMatchState` / `turnStartRackState`, Ghost `breakScratches`, lag-loser innings, 8-Ball loss turns, and 9-Ball step-up / break-vs-run TPA design

- **Status:** Verified
- **Severity:** High
- **Area:** Design / Architecture
- **Found In:** `v0.1.5` (`d21b50c`)
- **Device / OS:** Design Review (`docs/DESIGN.md` vs `docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/DESIGN.md` (2026-12-23)

**Summary**
`docs/DESIGN.md §2.1–§2.2` omitted `PlayerSlot` composition, `ActiveMatchState` (`turnStartRackState`, `breakTurnOfCurrentRack`), dedicated `ghostBreakScratches`, lag-loser bottom-of-inning rules, Combined 8-Ball shooter-loss turns, Combined 9-Ball break-vs-run split & 9-ball rack-win TPA capture, 9-Ball mid-rack partial racks & step-up rack increment & target overflow, `Completed (Pending Archive)` lock state, and the corrected `ApaRaceCharts.nineBallMatchPoints(loserSl, loserPts)` (`20-0..12-8`) contract.

**Steps to Reproduce**
1. Compare `docs/DESIGN.md §2.1–§2.2` against `docs/REQUIREMENTS.md` (`REQ-2.1.1`–`REQ-2.1.7`).

**Expected Behavior**
Complete domain model schemas, Match Lifecycle `stateDiagram-v2`, corrected `ApaRaceCharts` signature/range, and explicit APA 8-Ball / 9-Ball / Combined TPA / Play-the-Ghost invariants.

**Actual Behavior**
Previously omitted critical state fields, state transitions, and had wrong `nineBallMatchPoints` signature/range.

**Logs / Screenshots / Notes**
- `docs/DESIGN.md` (`§2.1`, `§2.2`)

**Root Cause & Resolution**
- **Root cause:** Initial domain design predated `ActiveMatchState` persistence, Ghost scratch separation, and scoring edge cases codified in `REQUIREMENTS.md`.
- **Fix:** Rewrote `docs/DESIGN.md §2.1–§2.2` with `stateDiagram-v2` lifecycle, `PlayerSlot`, `MatchRecord` (`ghostBreakScratches`), `ActiveMatchState` (`turnStartRackState`, `breakTurnOfCurrentRack`), corrected `nineBallMatchPoints(loserSkillLevel, loserBallPoints)` (`20-0..12-8`), and all APA/Ghost engine invariants.
- **Verification:** Cross-checked against `REQ-2.1.1` through `REQ-2.1.7`.

---

### BUG-034 — `DESIGN.md §2.5` omits `WON_RACK`, combined end+foul UI design, `AS-inst.pdf` error invariants, and standalone TPA `raceTarget` / `startingBreakerPlayer`

- **Status:** Verified
- **Severity:** High
- **Area:** Design / Architecture
- **Found In:** `v0.1.5` (`d21b50c`)
- **Device / OS:** Design Review (`docs/DESIGN.md` vs `docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/DESIGN.md` (2026-12-23)

**Summary**
`docs/DESIGN.md §2.5` omitted `TpaEndCategory.WON_RACK`, `TpaMatchRecord.raceTarget` & `startingBreakerPlayer`, exact `AS-inst.pdf` 5-error invariants, standalone TPA inning advancement on rack win, and orthogonal end-category + foul UI selection.

**Steps to Reproduce**
1. Compare `docs/DESIGN.md §2.5` against `docs/REQUIREMENTS.md` (`REQ-2.4.1`, `REQ-2.4.2`).

**Expected Behavior**
Explicit `TpaEndCategory` (including `WON_RACK`), `TpaMatchRecord` fields (`raceTarget`, `startingBreakerPlayer`), exact `AS-inst.pdf` error rules, inning advancement on rack win, and orthogonal end+foul UI input design.

**Actual Behavior**
Previously omitted these fields, enum values, and invariants.

**Logs / Screenshots / Notes**
- `docs/DESIGN.md` (`§2.5`, `§4.1`)

**Root Cause & Resolution**
- **Root cause:** Condensed prose summary in `§2.5` omitted critical enum values, record fields, and error-evaluation edge cases.
- **Fix:** Updated `docs/DESIGN.md §2.5` and `§4.1` with `TpaEndCategory.WON_RACK`, `raceTarget`, `startingBreakerPlayer`, exact `AS-inst.pdf` 5-error rules (ball-credit exclusion, single-ball kick-in, `NONE + P` vs `M/S + P` stacking, `S^p` exemption, `M^q`, `.000`), rack-win inning advancement, and `TpaTurnEntryCard` orthogonal end+foul design.
- **Verification:** Cross-checked against `REQ-2.4.1`, `REQ-2.4.2`, and `docs/AS-inst.pdf`.

---

### BUG-035 — `DESIGN.md §2.3 & §3` omit process-death timer persistence schema, elapsed match timer reset, and unambiguous `+25s` extension design

- **Status:** Verified
- **Severity:** High
- **Area:** Design / Architecture
- **Found In:** `v0.1.5` (`d21b50c`)
- **Device / OS:** Design Review (`docs/DESIGN.md` vs `docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/DESIGN.md` (2026-12-23)

**Summary**
`docs/DESIGN.md §2.3` and `§3` omitted `timer-state.json` / `ShotClockPersistedState` for process-death timer survival, omitted `resetMatchTimer()` and continuous elapsed ticking while paused, gave an ambiguous `25 or 30` extension default, scoped auto-reset only to Scorekeeper, and omitted extension-denial feedback.

**Steps to Reproduce**
1. Compare `docs/DESIGN.md §2.3` and `§3` against `docs/REQUIREMENTS.md` (`REQ-2.2.1`, `REQ-2.2.2`, `REQ-3.1`).

**Expected Behavior**
Complete `ShotClockPersistedState` schema in `timer-state.json`, single default `extensionSeconds = 25` (`5..180`), unified paused-on-turn-auto-reset, continuous elapsed ticking, `resetMatchTimer()` lifecycle, and extension-denial feedback.

**Actual Behavior**
Previously omitted timer persistence schema and elapsed/extension lifecycle details.

**Logs / Screenshots / Notes**
- `docs/DESIGN.md` (`§2.3`, `§3`, `§4.2`)

**Root Cause & Resolution**
- **Root cause:** Timer state was previously designed as memory-only inside `TimerController`.
- **Fix:** Added `ShotClockPersistedState` (`timer-state.json`) with UTC anchors, standardized `extensionSeconds = 25` (`5..180`), unified paused-on-turn-auto-reset across both tabs, specified `resetMatchTimer()` & continuous elapsed ticking, and specified extension-denial toast feedback in `docs/DESIGN.md §2.3 & §3`.
- **Verification:** Cross-checked against `REQ-2.2.1`, `REQ-2.2.2`, and `REQ-3.1`.

---

### BUG-036 — `DESIGN.md §2.4 & §2.5` omit `BreakLogEntry` schema, `DrillSession` invariants, and normative Geometry Lab formulas / interactive views

- **Status:** Verified
- **Severity:** High
- **Area:** Design / Architecture
- **Found In:** `v0.1.5` (`d21b50c`)
- **Device / OS:** Design Review (`docs/DESIGN.md` vs `docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/DESIGN.md` (2026-12-23)

**Summary**
`docs/DESIGN.md §2.4–§2.5` omitted the `BreakLogEntry` schema & `BreakLogService` profile/edit/export contract, `DrillSession.updatedAt` & `High Run` invariants, and normative `GeometryCalculatorService` formulas ($1 - \sin(\theta)$) & interactive Canvas views.

**Steps to Reproduce**
1. Compare `docs/DESIGN.md §2.4–§2.5` against `docs/REQUIREMENTS.md` (`REQ-2.3.1`, `REQ-2.3.2`, `REQ-2.3.3`).

**Expected Behavior**
Complete schemas, invariants, normative geometry equations, and interactive custom-view designs.

**Actual Behavior**
Previously omitted formal schemas, equations, and interactive view specs.

**Logs / Screenshots / Notes**
- `docs/DESIGN.md` (`§2.4`, `§2.5`, `§4.1`)

**Root Cause & Resolution**
- **Root cause:** Practice lab models and formulas were summarized briefly without formal schemas or equations.
- **Fix:** Added `BreakLogEntry` table (`wetBreak = ballsMade > 0 && cueBallControl != SCRATCH`, profile resolution, `updateMetadata`, CSV/JSON), `DrillSession.updatedAt` & `0 <= highRun <= successCount <= attemptCount` + trend, normative Geometry formulas (`Corner-5`, `Plus-2`, `Mirror`, `Cut-Angle` with $1 - \sin(\theta)$), and interactive `DiamondRailGuideView` + `CutAngleGuideView` in `docs/DESIGN.md §2.4, §2.5, §4.1`.
- **Verification:** Cross-checked against `REQ-2.3.1`, `REQ-2.3.2`, and `REQ-2.3.3`.

---

### BUG-037 — `DESIGN.md §2.5` omits Analytics `Discipline` filter, primary-user attribution, completed-match denominators, linked TPA sync, and required CSV columns

- **Status:** Verified
- **Severity:** High
- **Area:** Design / Architecture
- **Found In:** `v0.1.5` (`d21b50c`)
- **Device / OS:** Design Review (`docs/DESIGN.md` vs `docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/DESIGN.md` (2026-12-23)

**Summary**
`docs/DESIGN.md §2.5` omitted Analytics `Discipline` filtering, `primaryUser` default side attribution, completed-match-only denominators for `Win %` / `Average 20-0 Match Points`, bidirectional linked APA+TPA edit/delete sync, and required `StepUpMilestones` / `RacksSummary` CSV columns & Drill/Break JSON exports.

**Steps to Reproduce**
1. Compare `docs/DESIGN.md §2.5` against `docs/REQUIREMENTS.md` (`REQ-2.1.7`, `REQ-2.3.1`, `REQ-2.3.2`, `REQ-2.4.2`, `REQ-2.4.3`).

**Expected Behavior**
Complete service contracts for `PracticeAnalyticsService`, bidirectional linked TPA sync, and `StatsExporter` CSV/JSON schemas.

**Actual Behavior**
Previously omitted these service contracts and CSV column specifications.

**Logs / Screenshots / Notes**
- `docs/DESIGN.md` (`§2.5`)

**Root Cause & Resolution**
- **Root cause:** Analytics filters, denominators, linked-entity sync, and export column schemas were left unstated.
- **Fix:** Updated `docs/DESIGN.md §2.5` with `AnalyticsDisciplineFilter`, `primaryUser` default attribution, completed-only win/point denominators, Break Scratch %, bidirectional linked Match/TPA edit/delete sync, `StepUpMilestones` & `RacksSummary` CSV columns, and Drill/Break JSON exports.
- **Verification:** Cross-checked against `REQ-2.1.7`, `REQ-2.3.1`, `REQ-2.3.2`, `REQ-2.4.2`, and `REQ-2.4.3`.

---

### BUG-038 — `DESIGN.md §3` omits `JsonStore` parse/validation `.bak` recovery, Backup/Restore conflict rules, Profile invariants, and SAF lifecycle design

- **Status:** Verified
- **Severity:** High
- **Area:** Design / Architecture
- **Found In:** `v0.1.5` (`d21b50c`)
- **Device / OS:** Design Review (`docs/DESIGN.md` vs `docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/DESIGN.md` (2026-12-23)

**Summary**
`docs/DESIGN.md §3` omitted `JsonStore` non-syntax `.bak` recovery exceptions, Backup/Restore active-session & Merge-by-ID profile conflict rules, timestamped export naming, `PlayerProfile` uniqueness/unlink/P1!=P2 guards, and SAF `pendingExportPayload` survival across Activity recreation.

**Steps to Reproduce**
1. Compare `docs/DESIGN.md §3` and `§4` against `docs/REQUIREMENTS.md` (`REQ-2.6.1`, `REQ-2.6.3`, `REQ-3.1`).

**Expected Behavior**
Explicit persistence recovery, backup conflict-resolution, profile invariant, and SAF export lifecycle designs.

**Actual Behavior**
Previously omitted error-recovery, conflict-resolution, and SAF recreation designs.

**Logs / Screenshots / Notes**
- `docs/DESIGN.md` (`§2.2`, `§2.5`, `§3`, `§4.2`)

**Root Cause & Resolution**
- **Root cause:** Failure recovery, merge-conflict resolution, and Android Activity-recreation edge cases were omitted from the persistence/lifecycle design.
- **Fix:** Documented `JsonStore` `.bak` fallback exceptions, timestamped backup archives, pre-mutation validation, Replace vs Merge active-session & profile-collision rules, `PlayerProfileService` invariants, Settings dismissal before Restore, and app-scoped/`SavedInstanceState` SAF payload staging in `docs/DESIGN.md §3 & §4.2`.
- **Verification:** Cross-checked against `REQ-2.6.1`, `REQ-2.6.3`, and `REQ-3.1`.

---

### BUG-039 — `DESIGN.md §4` lacks modular UI decomposition for Checkstyle compliance, WCAG Dark contrast & touch rules, delete confirmations, and spinner/chip patterns

- **Status:** Verified
- **Severity:** Medium
- **Area:** Design / Architecture
- **Found In:** `v0.1.5` (`d21b50c`)
- **Device / OS:** Design Review (`docs/DESIGN.md` vs `docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/DESIGN.md` (2026-12-23)

**Summary**
`docs/DESIGN.md §4` lacked a modular UI class decomposition (`≤ 400` LOC / file), single `@color/accent` inheritance & Dark-Mode WCAG AA contrast tokens, `≥ 48dp` touch-target / TalkBack rules, reusable delete confirmation pattern, enum spinner `.label()` binding, `WRAP_CONTENT` Rules chips & expandable cards, and Diagnostic Log Copy + Share actions.

**Steps to Reproduce**
1. Compare `docs/DESIGN.md §4` against `docs/REQUIREMENTS.md` (`REQ-2.5.1`, `REQ-2.6.3`, `REQ-3.1`, `REQ-3.2`).

**Expected Behavior**
Modular UI breakdown (`§4.1`) and centralized theme/accessibility/UX patterns (`§4.2`).

**Actual Behavior**
Previously lacked class decomposition and concrete Android UX/accessibility patterns.

**Logs / Screenshots / Notes**
- `docs/DESIGN.md` (`§2`, `§4.1`, `§4.2`)

**Root Cause & Resolution**
- **Root cause:** Presentation layer design lacked structural decomposition and concrete Android UX/accessibility guidelines.
- **Fix:** Added `§4.1` (modular `≤ 400` LOC UI breakdown, `UiSupport.confirmDelete`, `WRAP_CONTENT` Rules chips + expandable cards, Diagnostic Log Copy + Share) and `§4.2` (single `@color/accent` inheritance, `@color/accent_pill_fg` dark contrast, `≥ 48dp` targets, TalkBack, `sp` scaling, enum `toString()` labels) in `docs/DESIGN.md`.
- **Verification:** Cross-checked against `REQ-2.5.1`, `REQ-2.6.3`, `REQ-3.1`, `REQ-3.2`, and `docs/CODING_STANDARDS.md`.

---

### BUG-040 — `DESIGN.md §5` cites stale `JUnit 5` and omits `:android-app` Checkstyle/PMD/SpotBugs wiring, `-Xlint` flags, and Play Store `targetSdk` policy

- **Status:** Verified
- **Severity:** Medium
- **Area:** Design / Architecture
- **Found In:** `v0.1.5` (`d21b50c`)
- **Device / OS:** Design Review (`docs/DESIGN.md` vs `docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/DESIGN.md` (2026-12-23)

**Summary**
`docs/DESIGN.md §5` cited stale `JUnit 5`, omitted `:android-app` Checkstyle/PMD/SpotBugs task wiring and `-Xlint:deprecation`/`-Xlint:unchecked` `JavaCompile` configuration, and omitted the Play Store `targetSdk` upgrade policy.

**Steps to Reproduce**
1. Compare `docs/DESIGN.md §5` against `docs/REQUIREMENTS.md` (`REQ-3.1`, `REQ-3.2`).

**Expected Behavior**
Accurate JUnit 6 + Robolectric JUnit 4 tooling, explicit Checkstyle/PMD/SpotBugs & `-Xlint` wiring across both modules, and Play Store `targetSdk` upgrade note.

**Actual Behavior**
Previously cited `JUnit 5` and omitted `:android-app` static-analysis / compiler-lint / `targetSdk` design details.

**Logs / Screenshots / Notes**
- `docs/DESIGN.md` (`§5`)

**Root Cause & Resolution**
- **Root cause:** Build/CI design section was not fully updated for JUnit 6 and AGP static-analysis registration.
- **Fix:** Updated `docs/DESIGN.md §5` with JUnit 6.1.3 (`:toolbox-core`), JUnit 4 + Robolectric SDK 34 (`:android-app`), explicit Checkstyle/PMD/SpotBugs & `-Xlint:deprecation`/`-Xlint:unchecked` wiring across both modules, and the `targetSdk 34` → Play Store annual API upgrade note.
- **Verification:** Cross-checked against `REQ-3.1` and `REQ-3.2`.

---

### BUG-041 — `DESIGN.md` header embeds stale implementation status and omits `REQ-*` cross-references

- **Status:** Verified
- **Severity:** Low
- **Area:** Design / Architecture
- **Found In:** `v0.1.5` (`d21b50c`)
- **Device / OS:** Design Review (`docs/DESIGN.md` vs `docs/REQUIREMENTS.md`)
- **Reported:** 2026-12-23
- **Fixed In:** `docs/DESIGN.md` (2026-12-23)

**Summary**
`docs/DESIGN.md` embedded a point-in-time Phase 1–3 implementation status callout and omitted `REQ-*` requirement cross-references across its sections.

**Steps to Reproduce**
1. Compare `docs/DESIGN.md` with `docs/REQUIREMENTS.md` and `docs/TRACEABILITY_MATRIX.md`.

**Expected Behavior**
Normative header pointing to `TODO.md` / `IMPLEMENTATION_PLAN.md` for progress and full `REQ-2.1.1` through `REQ-3.2` cross-references across `§1`–`§5`.

**Actual Behavior**
Previously embedded stale Phase 1–3 status and zero `REQ-*` tags.

**Logs / Screenshots / Notes**
- `docs/DESIGN.md` (`§1`–`§5`)

**Root Cause & Resolution**
- **Root cause:** `DESIGN.md` predated the `REQ-*` normalization in `docs/REQUIREMENTS.md`.
- **Fix:** Replaced the status callout with an authoritative design header and tagged all sections of `docs/DESIGN.md` with `REQ-2.1.1` through `REQ-3.2`.
- **Verification:** Verified all 21 `REQ-*` IDs are referenced in `docs/DESIGN.md`.

---

### BUG-042 — Mid-rack APA 9-Ball win with Combined TPA drops winning-turn balls and corrupts `turnStartRackState` on SL Step-Up

- **Status:** Verified
- **Severity:** Critical
- **Area:** Scorekeeper (9-Ball)
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
When an APA 9-Ball match with Combined Accu-Stats TPA enabled reaches a player's SL target mid-rack (on balls `1–8` before pocketing the `9`-ball), the match locked immediately as `completed == true` without recording that final winning turn into `tpaInnings`, dropping both the clinching turn's balls and any opponent Safety Error from the immediately preceding turn. Additionally, `MatchScoringService.setNineBallStatus` checked `|| next.completed()`, overwriting `turnStartRackState` and forcing `breakTurnOfCurrentRack = true` on a mid-rack win so **Step Up SL (+1) & Continue** lost turn balls and misreported break-turn status (`REQ-2.1.4`, `REQ-2.1.5`, `REQ-2.4.1`, `DESIGN.md §2.2`).

**Root Cause & Resolution**
- **Root cause:** `ScorekeeperNineBallControls.handleBallTap` only prompted for Combined TPA completion when `ballNum == 9`; `MatchScoringService.setNineBallStatus` treated `next.completed()` as a rack reset instead of checking `next.rackHistory().size() != active.rackHistory().size()`.
- **Fix:** Updated `MatchScoringService.setNineBallStatus` to compute `rackReset = next.rackHistory().size() != active.rackHistory().size()`; added `willCompleteMatchOnNineBallTap`, `completeNineBallMidRackWithTpa`, and `NineBallTpaHelper.flushPendingWinTurnIfNeeded` (flushed automatically on archive); updated `ScorekeeperNineBallControls` to prompt for the clinching mid-rack Combined TPA turn and cleanly unwind on SL Step-Up.
- **Verification:** `CodeReviewRegressionTest.midRackNineBallCombinedTpa_recordsWinningTurnAndPreservesStepUpState` + full `./ci.sh` (`60/60` tests).

---

### BUG-043 — Combined APA 9-Ball + TPA ball-9 tap in `OPPONENT` mode previews wrong balls, misattributes break, and accepts invalid `nineStatus`

- **Status:** Verified
- **Severity:** Critical
- **Area:** Scorekeeper (9-Ball)
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
In Combined APA 9-Ball + TPA mode, tapping ball `9` with `TapMode.OPPONENT` selected previewed `activePlayer`'s balls instead of the winning opponent's balls, let the non-breaker claim `breakBallsMade` on the opening break turn, and skipped logging balls `activePlayer` had already pocketed. In core, `NineBallTpaHelper.completeRackWithTpa` omitted validation that `win.nineStatus()` is `PLAYER_ONE` or `PLAYER_TWO` and `breakBallsMade >= 0`, and `promptNineBallTpaRackWin` defaulted break balls to `"0"` even when `RackTag.NINE_ON_SNAP` (`9OS`) was active (`REQ-2.1.5`, `DESIGN.md §2.2`).

**Root Cause & Resolution**
- **Root cause:** `previewCurrentNineBallTurnBalls()` only queried `activePlayer`, `NineBallTpaHelper.completeRackWithTpa` omitted `nineStatus` / `breakBallsMade` validation and `winner == breakerPlayer && winner == activePlayer` break-turn checks, and `promptNineBallTpaRackWin` hardcoded `"0"` for break balls.
- **Fix:** Validated `PLAYER_ONE`/`PLAYER_TWO` and `breakBallsMade >= 0` in `NineBallTpaHelper`, added `MatchScoringService.previewCurrentNineBallTurnBalls(int player)`, restricted break-ball credit to `breakTurnOfCurrentRack && winner == active.breakerPlayer() && winner == active.activePlayer()`, blocked opponent ball-9 taps while the active shooter still has unlogged turn balls in `ScorekeeperNineBallControls`, and prefilled `9OS` break balls accurately.
- **Verification:** `CodeReviewRegressionTest.nineBallTpaValidation_rejectsInvalidNineStatus_andSeparatesPlayerPreview` + full `./ci.sh`.

---

### BUG-044 — APA 9-Ball `20-0` match-point chart has three wrong loser thresholds for Skill Level 2

- **Status:** Verified
- **Severity:** High
- **Area:** Scorekeeper (9-Ball)
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`ApaRaceCharts.NINE_BALL_LOSER_THRESHOLDS[1]` (SL 2, target `19`) used `{4, 6, 8, 9, 11, 12, 14, 16}` instead of the official APA 9-Ball Score of Match thresholds `{4, 6, 8, 9, 11, 13, 15, 17}` (`15-5`: `11–12`, `14-6`: `13–14`, `13-7`: `15–16`, `12-8`: `17–18`), affecting both `nineBallMatchPoints(2, pts)` and `RulesTabView.showApaChartDialog` (`REQ-2.1.1`, `REQ-2.1.4`, `REQ-2.5.1`).

**Root Cause & Resolution**
- **Root cause:** Typo in SL 2 cutoffs 6–8 in `ApaRaceCharts.java`.
- **Fix:** Updated `NINE_BALL_LOSER_THRESHOLDS[1]` in `ApaRaceCharts.java` to `{4, 6, 8, 9, 11, 13, 15, 17}`.
- **Verification:** `CodeReviewRegressionTest.apaNineBallSl2Thresholds_andMatchScoringGuards_enforceSpecification` + `ApaRaceChartsAndScoringTest.apaCharts_officialEightBallAndNineBallTables_matchSpecification`.

---

### BUG-045 — Missing state guards in `MatchScoringService` and `ApaNineBallEngine`, plus Scorekeeper UI state leaks

- **Status:** Verified
- **Severity:** High
- **Area:** Scorekeeper (8-Ball)
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
Several domain state-machine guards and Scorekeeper UI state resets were missing (`REQ-2.1.1`, `REQ-2.1.2`, `REQ-2.1.4`, `REQ-2.1.6`, `REQ-2.1.7`, `REQ-3.1`): `adjustInnings`/`advanceTurn`/`recordDefense`/`useTimeout` lacked `lagPending`/completed/Ghost/`player` guards; `startApaMatch` accepted Ghost; `archiveActiveMatch` allowed archiving unfinished matches as completed with stale 9-Ball `matchPoints`; `promoteWinnerSkillLevel` lacked completion/winner checks; `ScorekeeperTabView` exposed `-1/+1 Inn` in Ghost/lag/completed states and leaked `nineBallUiState` across matches; `ScorekeeperCardsHelper` showed `* SHOOTING` during lag; `ScorekeeperNineBallControls` exposed raw enum names to TalkBack.

**Root Cause & Resolution**
- **Root cause:** Incomplete state validation in `MatchScoringService` / `ApaNineBallEngine` / `MatchRecord` and missing UI state resets / TalkBack mapping.
- **Fix:** Added `MatchTurnHelper` and enforced APA-ready + `ValidationUtils.requirePlayerNumber` guards across `MatchScoringService`, discipline checks in `ApaEightBallEngine`/`ApaNineBallEngine`, `!lagPending && completed && winnerPlayer == winner` in `promoteWinnerSkillLevel`, `effectiveEarly = endedEarly || !active.completed()` and zeroed early `matchPoints` in `MatchRecord.withArchiveStatus`, prevented `8OB` + `B&R` double-counting, hid Ghost `-1/+1 Inn`, disabled innings buttons during lag/completed, hid `* SHOOTING` while `lagPending`, reset `nineBallUiState` on match switch, and mapped TalkBack ball statuses to readable labels.
- **Verification:** `CodeReviewRegressionTest.apaNineBallSl2Thresholds_andMatchScoringGuards_enforceSpecification` + `CodeReviewUiRegressionTest.touchTargetsScrollableShareDeadBallAlphaAndGhostInningsHide`.

---

### BUG-046 — `TpaCalculatorEngine` misclassifies non-break scratches and unscoped `n`/`x`; UI blocks dry breaks and mislogs `Scratch on 8OB`

- **Status:** Verified
- **Severity:** High
- **Area:** TPA & Analytics
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
Four Accu-Stats TPA accuracy bugs violated `REQ-2.1.2`, `REQ-2.1.3`, `REQ-2.4.1`, `REQ-2.4.2`, and `docs/AS-inst.pdf`: non-break `NONE + POCKET_FOUL` turns were charged as Break Errors instead of Position `5a`; unscoped `n`/`x` flags altered `5b` on unrelated end categories; both TPA UIs coerced `NONE + No Foul` into `POCKET_FOUL` (blocking dry breaks); and `ScorekeeperCombinedTpaCard` logged `"Scratch on 8OB"` as `MISS + POCKET_FOUL` without confirmation.

**Root Cause & Resolution**
- **Root cause:** Missing opening-turn-of-rack check for break errors, unscoped modifier evaluation and forwarding, unconditional foul coercion on `NONE`, and uniform `MISS` mapping on `"Scratch on 8OB"`.
- **Fix:** Scoped `TpaCalculatorEngine.isBreakError(innings, index)` to opening rack turns (`index == 0 || prev.rackNumber() != rackNumber`) and shared `creditedBalls(innings, index)` across safety evaluation and `CsvSummaryColumnFormatter`; scoped `n` to `MISS` and `x` to `SAFETY` in `qualifiesForPositionFiveB` and UI builders (`TpaTurnEntryCard`, `ScorekeeperCombinedTpaCard`); added a dedicated `Dry Break (0 Err)` action (`NONE + NONE`); fixed `"Scratch on 8OB"` to `NONE + POCKET_FOUL` (`0` run balls) and added confirmation before recording `8-Ball Loss (Opp Wins)`.
- **Verification:** `CodeReviewRegressionTest.tpaEngineNonBreakScratchAndScopedModifiers_computeAccurateErrorsAndDualKickIn` + `CodeReviewUiRegressionTest.combinedEightBallDryBreakAndConfirmedScratchOn8ob`.

---

### BUG-047 — `TpaSessionService.saveAndArchive` marks unfinished target sessions completed, and `TpaMatchRecord` skips P2 name limits

- **Status:** Verified
- **Severity:** Medium
- **Area:** TPA & Analytics
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`TpaSessionService.saveAndArchive` ignored `active.raceTarget()` and `active.completed()`, `TpaSetupAndSaveDialogs.showSaveDialog` offered both `"Save Completed"` and `"Save Early"` regardless of target completion, and `TpaMatchRecord` skipped single-line `<= 80` char validation on `playerTwoName` (`REQ-2.4.2`, `DESIGN.md §2.5 & §3`).

**Root Cause & Resolution**
- **Root cause:** Missing target-based completion enforcement in `saveAndArchive` / `showSaveDialog` and missing `ValidationUtils.requireSingleLine` call on `playerTwoName`.
- **Fix:** Enforced `finalCompleted = active.completed()` / `finalEarly = !finalCompleted` when `raceTarget != null` in `TpaSessionService.saveAndArchive`; updated `TpaSetupAndSaveDialogs.showSaveDialog` to hide `"Save Completed"` before reaching target and `"Save Early"` once complete; validated `playerTwoName` via `ValidationUtils.requireSingleLine(..., 80, "playerTwoName")` in `TpaMatchRecord`.
- **Verification:** `CodeReviewRegressionTest.tpaTargetArchiveValidation_andSummaryFiveErrorsAndZeroBallRacks`.

---

### BUG-048 — Analytics matches `"The Ghost"` and breaks dual-match tie-breaking; History exports ignore filters and omit spinner refresh & progression

- **Status:** Verified
- **Severity:** Medium
- **Area:** TPA & Analytics
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`PracticeAnalyticsService` matched `playerQuery` against `"The Ghost"` in `PLAY_THE_GHOST` matches and broke dual-match ties in favor of P1 instead of exact match or `primaryUser`; `MatchHistoryDialog` and `TpaHistoryDialog` exported unfiltered lists, filter spinners required manual Refresh clicks, Match History `Avg Innings` was diluted by Ghost matches (`0` innings) and omitted Win %, and TPA History omitted chronological TPA progression (`REQ-2.1.7`, `REQ-2.4.2`, `REQ-2.4.3`).

**Root Cause & Resolution**
- **Root cause:** Unfiltered Ghost P2 matching, naive dual-match tie-breaking, hardcoded `null` filter on history exports, missing spinner listeners, and incomplete summary banners.
- **Fix:** Excluded `playerTwo` on `PLAY_THE_GHOST` in `PracticeAnalyticsService`, added `EqualizerMetricsHelper.resolveQueriedSide` tie-breaking (exact case-insensitive match -> `primaryUser` -> P1), added `DateFilterBar.bindSpinnerRefresh` across Match History / TPA History / Analytics filter spinners, exported filtered rows in Match & TPA History, excluded Ghost from Match History `Avg Innings` while adding P1 Win %, and added a chronological TPA progression line to `TpaHistoryDialog`.
- **Verification:** `CodeReviewRegressionTest.analyticsIgnoresGhostName_andTieBreaksDualMatchQueries` + full `./ci.sh`.

---

### BUG-049 — Summary and export gaps: missing 5-error totals, `8OB`/`9OS`, 0-ball final TPA racks, partial 9-Ball CSV racks, and dual kick-in notation

- **Status:** Verified
- **Severity:** Medium
- **Area:** Core / Persistence
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`MatchSummaryFormatter` omitted 5-error totals (`M/B/K/S/P`), `8OB`/`9OS`, TPA race target/status, and 0-ball final TPA racks; `StatsExporter.exportMatchesCsv` omitted deciding/active partial 9-Ball racks; and `TpaInningEntry.formatNotation()` dropped mid-run `KI` whenever `kickInFirstBall` was also set (`REQ-2.1.4`, `REQ-2.1.7`, `REQ-2.4.1`, `REQ-2.6.2`).

**Root Cause & Resolution**
- **Root cause:** Omitted summary fields, zero-ball heuristic in rack column builder, rack-history-only CSV formatting, and mutually exclusive `if / else if` for kick-in markers.
- **Fix:** Updated `MatchSummaryFormatter` with `[M: B: K: S: P:]`, `8OB`/`9OS`, TPA status & race target, and entry-based final TPA rack detection; extracted `CsvSummaryColumnFormatter` to include deciding/partial 9-Ball racks in `StatsExporter.exportMatchesCsv`; changed `kickInMidRun` to an independent `if` in `TpaInningEntry.formatNotation()`.
- **Verification:** `CodeReviewRegressionTest.tpaTargetArchiveValidation_andSummaryFiveErrorsAndZeroBallRacks` + `CodeReviewRegressionTest.tpaEngineNonBreakScratchAndScopedModifiers_computeAccurateErrorsAndDualKickIn`.

---

### BUG-050 — `BackupRestoreService` orphans `profileId`s, drops settings on fresh merge, crashes on duplicate IDs, and can wipe or mutate built-in drills

- **Status:** Verified
- **Severity:** High
- **Area:** Settings / Backup
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
Backup deduplication orphaned `profileId` references across histories and active sessions; fresh-install `MERGE_BY_ID` dropped incoming `AppSettings`; duplicate profile IDs in `applyReplace` crashed `PlayerProfileService.nameMap()`; and restoring empty or modified drills wiped or mutated the 6 immutable built-in drills (`REQ-2.3.1`, `REQ-2.6.1`, `REQ-2.6.3`, `DESIGN.md §2.4 & §3`).

**Root Cause & Resolution**
- **Root cause:** Missing ID-remap pass during player normalization, `now`-stamped default settings in `applyMerge`, missing per-ID deduplication in `applyReplace` / `nameMap()`, and missing built-in drill protection on restore.
- **Fix:** Added `LocalRepository.loadSavedSettingsOrNull()` so fresh-install `MERGE_BY_ID` adopts incoming `AppSettings`; extracted `BackupRestoreHelper` to deduplicate by `id`, normalize players with transitive `idRemap`, remap `profileId`s across `matchHistory`, `tpaHistory`, `breakLogs`, and preserved active sessions (+ undo stacks), and protect all 6 canonical `SeedData.builtInDrills(...)` from deletion or mutation; added a `(a, b) -> b` merge function in `PlayerProfileService.nameMap()`.
- **Verification:** `StorageClockDrillsRegressionTest.backupRestore_remapsProfilesPreservesFreshSettingsAndProtectsBuiltIns`.

---

### BUG-051 — `JsonStore` and `BackupRestoreService` skip `schemaVersion` minimum checks and deserialize before rejecting future schemas

- **Status:** Verified
- **Severity:** High
- **Area:** Core / Persistence
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`JsonStore` and `BackupRestoreService` deserialized entire payloads before checking `schemaVersion` and accepted `<= 0` or missing `schemaVersion`, skipping `.bak` recovery on `{}`/`schemaVersion: 0` and masking `SchemaVersionException` on future schemas with incompatible fields (`REQ-2.6.3`, `REQ-3.1`, `DESIGN.md §3`).

**Root Cause & Resolution**
- **Root cause:** Missing pre-deserialization `JsonParser` `schemaVersion` inspection and missing `schemaVersion >= 1` guard in `JsonStore`, `SchemaEnvelope`, and `BackupRestoreService`.
- **Fix:** Added `JsonStore.parseAndValidateSchemaHeader(String, int)` using `JsonParser` before `gson.fromJson()`, requiring an exact integer `schemaVersion >= 1`, throwing `SchemaVersionException` immediately for future schemas without `.bak` fallback, and triggering `.bak` recovery on corrupt/missing/`<= 0` versions; applied the same pre-check in `BackupRestoreService` and `SchemaEnvelope`.
- **Verification:** `StorageClockDrillsRegressionTest.schemaVersionValidation_recoversZeroFromBakAndRejectsFutureBeforeDeserialization`.

---

### BUG-052 — `MainActivity` SAF export omits truncate mode, leaks payload on cancel, and risks `TransactionTooLargeException`

- **Status:** Verified
- **Severity:** Medium
- **Area:** Core / Persistence
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
SAF exports opened files in default `"w"` mode (leaving trailing bytes when overwriting larger files), retained staged payloads when canceled (`uri == null`), and placed raw export strings in `onSaveInstanceState` risking `TransactionTooLargeException` (`REQ-2.1.7`, `REQ-2.6.3`, `REQ-3.1`).

**Root Cause & Resolution**
- **Root cause:** Default `openOutputStream(uri)` mode, missing clear on cancel, and staging raw strings in `Bundle` instead of a temp cache file.
- **Fix:** Extracted `MainActivitySafHelper` to open output streams with `"wt"` (with `"w"` fallback), clear staged payloads and cache files on cancel/completion, and stage pending export payloads in `context.getCacheDir()/pending-export.tmp` with only the cache filename saved in `Bundle`.
- **Verification:** Verified via `:android-app:testDebugUnitTest` (`MainActivityTest`, `CodeReviewUiRegressionTest`) and full `./ci.sh` static analysis + lint.

---

### BUG-053 — `SettingsDialog` remains open after "Clear All Local Data", allowing stale settings to overwrite reset defaults

- **Status:** Verified
- **Severity:** Medium
- **Area:** Settings / Backup
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
Confirming **Clear All Local Data** in `SettingsDialog.confirmClearAll` left the parent `SettingsDialog` open holding stale pre-clear widgets and settings, letting a subsequent **Save Settings** tap overwrite the freshly reset defaults (`REQ-2.6.3`).

**Root Cause & Resolution**
- **Root cause:** `confirmClearAll` did not dismiss `dialogRef[0]` upon successful `app.clearAllData()`.
- **Fix:** Passed `dismissParent` into `SettingsDialog.confirmClearAll` and dismissed `dialogRef[0]` immediately after `app.clearAllData()` succeeds.
- **Verification:** `CodeReviewUiRegressionTest.settingsClearAllDismissesDialog_andShotClockExpiredSetsHighContrastLabels`.

---

### BUG-054 — `DiagnosticLogManager.readAll()` ignores rotated log files and lacks size cap

- **Status:** Verified
- **Severity:** Low
- **Area:** Help / About
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`DiagnosticLogManager.readAll()` only read the active `billiardtoolbox.log` file, ignoring rotated `.2` and `.1` archives and imposing no size cap for dialog/share intent safety (`REQ-2.6.3`, `DESIGN.md §3`).

**Root Cause & Resolution**
- **Root cause:** `readAll()` read only `logFile` without combining `.2` -> `.1` -> active chronologically or capping returned tail chars.
- **Fix:** Updated `DiagnosticLogManager.readAll()` to read `.2`, `.1`, and active `logFile` in chronological order with a `128 KB` tail cap and truncation marker.
- **Verification:** `CodeReviewUiRegressionTest.diagnosticLogReadsRotatedFiles_andTimerReloadResetsCleanly`.

---

### BUG-055 — `TimerController` and `ShotClockStateMachine`: stale reload, clobbered paused shots, duplicate turn cues, and unreleased `ToneGenerator`

- **Status:** Verified
- **Severity:** High
- **Area:** Shot Clock
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`TimerController.reloadFromStorage()` left stale `shotDurationSeconds`, `lastCueLevel`, and active ticker callbacks after Replace restore or Clear All; `ShotClockStateMachine.updateConfig()` clobbered paused mid-shot timers and presets on unrelated Settings saves; `TimerController.onTurnAdvanced()` re-fired duplicate alert cues when `autoResetOnTurnChange` was off; and `ToneGenerator` was never released (`REQ-2.2.1`, `REQ-2.2.2`, `REQ-2.6.3`, `REQ-3.1`).

**Root Cause & Resolution**
- **Root cause:** Incorrect call ordering in `reloadFromStorage()`, unconditional duration overwrite in `updateConfig()`, hardcoded `NORMAL` cue reset in `onTurnAdvanced()`, and missing `ToneGenerator` cleanup.
- **Fix:** Guarded `ShotClockStateMachine.updateConfig()` to update duration only when `defaultShotSeconds` changed and the clock is idle at the full previous default, and added `resetToConfig(ShotClockConfig)`; updated `TimerController.reloadFromStorage()` to call `resetToConfig` -> reset `lastCueLevel` -> restore persisted state if non-null -> `syncTickerAndNotify()`; synced `lastCueLevel` from `snapshot().alertLevel()` in `onTurnAdvanced`/`updateConfig`; added `release()` and cleared broken `ToneGenerator` instances on `RuntimeException`.
- **Verification:** `StorageClockDrillsRegressionTest.clockConfigAndMirrorGeometry_preservePausedPresetAndGuardInvalidSpans` + `CodeReviewUiRegressionTest.diagnosticLogReadsRotatedFiles_andTimerReloadResetsCleanly`.

---

### BUG-056 — Geometry Lab: wrong natural-roll angle, unreadable Light stun line, unlabeled/desynced diamond diagram, and unguarded Mirror math

- **Status:** Verified
- **Severity:** High
- **Area:** Drills & Lab
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`CutAngleGuideView` plotted the `30°` natural-roll deflection at `90° - min(θ, 30°)` (bending backwards on steep cuts) and drew its Light Mode stun line at `1.23:1` contrast; `DiamondRailGuideView` omitted `0..8` & `Cue`/`Aim` labels and desynced manual Compute / top-rail taps from sliders; and `GeometryCalculatorService.calculateMirrorAimOffset` lacked `Double.isFinite` and negative-`spanDiamonds` guards (`REQ-2.3.3`).

**Root Cause & Resolution**
- **Root cause:** Inverted roll angle formula, low-contrast stun paint color, missing canvas labels and slider/diagram resync, and missing input clamping in `calculateMirrorAimOffset`.
- **Fix:** Fixed `CutAngleGuideView` natural-roll angle to `min(90°, cutDegrees + min(cutDegrees, 30°))` and switched `tangentPaint` to high-contrast `@color/ball_1`; drew the rail border plus `0..8` & `Cue`/`Aim` labels on `DiamondRailGuideView`; synchronized `SeekBar`s on manual Compute and resynced the diagram on top-rail tap in `GeometryLabDialog`; guarded `calculateMirrorAimOffset` against non-finite values and negative spans.
- **Verification:** `StorageClockDrillsRegressionTest.clockConfigAndMirrorGeometry_preservePausedPresetAndGuardInvalidSpans` + `MainActivityDialogsTest.geometryLabAndSettings_showCorrectedHitFractionExtensionAndRestoreDismiss`.

---

### BUG-057 — Break Log invariant and standalone profile-link gaps, plus unsorted `DrillStatsService.summarize()` trend

- **Status:** Verified
- **Severity:** Medium
- **Area:** Drills & Lab
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`BreakLogEntry` did not enforce `wetBreak == (ballsMade > 0 && cueBallControl != SCRATCH)` or reject `instantMoneyBallWin` when `ballsMade == 0 || SCRATCH`; standalone `BreakLogFormDialog` left `playerProfileId` null while pre-filling `profiles.get(0).name()`; and `DrillStatsService.summarize()` assumed callers pre-sorted sessions newest-first (`REQ-2.3.1`, `REQ-2.3.2`, `REQ-2.6.1`).

**Root Cause & Resolution**
- **Root cause:** Missing record validation in `BreakLogEntry`, `resolveBreakerProfileId(null)` ignoring `profiles`, and missing internal descending sort in `DrillStatsService.summarize()`.
- **Fix:** Enforced both `wetBreak` and `instantMoneyBallWin` invariants in `BreakLogEntry`; updated `BreakLogFormDialog.resolveBreakerProfileId` to pre-link `profiles.get(0).id()` and sync the profile spinner when standalone; sorted sessions newest-first (`sessionDate` desc, `updatedAt` desc) inside `DrillStatsService.summarize()`.
- **Verification:** `StorageClockDrillsRegressionTest.breakInvariants_rejectImpossibleWetAndSnapCombinations` + `StorageClockDrillsRegressionTest.drillTrendSortingAndRulesAccentSearch_matchSpecification` + `CodeReviewUiRegressionTest.standaloneBreakFormLinksPrimaryProfile_andMatchSetupSwapPreservesCustomName`.

---

### BUG-058 — `MatchSetupProfileSync.swap()` race condition and manual-edit spinner desync overwrite custom names and re-link profiles

- **Status:** Verified
- **Severity:** High
- **Area:** Scorekeeper (8-Ball)
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
Manually editing a player name in `MatchSetupDialog`, `TpaSetupAndSaveDialogs`, or `BreakLogFormDialog` cleared `profileId` without resetting the profile `Spinner` to `(Custom Player)`, and `MatchSetupProfileSync.swap()` cleared `suppress[0]` via `View.post(...)` before Android's deferred `AdapterView` callback fired `onItemSelected`, overwriting custom names/SLs (`REQ-2.1.1`, `REQ-2.6.1`).

**Root Cause & Resolution**
- **Root cause:** Unsynchronized spinner selection on manual edit and `View.post` race against `AdapterView` deferred selection callbacks.
- **Fix:** Replaced `View.post` suppression with per-spinner expected-position consumption (`ignoreNextPos`) in `MatchSetupProfileSync`, `TpaSetupAndSaveDialogs`, and `BreakLogFormDialog`, and reset the profile `Spinner` to index `0` (`(Custom Player)`) cleanly on manual name edits.
- **Verification:** `CodeReviewUiRegressionTest.standaloneBreakFormLinksPrimaryProfile_andMatchSetupSwapPreservesCustomName`.

---

### BUG-059 — WCAG AA contrast and Light Mode status-bar visibility failures in Shot Clock and active cards

- **Status:** Verified
- **Severity:** High
- **Area:** Shot Clock
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`ShotClockTabView` alert states rendered secondary labels at `1.71:1` Light / `2.68:1` Dark contrast; Light Mode `statusBarColor` (`#FFFFFF`) lacked `windowLightStatusBar=true` (invisible white icons); and Light Mode `@color/text_muted` (`#64748B`) over `@color/accent_pill_bg` (`#E0ECF7`) fell below WCAG AA (`3.97:1`) (`REQ-3.1`).

**Root Cause & Resolution**
- **Root cause:** Missing secondary label color updates in `applyAlertColors`, missing `windowLightStatusBar` in Light/Night themes, and slightly too light `text_muted` in Light Mode.
- **Fix:** Updated `ShotClockTabView.applyAlertColors` to tint `statusLine`, `elapsedView`, and `extView` to `fgColor` in all alert states (`> 6:1` contrast); darkened Light Mode `text_muted` to `#475569` (`6.24:1` on active cards); added `android:windowLightStatusBar=true` in `res/values/themes.xml` and `false` in `res/values-night/themes.xml`.
- **Verification:** `CodeReviewUiRegressionTest.settingsClearAllDismissesDialog_andShotClockExpiredSetsHighContrastLabels`.

---

### BUG-060 — Touch targets below `48dp`, negated dead-ball dimming, flattened nav/monochrome icons, and unwrapped Landscape dialogs

- **Status:** Verified
- **Severity:** High
- **Area:** Scorekeeper (9-Ball)
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`UiSupport.makeSmallButton` used `40dp` (`< 48dp`), `BilliardBallDrawable.draw` called `setAlpha()` before `setColor()` (negating dead-ball dimming), multi-path `ic_ball_8` and `ic_launcher_foreground` flattened under tint/monochrome masks, and `showShareSummaryDialog`, `DrillDialogs`, and `PlayerProfilesDialog` lacked `ScrollView` wrappers (`REQ-2.1.7`, `REQ-2.6.2`, `REQ-3.1`).

**Root Cause & Resolution**
- **Root cause:** `40dp` compact button height, `Paint.setColor` overwriting alpha, non-cutout multi-path drawables under tint/monochrome masks, and missing `ScrollView` wrappers.
- **Fix:** Raised `UiSupport.COMPACT_BUTTON_DP` to `48`; applied `alpha` after every `setColor()` call in `BilliardBallDrawable`; added `evenOdd` cutout `ic_tab_score.xml` (wired into `bottom_nav_menu.xml`) and `ic_launcher_monochrome.xml` (wired into `mipmap-anydpi/ic_launcher*.xml`); wrapped `showShareSummaryDialog`, `DrillDialogs.showDrillTemplateDialog`, and `PlayerProfilesDialog.showEditDialog` in `ScrollView`.
- **Verification:** `CodeReviewUiRegressionTest.touchTargetsScrollableShareDeadBallAlphaAndGhostInningsHide` + Android Lint (`0` errors/warnings).

---

### BUG-061 — `RulesCatalog` search is accent-sensitive

- **Status:** Verified
- **Severity:** Low
- **Area:** Rules & Charts
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`RulesCatalog.search()` performed raw lowercase matching without stripping diacritics, so searching `"masse"` missed `rule:tpa-notation` (`REQ-2.5.1`).

**Root Cause & Resolution**
- **Root cause:** Missing Unicode NFD accent folding in `RulesCatalog` and missing ASCII `"masse"` keyword in `SeedData`.
- **Fix:** Added Unicode `Normalizer.Form.NFD` diacritic stripping in `RulesCatalog.search()` and added `"masse"` to `rule:tpa-notation` keywords in `SeedData`.
- **Verification:** `StorageClockDrillsRegressionTest.drillTrendSortingAndRulesAccentSearch_matchSpecification`.

---

### BUG-062 — Release signing ignores `ANDROID_KEY_PASSWORD`, release CI omits header check and allows debug fallback, and `-Werror` not enabled

- **Status:** Verified
- **Severity:** High
- **Area:** Build / CI
- **Found In:** `v0.1.5+` (`43aec6f`)
- **Device / OS:** Comprehensive Code Review
- **Reported:** 2026-12-25
- **Fixed In:** `v0.1.5+` (2026-12-25)

**Summary**
`android-app/build.gradle` ignored `ANDROID_KEY_PASSWORD`, `.github/workflows/release.yml` omitted the MIT copyright header check and allowed `packageApk` to fall back to `assembleDebug` if signing env vars were missing, and root `build.gradle` lacked `-Werror` (`REQ-3.2`, `DESIGN.md §5`).

**Root Cause & Resolution**
- **Root cause:** Wrong env var on `keyPassword`, omitted header/signing guard in `release.yml`, and omitted `-Werror` flag in `build.gradle`.
- **Fix:** Updated `android-app/build.gradle` to read `ANDROID_KEY_PASSWORD` (falling back to `ANDROID_KEYSTORE_PASSWORD` only when unset) and fail fast when `-PrequireReleaseSigning=true` is passed without signing credentials; added the MIT non-Java header check and `-PrequireReleaseSigning=true` to `.github/workflows/release.yml`; added `-Werror` to root `build.gradle`.
- **Verification:** Full `./ci.sh` compilation under `-Werror` across `:toolbox-core` and `:android-app` (`debug`, `release`, `test`) and signed `dist/billiardtoolbox-android.apk` packaging.

---

## Issue Entry Template

Copy and paste the block below under **Open Issues** and add a matching row to the **Summary** table:

```markdown
### BUG-XXX — <Short descriptive title>

- **Status:** Open
- **Severity:** High
- **Area:** Scorekeeper (8-Ball)
- **Found In:** `v0.1.5+<build>`
- **Device / OS:** <Model / Android version, e.g., Pixel 8 / Android 15>
- **Reported:** YYYY-MM-DD
- **Fixed In:** *(pending)*

**Summary**
Brief description of the issue.

**Steps to Reproduce**
1. Open the app and navigate to ...
2. Tap ...
3. Observe ...

**Expected Behavior**
What should happen.

**Actual Behavior**
What actually happened.

**Logs / Screenshots / Notes**
Relevant excerpts from **Help / About -> Diagnostic Log** (`logs/billiardtoolbox.log`), orientation/theme state, or screenshots.

**Root Cause & Resolution**
- **Root cause:** *(TBD)*
- **Fix:** *(commit / PR / files changed)*
- **Verification:** *(unit/Robolectric test added + physical device check)*
```
