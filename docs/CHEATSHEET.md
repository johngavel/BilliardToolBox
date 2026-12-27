<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Project & GitHub Cheat Sheet

Quick reference for building, testing, signing, and releasing **Billiard ToolBox**.

---

## 1. Repository & Key Locations
- **GitHub Repo:** `https://github.com/johngavel/BilliardToolBox` (`git@github.com:johngavel/BilliardToolBox.git`)
- **App Name / Android ID:** `Billiard ToolBox` (`com.gavel.billiardtoolbox`)
- **Local Repo:** `/home/user/Android/BilliardToolBox`
- **Android Data Dir:** `Context.getFilesDir()/billiardtoolbox/`
- **Android Keystore (outside repo):** `~/.config/billiardtoolbox-signing/release.jks`
- **Android SDK (`ANDROID_HOME`):** `~/Android/Sdk`

---

## 2. Key Project Files
| File / Path | Purpose |
| :--- | :--- |
| `ci.sh` | Local CI/CD script (checks, Javadoc, coverage, and builds `dist/billiardtoolbox-android.apk`) |
| `update-deps.sh` | Local CI/CD script to update Android SDK and check Gradle/library updates |
| `build.gradle`, `settings.gradle` | Multi-module Gradle build (`:toolbox-core`, `:android-app`) |
| `gradle.properties` | Single source for `appVersion` & `versionCode` |
| `build-number.properties` | *(Gitignored)* Auto-incremented local `buildNumber` (`appVersion+<buildNumber>`) |
| `local.properties` | *(Gitignored)* `sdk.dir=/home/user/Android/Sdk` |
| `keystore.properties` | *(Gitignored)* Keystore path & passwords for release APK signing |
| `.codespellrc` | Spellcheck configuration & ignore list |
| `.github/workflows/ci.yml` | Runs verification checks on every `push` to `main` |
| `.github/workflows/release.yml` | Runs on `v*` tags to build signed `billiardtoolbox-android.apk` & publish GitHub Release |
| `CHANGELOG.md` | Release notes for tagged versions |
| `LICENSE` | MIT License |
| `dist/` | *(Gitignored)* Packaged signed `billiardtoolbox-android.apk` |
| `build/docs/javadoc/` | *(Gitignored)* Complete unified HTML Javadoc (`:toolbox-core` + `:android-app`, generated on every `./ci.sh` build) |
| `docs/AS-inst.pdf` | Accu-Stats TPA scoresheet instructions & 5-error reference |
| `docs/REQUIREMENTS.md` | Functional & non-functional requirements |
| `docs/DESIGN.md` | Architecture, domain model, local storage, UI & CI/CD design |
| `docs/CODING_STANDARDS.md` | Java, Android, formatting, testing, and security standards |
| `docs/IMPLEMENTATION_PLAN.md` | Phased plan (tooling, CI/CD, coding, testing, and release) |
| `docs/PLAY_STORE_RELEASE.md` | Google Play Store `.aab` publishing guide |
| `docs/PRIVACY_POLICY.md` | Offline-first privacy policy |
| `docs/TEST_PLAN.md` | Manual acceptance checklist for physical device testing |
| `docs/TODO.md` | Local task list & backlog |
| `docs/TRACEABILITY_MATRIX.md` | End-to-end Requirements → Design → Code → Test traceability matrix |

---

## 3. Daily Git Commands (Single-Branch `main` Workflow)
```bash
cd /home/user/Android/BilliardToolBox

# Check status & diff
git status
git diff

# Stage & commit
git add .
git commit -m "Describe your change"

# Push to GitHub (triggers .github/workflows/ci.yml)
git push origin main
```

---

## 4. Local Build, Format & Test Commands
```bash
# Run full local CI/CD (checks, Javadoc, coverage + build dist/billiardtoolbox-android.apk)
./ci.sh

# Generate complete Javadoc HTML only (build/docs/javadoc/index.html)
./gradlew generateJavadoc

# Update Android SDK & check Gradle/Android dependency updates
./update-deps.sh

# Auto-format all Java files (Spotless)
./gradlew spotlessApply

# Run verification checks only (Spotless, Checkstyle, PMD, SpotBugs, Android Lint, all tests)
./gradlew check

# Build signed Android App Bundle (.aab) for Google Play Store
./gradlew :android-app:bundleRelease

# Run spellcheck manually
codespell

# Install APK onto a connected physical Android device over USB
adb install -r dist/billiardtoolbox-android.apk
```

---

## 5. Cutting an Official GitHub Release
Releases are triggered by **version tags** (`v*`), not by normal pushes to `main`:
1. Run `./ci.sh` locally and verify `docs/TEST_PLAN.md`.
2. Bump `appVersion` / `versionCode` in `gradle.properties` and update `CHANGELOG.md`.
3. Commit and push to `main`:
   ```bash
   git add gradle.properties CHANGELOG.md
   git commit -m "Release v1.0.0"
   git push origin main
   ```
4. Create and push the version tag (triggers `.github/workflows/release.yml`):
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
   GitHub Actions will build and attach signed `billiardtoolbox-android.apk` to the GitHub Release.

---

## 6. One-Time Local Setup
### Create Persistent Android Keystore
```bash
mkdir -p ~/.config/billiardtoolbox-signing
keytool -genkeypair -v \
  -keystore ~/.config/billiardtoolbox-signing/release.jks \
  -alias billiardtoolbox \
  -keyalg RSA -keysize 2048 -validity 10000
```
*(Back up `release.jks` and its password in a safe place—in-place APK upgrades and Google Play uploads depend on it.)*

### `local.properties` (repo root, gitignored)
```properties
sdk.dir=/home/user/Android/Sdk
```

### `keystore.properties` (repo root, gitignored, `chmod 600`)
```properties
storeFile=/home/user/.config/billiardtoolbox-signing/release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=billiardtoolbox
keyPassword=YOUR_KEY_PASSWORD
```

### GitHub Actions Secrets (For Signed APKs in GitHub Releases)
In **GitHub Repo → Settings → Secrets and variables → Actions**, add:
- `ANDROID_KEYSTORE_BASE64`: output of `base64 -w 0 ~/.config/billiardtoolbox-signing/release.jks`
- `ANDROID_KEYSTORE_PASSWORD` (used for both `storePassword` and `keyPassword`)
- `ANDROID_KEY_ALIAS` (`billiardtoolbox`)
