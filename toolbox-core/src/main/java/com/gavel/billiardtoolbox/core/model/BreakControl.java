/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Cue-ball positioning outcome recorded for a break shot. */
public enum BreakControl {
  CENTER_PARK("Center Park"),
  DRIFT("Drift"),
  SCRATCH("Scratch");

  private final String label;

  BreakControl(String label) {
    this.label = label;
  }

  /**
   * Returns human-readable cue-ball control label.
   *
   * @return control label
   */
  public String label() {
    return label;
  }

  @Override
  public String toString() {
    return label;
  }
}
