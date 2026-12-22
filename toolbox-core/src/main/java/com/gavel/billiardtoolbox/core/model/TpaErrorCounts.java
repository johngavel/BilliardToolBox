/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Accu-Stats 5-error breakdown totals for a player across one or more sessions. */
public record TpaErrorCounts(
    int missErrors, int breakErrors, int kickErrors, int safetyErrors, int positionErrors) {

  /** Validates error category counts are non-negative. */
  public TpaErrorCounts {
    missErrors = ValidationUtils.requireNonNegative(missErrors, "missErrors");
    breakErrors = ValidationUtils.requireNonNegative(breakErrors, "breakErrors");
    kickErrors = ValidationUtils.requireNonNegative(kickErrors, "kickErrors");
    safetyErrors = ValidationUtils.requireNonNegative(safetyErrors, "safetyErrors");
    positionErrors = ValidationUtils.requireNonNegative(positionErrors, "positionErrors");
  }

  /**
   * Returns a zeroed error counter.
   *
   * @return zero errors
   */
  public static TpaErrorCounts zero() {
    return new TpaErrorCounts(0, 0, 0, 0, 0);
  }

  /**
   * Adds another error breakdown to this one.
   *
   * @param other additional counts
   * @return summed error counts
   */
  public TpaErrorCounts plus(TpaErrorCounts other) {
    return new TpaErrorCounts(
        missErrors + other.missErrors,
        breakErrors + other.breakErrors,
        kickErrors + other.kickErrors,
        safetyErrors + other.safetyErrors,
        positionErrors + other.positionErrors);
  }

  /**
   * Returns sum across all 5 Accu-Stats error categories.
   *
   * @return total error count
   */
  public int totalErrors() {
    return missErrors + breakErrors + kickErrors + safetyErrors + positionErrors;
  }
}
