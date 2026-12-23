/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Preferred startup tab behavior configured in Settings. */
public enum StartupTab {
  REMEMBER_LAST("Remember Last Used"),
  SCOREKEEPER("Scorekeeper"),
  SHOT_CLOCK("Shot Clock"),
  TPA("TPA & Analytics"),
  DRILLS("Drills & Lab"),
  RULES("Rules");

  private final String label;

  StartupTab(String label) {
    this.label = label;
  }

  /**
   * Returns display label for Settings selector.
   *
   * @return label
   */
  public String label() {
    return label;
  }

  @Override
  public String toString() {
    return label;
  }
}
