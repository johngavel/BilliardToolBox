/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.Objects;

/**
 * Snapshot entry on the session undo stack storing the prior match state, turn-start 9-ball rack
 * snapshot, and break-turn flag.
 */
public record MatchAction(
    String description,
    MatchRecord previousState,
    NineBallRackState previousTurnStartRackState,
    boolean previousBreakTurnOfCurrentRack) {

  /** Validates undo action description and previous snapshot. */
  public MatchAction {
    description =
        ValidationUtils.requireSingleLine(
            description, ToolboxConstants.MAX_DRILL_NAME_LENGTH, "MatchAction.description");
    previousState = Objects.requireNonNull(previousState, "previousState");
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
        false);
  }
}
