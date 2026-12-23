/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Atomic persisted snapshot of the Shot Clock, Coaching Timeout, and Elapsed Match Timer enabling
 * exact recovery across screen rotation and Android process death.
 */
public record ShotClockPersistedState(
    int shotDurationSeconds,
    long remainingMillisAtAnchor,
    boolean running,
    boolean timeoutMode,
    Instant shotAnchorInstant,
    int activePlayer,
    int p1ExtensionsUsed,
    int p2ExtensionsUsed,
    long matchElapsedMillisAtAnchor,
    boolean matchTimerRunning,
    Instant matchAnchorInstant) {

  /** Validates persisted timer bounds and non-null anchor timestamps. */
  public ShotClockPersistedState {
    shotDurationSeconds =
        ValidationUtils.requireRange(
            shotDurationSeconds,
            ToolboxConstants.MIN_SHOT_SECONDS,
            ToolboxConstants.MAX_SHOT_SECONDS,
            "shotDurationSeconds");
    if (remainingMillisAtAnchor < 0L) {
      throw new IllegalArgumentException("remainingMillisAtAnchor must not be negative");
    }
    shotAnchorInstant = Objects.requireNonNull(shotAnchorInstant, "shotAnchorInstant");
    activePlayer = ValidationUtils.requirePlayerNumber(activePlayer, "activePlayer");
    p1ExtensionsUsed = ValidationUtils.requireNonNegative(p1ExtensionsUsed, "p1ExtensionsUsed");
    p2ExtensionsUsed = ValidationUtils.requireNonNegative(p2ExtensionsUsed, "p2ExtensionsUsed");
    if (matchElapsedMillisAtAnchor < 0L) {
      throw new IllegalArgumentException("matchElapsedMillisAtAnchor must not be negative");
    }
    matchAnchorInstant = Objects.requireNonNull(matchAnchorInstant, "matchAnchorInstant");
  }
}
