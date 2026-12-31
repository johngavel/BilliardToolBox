<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# BilliardToolBox — Software Coding Standards

Engineering standards for all Java, Android, and build/CI code in `/home/user/Android/BilliardToolBox`.

---

## 1. Automated Formatting & Static Checks
All code must pass local `./ci.sh` and GitHub Actions CI before being considered done:
- **Formatting & Java/Gradle Headers:** **Spotless** with **Google Java Format** + `licenseHeader` (`./gradlew spotlessApply` to format; `./gradlew spotlessCheck` enforced in CI).
  - 2-space indentation, 100-character line limit, sorted imports, no wildcard (`*`) imports.
- **Style, Size & Javadoc:** **Checkstyle** (`checkstyleMain`, `checkstyleTest`) — enforces method LOC (`≤ 40`), file LOC (`≤ 400`), parameter count (`≤ 5`), naming, Javadoc on public `toolbox-core` APIs, no magic numbers, and no empty `catch` blocks.
- **Complete Javadoc Generation:** `./gradlew generateJavadoc` (wired into `./ci.sh` and GitHub Actions CI) generates per-module (`toolbox-core/build/docs/javadoc/`, `android-app/build/docs/javadoc/`) and unified complete HTML Javadocs (`build/docs/javadoc/index.html`) with `-Xdoclint:all,-missing` and `-Werror` so malformed HTML or broken references fail the build.
- **Complexity & Nesting:** **PMD** (`pmdMain`, `pmdTest`) — enforces cyclomatic complexity (`≤ 10`) and nesting depth (`≤ 3`).
- **Static Bug Analysis:** **SpotBugs** (`spotbugsMain`, `spotbugsTest`) — zero unresolved findings.
- **Module Boundary:** `toolbox-core` **ArchUnit** check — fails if `toolbox-core` imports Android (`android.*`, `androidx.*`), Swing, or JavaFX packages.
- **Non-Java Copyright Headers:** `./ci.sh` & `ci.yml` verify `Copyright (c) 2026 John J. Gavel` on authored `.md`, `.sh`, `.yml`, `.yaml`, `.xml`, `.properties`, and `.codespellrc` files.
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
  - **No magic numbers or hardcoded keys:** Extract thresholds and filenames (`MAX_UNDO_STACK = 50`, `MAX_NOTE_LENGTH = 500`, `DEFAULT_SHOT_SECONDS = 20`, JSON filenames) into named `static final` constants.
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
- **Javadoc (`/** ... */`):** Required on all `public` classes, interfaces, records, enums, and methods in `toolbox-core` (plus concise class-level Javadoc on UI classes). Follow Google/Oracle Javadoc conventions: start with a third-person summary fragment (*"Returns..."*, *"Calculates..."*) and document `@param`, `@return`, `@throws`, units, and nullability contracts.
- **Implementation comments (`//`):** Explain *why* a non-obvious decision, domain rule, Android quirk, or invariant exists—never restate *what* self-evident code does.
  - **No commented-out dead code:** Delete obsolete code instead of commenting it out (rely on Git history).
  - **Actionable `TODO`s only:** Tie any temporary `TODO` to a bug ID or milestone (e.g., `// TODO(BUG-070): ...`) and never leave vague orphan `TODO`s.
  - **Keep comments fresh:** Update or delete affected comments in the same commit that changes behavior; avoid decorative ASCII banner dividers.

---

## 5. Nullability, Immutability, Error Handling, Concurrency & Data Integrity
- **Immutability & Nullability:** Prefer immutable Java `record`s and `final` fields by default; validate public arguments at entry (`Objects.requireNonNull`, non-blank checks, length bounds) and throw clear `IllegalArgumentException` or domain exceptions; return empty collections (`List.of()`) instead of `null` and annotate nullable parameters/returns consistently.
- **Error handling:** Never leave empty `catch` blocks—recover explicitly, log with context, or wrap in a specific exception (`IOException`, `IllegalArgumentException`, `SchemaVersionException`). In UI handlers invoking domain services, catch `IllegalArgumentException` alongside `IOException` so stale or invalid state surfaces cleanly instead of crashing the main thread.
- **UI thread & Android lifecycle discipline:**
  - Keep disk I/O off the Android Main Thread when exporting or loading large logs; marshal UI callbacks via `runOnUiThread` / `Handler`.
  - Survive screen rotation and process death cleanly (`onSaveInstanceState` for small keys/IDs only—never pass large payloads in `Bundle` to avoid `TransactionTooLargeException`).
  - Respect `minSdk = 26` across both `:toolbox-core` and `:android-app` (Android Lint `NewApi` does not scan pure-Java `:toolbox-core`): avoid API 33+/34+ JDK methods such as `InputStream#readAllBytes()`, `Files.readString()`, `Files.writeString()` (API 33), `Path.of()`, and `Stream#toList()` (API 34).
  - Never hold `Activity` or `View` references in `static` fields or app singletons; always unregister listeners and release hardware/native resources (`ToneGenerator.release()`, `Bitmap.recycle()`) in `onStop` / `onDestroy` / `finally`.
