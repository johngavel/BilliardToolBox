/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Configuration parameters for the shot clock and 60-second APA coaching timeout timer. */
public record ShotClockConfig(
    int defaultShotSeconds,
    int timeoutSeconds,
    int extensionSeconds,
    boolean unlimitedPracticeExtensions,
    boolean autoResetOnTurnChange,
    int warningSeconds,
    int criticalSeconds,
    boolean soundEnabled,
    boolean hapticEnabled) {

  /** Validates positive timer bounds and threshold ordering. */
  public ShotClockConfig {
    defaultShotSeconds =
        ValidationUtils.requireRange(
            defaultShotSeconds,
            ToolboxConstants.MIN_SHOT_SECONDS,
            ToolboxConstants.MAX_SHOT_SECONDS,
            "defaultShotSeconds");
    timeoutSeconds =
        ValidationUtils.requireRange(
            timeoutSeconds,
            ToolboxConstants.MIN_SHOT_SECONDS,
            ToolboxConstants.MAX_SHOT_SECONDS,
            "timeoutSeconds");
    extensionSeconds =
        ValidationUtils.requireRange(
            extensionSeconds,
            ToolboxConstants.DEFAULT_CRITICAL_SECONDS,
            ToolboxConstants.MAX_SHOT_SECONDS,
            "extensionSeconds");
    warningSeconds = ValidationUtils.requireNonNegative(warningSeconds, "warningSeconds");
    criticalSeconds = ValidationUtils.requireNonNegative(criticalSeconds, "criticalSeconds");
  }

  /**
   * Returns standard APA practice default shot clock configuration.
   *
   * @return default configuration
   */
  public static ShotClockConfig defaults() {
    return new ShotClockConfig(
        ToolboxConstants.DEFAULT_SHOT_SECONDS,
        ToolboxConstants.DEFAULT_TIMEOUT_SECONDS,
        ToolboxConstants.DEFAULT_EXTENSION_SECONDS,
        false,
        true,
        ToolboxConstants.DEFAULT_WARNING_SECONDS,
        ToolboxConstants.DEFAULT_CRITICAL_SECONDS,
        true,
        true);
  }
}
