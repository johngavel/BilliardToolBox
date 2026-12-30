/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.Instant;
import java.util.Objects;

/** Checkpoint recorded when an APA 9-Ball winner steps up Skill Level and continues playing. */
public record StepUpMilestone(
    int winnerPlayer,
    int fromSl,
    int toSl,
    int fromTarget,
    int toTarget,
    int p1ScoreAtStepUp,
    int p2ScoreAtStepUp,
    int inningCount,
    Instant timestamp) {

  /** Validates step-up milestone fields. */
  public StepUpMilestone {
    winnerPlayer = ValidationUtils.requirePlayerNumber(winnerPlayer, "winnerPlayer");
    fromSl =
        ValidationUtils.requireRange(
            fromSl,
            ToolboxConstants.NINE_BALL_MIN_SL,
            ToolboxConstants.NINE_BALL_MAX_SL - 1,
            "fromSl");
    toSl =
        ValidationUtils.requireRange(
            toSl, ToolboxConstants.NINE_BALL_MIN_SL + 1, ToolboxConstants.NINE_BALL_MAX_SL, "toSl");
    if (toSl <= fromSl) {
      throw new IllegalArgumentException("toSl must be greater than fromSl");
    }
    fromTarget = ValidationUtils.requirePositive(fromTarget, "fromTarget");
    toTarget = ValidationUtils.requirePositive(toTarget, "toTarget");
    p1ScoreAtStepUp = ValidationUtils.requireNonNegative(p1ScoreAtStepUp, "p1ScoreAtStepUp");
    p2ScoreAtStepUp = ValidationUtils.requireNonNegative(p2ScoreAtStepUp, "p2ScoreAtStepUp");
    inningCount = ValidationUtils.requireNonNegative(inningCount, "inningCount");
    timestamp = Objects.requireNonNull(timestamp, "timestamp");
  }
}
