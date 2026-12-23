/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.GhostMatchState;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.NineBallRackState;
import com.gavel.billiardtoolbox.core.model.RackRecord;
import com.gavel.billiardtoolbox.core.model.StepUpMilestone;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaFoulCategory;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaPlayerSummary;
import java.util.List;
import java.util.Locale;

/**
 * Formats plain-text match recaps for live or saved Match, Ghost, and TPA sessions including a
 * rack-by-rack current score breakdown and CSV summary columns.
 */
public final class MatchSummaryFormatter {

  private MatchSummaryFormatter() {}

  /**
   * Formats a readable plain-text summary for an active or saved practice match.
   *
   * @param match active or archived match record
   * @return formatted text suitable for Android clipboard/share intents
   */
  public static String formatMatchSummary(MatchRecord match) {
    StringBuilder sb = new StringBuilder();
    appendMatchHeader(sb, match);
    appendMatchStats(sb, match);
    appendMilestones(sb, match.stepUpMilestones());
    appendRackBreakdown(sb, match);
    if (match.tpaEnabled()) {
      appendTpaLine(sb, match.tpaInnings(), match.playerOneName(), match.playerTwoName(), false);
    }
    if (!match.notes().isBlank()) {
      sb.append("Notes: ").append(match.notes()).append('\n');
    }
    return sb.toString().trim();
  }

  /**
   * Formats a readable plain-text summary for a standalone or linked TPA session.
   *
   * @param session active or saved TPA session
   * @return formatted recap text
   */
  public static String formatTpaSummary(TpaMatchRecord session) {
    StringBuilder sb = new StringBuilder();
    sb.append(session.sourceType().label())
        .append(" (")
        .append(session.disciplineLabel())
        .append(')');
    if (session.tableSize() != null) {
      sb.append(" • ").append(session.tableSize().label());
    }
    sb.append(" • ").append(session.sessionDate()).append('\n');
    if (session.soloMode()) {
      sb.append(session.playerOneName())
          .append(" — Racks Won: ")
          .append(session.playerOneScore())
          .append('\n');
    } else {
      sb.append(session.playerOneName())
          .append(' ')
          .append(session.playerOneScore())
          .append(" - ")
          .append(session.playerTwoScore())
          .append(' ')
          .append(session.playerTwoName())
          .append('\n');
    }
    appendTpaLine(
        sb,
        session.innings(),
        session.playerOneName(),
        session.playerTwoName(),
        session.soloMode());
    String rackCol = formatTpaRackColumn(session);
    if (!rackCol.isEmpty()) {
      sb.append("Rack Summary: ").append(rackCol).append('\n');
    }
    if (!session.notes().isBlank()) {
      sb.append("Notes: ").append(session.notes()).append('\n');
    }
    return sb.toString().trim();
  }

  private static void appendMatchHeader(StringBuilder sb, MatchRecord m) {
    sb.append(m.discipline().label());
    if (m.discipline() == Discipline.PLAY_THE_GHOST && m.ghostBallCount() != null) {
      sb.append(" (").append(m.ghostBallCount()).append("-Ball)");
    }
    if (m.tableSize() != null) {
      sb.append(" • ").append(m.tableSize().label());
    }
    sb.append(" • ").append(m.sessionDate()).append('\n');
    String status = m.completed() ? "Final" : (m.endedEarly() ? "Saved Early" : "In Progress");
    sb.append(status)
        .append(": ")
        .append(m.playerOneName())
        .append(" (")
        .append(m.playerOneScore())
        .append('/')
        .append(m.playerOneTarget())
        .append(") vs ")
        .append(m.playerTwoName())
        .append(" (")
        .append(m.playerTwoScore())
        .append('/')
        .append(m.playerTwoTarget())
        .append(")\n");
  }

