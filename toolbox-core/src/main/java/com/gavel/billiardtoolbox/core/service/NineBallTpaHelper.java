/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.ActiveMatchState;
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
import com.gavel.billiardtoolbox.core.model.ValidationUtils;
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
      ActiveMatchState state, MatchScoringService.NineBallRackWinTpa win, Instant now) {
    MatchRecord active = requireCombinedNineBall(state.activeMatch());
    NineBallRackState currentRack = rackOrFresh(active);
    NineBallRackState withNine =
        currentRack.withBallStatus(ToolboxConstants.NINE_BALL_NUMBER, win.nineStatus());
    TpaTurnRequest req = buildWinTurnRequest(state, withNine, win);
    MatchRecord withTpa = recordCombinedTurn(active, req, now);
    return ApaNineBallEngine.setBallStatus(
        withTpa, ToolboxConstants.NINE_BALL_NUMBER, win.nineStatus(), win.outcomeTag(), now);
  }

  static MatchRecord completeMidRackMatchWithTpa(
      ActiveMatchState state,
      int ballNumber,
      MatchScoringService.NineBallRackWinTpa win,
      Instant now) {
    int ball =
        ValidationUtils.requireRange(
            ballNumber,
            ToolboxConstants.OBJECT_BALL_MIN,
            ToolboxConstants.NINE_BALL_NUMBER,
            "ballNumber");
    if (ball == ToolboxConstants.NINE_BALL_NUMBER) {
      return completeRackWithTpa(state, win, now);
    }
    MatchRecord active = requireCombinedNineBall(state.activeMatch());
    NineBallRackState nextRack = rackOrFresh(active).withBallStatus(ball, win.nineStatus());
    TpaTurnRequest req = buildWinTurnRequest(state, nextRack, win);
    MatchRecord withTpa = recordCombinedTurn(active, req, now);
    return ApaNineBallEngine.setBallStatus(withTpa, ball, win.nineStatus(), "", now);
  }

  static boolean willCompleteMatch(MatchRecord active, int ballNumber, BallStatus status) {
    if (active == null
        || active.discipline() != Discipline.APA_NINE_BALL
        || active.completed()
        || active.lagPending()) {
      return false;
    }
    NineBallRackState prev = rackOrFresh(active);
    NineBallRackState next = prev.withBallStatus(ballNumber, status);
    int newP1 = active.playerOneScore() + (next.playerOnePoints() - prev.playerOnePoints());
    int newP2 = active.playerTwoScore() + (next.playerTwoPoints() - prev.playerTwoPoints());
    return newP1 >= active.playerOneTarget() || newP2 >= active.playerTwoTarget();
  }

  static MatchRecord flushPendingWinTurnIfNeeded(ActiveMatchState state, Instant now) {
    MatchRecord active = state.activeMatch();
    if (!isFlushEligible(active)) {
      return active;
    }
    int winner = active.winnerPlayer();
    int unlogged =
        ApaNineBallEngine.countNewBallsPocketed(
            state.turnStartRackState(), active.nineBallRackState(), winner);
    if (unlogged <= 0) {
      return active;
    }
    TpaTurnRequest req = TpaTurnRequest.basic(winner, 0, unlogged, true, TpaEndCategory.WON_RACK);
    List<TpaInningEntry> updatedInnings =
        TpaCalculatorEngine.appendApaTurnEntry(
            active.tpaInnings(), active.inningCount() + 1, active.currentRackNumber(), req);
    return buildTurnRecord(
        active,
        new PlayerSlot[] {active.playerOne(), active.playerTwo()},
        new int[] {active.activePlayer(), active.inningCount()},
        updatedInnings,
        now);
  }

  static MatchRecord flushPendingUnfinishedTurnsIfNeeded(ActiveMatchState state, Instant now) {
    MatchRecord active = state.activeMatch();
    if (active == null || active.discipline() != Discipline.APA_NINE_BALL || !active.tpaEnabled()) {
      return active;
    }
    int first = active.activePlayer();
    int second = first == 1 ? 2 : 1;
    List<TpaInningEntry> updatedInnings = active.tpaInnings();
    for (int player : new int[] {first, second}) {
      int unlogged =
          ApaNineBallEngine.countNewBallsPocketed(
              state.turnStartRackState(), active.nineBallRackState(), player);
      if (unlogged > 0) {
        TpaTurnRequest req = TpaTurnRequest.basic(player, 0, unlogged, false, TpaEndCategory.NONE);
        updatedInnings =
            TpaCalculatorEngine.appendApaTurnEntry(
                updatedInnings, active.inningCount() + 1, active.currentRackNumber(), req);
      }
    }
    if (updatedInnings == active.tpaInnings()) {
      return active;
    }
    return buildTurnRecord(
        active,
        new PlayerSlot[] {active.playerOne(), active.playerTwo()},
        new int[] {active.activePlayer(), active.inningCount()},
        updatedInnings,
        now);
  }

  private static boolean isFlushEligible(MatchRecord active) {
    return active != null
        && active.discipline() == Discipline.APA_NINE_BALL
        && active.tpaEnabled()
        && active.completed()
        && active.winnerPlayer() != 0;
  }

  private static TpaTurnRequest buildWinTurnRequest(
      ActiveMatchState state,
      NineBallRackState nextRack,
      MatchScoringService.NineBallRackWinTpa win) {
    MatchRecord active = state.activeMatch();
    int winner = win.nineStatus() == BallStatus.PLAYER_ONE ? 1 : 2;
    int totalTurnBalls =
        ApaNineBallEngine.countNewBallsPocketed(state.turnStartRackState(), nextRack, winner);
    boolean isBreakerBreak =
        state.breakTurnOfCurrentRack()
            && winner == active.breakerPlayer()
            && winner == active.activePlayer();
    int brk = isBreakerBreak ? Math.min(win.breakBallsMade(), totalTurnBalls) : 0;
    int run = Math.max(0, totalTurnBalls - brk);
    return new TpaTurnRequest(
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
  }

  private static MatchRecord requireCombinedNineBall(MatchRecord active) {
    if (active == null || active.discipline() != Discipline.APA_NINE_BALL || !active.tpaEnabled()) {
      throw new IllegalStateException("Expected Combined APA 9-Ball + TPA match");
    }
    return active;
  }

  private static NineBallRackState rackOrFresh(MatchRecord active) {
    return active.nineBallRackState() == null
        ? NineBallRackState.freshRack()
        : active.nineBallRackState();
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
        match.shotClockEnabled(),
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
