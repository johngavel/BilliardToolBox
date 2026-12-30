<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# Third-Party Open-Source Notices

**Billiard ToolBox** (`com.gavel.billiardtoolbox`) is licensed under the [MIT License](LICENSE).

Distributed Android builds (`APK` / `AAB`) include the following third-party open-source runtime libraries (direct and transitive), all licensed under the **Apache License, Version 2.0**:

| Component | Version | Copyright Holder | License |
| :--- | :--- | :--- | :--- |
| `androidx.appcompat:appcompat` (and AndroidX transitive libraries: `activity`, `annotation`, `cardview`, `collection`, `constraintlayout`, `coordinatorlayout`, `core`, `cursoradapter`, `customview`, `drawerlayout`, `dynamicanimation`, `emoji2`, `fragment`, `lifecycle`, `profileinstaller`, `recyclerview`, `resourceinspection`, `savedstate`, `transition`, `vectordrawable`, `viewpager2`) | `1.8.0` (root) | The Android Open Source Project | Apache License 2.0 |
| `com.google.android.material:material` | `1.14.0` | Google LLC | Apache License 2.0 |
| `com.google.code.gson:gson` | `2.15.0` | Google LLC | Apache License 2.0 |
| `com.google.errorprone:error_prone_annotations` | `2.50.0` | Google LLC | Apache License 2.0 |
| `org.jetbrains.kotlin:kotlin-stdlib` & `org.jetbrains:annotations` | `2.2.10` / `13.0` | JetBrains s.r.o. | Apache License 2.0 |

*(Note: Build-time and test-only dependencies such as JUnit, ArchUnit, Robolectric, Spotless, Checkstyle, PMD, and SpotBugs are **not** packaged into the distributed APK/AAB.)*

At build time, `:android-app:generateThirdPartyNotices` resolves `releaseRuntimeClasspath` and bundles the exact resolved artifact list together with the full **Apache License, Version 2.0** text ([APACHE-2.0.txt](config/licenses/APACHE-2.0.txt)) into `assets/third_party_notices.txt`, viewable in-app under **Help & About → Open-Source Licenses**.
