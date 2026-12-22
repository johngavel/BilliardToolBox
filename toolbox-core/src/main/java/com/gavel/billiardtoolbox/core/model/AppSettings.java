/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.Instant;
import java.util.Objects;

/** Global user settings persisted locally across restarts. */
public record AppSettings(
    ThemePreference themePreference,
    StartupTab defaultStartupTab,
    int lastActiveTabIndex,
    TableSize defaultTableSize,
    boolean keepScreenOn,
    ShotClockConfig shotClockConfig,
    Instant updatedAt) {

  /** Validates settings invariants. */
  public AppSettings {
    themePreference = Objects.requireNonNull(themePreference, "themePreference");
    defaultStartupTab = Objects.requireNonNull(defaultStartupTab, "defaultStartupTab");
    lastActiveTabIndex =
        ValidationUtils.requireRange(
            lastActiveTabIndex, 0, ToolboxConstants.MAX_TAB_INDEX, "lastActiveTabIndex");
    defaultTableSize = Objects.requireNonNull(defaultTableSize, "defaultTableSize");
    shotClockConfig = Objects.requireNonNull(shotClockConfig, "shotClockConfig");
    updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
  }

  /**
   * Creates default settings for first launch.
   *
   * @param now timestamp for initial creation
   * @return default settings record
   */
  public static AppSettings defaults(Instant now) {
    return new AppSettings(
        ThemePreference.SYSTEM,
        StartupTab.REMEMBER_LAST,
        0,
        TableSize.SEVEN_FOOT,
        true,
        ShotClockConfig.defaults(),
        Objects.requireNonNull(now, "now"));
  }
}
