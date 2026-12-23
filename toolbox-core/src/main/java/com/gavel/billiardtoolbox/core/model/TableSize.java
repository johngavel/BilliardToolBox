/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Supported pool table sizes for session tagging and analytics filtering. */
public enum TableSize {
  SEVEN_FOOT("7ft Bar Box"),
  EIGHT_FOOT("8ft"),
  NINE_FOOT("9ft Regulation");

  private final String label;

  TableSize(String label) {
    this.label = label;
  }

  /**
   * Returns display label for UI pickers and analytics filters.
   *
   * @return table size label
   */
  public String label() {
    return label;
  }

  @Override
  public String toString() {
    return label;
  }
}
