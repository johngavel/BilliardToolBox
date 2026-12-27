/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Filter categories for the embedded offline APA &amp; TPA quick reference rulebook. */
public enum RuleTopic {
  APA_EIGHT_BALL("APA 8-Ball"),
  APA_NINE_BALL("APA 9-Ball"),
  FOULS_AND_BIH("Fouls & BIH"),
  SCORING_AND_TIMEOUTS("Scoring & Timeouts"),
  TPA_REFERENCE("TPA Reference");

  private final String label;

  RuleTopic(String label) {
    this.label = label;
  }

  /**
   * Returns display label for rule filter chips.
   *
   * @return topic label
   */
  public String label() {
    return label;
  }
}