  private static void appendMatchStats(StringBuilder sb, MatchRecord m) {
    if (m.discipline() == Discipline.PLAY_THE_GHOST) {
      GhostMatchState ghost = GhostMatchEngine.summarize(m);
      sb.append(
          String.format(
              Locale.US,
              "Run-Out: %.1f%% | B&R: %d | Snaps: %d | Break Scratches: %d%n",
              ghost.runOutPercent(),
              ghost.breakAndRuns(),
              ghost.snapWins(),
              ghost.breakScratches()));
      return;
    }
    if (m.lagWinnerPlayer() > 0) {
      String lagName = m.lagWinnerPlayer() == 1 ? m.playerOneName() : m.playerTwoName();
      sb.append("Lag Winner: ").append(lagName).append(" (Breaks 1st)\n");
    }
    if (m.discipline() == Discipline.APA_NINE_BALL && m.completed()) {
      sb.append("20-0 Points: ")
          .append(m.playerOneMatchPoints())
          .append('-')
          .append(m.playerTwoMatchPoints())
          .append('\n');
    }
    sb.append("Innings: ")
        .append(m.inningCount())
        .append(" | Defenses: ")
        .append(m.playerOneDefenses())
        .append('-')
        .append(m.playerTwoDefenses())
        .append(" | B&R: ")
        .append(m.playerOneBreakAndRuns())
        .append('-')
        .append(m.playerTwoBreakAndRuns())
        .append('\n');
  }

  private static void appendMilestones(StringBuilder sb, List<StepUpMilestone> milestones) {
    if (milestones.isEmpty()) {
      return;
    }
    sb.append("SL Step-Ups:\n");
    for (StepUpMilestone step : milestones) {
      sb.append("  • P")
          .append(step.winnerPlayer())
          .append(" won at ")
          .append(step.p1ScoreAtStepUp())
          .append('-')
          .append(step.p2ScoreAtStepUp())
          .append(" (SL ")
          .append(step.fromSl())
          .append("->")
          .append(step.toSl())
          .append(", inning ")
          .append(step.inningCount())
          .append(")\n");
    }
  }

  private static void appendRackBreakdown(StringBuilder sb, MatchRecord m) {
    if (m.rackHistory().isEmpty() && !hasLiveNineBallPoints(m)) {
      return;
    }
    sb.append("Rack-by-Rack Summary:\n");
    for (RackRecord rack : m.rackHistory()) {
      String winName = rack.winnerPlayer() == 1 ? m.playerOneName() : m.playerTwoName();
      sb.append("  R").append(rack.rackNumber()).append(": ").append(winName);
      if (m.discipline() == Discipline.APA_NINE_BALL) {
        sb.append(" (")
            .append(rack.p1RackPoints())
            .append('-')
            .append(rack.p2RackPoints())
            .append(", Dead ")
            .append(rack.deadPoints())
            .append(')');
      }
      if (!rack.outcomeTag().isBlank()) {
        sb.append(" [").append(rack.outcomeTag()).append(']');
      }
      sb.append(" -> Score ")
          .append(rack.runningP1Score())
          .append('-')
          .append(rack.runningP2Score())
          .append('\n');
    }
    appendPartialNineBallRack(sb, m);
  }

  private static boolean hasLiveNineBallPoints(MatchRecord m) {
    NineBallRackState rack = m.nineBallRackState();
    return rack != null
        && (rack.playerOnePoints() + rack.playerTwoPoints() + rack.deadPoints()) > 0;
  }

  private static void appendPartialNineBallRack(StringBuilder sb, MatchRecord m) {
    if (!hasLiveNineBallPoints(m)) {
      return;
    }
    NineBallRackState rack = m.nineBallRackState();
    String phase = m.completed() ? "Final" : "Active";
    sb.append("  R")
        .append(m.currentRackNumber())
        .append(" (")
        .append(phase)
        .append("): P1 +")
        .append(rack.playerOnePoints())
        .append(", P2 +")
        .append(rack.playerTwoPoints())
        .append(", Dead ")
        .append(rack.deadPoints())
        .append('\n');
  }

