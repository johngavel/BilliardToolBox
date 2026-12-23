/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Discipline scope filter for the Practice Analytics &amp; Equalizer Trends Dashboard. */
public enum AnalyticsDisciplineFilter {
  ALL("All Disciplines"),
  APA_EIGHT_BALL("APA 8-Ball"),
  APA_NINE_BALL("APA 9-Ball"),
  PLAY_THE_GHOST("Play the Ghost"),
  STANDALONE_TPA("Standalone TPA");

  private final String label;

  AnalyticsDisciplineFilter(String label) {
    this.label = label;
  }

  /**
   * Returns human-readable display label for analytics selectors.
   *
   * @return filter label
   */
  public String label() {
    return label;
  }

  @Override
  public String toString() {
    return label;
  }
}
