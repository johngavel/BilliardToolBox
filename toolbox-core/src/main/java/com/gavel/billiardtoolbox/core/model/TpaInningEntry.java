/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.Objects;

/**
 * Single player's turn frame inside an Accu-Stats TPA inning log, matching {@code
 * docs/AS-inst.pdf}.
 */
public record TpaInningEntry(
    int inningNumber,
    int player,
    int rackNumber,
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

  /** Validates turn frame invariants. */
  public TpaInningEntry {
    inningNumber = ValidationUtils.requirePositive(inningNumber, "inningNumber");
    player = ValidationUtils.requirePlayerNumber(player, "player");
    rackNumber = ValidationUtils.requirePositive(rackNumber, "rackNumber");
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
   * Returns total balls pocketed and credited in this frame (break + run).
   *
   * @return total pocketed balls
   */
  public int totalBallsPocketed() {
    return breakBallsMade + runBallsCredited;
  }

  /**
   * Formats short scoresheet notation such as {@code 2 4 | P}, {@code 3Mn}, or {@code 1Sx}.
   *
   * @return compact Accu-Stats notation string
   */
  public String formatNotation() {
    StringBuilder sb = new StringBuilder();
    if (breakBallsMade > 0) {
      sb.append('[').append(breakBallsMade).append("] ");
    }
    sb.append(runBallsCredited);
    if (rackWon) {
      sb.append('*');
    } else if (endCategory == TpaEndCategory.MISS) {
      sb.append('M');
    } else if (endCategory == TpaEndCategory.KICK) {
      sb.append('K');
    } else if (endCategory == TpaEndCategory.SAFETY) {
      sb.append('S');
    }
    appendModifiersAndFouls(sb);
    return sb.toString();
  }

  private void appendModifiersAndFouls(StringBuilder sb) {
    if (easierThanSpotShot) {
      sb.append('n');
    }
    if (preplannedSafety) {
      sb.append('x');
    }
    if (pushOut) {
      sb.append('p');
    }
    if (miscue) {
      sb.append('q');
    }
    if (kickInFirstBall) {
      sb.append(" (KI)");
    }
    if (kickInMidRun) {
      sb.append(" KI");
    }
    if (foulCategory == TpaFoulCategory.POCKET_FOUL) {
      sb.append(" | P");
    } else if (foulCategory == TpaFoulCategory.NO_HIT_FOUL) {
      sb.append(" | N");
    }
  }
}
