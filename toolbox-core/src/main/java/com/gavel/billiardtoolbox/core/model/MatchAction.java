/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.Objects;

/** Snapshot entry on the session undo stack storing the prior match state and action summary. */
public record MatchAction(String description, MatchRecord previousState) {

  /** Validates undo action description and previous snapshot. */
  public MatchAction {
    description =
        ValidationUtils.requireSingleLine(
            description, ToolboxConstants.MAX_DRILL_NAME_LENGTH, "MatchAction.description");
    previousState = Objects.requireNonNull(previousState, "previousState");
  }
}
