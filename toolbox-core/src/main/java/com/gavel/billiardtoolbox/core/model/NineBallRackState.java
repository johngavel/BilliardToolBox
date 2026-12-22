/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable snapshot of object balls {@code 1..9} in an APA 9-Ball rack guaranteeing the 10-point
 * total rack invariant and keeping the 9-ball spotted ({@link BallStatus#UNPOCKETED}) on fouls.
 */
public record NineBallRackState(List<BallStatus> ballStatuses) {

  /** Validates the 9-ball status list and enforces that the 9-ball cannot be dead. */
  public NineBallRackState {
    Objects.requireNonNull(ballStatuses, "ballStatuses");
    if (ballStatuses.size() != ToolboxConstants.NINE_BALL_NUMBER) {
      throw new IllegalArgumentException(
          "NineBallRackState requires exactly 9 balls, got " + ballStatuses.size());
    }
    List<BallStatus> copy = new ArrayList<>(ballStatuses);
    if (copy.get(ToolboxConstants.NINE_BALL_NUMBER - 1) == BallStatus.DEAD) {
      throw new IllegalArgumentException("9-ball spots on a foul and cannot be marked DEAD");
    }
    ballStatuses = Collections.unmodifiableList(copy);
  }

  /**
   * Creates a fresh rack with all balls {@code 1..9} unpocketed.
   *
   * @return fresh rack state
   */
  public static NineBallRackState freshRack() {
    List<BallStatus> initial =
        new ArrayList<>(
            Collections.nCopies(ToolboxConstants.NINE_BALL_NUMBER, BallStatus.UNPOCKETED));
    return new NineBallRackState(initial);
  }

  /**
   * Returns a copy with ball {@code ballNumber} ({@code 1..9}) updated to {@code status}. If {@code
   * ballNumber == 9} and {@code status == BallStatus.DEAD}, the 9-ball spots back to {@link
   * BallStatus#UNPOCKETED} per official APA rules.
   *
   * @param ballNumber ball index {@code 1..9}
   * @param status new status
   * @return updated rack state
   */
  public NineBallRackState withBallStatus(int ballNumber, BallStatus status) {
    int ball =
        ValidationUtils.requireRange(
            ballNumber,
            ToolboxConstants.OBJECT_BALL_MIN,
            ToolboxConstants.NINE_BALL_NUMBER,
            "ball");
    Objects.requireNonNull(status, "status");
    BallStatus effective =
        (ball == ToolboxConstants.NINE_BALL_NUMBER && status == BallStatus.DEAD)
            ? BallStatus.UNPOCKETED
            : status;
    List<BallStatus> next = new ArrayList<>(ballStatuses);
    next.set(ball - 1, effective);
    return new NineBallRackState(next);
  }

  /**
   * Returns status of ball {@code 1..9}.
   *
   * @param ballNumber ball number ({@code 1..9})
   * @return ball status
   */
  public BallStatus statusOf(int ballNumber) {
    int ball =
        ValidationUtils.requireRange(
            ballNumber,
            ToolboxConstants.OBJECT_BALL_MIN,
            ToolboxConstants.NINE_BALL_NUMBER,
            "ball");
    return ballStatuses.get(ball - 1);
  }

  /**
   * Returns total rack points credited to Player 1.
   *
   * @return Player 1 rack points
   */
  public int playerOnePoints() {
    return sumPointsFor(BallStatus.PLAYER_ONE);
  }

  /**
   * Returns total rack points credited to Player 2.
   *
   * @return Player 2 rack points
   */
  public int playerTwoPoints() {
    return sumPointsFor(BallStatus.PLAYER_TWO);
  }

  /**
   * Returns total dead-ball points marked on balls {@code 1..8}.
   *
   * @return dead-ball points
   */
  public int deadPoints() {
    return sumPointsFor(BallStatus.DEAD);
  }

  /**
   * Returns unpocketed live points remaining on the table.
   *
   * @return remaining unpocketed points
   */
  public int remainingPoints() {
    return sumPointsFor(BallStatus.UNPOCKETED);
  }

  /**
   * Returns true once the 9-ball has been pocketed by either player.
   *
   * @return true if rack finished via pocketing the 9-ball
   */
  public boolean isNinePocketed() {
    BallStatus nine = statusOf(ToolboxConstants.NINE_BALL_NUMBER);
    return nine == BallStatus.PLAYER_ONE || nine == BallStatus.PLAYER_TWO;
  }

  private int sumPointsFor(BallStatus target) {
    int sum = 0;
    for (int i = 0; i < ballStatuses.size(); i++) {
      if (ballStatuses.get(i) == target) {
        sum += (i == ToolboxConstants.NINE_BALL_NUMBER - 1) ? 2 : 1;
      }
    }
    return sum;
  }
}
