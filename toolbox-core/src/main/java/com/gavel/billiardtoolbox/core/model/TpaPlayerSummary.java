/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.Locale;
import java.util.Objects;

/** Computed Accu-Stats TPA summary for one player (`Balls / (Balls + Errors)`). */
public record TpaPlayerSummary(
    String playerName, int ballsPocketed, TpaErrorCounts errorCounts, double tpa) {

  /** Validates summary fields. */
  public TpaPlayerSummary {
    playerName = playerName == null ? "" : playerName.trim();
    ballsPocketed = ValidationUtils.requireNonNegative(ballsPocketed, "ballsPocketed");
    errorCounts = Objects.requireNonNull(errorCounts, "errorCounts");
  }

  /**
   * Computes a player's TPA from pocketed balls and 5-error totals.
   *
   * @param playerName display name
   * @param ballsPocketed total pocketed balls
   * @param errors error totals
   * @return computed summary
   */
  public static TpaPlayerSummary of(String playerName, int ballsPocketed, TpaErrorCounts errors) {
    int total = ballsPocketed + errors.totalErrors();
    double tpa = total == 0 ? 0.0 : (double) ballsPocketed / total;
    return new TpaPlayerSummary(playerName, ballsPocketed, errors, tpa);
  }

  /**
   * Formats TPA in Accu-Stats 3-decimal style (e.g., {@code .776} or {@code 1.000}).
   *
   * @return formatted TPA string
   */
  public String formattedTpa() {
    String raw = String.format(Locale.US, "%.3f", tpa);
    return raw.startsWith("0.") ? raw.substring(1) : raw;
  }
}
