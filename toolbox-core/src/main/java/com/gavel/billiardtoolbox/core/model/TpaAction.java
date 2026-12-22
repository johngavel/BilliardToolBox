/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.List;
import java.util.Objects;

/** Snapshot entry for standalone Accu-Stats TPA undo stack. */
public record TpaAction(String description, TpaMatchRecord previousState) {

  /** Validates action fields. */
  public TpaAction {
    description =
        ValidationUtils.requireSingleLine(
            description, ToolboxConstants.MAX_DRILL_NAME_LENGTH, "TpaAction.description");
    previousState = Objects.requireNonNull(previousState, "previousState");
  }

  /** Persisted in-progress standalone TPA session and bounded undo stack. */
  public record ActiveTpaState(TpaMatchRecord activeSession, List<TpaAction> undoStack) {

    /** Ensures defensive immutable undo stack copy. */
    public ActiveTpaState {
      undoStack = undoStack == null ? List.of() : List.copyOf(undoStack);
    }

    /**
     * Returns an empty active TPA state.
     *
     * @return empty state
     */
    public static ActiveTpaState empty() {
      return new ActiveTpaState(null, List.of());
    }
  }
}
