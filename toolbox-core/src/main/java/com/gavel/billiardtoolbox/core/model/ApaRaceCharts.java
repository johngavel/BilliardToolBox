/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Official APA Equalizer 8-Ball race matrix, 9-Ball point targets, and 20-0 split tables. */
public final class ApaRaceCharts {

  private static final int[][] EIGHT_BALL_P1_RACES = {
    {2, 2, 2, 2, 2, 2},
    {3, 2, 2, 2, 2, 2},
    {4, 3, 3, 3, 3, 2},
    {5, 4, 4, 4, 4, 3},
    {6, 5, 5, 5, 5, 4},
    {7, 6, 5, 5, 5, 5}
  };

  private static final int[] NINE_BALL_TARGETS = {14, 19, 25, 31, 38, 46, 55, 65, 75};

  private static final int[][] NINE_BALL_LOSER_THRESHOLDS = {
    {3, 4, 5, 7, 8, 9, 11, 12},
    {4, 6, 8, 9, 11, 12, 14, 16},
    {5, 7, 10, 12, 15, 17, 20, 22},
    {6, 9, 12, 15, 19, 22, 25, 28},
    {7, 11, 15, 19, 23, 27, 30, 34},
    {9, 13, 18, 23, 28, 32, 37, 41},
    {11, 16, 22, 27, 33, 38, 44, 50},
    {14, 20, 27, 33, 40, 46, 53, 59},
    {18, 25, 32, 39, 47, 54, 61, 68}
  };

  private ApaRaceCharts() {}

  /**
   * Computes the official APA 8-Ball Games-Must-Win race targets for two players.
   *
   * @param skillLevelOne player 1 skill level ({@code 2..7})
   * @param skillLevelTwo player 2 skill level ({@code 2..7})
   * @return 2-element array {@code [p1TargetRacks, p2TargetRacks]}
   */
  public static int[] eightBallRace(int skillLevelOne, int skillLevelTwo) {
    int sl1 =
        ValidationUtils.requireRange(
            skillLevelOne,
            ToolboxConstants.EIGHT_BALL_MIN_SL,
            ToolboxConstants.EIGHT_BALL_MAX_SL,
            "skillLevelOne");
    int sl2 =
        ValidationUtils.requireRange(
            skillLevelTwo,
            ToolboxConstants.EIGHT_BALL_MIN_SL,
            ToolboxConstants.EIGHT_BALL_MAX_SL,
            "skillLevelTwo");
    int row = sl1 - ToolboxConstants.EIGHT_BALL_MIN_SL;
    int col = sl2 - ToolboxConstants.EIGHT_BALL_MIN_SL;
    return new int[] {EIGHT_BALL_P1_RACES[row][col], EIGHT_BALL_P1_RACES[col][row]};
  }

  /**
   * Returns the official APA 9-Ball points needed to win for {@code skillLevel}.
   *
   * @param skillLevel player skill level ({@code 1..9})
   * @return target ball points ({@code 14..75})
   */
  public static int nineBallTargetPoints(int skillLevel) {
    int sl =
        ValidationUtils.requireRange(
            skillLevel,
            ToolboxConstants.NINE_BALL_MIN_SL,
            ToolboxConstants.NINE_BALL_MAX_SL,
            "skillLevel");
    return NINE_BALL_TARGETS[sl - ToolboxConstants.NINE_BALL_MIN_SL];
  }

  /**
   * Resolves the official APA 9-Ball {@code 20-0} match-point split from the loser's SL and points.
   *
   * @param loserSkillLevel losing player's skill level ({@code 1..9})
   * @param loserBallPoints total ball points scored by the losing player ({@code >= 0})
   * @return 2-element array {@code [winnerMatchPoints, loserMatchPoints]} summing to {@code 20}
   */
  public static int[] nineBallMatchPoints(int loserSkillLevel, int loserBallPoints) {
    int sl =
        ValidationUtils.requireRange(
            loserSkillLevel,
            ToolboxConstants.NINE_BALL_MIN_SL,
            ToolboxConstants.NINE_BALL_MAX_SL,
            "loserSkillLevel");
    int points = ValidationUtils.requireNonNegative(loserBallPoints, "loserBallPoints");
    int[] cutoffs = NINE_BALL_LOSER_THRESHOLDS[sl - ToolboxConstants.NINE_BALL_MIN_SL];
    int loserMatchPts = 0;
    for (int cutoff : cutoffs) {
      if (points >= cutoff) {
        loserMatchPts++;
      }
    }
    int winnerMatchPts = ToolboxConstants.NINE_BALL_TOTAL_MATCH_POINTS - loserMatchPts;
    return new int[] {winnerMatchPts, loserMatchPts};
  }

  /**
   * Returns the minimum loser ball-point thresholds yielding {@code 1..8} loser match points.
   *
   * @param skillLevel losing player skill level ({@code 1..9})
   * @return defensive copy of the 8 thresholds
   */
  public static int[] nineBallThresholdRow(int skillLevel) {
    int sl =
        ValidationUtils.requireRange(
            skillLevel,
            ToolboxConstants.NINE_BALL_MIN_SL,
            ToolboxConstants.NINE_BALL_MAX_SL,
            "skillLevel");
    return NINE_BALL_LOSER_THRESHOLDS[sl - ToolboxConstants.NINE_BALL_MIN_SL].clone();
  }

  /**
   * Returns timeouts allowed per rack for the given APA skill level.
   *
   * @param skillLevel player skill level ({@code 1..9})
   * @return {@code 2} for SL &lt;= 3, {@code 1} for SL &gt;= 4
   */
  public static int timeoutsForSkillLevel(int skillLevel) {
    int sl =
        ValidationUtils.requireRange(
            skillLevel,
            ToolboxConstants.NINE_BALL_MIN_SL,
            ToolboxConstants.NINE_BALL_MAX_SL,
            "skillLevel");
    return sl <= ToolboxConstants.TIMEOUT_THRESHOLD_SL
        ? ToolboxConstants.TIMEOUTS_LOW_SL
        : ToolboxConstants.TIMEOUTS_HIGH_SL;
  }
}
