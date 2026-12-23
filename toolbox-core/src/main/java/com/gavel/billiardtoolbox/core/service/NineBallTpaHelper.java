/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.NineBallRackState;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaFoulCategory;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import java.time.Instant;
import java.util.List;

/** Package-private helper for Combined APA 9-Ball + Accu-Stats TPA turn and rack-win scoring. */
final class NineBallTpaHelper {

  private NineBallTpaHelper() {}

  static MatchRecord recordCombinedTurn(MatchRecord match, TpaTurnRequest turn, Instant now) {
    if (match.discipline() != Discipline.APA_NINE_BALL) {
      throw new IllegalArgumentException("Expected APA_NINE_BALL match");
    }
    if (!match.tpaEnabled()) {
      throw new IllegalStateException("Combined TPA is not enabled for this match");
    }
    int shooter = turn.player();
    List<TpaInningEntry> updatedInnings =
        TpaCalculatorEngine.appendApaTurnEntry(
            match.tpaInnings(), match.inningCount() + 1, match.currentRackNumber(), turn);
    PlayerSlot nextP1 = applySafetyIfNeeded(match.playerOne(), shooter == 1, turn);
    PlayerSlot nextP2 = applySafetyIfNeeded(match.playerTwo(), shooter == 2, turn);
    int nextInnings =
        (!turn.rackWon() && shooter == match.bottomInningPlayer())
            ? match.inningCount() + 1
            : match.inningCount();
    int nextActive = turn.rackWon() ? shooter : (shooter == 1 ? 2 : 1);
    return buildTurnRecord(
        match,
        new PlayerSlot[] {nextP1, nextP2},
        new int[] {nextActive, nextInnings},
        updatedInnings,
        now);
  }

  static MatchRecord completeRackWithTpa(
      MatchRecord active,
      NineBallRackState turnStartRackState,
      boolean breakTurnOfCurrentRack,
      MatchScoringService.NineBallRackWinTpa win,
      Instant now) {
    if (active.discipline() != Discipline.APA_NINE_BALL || !active.tpaEnabled()) {
      throw new IllegalStateException("Expected Combined APA 9-Ball + TPA match");
    }
    NineBallRackState withNine =
        active
            .nineBallRackState()
            .withBallStatus(ToolboxConstants.NINE_BALL_NUMBER, win.nineStatus());
    int winner = win.nineStatus() == BallStatus.PLAYER_ONE ? 1 : 2;
    int totalTurnBalls =
        ApaNineBallEngine.countNewBallsPocketed(turnStartRackState, withNine, winner);
    int brk = breakTurnOfCurrentRack ? Math.min(win.breakBallsMade(), totalTurnBalls) : 0;
    int run = Math.max(0, totalTurnBalls - brk);
    TpaTurnRequest req =
        new TpaTurnRequest(
            winner,
            brk,
            run,
            true,
            TpaEndCategory.WON_RACK,
            TpaFoulCategory.NONE,
            null,
            false,
            false,
            false,
            false,
            win.kickInFirstBall(),
            win.kickInMidRun());
    MatchRecord withTpa = recordCombinedTurn(active, req, now);
    return ApaNineBallEngine.setBallStatus(
        withTpa, ToolboxConstants.NINE_BALL_NUMBER, win.nineStatus(), win.outcomeTag(), now);
  }

  private static MatchRecord buildTurnRecord(
      MatchRecord match,
      PlayerSlot[] slots,
      int[] turnState,
      List<TpaInningEntry> innings,
      Instant now) {
    return new MatchRecord(
        match.id(),
        match.discipline(),
        null,
        0,
        match.tableSize(),
        slots[0],
        slots[1],
        turnState[0],
        match.breakerPlayer(),
        match.lagWinnerPlayer(),
        match.lagPending(),
        match.currentRackNumber(),
        turnState[1],
        match.nineBallRackState(),
        match.rackHistory(),
        match.stepUpMilestones(),
        true,
        innings,
        match.elapsedMillis(),
        match.completed(),
        match.endedEarly(),
        match.winnerPlayer(),
        match.notes(),
        match.sessionDate(),
        match.startedAt(),
        now);
  }

  private static PlayerSlot applySafetyIfNeeded(
      PlayerSlot slot, boolean isShooter, TpaTurnRequest turn) {
    return (isShooter && turn.endCategory() == TpaEndCategory.SAFETY)
        ? slot.incrementDefenses()
        : slot;
  }
}
