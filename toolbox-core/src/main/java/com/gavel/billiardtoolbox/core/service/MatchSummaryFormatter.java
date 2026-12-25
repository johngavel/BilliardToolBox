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
import com.gavel.billiardtoolbox.core.model.TpaErrorCounts;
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
    appendTpaScoreLine(sb, session);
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

  /**
   * Formats a compact rack-summary column string for a {@link MatchRecord}, including any active or
   * match-ending partial APA 9-Ball rack points.
   *
   * @param match match record
   * @return semicolon-delimited rack summary
   */
  public static String formatRackColumn(MatchRecord match) {
    return CsvSummaryColumnFormatter.formatRackColumn(match);
  }

  /**
   * Formats a compact rack-summary column string for Match CSV exports.
   *
   * @param racks rack records
   * @return semicolon-delimited rack summary
   */
  public static String formatRackColumn(List<RackRecord> racks) {
    return CsvSummaryColumnFormatter.formatRackColumn(racks);
  }

  /**
   * Formats a compact SL step-up milestone column for Match CSV exports.
   *
   * @param milestones recorded step-up checkpoints
   * @return semicolon-delimited step-up milestone summary
   */
  public static String formatMilestonesColumn(List<StepUpMilestone> milestones) {
    return CsvSummaryColumnFormatter.formatMilestonesColumn(milestones);
  }

  /**
   * Formats a compact per-rack credited-balls summary column for TPA CSV exports and recaps.
   *
   * @param session TPA match record
   * @return semicolon-delimited rack summary
   */
  public static String formatTpaRackColumn(TpaMatchRecord session) {
    return CsvSummaryColumnFormatter.formatTpaRackColumn(session);
  }

  private static void appendTpaScoreLine(StringBuilder sb, TpaMatchRecord session) {
    String status =
        session.completed() ? "Final" : (session.endedEarly() ? "Saved Early" : "In Progress");
    String targetSuffix =
        session.raceTarget() == null ? "" : " (Race to " + session.raceTarget() + ")";
    if (session.soloMode()) {
      sb.append(status)
          .append(": ")
          .append(session.playerOneName())
          .append(" — Racks Won: ")
          .append(session.playerOneScore())
          .append(targetSuffix)
          .append('\n');
    } else {
      sb.append(status)
          .append(": ")
          .append(session.playerOneName())
          .append(' ')
          .append(session.playerOneScore())
          .append(" - ")
          .append(session.playerTwoScore())
          .append(' ')
          .append(session.playerTwoName())
          .append(targetSuffix)
          .append('\n');
    }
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
    appendApaMatchStats(sb, m);
  }

  private static void appendApaMatchStats(StringBuilder sb, MatchRecord m) {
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
    String snapTag = m.discipline() == Discipline.APA_EIGHT_BALL ? "8OB" : "9OS";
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
        .append(" | ")
        .append(snapTag)
        .append(": ")
        .append(m.playerOneSnapWins())
        .append('-')
        .append(m.playerTwoSnapWins())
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
    if (m.rackHistory().isEmpty() && !CsvSummaryColumnFormatter.hasLiveNineBallPoints(m)) {
      return;
    }
    sb.append("Rack-by-Rack Summary:\n");
    for (RackRecord rack : m.rackHistory()) {
      appendSingleRackLine(sb, m, rack);
    }
    appendPartialNineBallRack(sb, m);
  }

  private static void appendSingleRackLine(StringBuilder sb, MatchRecord m, RackRecord rack) {
    boolean stalemate = rack.winnerPlayer() == 0;
    String winName =
        stalemate
            ? "Stalemate"
            : (rack.winnerPlayer() == 1 ? m.playerOneName() : m.playerTwoName());
    sb.append("  R").append(rack.rackNumber()).append(": ").append(winName);
    appendRackPointDetails(sb, m.discipline(), rack, stalemate);
    if (!rack.outcomeTag().isBlank() && !(stalemate && "Stalemate".equals(rack.outcomeTag()))) {
      sb.append(" [").append(rack.outcomeTag()).append(']');
    }
    sb.append(" -> Score ")
        .append(rack.runningP1Score())
        .append('-')
        .append(rack.runningP2Score())
        .append('\n');
  }

  private static void appendRackPointDetails(
      StringBuilder sb, Discipline disc, RackRecord rack, boolean stalemate) {
    if (disc == Discipline.APA_NINE_BALL) {
      sb.append(" (")
          .append(rack.p1RackPoints())
          .append('-')
          .append(rack.p2RackPoints())
          .append(", Dead ")
          .append(rack.deadPoints())
          .append(')');
    } else if (stalemate) {
      sb.append(" (X)");
    }
  }

  private static void appendPartialNineBallRack(StringBuilder sb, MatchRecord m) {
    if (!CsvSummaryColumnFormatter.hasLiveNineBallPoints(m)) {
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
    sb.append("TPA: ");
    appendPlayerTpaSummary(sb, p1Name, sums.get(0));
    if (!soloMode) {
      sb.append(" | ");
      appendPlayerTpaSummary(sb, p2Name, sums.get(1));
    }
    sb.append('\n');
  }

  private static void appendPlayerTpaSummary(StringBuilder sb, String name, TpaPlayerSummary sum) {
    TpaErrorCounts e = sum.errorCounts();
    sb.append(name)
        .append(' ')
        .append(sum.formattedTpa())
        .append(" (")
        .append(sum.ballsPocketed())
        .append("B/")
        .append(e.totalErrors())
        .append("E [M:")
        .append(e.missErrors())
        .append(" B:")
        .append(e.breakErrors())
        .append(" K:")
        .append(e.kickErrors())
        .append(" S:")
        .append(e.safetyErrors())
        .append(" P:")
        .append(e.positionErrors())
        .append("])");
  }
}
