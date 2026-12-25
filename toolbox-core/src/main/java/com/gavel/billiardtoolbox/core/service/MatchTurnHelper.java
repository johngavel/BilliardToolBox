/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.ActiveMatchState;
import com.gavel.billiardtoolbox.core.model.ApaRaceCharts;
import com.gavel.billiardtoolbox.core.model.MatchAction;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.NineBallRackState;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.model.RackBaseline;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.ValidationUtils;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Package-private helper for APA turn, inning, defense, timeout, and undo transitions. */
final class MatchTurnHelper {

  private record NextTurnMeta(
      NineBallRackState turnStart, boolean breakTurn, RackBaseline baseline) {}

  private MatchTurnHelper() {}

  static ActiveMatchState pushMutation(
      ActiveMatchState current,
      String description,
      MatchRecord next,
      NineBallRackState nextTurnStart,
      boolean nextBreakTurn) {
    return pushWithMeta(
        current,
        description,
        next,
        new NextTurnMeta(nextTurnStart, nextBreakTurn, current.rackBaseline()));
  }

  static ActiveMatchState pushRackMutation(
      ActiveMatchState current, String description, MatchRecord next) {
    return pushWithMeta(
        current,
        description,
        next,
        new NextTurnMeta(next.nineBallRackState(), true, RackBaseline.from(next)));
  }

  static ActiveMatchState popUndo(ActiveMatchState current) {
    List<MatchAction> stack = new ArrayList<>(current.undoStack());
    if (stack.isEmpty()) {
      throw new IllegalStateException("Nothing to undo");
    }
    MatchAction last = stack.remove(stack.size() - 1);
    return new ActiveMatchState(
        last.previousState(),
        stack,
        last.previousTurnStartRackState(),
        last.previousBreakTurnOfCurrentRack(),
        last.previousRackBaseline());
  }

  private static ActiveMatchState pushWithMeta(
      ActiveMatchState current, String description, MatchRecord next, NextTurnMeta meta) {
    List<MatchAction> stack = new ArrayList<>(current.undoStack());
    stack.add(
        new MatchAction(
            description,
            current.activeMatch(),
            current.turnStartRackState(),
            current.breakTurnOfCurrentRack(),
            current.rackBaseline()));
    while (stack.size() > ToolboxConstants.MAX_UNDO_STACK) {
      stack.remove(0);
    }
    return new ActiveMatchState(next, stack, meta.turnStart(), meta.breakTurn(), meta.baseline());
  }

  static MatchRecord adjustInnings(MatchRecord active, int delta, Instant now) {
    int nextInnings = Math.max(0, active.inningCount() + delta);
    return active.withPlayersAndTurns(
        active.playerOne(), active.playerTwo(), active.activePlayer(), nextInnings, now);
  }

  static MatchRecord advanceTurn(MatchRecord active, Instant now) {
    int nextInnings =
        active.activePlayer() == active.bottomInningPlayer()
            ? active.inningCount() + 1
            : active.inningCount();
    int nextActive = active.activePlayer() == 1 ? 2 : 1;
    return active.withPlayersAndTurns(
        active.playerOne(), active.playerTwo(), nextActive, nextInnings, now);
  }

  static MatchRecord recordDefense(MatchRecord active, int player, Instant now) {
    int valid = ValidationUtils.requirePlayerNumber(player, "player");
    PlayerSlot p1 = valid == 1 ? active.playerOne().incrementDefenses() : active.playerOne();
    PlayerSlot p2 = valid == 2 ? active.playerTwo().incrementDefenses() : active.playerTwo();
    return active.withPlayersAndTurns(p1, p2, active.activePlayer(), active.inningCount(), now);
  }

  static MatchRecord useTimeout(MatchRecord active, int player, Instant now) {
    int valid = ValidationUtils.requirePlayerNumber(player, "player");
    PlayerSlot slot = valid == 1 ? active.playerOne() : active.playerTwo();
    int allowed = ApaRaceCharts.timeoutsForSkillLevel(slot.skillLevel());
    if (slot.timeoutsUsedThisRack() >= allowed) {
      throw new IllegalStateException("No timeouts remaining this rack for Player " + valid);
    }
    PlayerSlot p1 = valid == 1 ? active.playerOne().incrementTimeouts() : active.playerOne();
    PlayerSlot p2 = valid == 2 ? active.playerTwo().incrementTimeouts() : active.playerTwo();
    return active.withPlayersAndTurns(p1, p2, active.activePlayer(), active.inningCount(), now);
  }
}
