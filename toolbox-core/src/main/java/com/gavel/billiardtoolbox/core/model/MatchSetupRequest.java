/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.LocalDate;
import java.util.Objects;

/** Setup parameters for starting a new APA 8-Ball, APA 9-Ball, or Play-the-Ghost match. */
public record MatchSetupRequest(
    Discipline discipline,
    Integer ghostBallCount,
    TableSize tableSize,
    String playerOneProfileId,
    String playerTwoProfileId,
    String playerOneName,
    String playerTwoName,
    int playerOneSkillLevel,
    int playerTwoSkillLevel,
    Integer customTargetOne,
    Integer customTargetTwo,
    int startingBreakerPlayer,
    boolean tpaEnabled,
    LocalDate sessionDate,
    String notes) {

  /** Validates match setup values cleanly at boundary. */
  public MatchSetupRequest {
    discipline = Objects.requireNonNull(discipline, "discipline");
    playerOneName =
        ValidationUtils.requireSingleLine(
            playerOneName, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "playerOneName");
    playerTwoName =
        ValidationUtils.requireSingleLine(
            playerTwoName, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "playerTwoName");
    startingBreakerPlayer =
        ValidationUtils.requirePlayerNumber(startingBreakerPlayer, "startingBreakerPlayer");
    sessionDate = Objects.requireNonNull(sessionDate, "sessionDate");
    notes = ValidationUtils.normalizeNotes(notes);
  }
}
