/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.ApaRaceCharts;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.model.ValidationUtils;
import java.time.Instant;

/** Package-private helper for APA turn, inning, defense, and timeout transitions. */
final class MatchTurnHelper {

  private MatchTurnHelper() {}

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
