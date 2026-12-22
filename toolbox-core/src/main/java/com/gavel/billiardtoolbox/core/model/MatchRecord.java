/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Persisted individual practice match record across APA 8-Ball, APA 9-Ball, and Play-the-Ghost. */
public record MatchRecord(
    String id,
    Discipline discipline,
    Integer ghostBallCount,
    TableSize tableSize,
    PlayerSlot playerOne,
    PlayerSlot playerTwo,
    int activePlayer,
    int breakerPlayer,
    int lagWinnerPlayer,
    boolean lagPending,
    int currentRackNumber,
    int inningCount,
    NineBallRackState nineBallRackState,
    List<RackRecord> rackHistory,
    List<StepUpMilestone> stepUpMilestones,
    boolean tpaEnabled,
    List<TpaInningEntry> tpaInnings,
    long elapsedMillis,
    boolean completed,
    boolean endedEarly,
    int winnerPlayer,
    String notes,
    LocalDate sessionDate,
    Instant startedAt,
    Instant updatedAt) {

  /** Validates match invariants and ensures defensive immutable copies. */
  public MatchRecord {
    id = ValidationUtils.requireId(id, "MatchRecord.id");
    discipline = Objects.requireNonNull(discipline, "discipline");
    playerOne = Objects.requireNonNull(playerOne, "playerOne");
    playerTwo = Objects.requireNonNull(playerTwo, "playerTwo");
    activePlayer = ValidationUtils.requirePlayerNumber(activePlayer, "activePlayer");
    breakerPlayer = ValidationUtils.requirePlayerNumber(breakerPlayer, "breakerPlayer");
    lagWinnerPlayer = ValidationUtils.requireRange(lagWinnerPlayer, 0, 2, "lagWinnerPlayer");
    currentRackNumber = ValidationUtils.requirePositive(currentRackNumber, "currentRackNumber");
    inningCount = ValidationUtils.requireNonNegative(inningCount, "inningCount");
    winnerPlayer = ValidationUtils.requireRange(winnerPlayer, 0, 2, "winnerPlayer");
    rackHistory = rackHistory == null ? List.of() : List.copyOf(rackHistory);
    stepUpMilestones = stepUpMilestones == null ? List.of() : List.copyOf(stepUpMilestones);
    tpaInnings = tpaInnings == null ? List.of() : List.copyOf(tpaInnings);
    notes = ValidationUtils.normalizeNotes(notes);
    sessionDate = Objects.requireNonNull(sessionDate, "sessionDate");
    startedAt = Objects.requireNonNull(startedAt, "startedAt");
    updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
  }

  /** Returns Player 1 profile UUID (nullable). */
  public String playerOneProfileId() {
    return playerOne.profileId();
  }

  /** Returns Player 2 profile UUID (nullable). */
  public String playerTwoProfileId() {
    return playerTwo.profileId();
  }

  /** Returns Player 1 display name. */
  public String playerOneName() {
    return playerOne.name();
  }

  /** Returns Player 2 display name. */
  public String playerTwoName() {
    return playerTwo.name();
  }

  /** Returns Player 1 skill level. */
  public int playerOneSkillLevel() {
    return playerOne.skillLevel();
  }

  /** Returns Player 2 skill level. */
  public int playerTwoSkillLevel() {
    return playerTwo.skillLevel();
  }

  /** Returns Player 1 target score/racks. */
  public int playerOneTarget() {
    return playerOne.target();
  }

  /** Returns Player 2 target score/racks. */
  public int playerTwoTarget() {
    return playerTwo.target();
  }

  /** Returns Player 1 current score/racks. */
  public int playerOneScore() {
    return playerOne.score();
  }

  /** Returns Player 2 current score/racks. */
  public int playerTwoScore() {
    return playerTwo.score();
  }

  /** Returns Player 1 APA match points. */
  public int playerOneMatchPoints() {
    return playerOne.matchPoints();
  }

  /** Returns Player 2 APA match points. */
  public int playerTwoMatchPoints() {
    return playerTwo.matchPoints();
  }

  /** Returns Player 1 defensive shot count. */
  public int playerOneDefenses() {
    return playerOne.defenses();
  }

  /** Returns Player 2 defensive shot count. */
  public int playerTwoDefenses() {
    return playerTwo.defenses();
  }

  /** Returns Player 1 Break &amp; Runs. */
  public int playerOneBreakAndRuns() {
    return playerOne.breakAndRuns();
  }

  /** Returns Player 2 Break &amp; Runs. */
  public int playerTwoBreakAndRuns() {
    return playerTwo.breakAndRuns();
  }

  /** Returns Player 1 8OB/9OS/Snap wins. */
  public int playerOneSnapWins() {
    return playerOne.snapWins();
  }

  /** Returns Player 2 8OB/9OS/Snap wins. */
  public int playerTwoSnapWins() {
    return playerTwo.snapWins();
  }

  /** Returns Player 1 timeouts used in current rack. */
  public int timeoutsUsedThisRackP1() {
    return playerOne.timeoutsUsedThisRack();
  }

  /** Returns Player 2 timeouts used in current rack. */
  public int timeoutsUsedThisRackP2() {
    return playerTwo.timeoutsUsedThisRack();
  }

  /**
   * Resolves the opening lag winner (`1` or `2`), setting who breaks and shoots first in Rack 1.
   *
   * @param winner player closest to the head rail (`1` or `2`)
   * @param now timestamp
   * @return updated match ready for Rack 1
   */
  public MatchRecord withLagWinner(int winner, Instant now) {
    int chosen = ValidationUtils.requirePlayerNumber(winner, "winner");
    return new MatchRecord(
        id,
        discipline,
        ghostBallCount,
        tableSize,
        playerOne,
        playerTwo,
        chosen,
        chosen,
        chosen,
        false,
        currentRackNumber,
        inningCount,
        nineBallRackState,
        rackHistory,
        stepUpMilestones,
        tpaEnabled,
        tpaInnings,
        elapsedMillis,
        completed,
        endedEarly,
        winnerPlayer,
        notes,
        sessionDate,
        startedAt,
        now);
  }

  /**
   * Returns a copy with updated player slots, active turn, and timestamp.
   *
   * @param nextP1 updated Player 1 slot
   * @param nextP2 updated Player 2 slot
   * @param nextActive updated active player
   * @param nextInnings updated inning count
   * @param now timestamp
   * @return updated record
   */
  public MatchRecord withPlayersAndTurns(
      PlayerSlot nextP1, PlayerSlot nextP2, int nextActive, int nextInnings, Instant now) {
    return new MatchRecord(
        id,
        discipline,
        ghostBallCount,
        tableSize,
        nextP1,
        nextP2,
        nextActive,
        breakerPlayer,
        lagWinnerPlayer,
        lagPending,
        currentRackNumber,
        nextInnings,
        nineBallRackState,
        rackHistory,
        stepUpMilestones,
        tpaEnabled,
        tpaInnings,
        elapsedMillis,
        completed,
        endedEarly,
        winnerPlayer,
        notes,
        sessionDate,
        startedAt,
        now);
  }

  /**
   * Returns a copy with updated metadata and elapsed milliseconds.
   *
   * @param elapsed updated elapsed millis
   * @param date updated session date
   * @param newNotes updated notes
   * @param now timestamp
   * @return updated record
   */
  public MatchRecord withMetadata(long elapsed, LocalDate date, String newNotes, Instant now) {
    return new MatchRecord(
        id,
        discipline,
        ghostBallCount,
        tableSize,
        playerOne,
        playerTwo,
        activePlayer,
        breakerPlayer,
        lagWinnerPlayer,
        lagPending,
        currentRackNumber,
        inningCount,
        nineBallRackState,
        rackHistory,
        stepUpMilestones,
        tpaEnabled,
        tpaInnings,
        elapsed,
        completed,
        endedEarly,
        winnerPlayer,
        newNotes,
        date,
        startedAt,
        now);
  }

  /**
   * Returns a copy after promoting a 9-Ball winner's skill level (+1 SL) and logging the milestone.
   *
   * @param nextP1 updated Player 1 slot
   * @param nextP2 updated Player 2 slot
   * @param milestones updated step-up milestones
   * @param now timestamp
   * @return resumed active match record
   */
  public MatchRecord withStepUp(
      PlayerSlot nextP1, PlayerSlot nextP2, List<StepUpMilestone> milestones, Instant now) {
    return new MatchRecord(
        id,
        discipline,
        ghostBallCount,
        tableSize,
        nextP1,
        nextP2,
        activePlayer,
        breakerPlayer,
        lagWinnerPlayer,
        lagPending,
        currentRackNumber,
        inningCount,
        nineBallRackState,
        rackHistory,
        milestones,
        tpaEnabled,
        tpaInnings,
        elapsedMillis,
        false,
        false,
        0,
        notes,
        sessionDate,
        startedAt,
        now);
  }

  /**
   * Returns a copy archived (completed or saved early) with updated metadata.
   *
   * @param date final session date
   * @param newNotes final notes
   * @param isCompleted completed flag
   * @param isEarly ended early flag
   * @param now timestamp
   * @return finalized match record
   */
  public MatchRecord withArchiveStatus(
      LocalDate date, String newNotes, boolean isCompleted, boolean isEarly, Instant now) {
    return new MatchRecord(
        id,
        discipline,
        ghostBallCount,
        tableSize,
        playerOne,
        playerTwo,
        activePlayer,
        breakerPlayer,
        lagWinnerPlayer,
        lagPending,
        currentRackNumber,
        inningCount,
        nineBallRackState,
        rackHistory,
        stepUpMilestones,
        tpaEnabled,
        tpaInnings,
        elapsedMillis,
        isCompleted,
        isEarly,
        winnerPlayer,
        newNotes,
        date,
        startedAt,
        now);
  }
}
