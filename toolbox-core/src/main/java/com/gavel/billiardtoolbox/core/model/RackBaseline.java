/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/**
 * Snapshot of cumulative match innings and player defensive shots at the start of the current rack,
 * enabling accurate APA 8-Ball stalemate rollbacks and undo restoration.
 */
public record RackBaseline(int innings, int p1Defenses, int p2Defenses) {

  /** Zero baseline used at match start and for legacy JSON deserialization fallback. */
  public static final RackBaseline ZERO = new RackBaseline(0, 0, 0);

  /** Clamps baseline counters to non-negative values. */
  public RackBaseline {
    innings = ValidationUtils.requireNonNegative(innings, "RackBaseline.innings");
    p1Defenses = ValidationUtils.requireNonNegative(p1Defenses, "RackBaseline.p1Defenses");
    p2Defenses = ValidationUtils.requireNonNegative(p2Defenses, "RackBaseline.p2Defenses");
  }

  /**
   * Captures the current inning and defensive-shot totals of {@code match} as the next rack's start
   * baseline.
   *
   * @param match active match (nullable)
   * @return baseline snapshot
   */
  public static RackBaseline from(MatchRecord match) {
    if (match == null) {
      return ZERO;
    }
    return new RackBaseline(
        match.inningCount(), match.playerOneDefenses(), match.playerTwoDefenses());
  }
}
