/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/** Persisted break shot log entry used for standalone practice and Scorekeeper diagnostics. */
public record BreakLogEntry(
    String id,
    String linkedMatchId,
    String playerProfileId,
    String playerName,
    Discipline discipline,
    TableSize tableSize,
    int ballsMade,
    boolean wetBreak,
    boolean instantMoneyBallWin,
    BreakControl cueBallControl,
    String notes,
    LocalDate sessionDate,
    Instant recordedAt,
    Instant updatedAt) {

  /** Validates break log fields. */
  public BreakLogEntry {
    id = ValidationUtils.requireId(id, "BreakLogEntry.id");
    if (PlayerProfile.isGenericId(playerProfileId)) {
      throw new IllegalArgumentException("Generic player ID is not tracked in Break Logs");
    }
    playerName =
        ValidationUtils.requireSingleLine(
            playerName, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "BreakLogEntry.playerName");
    discipline = Objects.requireNonNull(discipline, "discipline");
    cueBallControl = Objects.requireNonNull(cueBallControl, "cueBallControl");
    ballsMade =
        ValidationUtils.requireRange(ballsMade, 0, ToolboxConstants.TEN_BALL_NUMBER, "ballsMade");
    boolean expectedWet = ballsMade > 0 && cueBallControl != BreakControl.SCRATCH;
    if (wetBreak != expectedWet) {
      throw new IllegalArgumentException(
          "wetBreak must equal (ballsMade > 0 && cueBallControl != SCRATCH)");
    }
    if (instantMoneyBallWin && (ballsMade == 0 || cueBallControl == BreakControl.SCRATCH)) {
      throw new IllegalArgumentException(
          "Instant money-ball win requires at least 1 ball made without scratching");
    }
    notes = ValidationUtils.normalizeNotes(notes);
    sessionDate = Objects.requireNonNull(sessionDate, "sessionDate");
    recordedAt = Objects.requireNonNull(recordedAt, "recordedAt");
    updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
  }
}
