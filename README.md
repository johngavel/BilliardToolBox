<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox (`Billiard ToolBox`)

[![CI](https://github.com/johngavel/BilliardToolBox/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/johngavel/BilliardToolBox/actions/workflows/ci.yml)
[![Release](https://github.com/johngavel/BilliardToolBox/actions/workflows/release.yml/badge.svg)](https://github.com/johngavel/BilliardToolBox/actions/workflows/release.yml)
[![Coverage](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/johngavel/BilliardToolBox/badges/coverage.json)](https://github.com/johngavel/BilliardToolBox/actions/workflows/ci.yml)
[![Latest Release](https://img.shields.io/github/v/release/johngavel/BilliardToolBox?include_prereleases&color=4682B4)](https://github.com/johngavel/BilliardToolBox/releases)
[![Downloads](https://img.shields.io/github/downloads/johngavel/BilliardToolBox/total?color=4682B4)](https://github.com/johngavel/BilliardToolBox/releases)
[![Last Commit](https://img.shields.io/github/last-commit/johngavel/BilliardToolBox?color=4682B4)](https://github.com/johngavel/BilliardToolBox/commits/main)
[![Issues](https://img.shields.io/github/issues/johngavel/BilliardToolBox?color=4682B4)](https://github.com/johngavel/BilliardToolBox/issues)
[![License: MIT](https://img.shields.io/github/license/johngavel/BilliardToolBox?color=4682B4)](LICENSE)

[![Android API 26+](https://img.shields.io/badge/Android-API%2026%2B-3DDC84?logo=android&logoColor=white)](android-app/build.gradle)
[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](build.gradle)
[![Gradle 9.6.0](https://img.shields.io/badge/Gradle-9.6.0-02303A?logo=gradle&logoColor=white)](gradle/wrapper/gradle-wrapper.properties)
[![Code Quality](https://img.shields.io/badge/Quality-Spotless%20%7C%20Checkstyle%20%7C%20PMD%20%7C%20SpotBugs-4682B4)](ci.sh)
[![Tests](https://img.shields.io/badge/Tests-JUnit%206%20%7C%20Robolectric-4682B4)](docs/TRACEABILITY_MATRIX.md)
[![100% Offline](https://img.shields.io/badge/Storage-100%25%20Local%20Offline-4682B4)](docs/PRIVACY_POLICY.md)

Android-only **Billiard ToolBox** companion application (`com.gavel.billiardtoolbox`) written in Java 21 with Android Views, **APA-based 8-Ball and 9-Ball** rules/scoring, and 100% local offline storage.

## Core Features (v1)

- **APA-Based Match Scorekeeper & Play the Ghost:** Skill-level race and ball-point scoring (`SL 2–7` in 8-Ball; `SL 1–9` / `14–75` points in 9-Ball with winner SL step-up checkpoints), **Lag for First Break** (closest to rail wins first turn/break) + Winner Breaks, solo **Play-the-Ghost** (`6/8/9/10`-Ball), innings, defensive shots, dead balls, timeouts, Break & Run / 8OB / 9OS, undo, and full practice match history.
- **Shot Clock & Timeout / Match Timer:** Configurable shot countdown (`20s` / `30s` / `45s` / `60s`), `60s` coaching timeout timer, low-time audio/haptic warnings, and elapsed match timing.
- **Accu-Stats TPA & Practice Analytics (`docs/AS-inst.pdf`):** Standalone TPA calculator/tracker + optional integrated 8-Ball/9-Ball TPA mode (`Balls Pocketed / (Balls Pocketed + Errors)`), automated 5-error engine, lifetime **Career TPA & Equalizer Trends Dashboard**, and full TPA history.
- **Practice Drills, Break Log & Geometry Lab:** Built-in & custom 8/9-Ball drills, **Break Performance Log**, **Diamond System & Cut-Angle / Bank Calculator**, session stats, and CSV/JSON export.
- **APA-Based Rules Reference & Full Backup:** Offline searchable APA rules, fouls, TPA notation guide, custom session dates across all history tools, and **Full Local Backup & Restore** (`.json` via SAF).

## Download & Install

Pre-built signed test release APKs (`v0.1.0`–`v0.1.9`) are available on [**GitHub Releases**](https://github.com/johngavel/BilliardToolBox/releases) (**`v1.0.0`** follows Phase 4 physical device acceptance testing):

| Platform | Asset | Install / Run |
| :--- | :--- | :--- |
| **Android (8.0+ / API 26+)** | `billiardtoolbox-android.apk` | Open the `.apk` on your device (allow *Install unknown apps*), or run `adb install -r billiardtoolbox-android.apk`. |

*(Official **Google Play Store** publication is planned after v1.0.0 stabilization — see `docs/PLAY_STORE_RELEASE.md` and `docs/IMPLEMENTATION_PLAN.md`.)*

### Building From Source
Run the full local check and APK packaging suite on Linux:
```bash
./ci.sh
```
Outputs are written to `dist/billiardtoolbox-android.apk`.

## Project Structure

- `docs/` — Requirements, architecture/design, coding standards, and release documentation
  - `docs/AS-inst.pdf` — Accu-Stats Scoresheet Instructions & TPA computation reference
  - `docs/REQUIREMENTS.md` — Functional and non-functional requirements
  - `docs/DESIGN.md` — Module architecture, APA scoring domain model, local storage, and Android UI design
  - `docs/TRACEABILITY_MATRIX.md` — End-to-end Requirements → Design → Code → Test traceability matrix
  - `docs/CODING_STANDARDS.md` — Java, Android, formatting, testing, and security standards
  - `docs/IMPLEMENTATION_PLAN.md` — Phased plan covering tooling, CI/CD, coding, testing, and release
  - `docs/TEST_PLAN.md` — Manual end-to-end device acceptance checklist
  - `docs/PLAY_STORE_RELEASE.md` — Guide for publishing `android-app` to the Google Play Store
  - `docs/PRIVACY_POLICY.md` — Local-only app privacy policy
  - `docs/CHEATSHEET.md` — Build, test, signing, Git, and GitHub Release command reference
  - `docs/TODO.md` — Local task list, planned changes, and backlog
- `toolbox-core/` — Pure-Java library (APA 8-Ball/9-Ball scoring engine, timers, drill stats, rules catalog, atomic local JSON persistence)
- `android-app/` — Android application (`com.gavel.billiardtoolbox`, Java 21 + Android Views / API 26–36)

## License
Licensed under the [MIT License](LICENSE). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for bundled third-party open-source runtime attributions.
