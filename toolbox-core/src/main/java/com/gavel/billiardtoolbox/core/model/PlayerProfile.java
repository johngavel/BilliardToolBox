/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Saved local player profile enabling one-tap setup and dynamic name synchronization across
 * history.
 */
public record PlayerProfile(
    String id,
    String name,
    int eightBallSl,
    int nineBallSl,
    boolean primaryUser,
    Instant updatedAt) {

  /** Validates fields for a saved player profile. */
  public PlayerProfile {
    id = ValidationUtils.requireId(id, "PlayerProfile.id");
    name =
        ValidationUtils.requireSingleLine(
            name, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "PlayerProfile.name");
    eightBallSl =
        ValidationUtils.requireRange(
            eightBallSl,
            ToolboxConstants.EIGHT_BALL_MIN_SL,
            ToolboxConstants.EIGHT_BALL_MAX_SL,
            "eightBallSl");
    nineBallSl =
        ValidationUtils.requireRange(
            nineBallSl,
            ToolboxConstants.NINE_BALL_MIN_SL,
            ToolboxConstants.NINE_BALL_MAX_SL,
            "nineBallSl");
    updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
  }
}
