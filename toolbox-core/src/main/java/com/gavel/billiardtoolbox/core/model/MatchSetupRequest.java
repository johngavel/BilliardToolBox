/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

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
    boolean shotClockEnabled,
    LocalDate sessionDate,
    String notes) {

  /** Backward-compatible setup constructor with inline Shot Clock disabled by default. */
  public MatchSetupRequest(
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
    this(
        discipline,
        ghostBallCount,
        tableSize,
        playerOneProfileId,
        playerTwoProfileId,
        playerOneName,
        playerTwoName,
        playerOneSkillLevel,
        playerTwoSkillLevel,
        customTargetOne,
        customTargetTwo,
        startingBreakerPlayer,
        tpaEnabled,
        false,
        sessionDate,
        notes);
  }

  /** Validates match setup values cleanly at boundary. */
  public MatchSetupRequest {
    discipline = Objects.requireNonNull(discipline, "discipline");
    playerOneProfileId = PlayerProfile.normalizeProfileId(playerOneProfileId);
    playerTwoProfileId = PlayerProfile.normalizeProfileId(playerTwoProfileId);
    if (discipline == Discipline.PLAY_THE_GHOST && PlayerProfile.isGenericId(playerOneProfileId)) {
      throw new IllegalArgumentException(
          "Generic player ID is not allowed in Play-the-Ghost solo mode");
    }
    if (discipline != Discipline.PLAY_THE_GHOST
        && playerOneProfileId != null
        && playerOneProfileId.equals(playerTwoProfileId)) {
      throw new IllegalArgumentException(
          "Player 1 and Player 2 cannot use the same player profile");
    }
    playerOneName =
        PlayerProfile.isGenericId(playerOneProfileId)
            ? ToolboxConstants.GENERIC_PLAYER_NAME
            : ValidationUtils.requireSingleLine(
                playerOneName, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "playerOneName");
    playerTwoName =
        PlayerProfile.isGenericId(playerTwoProfileId)
            ? ToolboxConstants.GENERIC_PLAYER_NAME
            : ValidationUtils.requireSingleLine(
                playerTwoName, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "playerTwoName");
    startingBreakerPlayer =
        ValidationUtils.requireRange(startingBreakerPlayer, 0, 2, "startingBreakerPlayer");
    sessionDate = Objects.requireNonNull(sessionDate, "sessionDate");
    notes = ValidationUtils.normalizeNotes(notes);
  }

  /**
   * Builds the initial {@link MatchRecord} for an APA 8-Ball or 9-Ball match from this setup.
   *
   * @param p1 initialized Player 1 slot
   * @param p2 initialized Player 2 slot
   * @param rackState initial 9-Ball rack state (or null for 8-Ball)
   * @param now creation timestamp
   * @return initialized active match record
   */
  public MatchRecord toInitialRecord(
      PlayerSlot p1, PlayerSlot p2, NineBallRackState rackState, Instant now) {
    boolean lagPending = startingBreakerPlayer == 0;
    int starter = lagPending ? 1 : startingBreakerPlayer;
    return new MatchRecord(
        UUID.randomUUID().toString(),
        discipline,
        null,
        0,
        tableSize,
        p1,
        p2,
        starter,
        starter,
        startingBreakerPlayer,
        lagPending,
        1,
        0,
        rackState,
        List.of(),
        List.of(),
        tpaEnabled,
        shotClockEnabled,
        List.of(),
        0L,
        false,
        false,
        0,
        notes,
        sessionDate,
        now,
        now);
  }
}
