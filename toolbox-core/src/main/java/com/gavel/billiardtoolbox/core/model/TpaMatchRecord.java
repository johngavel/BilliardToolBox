/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Saved Accu-Stats TPA match log supporting standalone solo, standalone 1v1, and APA linked
 * sessions.
 */
public record TpaMatchRecord(
    String id,
    String linkedMatchId,
    TpaSourceType sourceType,
    String disciplineLabel,
    TableSize tableSize,
    String playerOneProfileId,
    String playerTwoProfileId,
    String playerOneName,
    String playerTwoName,
    int playerOneScore,
    int playerTwoScore,
    Integer raceTarget,
    int startingBreakerPlayer,
    int activePlayer,
    int currentRackNumber,
    int currentInningNumber,
    List<TpaInningEntry> innings,
    boolean soloMode,
    boolean endedEarly,
    boolean completed,
    String notes,
    LocalDate sessionDate,
    Instant startedAt,
    Instant updatedAt) {

  /** Validates fields and creates an unmodifiable inning list copy. */
  public TpaMatchRecord {
    id = ValidationUtils.requireId(id, "TpaMatchRecord.id");
    sourceType = Objects.requireNonNull(sourceType, "sourceType");
    disciplineLabel =
        ValidationUtils.requireSingleLine(
            disciplineLabel, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "disciplineLabel");
    playerOneName =
        ValidationUtils.requireSingleLine(
            playerOneName, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "playerOneName");
    playerTwoName =
        soloMode
            ? (playerTwoName == null ? "" : playerTwoName.trim())
            : ValidationUtils.requireSingleLine(
                playerTwoName, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "playerTwoName");
    playerOneScore = ValidationUtils.requireNonNegative(playerOneScore, "playerOneScore");
    playerTwoScore = ValidationUtils.requireNonNegative(playerTwoScore, "playerTwoScore");
    if (raceTarget != null) {
      raceTarget = ValidationUtils.requirePositive(raceTarget, "raceTarget");
    }
    startingBreakerPlayer =
        startingBreakerPlayer == 0
            ? 1
            : ValidationUtils.requirePlayerNumber(startingBreakerPlayer, "startingBreakerPlayer");
    activePlayer = ValidationUtils.requirePlayerNumber(activePlayer, "activePlayer");
    currentRackNumber = ValidationUtils.requirePositive(currentRackNumber, "currentRackNumber");
    currentInningNumber =
        ValidationUtils.requirePositive(currentInningNumber, "currentInningNumber");
    innings = innings == null ? List.of() : List.copyOf(innings);
    notes = ValidationUtils.normalizeNotes(notes);
    sessionDate = Objects.requireNonNull(sessionDate, "sessionDate");
    startedAt = Objects.requireNonNull(startedAt, "startedAt");
    updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
  }

  /**
   * Builds a linked {@link TpaMatchRecord} snapshot from a combined APA 8-Ball or 9-Ball match.
   *
   * @param match source APA match
   * @param now archive timestamp
   * @return linked TPA log record
   */
  public static TpaMatchRecord fromLinkedMatch(MatchRecord match, Instant now) {
    TpaSourceType source =
        match.discipline() == Discipline.APA_EIGHT_BALL
            ? TpaSourceType.APA_EIGHT_BALL
            : TpaSourceType.APA_NINE_BALL;
    int starter = match.lagWinnerPlayer() == 2 ? 2 : 1;
    return new TpaMatchRecord(
        "tpa-" + match.id(),
        match.id(),
        source,
        match.discipline().label(),
        match.tableSize(),
        match.playerOneProfileId(),
        match.playerTwoProfileId(),
        match.playerOneName(),
        match.playerTwoName(),
        match.playerOneScore(),
        match.playerTwoScore(),
        null,
        starter,
        match.activePlayer(),
        match.currentRackNumber(),
        Math.max(1, match.inningCount()),
        match.tpaInnings(),
        false,
        match.endedEarly(),
        match.completed(),
        match.notes(),
        match.sessionDate(),
        match.startedAt(),
        now);
  }
}
