/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.NineBallRackState;
import com.gavel.billiardtoolbox.core.model.RackRecord;
import com.gavel.billiardtoolbox.core.model.StepUpMilestone;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import java.util.List;
import java.util.Locale;

/** Package-private helper formatting compact CSV summary columns for Matches and TPA sessions. */
final class CsvSummaryColumnFormatter {

  private CsvSummaryColumnFormatter() {}

  static String formatRackColumn(MatchRecord match) {
    if (match == null) {
      return "";
    }
    String base = formatRackColumn(match.rackHistory());
    if (!hasLiveNineBallPoints(match)) {
      return base;
    }
    NineBallRackState r = match.nineBallRackState();
    String phase = match.completed() ? "Final" : "Active";
    String partial =
        String.format(
            Locale.US,
            "R%d(%s:P1+%d,P2+%d,D%d)",
            match.currentRackNumber(),
            phase,
            r.playerOnePoints(),
            r.playerTwoPoints(),
            r.deadPoints());
    return base.isEmpty() ? partial : base + "; " + partial;
  }

  static String formatRackColumn(List<RackRecord> racks) {
    if (racks == null || racks.isEmpty()) {
      return "";
    }
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < racks.size(); i++) {
      RackRecord r = racks.get(i);
      if (i > 0) {
        sb.append("; ");
      }
      String outcome = r.winnerPlayer() == 0 ? "Stalemate" : "P" + r.winnerPlayer();
      sb.append(
          String.format(
              Locale.US,
              "R%d:%s(%d-%d)",
              r.rackNumber(),
              outcome,
              r.runningP1Score(),
              r.runningP2Score()));
    }
    return sb.toString();
  }

  static String formatMilestonesColumn(List<StepUpMilestone> milestones) {
    if (milestones == null || milestones.isEmpty()) {
      return "";
    }
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < milestones.size(); i++) {
      StepUpMilestone m = milestones.get(i);
      if (i > 0) {
        sb.append("; ");
      }
      sb.append(
          String.format(
              Locale.US,
              "P%d:SL%d->%d(%d-%d@Inn%d)",
              m.winnerPlayer(),
              m.fromSl(),
              m.toSl(),
              m.p1ScoreAtStepUp(),
              m.p2ScoreAtStepUp(),
              m.inningCount()));
    }
    return sb.toString();
  }

  static String formatTpaRackColumn(TpaMatchRecord session) {
    if (session == null || session.innings().isEmpty()) {
      return "";
    }
    int maxRack = maxRackNumber(session);
    StringBuilder sb = new StringBuilder();
    for (int r = 1; r <= maxRack; r++) {
      appendTpaRackEntry(sb, session, r);
    }
    return sb.toString();
  }

  static boolean hasLiveNineBallPoints(MatchRecord m) {
    NineBallRackState rack = m.nineBallRackState();
    return rack != null
        && (rack.playerOnePoints() + rack.playerTwoPoints() + rack.deadPoints()) > 0;
  }

  private static int maxRackNumber(TpaMatchRecord session) {
    int maxRack = session.currentRackNumber();
    for (TpaInningEntry e : session.innings()) {
      maxRack = Math.max(maxRack, e.rackNumber());
    }
    return maxRack;
  }

  private static void appendTpaRackEntry(StringBuilder sb, TpaMatchRecord session, int rack) {
    if (!hasEntriesForRack(session.innings(), rack)) {
      return;
    }
    int p1Balls = sumCreditedBalls(session.innings(), rack, 1);
    int p2Balls = sumCreditedBalls(session.innings(), rack, 2);
    if (sb.length() > 0) {
      sb.append("; ");
    }
    sb.append('R').append(rack).append('(').append(p1Balls);
    if (!session.soloMode()) {
      sb.append('-').append(p2Balls);
    }
    sb.append(')');
  }

  private static boolean hasEntriesForRack(List<TpaInningEntry> innings, int rack) {
    for (TpaInningEntry e : innings) {
      if (e.rackNumber() == rack) {
        return true;
      }
    }
    return false;
  }

  private static int sumCreditedBalls(List<TpaInningEntry> innings, int rack, int player) {
    int total = 0;
    for (int i = 0; i < innings.size(); i++) {
      TpaInningEntry e = innings.get(i);
      if (e.rackNumber() == rack && e.player() == player) {
        total += TpaCalculatorEngine.creditedBalls(innings, i);
      }
    }
    return total;
  }
}
