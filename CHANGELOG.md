<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# Changelog

All notable changes to **Billiard ToolBox** (`com.gavel.billiardtoolbox`) are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project uses version + build stamping (`<appVersion>+<buildNumber>`).

---

## [Unreleased]
- **Phase 1 — Gradle Skeleton & CI/CD:** Gradle 9.6.0 wrapper, Spotless (MIT headers + Google Java Format), Checkstyle, PMD, SpotBugs, ArchUnit boundary verification, Android Lint, `codespell`, `./ci.sh`, `./update-deps.sh`, and GitHub Actions CI/Release workflows.
- **Phase 2 — Pure-Java `:toolbox-core`:** APA 8-Ball & 9-Ball engines (including 20-0 splits, Winner Breaks, SL step-up milestones, and 10-point rack audit), Play-the-Ghost mode, Accu-Stats TPA calculator/service (verified against `docs/AS-inst.pdf`), Practice Analytics dashboard, Geometry/Diamond Lab math, Break Log, Drills & CSV/JSON export, offline Rules catalog, Player Profiles, atomic JSON storage, and Full Backup/Restore.
- **Phase 3 — Android Views `:android-app`:** 5-tab Material 3 DayNight UI (`#4682B4` SteelBlue accent), 8-Ball + 9-Ball adaptive icon & vector ball drawables, interactive 1–9 rack grid, Shot Clock + 60s timeout alerts/haptics, TPA & Equalizer analytics UI, Drills/Break/Geometry Canvas lab, offline Rules lookup, SAF export/backup/restore dialogs, and Robolectric SDK 34 UI/storage tests.
