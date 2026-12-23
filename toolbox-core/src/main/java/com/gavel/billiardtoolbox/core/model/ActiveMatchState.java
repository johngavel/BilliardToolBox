/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.List;

/**
 * Persisted in-progress Scorekeeper match, bounded undo stack, and 9-ball turn-start state for
 * rotation and process-death safety.
 */
public record ActiveMatchState(
    MatchRecord activeMatch,
    List<MatchAction> undoStack,
    NineBallRackState turnStartRackState,
    boolean breakTurnOfCurrentRack) {

  /** Ensures defensive immutable undo list copy and consistent turn-start fallback. */
  public ActiveMatchState {
    undoStack = undoStack == null ? List.of() : List.copyOf(undoStack);
    if (turnStartRackState == null && activeMatch != null) {
      turnStartRackState = activeMatch.nineBallRackState();
    }
  }

  /**
   * Convenience constructor for callers without explicit 9-ball turn state.
   *
   * @param activeMatch active match (nullable)
   * @param undoStack undo entries
   */
  public ActiveMatchState(MatchRecord activeMatch, List<MatchAction> undoStack) {
    this(
        activeMatch,
        undoStack,
        activeMatch == null ? null : activeMatch.nineBallRackState(),
        activeMatch != null && activeMatch.tpaInnings().isEmpty());
  }

  /**
   * Returns an empty active state when no match is in progress.
   *
   * @return empty active match state
   */
  public static ActiveMatchState empty() {
    return new ActiveMatchState(null, List.of(), null, false);
  }
}
