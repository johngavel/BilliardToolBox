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
    int ghostBreakScratches,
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
    boolean shotClockEnabled,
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
    ghostBreakScratches =
        ValidationUtils.requireNonNegative(ghostBreakScratches, "ghostBreakScratches");
    playerOne = Objects.requireNonNull(playerOne, "playerOne");
    playerTwo = Objects.requireNonNull(playerTwo, "playerTwo");
    activePlayer = ValidationUtils.requirePlayerNumber(activePlayer, "activePlayer");
    breakerPlayer = ValidationUtils.requirePlayerNumber(breakerPlayer, "breakerPlayer");
    lagWinnerPlayer = ValidationUtils.requireRange(lagWinnerPlayer, 0, 2, "lagWinnerPlayer");
    currentRackNumber = ValidationUtils.requirePositive(currentRackNumber, "currentRackNumber");
    inningCount = ValidationUtils.requireNonNegative(inningCount, "inningCount");
    elapsedMillis = ValidationUtils.requireNonNegative(elapsedMillis, "elapsedMillis");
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

  /** Returns the bottom-of-inning player (the lag loser; defaults to Player 2). */
  public int bottomInningPlayer() {
    return lagWinnerPlayer == 2 ? 1 : 2;
  }

  /**
   * Resolves the opening lag winner ({@code 1} or {@code 2}), setting who breaks first in Rack 1.
   *
   * @param winner player closest to the head rail ({@code 1} or {@code 2})
   * @param now timestamp
   * @return updated match ready for Rack 1
   */
  public MatchRecord withLagWinner(int winner, Instant now) {
    int chosen = ValidationUtils.requirePlayerNumber(winner, "winner");
    return new MatchRecord(
        id,
        discipline,
        ghostBallCount,
        ghostBreakScratches,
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
        shotClockEnabled,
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

  /** Returns a copy with updated player slots, active turn, innings, and timestamp. */
  public MatchRecord withPlayersAndTurns(
      PlayerSlot nextP1, PlayerSlot nextP2, int nextActive, int nextInnings, Instant now) {
    return new MatchRecord(
        id,
        discipline,
        ghostBallCount,
        ghostBreakScratches,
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
        shotClockEnabled,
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

  /** Returns a copy with updated elapsed millis, session date, and notes. */
  public MatchRecord withMetadata(long elapsed, LocalDate date, String newNotes, Instant now) {
    return new MatchRecord(
        id,
        discipline,
        ghostBallCount,
        ghostBreakScratches,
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
        shotClockEnabled,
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

  /** Returns a copy after promoting a 9-Ball winner's SL (+1) and logging the milestone. */
  public MatchRecord withStepUp(
      PlayerSlot nextP1,
      PlayerSlot nextP2,
      int nextRackNumber,
      List<StepUpMilestone> milestones,
      Instant now) {
    return new MatchRecord(
        id,
        discipline,
        ghostBallCount,
        ghostBreakScratches,
        tableSize,
        nextP1,
        nextP2,
        activePlayer,
        breakerPlayer,
        lagWinnerPlayer,
        lagPending,
        nextRackNumber,
        inningCount,
        nineBallRackState,
        rackHistory,
        milestones,
        tpaEnabled,
        shotClockEnabled,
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

  /** Returns a copy archived (completed or saved early) with updated metadata. */
  public MatchRecord withArchiveStatus(
      LocalDate date, String newNotes, boolean isCompleted, boolean isEarly, Instant now) {
    boolean finalCompleted = !isEarly && isCompleted;
    int finalWinner = isEarly ? 0 : winnerPlayer;
    PlayerSlot archivedP1 =
        isEarly ? playerOne.withScoreAndMatchPoints(playerOne.score(), 0) : playerOne;
    PlayerSlot archivedP2 =
        isEarly ? playerTwo.withScoreAndMatchPoints(playerTwo.score(), 0) : playerTwo;
    return new MatchRecord(
        id,
        discipline,
        ghostBallCount,
        ghostBreakScratches,
        tableSize,
        archivedP1,
        archivedP2,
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
        shotClockEnabled,
        tpaInnings,
        elapsedMillis,
        finalCompleted,
        isEarly,
        finalWinner,
        newNotes,
        date,
        startedAt,
        now);
  }

  /** Returns a copy with linked TPA detached after the linked TPA record was deleted. */
  public MatchRecord withTpaDetached(Instant now) {
    return new MatchRecord(
        id,
        discipline,
        ghostBallCount,
        ghostBreakScratches,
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
        false,
        shotClockEnabled,
        List.of(),
        elapsedMillis,
        completed,
        endedEarly,
        winnerPlayer,
        notes,
        sessionDate,
        startedAt,
        now);
  }
}
