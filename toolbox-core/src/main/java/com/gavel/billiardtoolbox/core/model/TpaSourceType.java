/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Origin tool tag for saved Accu-Stats TPA sessions. */
public enum TpaSourceType {
  STANDALONE_SOLO("Standalone Solo"),
  STANDALONE_1V1("Standalone 1v1"),
  APA_EIGHT_BALL("APA 8-Ball + TPA"),
  APA_NINE_BALL("APA 9-Ball + TPA");

  private final String label;

  TpaSourceType(String label) {
    this.label = label;
  }

  /**
   * Returns human-readable source label.
   *
   * @return label
   */
  public String label() {
    return label;
  }
}
