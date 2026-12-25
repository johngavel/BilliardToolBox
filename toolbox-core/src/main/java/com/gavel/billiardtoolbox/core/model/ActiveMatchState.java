/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.List;

/**
 * Persisted in-progress Scorekeeper match, bounded undo stack, 9-ball turn-start state, and
 * rack-start inning/defense baseline for rotation and process-death safety.
 */
public record ActiveMatchState(
    MatchRecord activeMatch,
    List<MatchAction> undoStack,
    NineBallRackState turnStartRackState,
    boolean breakTurnOfCurrentRack,
    RackBaseline rackBaseline) {

  /** Ensures defensive immutable undo list copy and consistent turn-start / baseline fallbacks. */
  public ActiveMatchState {
    undoStack = undoStack == null ? List.of() : List.copyOf(undoStack);
    if (turnStartRackState == null && activeMatch != null) {
      turnStartRackState = activeMatch.nineBallRackState();
    }
    if (rackBaseline == null) {
      rackBaseline = RackBaseline.ZERO;
    }
  }

  /**
   * Convenience constructor for callers without an explicit rack-start baseline.
   *
   * @param activeMatch active match (nullable)
   * @param undoStack undo entries
   * @param turnStartRackState 9-ball rack snapshot at turn start
   * @param breakTurnOfCurrentRack whether active turn is the opening break of the rack
   */
  public ActiveMatchState(
      MatchRecord activeMatch,
      List<MatchAction> undoStack,
      NineBallRackState turnStartRackState,
      boolean breakTurnOfCurrentRack) {
    this(activeMatch, undoStack, turnStartRackState, breakTurnOfCurrentRack, RackBaseline.ZERO);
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
        activeMatch != null && activeMatch.tpaInnings().isEmpty(),
        RackBaseline.ZERO);
  }

  /**
   * Returns an empty active state when no match is in progress.
   *
   * @return empty active match state
   */
  public static ActiveMatchState empty() {
    return new ActiveMatchState(null, List.of(), null, false, RackBaseline.ZERO);
  }
}
