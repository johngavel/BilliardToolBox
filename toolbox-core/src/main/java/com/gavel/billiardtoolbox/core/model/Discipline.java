/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Supported practice match scoring disciplines. */
public enum Discipline {
  APA_EIGHT_BALL("APA 8-Ball"),
  APA_NINE_BALL("APA 9-Ball"),
  PLAY_THE_GHOST("Play the Ghost");

  private final String label;

  Discipline(String label) {
    this.label = label;
  }

  /**
   * Returns human-readable discipline display name.
   *
   * @return discipline label
   */
  public String label() {
    return label;
  }

  @Override
  public String toString() {
    return label;
  }
}
