/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BuildInfoTest {

  @Test
  @DisplayName("BuildInfo returns embedded non-empty version string")
  void version_embeddedResource_returnsNonEmptyVersion() {
    String version = BuildInfo.version();
    assertFalse(version.isBlank());
    assertTrue(version.contains("+"));
  }
}
