/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.List;

/** Persisted in-progress Scorekeeper match and bounded undo stack. */
public record ActiveMatchState(MatchRecord activeMatch, List<MatchAction> undoStack) {

  /** Ensures defensive immutable undo list copy. */
  public ActiveMatchState {
    undoStack = undoStack == null ? List.of() : List.copyOf(undoStack);
  }

  /**
   * Returns an empty active state when no match is in progress.
   *
   * @return empty active match state
   */
  public static ActiveMatchState empty() {
    return new ActiveMatchState(null, List.of());
  }
}