- **Collections:** Return unmodifiable or defensive copies (`List.copyOf(...)`) rather than exposing internal mutable lists.
- **Date & Time:** Always use `java.time` (`Instant` in UTC for timestamps, `LocalDate` for dates, `Clock` injection for testable countdown/session logic). Never use legacy `java.util.Date` or `Calendar`.
- **Resource & File I/O:** Always use `try`-with-resources, UTF-8 encoding (`StandardCharsets.UTF_8`), and atomic writes (`*.tmp` + `.bak`) via `JsonStore`.

---

## 6. Android UI, Accessibility & UX Standards
- **Touch targets & sizing:** Enforce minimum `48dp × 48dp` interactive touch targets (`dp` for layout dimensions, `sp` for scalable typography) and verify zero mid-word button text wraps at `360dp` portrait width via `UiMockupTest`.
- **Contrast & DayNight theming:** Maintain WCAG AA text/surface contrast in both Light and Dark themes using semantic color tokens (`@color/accent`, `@color/accent_text` for text-on-card / outlined controls, `@color/text_primary`, `@color/text_muted`, `@color/accent_pill_bg` / `_fg`).
- **Localization & TalkBack:** Place display text and formatted messages in `res/values/strings.xml` (using `<plurals>` for quantity strings) rather than hardcoded `setText` concatenations; set descriptive `contentDescription` on icon buttons and images.
- **Destructive actions & dialog lifecycle:** Require an explicit confirmation dialog (`UiSupport.confirmDelete`) before deleting user data, discarding active progress, or clearing local storage; route dialogs through `DialogLifecycleHelper` (`showTracked`, `showValidated`, `dismissAll`) to guard finishing hosts and prevent `WindowLeaked` on rotation.
- **Dialog composition (`AlertController` safety):** Never combine `.setMessage(...)` and `.setItems(...)` on `MaterialAlertDialogBuilder`—`AlertController.setupContent()` skips attaching `mListView` whenever `mMessage != null`, hiding list items on real devices even though Robolectric's `getListView()` returns the detached view. Use dialog buttons or a custom scrollable `LinearLayout` via `.setView(...)`, and avoid nesting `ListView` / `RecyclerView` inside `ScrollView`.

---

## 7. Logging, Security & Privacy
- **No `System.out.println` in app code:** Use the rotating diagnostic logger (`logs/billiardtoolbox.log`) and never log secrets or sensitive user data.
- **Android security posture:** Declare least-privilege permissions only, set `android:allowBackup="false"` with explicit `backup_rules.xml` and `data_extraction_rules.xml`, and specify `android:exported` explicitly on all components.
- **Zero secrets in Git:** Never commit `*.jks`, `keystore.properties`, or `local.properties`.
- **Third-Party Open-Source Licenses:** Every distributed binary (APK/AAB) must bundle copyright/`NOTICE` attributions and full license texts (such as Apache License 2.0 §4a/§4d) for all resolved runtime dependencies (generated and POM-verified at build time into `assets/third_party_notices.txt`, synced/verified against `THIRD_PARTY_NOTICES.md` in CI, and viewable via **Help & About → Open-Source Licenses**). Do not mix test-only libraries into runtime license notices.

---

## 8. Testing & Coverage Standards
- **Test naming:** Use descriptive JUnit `@DisplayName` or `methodUnderTest_condition_expectedResult`.
- **Deterministic tests:** Inject `Clock` in unit tests instead of reading wall-clock time directly; use JUnit `@TempDir` for filesystem tests and Robolectric (`SDK 34`) for Android UI tests.
- **Regression tests & coverage:** Every bug fix must include an automated regression test; track JaCoCo line coverage across `:toolbox-core` and `:android-app`, pin exact dependency versions (no `+` wildcards, checked via `./update-deps.sh`), and maintain zero Gradle deprecation warnings.
- **Headless Android UI mockups:** Maintain `UiMockupTest.java` and `UiExtendedMockupTest.java` under `android-app/src/test/java/com/gavel/billiardtoolbox/` using Robolectric `@GraphicsMode(GraphicsMode.Mode.NATIVE)` (`testOptions.unitTests.includeAndroidResources = true`, `@Config(sdk = 34, qualifiers = "w360dp-h800dp-xxhdpi")`) to render main XML layouts, Dark Mode, dialogs, and populated tab screens at `1080×2400` px into `android-app/build/mockups/` (ignored by Git) for visual preview in VS Code without KVM or an emulator.
  - Keep `UiMockupTest` up to date whenever adding or reshaping XML layouts, tabs, or primary UI states, and inspect the generated PNGs after layout edits.
  - Mockups regenerate automatically during `./ci.sh` (when inputs change) or on demand via `./gradlew --no-daemon :android-app:testDebugUnitTest --tests "com.gavel.billiardtoolbox.UiMockupTest" --rerun-tasks`.
- **No skipped or relaxed assertions:** Fix failing tests or underlying code—never weaken assertions to pass CI.

---

## 9. Versioning & Commit Hygiene
- **Semantic Versioning (`SemVer`):** Stamp releases as `MAJOR.MINOR.PATCH` (`gradle.properties` `appVersion` + monotonically increasing `versionCode`) and document every release in `CHANGELOG.md`.
- **Conventional Commits:** Keep commits focused on one logical change with a short, imperative subject line (≤ 72 characters) using Conventional Commit prefixes (`feat:`, `fix:`, `chore:`, `docs:`, `refactor:`, `test:`, e.g., `fix: hide shot clock strip when disabled in match setup`).
