<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Software Coding Standards

Engineering standards for all Java, Android, and build/CI code in `/home/user/Android/BilliardToolBox`.

---

## 1. Automated Formatting & Static Checks
All code must pass local `./ci.sh` and GitHub Actions CI before being considered done:
- **Formatting & Java/Gradle Headers:** **Spotless** with **Google Java Format** + `licenseHeader` (`./gradlew spotlessApply` to format; `./gradlew spotlessCheck` enforced in CI).
  - 2-space indentation, 100-character line limit, sorted imports, no wildcard (`*`) imports.
- **Style, Size & Javadoc:** **Checkstyle** (`checkstyleMain`, `checkstyleTest`) — enforces method LOC (`≤ 40`), file LOC (`≤ 400`), parameter count (`≤ 5`), naming, Javadoc on public `toolbox-core` APIs, no magic numbers, and no empty `catch` blocks.
- **Complexity & Nesting:** **PMD** (`pmdMain`, `pmdTest`) — enforces cyclomatic complexity (`≤ 10`) and nesting depth (`≤ 3`).
- **Static Bug Analysis:** **SpotBugs** (`spotbugsMain`, `spotbugsTest`) — zero unresolved findings.
- **Module Boundary:** `toolbox-core` **ArchUnit** check — fails if `toolbox-core` imports Android (`android.*`, `androidx.*`), Swing, or JavaFX packages.
- **Non-Java Copyright Headers:** `./ci.sh` & `ci.yml` verify `Copyright (c) 2026 John J. Gavel` on authored `.md`, `.sh`, `.yml`, and `.xml` files.
- **Android Lint:** `./gradlew :android-app:lint` — zero lint errors.
- **Spellcheck:** `codespell` — zero typos across source code, comments, XML, and `docs/`.

---

## 2. Architecture & Module Boundaries
- **`toolbox-core`:** Pure Java 21 only—**never** import `android.*`, `androidx.*`, `javax.swing.*`, or `java.awt.*` UI classes.
- **`android-app`:** Handles Android Views rendering, touch/gesture input, audio/haptic feedback, app storage paths, clipboard/share intents, and SAF export/backup-restore file pickers. Keep all scoring rules, Accu-Stats TPA evaluation, practice analytics aggregation, break logging, bank/cut geometry math, shot-clock state transitions, drill/stats math, rules catalog filtering, text summary formatting, backup bundle serialization, and JSON persistence inside `toolbox-core`.
- **Theme centralization:** Never hardcode `#4682B4` (`SteelBlue`) across layouts or Java UI classes—reference `@color/accent` (`android-app`).

---

## 3. Naming, Size & Complexity
- **Packages:** Lowercase (`com.gavel.billiardtoolbox.core.*`, `com.gavel.billiardtoolbox.android.*`).
- **Types (`class`, `interface`, `enum`):** `PascalCase` (e.g., `MatchScoringService`, `ShotClockStateMachine`).
- **Methods & variables:** `camelCase` (e.g., `recordRackWin`, `triggerExtension`).
- **Constants (`static final`):** `UPPER_SNAKE_CASE` (e.g., `MAX_NOTE_LENGTH = 500`).
- **Lines of Code (LOC) bounds:**
  - **Methods:** Target **≤ 40 lines** (split larger methods into focused, well-named helpers).
  - **Classes / Files:** Target **≤ 300–400 lines** (split large UI screens, adapters, or services by responsibility).
- **Complexity & nesting bounds:**
  - **Cyclomatic complexity:** Keep **≤ 10** per method (prefer enums, lookup maps, and small helpers over long `if/else if` chains).
  - **Nesting depth:** Keep **≤ 3 levels** using early returns / guard clauses.
  - **Parameter count:** Keep **≤ 5 parameters** per method (group related inputs into a small record/request object when needed).
  - **No magic numbers or hardcoded keys:** Extract thresholds and filenames (`MAX_UNDO_STACK = 50`, `MAX_NOTE_LENGTH = 500`, `DEFAULT_SHOT_SECONDS = 30`, JSON filenames) into named `static final` constants.
  - **No duplicated logic:** Extract shared helpers instead of copying blocks across methods or classes.

---

## 4. Copyright Header, Javadoc & Comments
- **Copyright header (all authored project files):** Every authored file in the repository includes the MIT copyright header using its native comment syntax (enforced on Java/Gradle files by Spotless; excludes generated wrapper scripts and JSON files):
  - **Java (`.java`) & Gradle (`.gradle`):**
    ```java
    /*
     * Copyright (c) 2026 John J. Gavel
     * SPDX-License-Identifier: MIT
     */
    ```
  - **Shell (`ci.sh`, `update-deps.sh`), YAML (`.yml`), Properties, `.codespellrc`:**
    ```sh
    # Copyright (c) 2026 John J. Gavel
    # SPDX-License-Identifier: MIT
    ```
  - **XML (`.xml`) & Markdown (`.md`):**
    ```xml
    <!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->
    ```
- **Javadoc:** Required on all `public` classes, interfaces, and methods in `toolbox-core`.
- **Inline comments:** Explain *why* a non-obvious decision or invariant exists, not *what* the next line does.

---

## 5. Nullability, Error Handling, Concurrency & Data Integrity
- **Input validation:** Validate public method arguments at entry (`Objects.requireNonNull`, non-blank checks, length bounds) and throw clear `IllegalArgumentException` or domain exceptions.
- **Error handling:** Never leave empty `catch` blocks—recover explicitly, log with context, or wrap in a specific exception (`IOException`, `IllegalArgumentException`, `SchemaVersionException`).
- **UI thread discipline:** Keep disk I/O off the Android Main Thread when exporting or loading large logs; marshal UI callbacks via `runOnUiThread` / `Handler`.
- **Collections:** Return unmodifiable or defensive copies (`List.copyOf(...)`) rather than exposing internal mutable lists.
- **Date & Time:** Always use `java.time` (`Instant` in UTC for timestamps, `LocalDate` for dates, `Clock` injection for testable countdown/session logic). Never use legacy `java.util.Date` or `Calendar`.
- **Resource & File I/O:** Always use `try`-with-resources, UTF-8 encoding (`StandardCharsets.UTF_8`), and atomic writes (`*.tmp` + `.bak`) via `JsonStore`.

---

## 6. Logging & Security
- **No `System.out.println` in app code:** Use the rotating diagnostic logger (`logs/billiardtoolbox.log`).
- **Zero secrets in Git:** Never commit `*.jks`, `keystore.properties`, or `local.properties`.

---

## 7. Testing Standards
- **Test naming:** Use descriptive JUnit 5 `@DisplayName` or `methodUnderTest_condition_expectedResult`.
- **Deterministic tests:** Inject `Clock` in unit tests instead of reading wall-clock time directly; use JUnit `@TempDir` for filesystem tests and Robolectric (`SDK 34`) for Android UI tests.
- **No skipped or relaxed assertions:** Fix failing tests or underlying code—never weaken assertions to pass CI.

---

## 8. Commit Hygiene
- Keep commits focused on one logical change with a short, imperative subject line (≤ 72 characters, e.g., `Implement ShotClockStateMachine and unit tests`).
