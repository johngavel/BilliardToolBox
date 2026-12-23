/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Read-only Play-the-Ghost run-out summary derived from a {@link MatchRecord}. */
public record GhostMatchState(
    int ghostBallCount,
    int playerRacksWon,
    int ghostRacksWon,
    int targetRacks,
    int breakAndRuns,
    int snapWins,
    int breakScratches,
    double runOutPercent) {

  /** Validates Play-the-Ghost summary bounds. */
  public GhostMatchState {
    ghostBallCount =
        ValidationUtils.requireRange(
            ghostBallCount,
            ToolboxConstants.MIN_GHOST_BALLS,
            ToolboxConstants.MAX_GHOST_BALLS,
            "ghostBallCount");
    playerRacksWon = ValidationUtils.requireNonNegative(playerRacksWon, "playerRacksWon");
    ghostRacksWon = ValidationUtils.requireNonNegative(ghostRacksWon, "ghostRacksWon");
    targetRacks = ValidationUtils.requirePositive(targetRacks, "targetRacks");
    breakAndRuns = ValidationUtils.requireNonNegative(breakAndRuns, "breakAndRuns");
    snapWins = ValidationUtils.requireNonNegative(snapWins, "snapWins");
    breakScratches = ValidationUtils.requireNonNegative(breakScratches, "breakScratches");
  }
}