  private static void appendTpaLine(
      StringBuilder sb,
      List<TpaInningEntry> innings,
      String p1Name,
      String p2Name,
      boolean soloMode) {
    List<TpaPlayerSummary> sums = TpaCalculatorEngine.evaluate(innings, p1Name, p2Name);
    sb.append("TPA: ")
        .append(p1Name)
        .append(' ')
        .append(sums.get(0).formattedTpa())
        .append(" (")
        .append(sums.get(0).ballsPocketed())
        .append("B/")
        .append(sums.get(0).errorCounts().totalErrors())
        .append("E)");
    if (!soloMode) {
      sb.append(" | ")
          .append(p2Name)
          .append(' ')
          .append(sums.get(1).formattedTpa())
          .append(" (")
          .append(sums.get(1).ballsPocketed())
          .append("B/")
          .append(sums.get(1).errorCounts().totalErrors())
          .append("E)");
    }
    sb.append('\n');
  }

  private static int sumCreditedBalls(List<TpaInningEntry> innings, int rack, int player) {
    int total = 0;
    for (TpaInningEntry e : innings) {
      if (e.rackNumber() == rack && e.player() == player) {
        boolean breakScratch =
            e.endCategory() == TpaEndCategory.NONE
                && e.runBallsCredited() == 0
                && e.foulCategory() == TpaFoulCategory.POCKET_FOUL;
        total += breakScratch ? e.runBallsCredited() : e.totalBallsPocketed();
      }
    }
    return total;
  }

  /**
   * Formats a compact rack-summary column string for Match CSV exports.
   *
   * @param racks rack records
   * @return semicolon-delimited rack summary
   */
  public static String formatRackColumn(List<RackRecord> racks) {
    if (racks == null || racks.isEmpty()) {
      return "";
    }
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < racks.size(); i++) {
      RackRecord r = racks.get(i);
      if (i > 0) {
        sb.append("; ");
      }
      sb.append(
          String.format(
              Locale.US,
              "R%d:P%d(%d-%d)",
              r.rackNumber(),
              r.winnerPlayer(),
              r.runningP1Score(),
              r.runningP2Score()));
    }
    return sb.toString();
  }

  /**
   * Formats a compact SL step-up milestone column for Match CSV exports.
   *
   * @param milestones recorded step-up checkpoints
   * @return semicolon-delimited step-up milestone summary
   */
  public static String formatMilestonesColumn(List<StepUpMilestone> milestones) {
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

  /**
   * Formats a compact per-rack credited-balls summary column for TPA CSV exports and recaps.
   *
   * @param session TPA match record
   * @return semicolon-delimited rack summary
   */
  public static String formatTpaRackColumn(TpaMatchRecord session) {
    if (session == null || session.innings().isEmpty()) {
      return "";
    }
    int maxRack = maxRackNumber(session);
    StringBuilder sb = new StringBuilder();
    for (int r = 1; r <= maxRack; r++) {
      appendTpaRackEntry(sb, session, r, maxRack);
    }
    return sb.toString();
  }

  private static int maxRackNumber(TpaMatchRecord session) {
    int maxRack = session.currentRackNumber();
    for (TpaInningEntry e : session.innings()) {
      maxRack = Math.max(maxRack, e.rackNumber());
    }
    return maxRack;
  }

  private static void appendTpaRackEntry(
      StringBuilder sb, TpaMatchRecord session, int rack, int maxRack) {
    int p1Balls = sumCreditedBalls(session.innings(), rack, 1);
    int p2Balls = sumCreditedBalls(session.innings(), rack, 2);
    if (p1Balls == 0 && p2Balls == 0 && rack == maxRack) {
      return;
    }
    if (sb.length() > 0) {
      sb.append("; ");
    }
    sb.append('R').append(rack).append('(').append(p1Balls);
    if (!session.soloMode()) {
      sb.append('-').append(p2Balls);
    }
    sb.append(')');
  }
}
