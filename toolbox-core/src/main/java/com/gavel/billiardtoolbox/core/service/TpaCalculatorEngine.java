/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaErrorCounts;
import com.gavel.billiardtoolbox.core.model.TpaFoulCategory;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaPlayerSummary;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Evaluates Accu-Stats Total Performance Average (TPA) and 5-error breakdowns across an ordered
 * inning list per {@code docs/AS-inst.pdf}.
 */
public final class TpaCalculatorEngine {

  private TpaCalculatorEngine() {}

  /**
   * Appends a combined APA TPA turn entry (omitting push-out) to an existing inning list.
   *
   * @param existing current inning entries
   * @param inningNumber sequential turn index
   * @param rackNumber current rack number
   * @param turn turn parameters
   * @return updated immutable list
   */
  public static List<TpaInningEntry> appendApaTurnEntry(
      List<TpaInningEntry> existing, int inningNumber, int rackNumber, TpaTurnRequest turn) {
    List<TpaInningEntry> next = new ArrayList<>(existing);
    next.add(
        new TpaInningEntry(
            inningNumber,
            turn.player(),
            rackNumber,
            turn.breakBallsMade(),
            turn.runBallsCredited(),
            turn.rackWon(),
            turn.endCategory(),
            turn.foulCategory(),
            null,
            turn.easierThanSpotShot(),
            turn.preplannedSafety(),
            false,
            turn.miscue(),
            turn.kickInFirstBall(),
            turn.kickInMidRun()));
    return next;
  }

  /**
   * Computes Player 1 and Player 2 TPA summaries cleanly from scratch across {@code innings}.
   *
   * @param innings ordered turn frames
   * @param playerOneName display name for player 1
   * @param playerTwoName display name for player 2 (empty in solo mode)
   * @return 2-element list {@code [playerOneSummary, playerTwoSummary]}
   */
  public static List<TpaPlayerSummary> evaluate(
      List<TpaInningEntry> innings, String playerOneName, String playerTwoName) {
    Objects.requireNonNull(innings, "innings");
    TpaPlayerSummary p1 = evaluatePlayer(innings, 1, playerOneName);
    TpaPlayerSummary p2 = evaluatePlayer(innings, 2, playerTwoName);
    return List.of(p1, p2);
  }

  /**
   * Computes the TPA summary for a single {@code player} ({@code 1} or {@code 2}).
   *
   * @param innings full match turn frames
   * @param player player index ({@code 1} or {@code 2})
   * @param playerName player display name
   * @return evaluated TPA summary
   */
  public static TpaPlayerSummary evaluatePlayer(
      List<TpaInningEntry> innings, int player, String playerName) {
    Objects.requireNonNull(innings, "innings");
    int balls = 0;
    int miss = 0;
    int brk = 0;
    int kick = 0;
    int safety = 0;
    int pos = 0;

    for (int i = 0; i < innings.size(); i++) {
      TpaInningEntry entry = innings.get(i);
      if (entry.player() != player) {
        continue;
      }
      boolean breakErr = isBreakError(innings, i);
      balls += creditedBalls(innings, i);
      miss += computeMissErrors(entry);
      brk += breakErr ? 1 : 0;
      kick += computeKickErrors(entry);
      safety += computeSafetyError(innings, i);
      pos += computePositionErrors(entry, breakErr);
    }

    TpaErrorCounts counts = new TpaErrorCounts(miss, brk, kick, safety, pos);
    return TpaPlayerSummary.of(playerName, balls, counts);
  }

  private static int computeMissErrors(TpaInningEntry entry) {
    if (entry.endCategory() != TpaEndCategory.MISS) {
      return 0;
    }
    return entry.easierThanSpotShot() ? 2 : 1;
  }

  static boolean isBreakError(List<TpaInningEntry> innings, int index) {
    TpaInningEntry entry = innings.get(index);
    boolean isOpeningTurnOfRack =
        index == 0 || innings.get(index - 1).rackNumber() != entry.rackNumber();
    return isOpeningTurnOfRack
        && entry.endCategory() == TpaEndCategory.NONE
        && entry.runBallsCredited() == 0
        && entry.foulCategory() == TpaFoulCategory.POCKET_FOUL;
  }

  static int creditedBalls(List<TpaInningEntry> innings, int index) {
    TpaInningEntry entry = innings.get(index);
    return isBreakError(innings, index) ? entry.runBallsCredited() : entry.totalBallsPocketed();
  }

  private static int computeKickErrors(TpaInningEntry entry) {
    boolean kickFoul =
        entry.endCategory() == TpaEndCategory.KICK
            && entry.foulCategory() == TpaFoulCategory.NO_HIT_FOUL;
    return kickFoul ? 1 : 0;
  }

  private static int computeSafetyError(List<TpaInningEntry> innings, int index) {
    TpaInningEntry entry = innings.get(index);
    if (entry.endCategory() != TpaEndCategory.SAFETY || entry.pushOut()) {
      return 0;
    }
    if (entry.soloSafetySuccessful() != null) {
      return Boolean.FALSE.equals(entry.soloSafetySuccessful()) ? 1 : 0;
    }
    int oppIdx = findNextOpponentTurnIndex(innings, index, entry.player());
    if (oppIdx < 0) {
      return 0;
    }
    TpaInningEntry opponentTurn = innings.get(oppIdx);
    if (opponentTurn.kickInFirstBall()) {
      return 0;
    }
    boolean oppScored = creditedBalls(innings, oppIdx) > 0;
    boolean oppMissedEasy =
        opponentTurn.endCategory() == TpaEndCategory.MISS && opponentTurn.easierThanSpotShot();
    return (oppScored || oppMissedEasy) ? 1 : 0;
  }

  private static int findNextOpponentTurnIndex(
      List<TpaInningEntry> innings, int startIndex, int shooter) {
    int rack = innings.get(startIndex).rackNumber();
    for (int j = startIndex + 1; j < innings.size(); j++) {
      TpaInningEntry candidate = innings.get(j);
      if (candidate.rackNumber() != rack) {
        return -1;
      }
      if (candidate.player() != shooter) {
        return j;
      }
    }
    return -1;
  }

  private static int computePositionErrors(TpaInningEntry entry, boolean breakErr) {
    if (breakErr) {
      return 0;
    }
    int errors = 0;
    boolean posFiveA =
        entry.foulCategory() == TpaFoulCategory.POCKET_FOUL
            && entry.endCategory() != TpaEndCategory.KICK;
    if (posFiveA) {
      errors++;
    }
    if (qualifiesForPositionFiveB(entry, posFiveA)) {
      errors++;
    }
    return errors;
  }

  private static boolean qualifiesForPositionFiveB(TpaInningEntry entry, boolean posFiveA) {
    if (entry.rackWon()) {
      return false;
    }
    if (entry.endCategory() == TpaEndCategory.NONE
        && (posFiveA || entry.foulCategory() == TpaFoulCategory.NONE)) {
      return false;
    }
    boolean easyMissExempt =
        entry.endCategory() == TpaEndCategory.MISS && entry.easierThanSpotShot();
    boolean plannedSafeExempt =
        entry.endCategory() == TpaEndCategory.SAFETY && entry.preplannedSafety();
    if (easyMissExempt || plannedSafeExempt) {
      return false;
    }
    int nonBreakBalls = entry.runBallsCredited();
    if (entry.kickInFirstBall()) {
      nonBreakBalls = Math.max(0, nonBreakBalls - 1);
    }
    return nonBreakBalls > 0;
  }
}
