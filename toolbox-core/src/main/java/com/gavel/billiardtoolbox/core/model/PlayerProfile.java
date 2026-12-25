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

  /** Validates fields for a saved player profile and rejects reserved generic sentinel values. */
  public PlayerProfile {
    id = ValidationUtils.requireId(id, "PlayerProfile.id");
    if (isGenericId(id)) {
      throw new IllegalArgumentException(
          "Reserved player ID cannot be saved as a profile: " + ToolboxConstants.GENERIC_PLAYER_ID);
    }
    name =
        ValidationUtils.requireSingleLine(
            name, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "PlayerProfile.name");
    if (isReservedGenericName(name)) {
      throw new IllegalArgumentException(
          "Reserved player profile name: " + ToolboxConstants.GENERIC_PLAYER_NAME);
    }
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

  /**
   * Returns true if {@code profileId} identifies the built-in untracked {@code generic} player.
   *
   * @param profileId nullable player profile ID
   * @return true when {@code profileId} equals {@link ToolboxConstants#GENERIC_PLAYER_ID}
   */
  public static boolean isGenericId(String profileId) {
    return profileId != null
        && ToolboxConstants.GENERIC_PLAYER_ID.equalsIgnoreCase(profileId.trim());
  }

  /**
   * Returns true if {@code name} matches the reserved {@code Generic} opponent display name.
   *
   * @param name candidate player name
   * @return true when reserved
   */
  public static boolean isReservedGenericName(String name) {
    return name != null && ToolboxConstants.GENERIC_PLAYER_NAME.equalsIgnoreCase(name.trim());
  }

  /**
   * Canonicalizes any case variant of {@code "generic"} to {@link
   * ToolboxConstants#GENERIC_PLAYER_ID}; leaves other IDs unchanged.
   *
   * @param profileId nullable profile ID
   * @return canonical profile ID or original value
   */
  public static String normalizeProfileId(String profileId) {
    return isGenericId(profileId) ? ToolboxConstants.GENERIC_PLAYER_ID : profileId;
  }
}
