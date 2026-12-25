/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.Objects;

/**
 * Snapshot entry on the session undo stack storing the prior match state, turn-start 9-ball rack
 * snapshot, break-turn flag, and rack-start baseline.
 */
public record MatchAction(
    String description,
    MatchRecord previousState,
    NineBallRackState previousTurnStartRackState,
    boolean previousBreakTurnOfCurrentRack,
    RackBaseline previousRackBaseline) {

  /** Validates undo action description and previous snapshot. */
  public MatchAction {
    description =
        ValidationUtils.requireSingleLine(
            description, ToolboxConstants.MAX_DRILL_NAME_LENGTH, "MatchAction.description");
    previousState = Objects.requireNonNull(previousState, "previousState");
    if (previousRackBaseline == null) {
      previousRackBaseline = RackBaseline.ZERO;
    }
  }

  /**
   * Convenience constructor defaulting turn-start rack state to {@code
   * previousState.nineBallRackState()}.
   *
   * @param description action label
   * @param previousState prior match snapshot
   */
  public MatchAction(String description, MatchRecord previousState) {
    this(
        description,
        Objects.requireNonNull(previousState, "previousState"),
        Objects.requireNonNull(previousState, "previousState").nineBallRackState(),
        false,
        RackBaseline.ZERO);
  }
}
