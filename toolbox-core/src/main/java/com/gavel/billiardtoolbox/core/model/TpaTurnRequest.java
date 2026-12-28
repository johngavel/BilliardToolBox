/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.Objects;

/**
 * Parameter object capturing an Accu-Stats turn submission (keeping public signatures {@code <= 5}
 * args).
 */
public record TpaTurnRequest(
    int player,
    int breakBallsMade,
    int runBallsCredited,
    boolean rackWon,
    TpaEndCategory endCategory,
    TpaFoulCategory foulCategory,
    Boolean soloSafetySuccessful,
    boolean easierThanSpotShot,
    boolean preplannedSafety,
    boolean pushOut,
    boolean miscue,
    boolean kickInFirstBall,
    boolean kickInMidRun) {

  /** Validates basic turn fields. */
  public TpaTurnRequest {
    player = ValidationUtils.requirePlayerNumber(player, "player");
    breakBallsMade = ValidationUtils.requireNonNegative(breakBallsMade, "breakBallsMade");
    runBallsCredited = ValidationUtils.requireNonNegative(runBallsCredited, "runBallsCredited");
    endCategory = Objects.requireNonNull(endCategory, "endCategory");
    foulCategory = Objects.requireNonNull(foulCategory, "foulCategory");
    if (rackWon != (endCategory == TpaEndCategory.WON_RACK)) {
      throw new IllegalArgumentException(
          "rackWon (" + rackWon + ") must match endCategory (" + endCategory + ")");
    }
  }

  /**
   * Convenience builder for common turn entries.
   *
   * @param player player index ({@code 1} or {@code 2})
   * @param breakBallsMade balls made on the break
   * @param runBallsCredited non-break balls pocketed cleanly
   * @param rackWon whether this turn won the rack
   * @param endCategory end-of-turn classification
   * @return basic request without extra flags
   */
  public static TpaTurnRequest basic(
      int player,
      int breakBallsMade,
      int runBallsCredited,
      boolean rackWon,
      TpaEndCategory endCategory) {
    return new TpaTurnRequest(
        player,
        breakBallsMade,
        runBallsCredited,
        rackWon,
        endCategory,
        TpaFoulCategory.NONE,
        null,
        false,
        false,
        false,
        false,
        false,
        false);
  }
}
