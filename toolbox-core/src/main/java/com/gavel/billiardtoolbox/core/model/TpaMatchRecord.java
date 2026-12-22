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
    playerTwoName = playerTwoName == null ? "" : playerTwoName.trim();
    if (!soloMode && playerTwoName.isEmpty()) {
      throw new IllegalArgumentException("playerTwoName must not be blank in 2-player TPA mode");
    }
    playerOneScore = ValidationUtils.requireNonNegative(playerOneScore, "playerOneScore");
    playerTwoScore = ValidationUtils.requireNonNegative(playerTwoScore, "playerTwoScore");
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
}
