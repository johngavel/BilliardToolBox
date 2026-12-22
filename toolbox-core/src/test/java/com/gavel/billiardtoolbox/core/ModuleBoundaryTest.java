/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ModuleBoundaryTest {

  @Test
  @DisplayName("toolbox-core must never depend on Android, Swing, AWT UI, or JavaFX packages")
  void toolboxCore_mustRemainPureJava_withoutUiOrAndroidDependencies() {
    JavaClasses imported =
        new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.gavel.billiardtoolbox.core");

    noClasses()
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("android..", "androidx..", "javax.swing..", "java.awt..", "javafx..")
        .check(imported);
  }
}
