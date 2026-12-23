/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Theme mode preference across Day/Night styling. */
public enum ThemePreference {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark");

  private final String label;

  ThemePreference(String label) {
    this.label = label;
  }

  /**
   * Returns UI label for theme selection.
   *
   * @return theme label
   */
  public String label() {
    return label;
  }

  @Override
  public String toString() {
    return label;
  }
}
