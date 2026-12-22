<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox (`Billiard ToolBox`)

Android-only **Billiard ToolBox** companion application (`com.gavel.billiardtoolbox`) written in Java 17 with Android Views and offline-first local storage.

## Planned Core Features (v1)

- **Match Scorekeeper:** Rack-by-rack and innings scoring for **8-Ball**, **9-Ball**, **10-Ball**, and **Straight Pool (14.1)** with undo, race targets, and local match history.
- **Shot Clock & Match Timer:** Configurable countdown shot clock, low-time audio/haptic warnings, per-rack extensions, and elapsed match timing.
- **Practice Drills & Session Stats:** Structured drill library + custom drills, attempt/high-run logging, trend statistics, and CSV/JSON export.
- **Rules & Foul Quick Reference:** Offline searchable rule and foul handbook across pool disciplines.

## Download & Install *(Planned)*

Once v1 releases are published, pre-built signed APKs will be available on [**GitHub Releases (`latest`)**](https://github.com/johngavel/BilliardToolBox/releases/latest) (all [**Releases**](https://github.com/johngavel/BilliardToolBox/releases)):

| Platform | Asset | Install / Run |
| :--- | :--- | :--- |
| **Android (8.0+ / API 26+)** | `billiardtoolbox-android.apk` | Open the `.apk` on your device (allow *Install unknown apps*), or run `adb install -r billiardtoolbox-android.apk`. |

*(Official **Google Play Store** publication is planned after v1.0.0 stabilization — see `docs/PLAY_STORE_RELEASE.md` and `docs/IMPLEMENTATION_PLAN.md`.)*

### Building From Source *(Planned)*
Run the full local check and APK packaging suite on Linux:
```bash
./ci.sh
```
Outputs will be written to `dist/billiardtoolbox-android.apk`.

## Project Structure

- `docs/` — Requirements, architecture/design, coding standards, and release documentation
  - `docs/REQUIREMENTS.md` — Functional and non-functional requirements
  - `docs/DESIGN.md` — Module architecture, domain model, local storage, and Android UI design
  - `docs/CODING_STANDARDS.md` — Java, Android, formatting, testing, and security standards
  - `docs/IMPLEMENTATION_PLAN.md` — Phased plan covering tooling, CI/CD, coding, testing, and release
  - `docs/TEST_PLAN.md` — Manual end-to-end device acceptance checklist
  - `docs/PLAY_STORE_RELEASE.md` — Guide for publishing `android-app` to the Google Play Store
  - `docs/PRIVACY_POLICY.md` — Offline-first app privacy policy
  - `docs/CHEATSHEET.md` — Build, test, signing, Git, and GitHub Release command reference
  - `docs/TODO.md` — Local task list, planned changes, and backlog
- `toolbox-core/` — Pure-Java library (domain models, scoring/timer/drill/rules logic, atomic local JSON persistence) *(planned Phase 2)*
- `android-app/` — Android application (`com.gavel.billiardtoolbox`, Java 17 + Android Views / API 26–34) *(planned Phases 1 & 3)*

## License
Licensed under the [MIT License](LICENSE).
