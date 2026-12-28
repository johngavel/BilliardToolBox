/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.BreakLogEntry;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.DrillSession;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaPlayerSummary;
import com.gavel.billiardtoolbox.core.storage.JsonStore;
import com.google.gson.Gson;
import java.util.List;
import java.util.Locale;

/**
 * Exports Match History, TPA History, Break Logs, and Drill Sessions as flat 1-row-per-session RFC
 * 4180 CSV or pretty nested JSON.
 */
public final class StatsExporter {

  private static final Gson GSON = JsonStore.buildGson();

  private StatsExporter() {}

  /** Exports matches to flat 1-row-per-match CSV with formatted rack and step-up summaries. */
  public static String exportMatchesCsv(List<MatchRecord> matches) {
    StringBuilder sb =
        new StringBuilder(
            "SessionDate,Discipline,TableSize,Player1,P1SL,P1Score,P1Target,Player2,P2SL,P2Score,"
                + "P2Target,MatchPoints,Innings,Defenses,BreakAndRuns,Snaps,GhostBreakScratches,"
                + "Winner,EndedEarly,RacksSummary,StepUpMilestones,Notes\n");
    if (matches != null) {
      for (MatchRecord m : matches) {
        appendMatchRow(sb, m);
      }
    }
    return sb.toString();
  }

  /** Exports TPA sessions to flat 1-row-per-session CSV including per-rack summary column. */
  public static String exportTpaCsv(List<TpaMatchRecord> sessions) {
    StringBuilder sb =
        new StringBuilder(
            "SessionDate,Source,Discipline,TableSize,Player1,P1Score,P1Balls,P1Errors,P1TPA,"
                + "Player2,P2Score,P2Balls,P2Errors,P2TPA,EndedEarly,RacksSummary,Notes\n");
    if (sessions != null) {
      for (TpaMatchRecord s : sessions) {
        appendTpaRow(sb, s);
      }
    }
    return sb.toString();
  }

  /** Exports drill sessions to flat CSV. */
  public static String exportDrillSessionsCsv(List<DrillSession> sessions) {
    StringBuilder sb =
        new StringBuilder("SessionDate,DrillName,Successes,Attempts,SuccessPct,HighRun,Notes\n");
    if (sessions != null) {
      for (DrillSession s : sessions) {
        sb.append(csv(s.sessionDate().toString()))
            .append(',')
            .append(csv(s.drillNameSnapshot()))
            .append(',')
            .append(s.successCount())
            .append(',')
            .append(s.attemptCount())
            .append(',')
            .append(String.format(Locale.US, "%.1f", s.successPercent()))
            .append(',')
            .append(s.highRun())
            .append(',')
            .append(csv(s.notes()))
            .append('\n');
      }
    }
    return sb.toString();
  }

  /** Exports break log entries to flat CSV. */
  public static String exportBreakLogsCsv(List<BreakLogEntry> breaks) {
    StringBuilder sb =
        new StringBuilder(
            "SessionDate,Player,Discipline,TableSize,BallsMade,WetBreak,InstantWin,Control,Notes\n");
    if (breaks != null) {
      for (BreakLogEntry b : breaks) {
        sb.append(csv(b.sessionDate().toString()))
            .append(',')
            .append(csv(b.playerName()))
            .append(',')
            .append(csv(b.discipline().label()))
            .append(',')
            .append(csv(b.tableSize() == null ? "" : b.tableSize().label()))
            .append(',')
            .append(b.ballsMade())
            .append(',')
            .append(b.wetBreak())
            .append(',')
            .append(b.instantMoneyBallWin())
            .append(',')
            .append(csv(b.cueBallControl().label()))
            .append(',')
            .append(csv(b.notes()))
            .append('\n');
      }
    }
    return sb.toString();
  }

  /** Exports any list of domain records to formatted nested JSON. */
  public static String exportJson(List<?> items) {
    return GSON.toJson(items == null ? List.of() : items);
  }

  private static void appendMatchRow(StringBuilder sb, MatchRecord m) {
    sb.append(csv(m.sessionDate().toString()))
        .append(',')
        .append(csv(m.discipline().label()))
        .append(',')
        .append(csv(m.tableSize() == null ? "" : m.tableSize().label()))
        .append(',')
        .append(csv(m.playerOneName()))
        .append(',')
        .append(m.playerOneSkillLevel())
        .append(',')
        .append(m.playerOneScore())
        .append(',')
        .append(m.playerOneTarget())
        .append(',')
        .append(csv(m.playerTwoName()))
        .append(',')
        .append(m.playerTwoSkillLevel())
        .append(',')
        .append(m.playerTwoScore())
        .append(',')
        .append(m.playerTwoTarget());
    appendMatchTrailingColumns(sb, m);
  }

  private static void appendMatchTrailingColumns(StringBuilder sb, MatchRecord m) {
    String defensesCol =
        m.discipline() == Discipline.PLAY_THE_GHOST
            ? ""
            : m.playerOneDefenses() + "-" + m.playerTwoDefenses();
    sb.append(',')
        .append(csv(m.playerOneMatchPoints() + "-" + m.playerTwoMatchPoints()))
        .append(',')
        .append(m.inningCount())
        .append(',')
        .append(csv(defensesCol))
        .append(',')
        .append(csv(m.playerOneBreakAndRuns() + "-" + m.playerTwoBreakAndRuns()))
        .append(',')
        .append(csv(m.playerOneSnapWins() + "-" + m.playerTwoSnapWins()))
        .append(',')
        .append(m.ghostBreakScratches())
        .append(',')
        .append(m.winnerPlayer())
        .append(',')
        .append(m.endedEarly())
        .append(',')
        .append(csv(MatchSummaryFormatter.formatRackColumn(m)))
        .append(',')
        .append(csv(MatchSummaryFormatter.formatMilestonesColumn(m.stepUpMilestones())))
        .append(',')
        .append(csv(m.notes()))
        .append('\n');
  }

  private static void appendTpaRow(StringBuilder sb, TpaMatchRecord s) {
    List<TpaPlayerSummary> eval =
        TpaCalculatorEngine.evaluate(s.innings(), s.playerOneName(), s.playerTwoName());
    TpaPlayerSummary p1 = eval.get(0);
    TpaPlayerSummary p2 = eval.get(1);
    sb.append(csv(s.sessionDate().toString()))
        .append(',')
        .append(csv(s.sourceType().label()))
        .append(',')
        .append(csv(s.disciplineLabel()))
        .append(',')
        .append(csv(s.tableSize() == null ? "" : s.tableSize().label()))
        .append(',')
        .append(csv(s.playerOneName()))
        .append(',')
        .append(s.playerOneScore())
        .append(',')
        .append(p1.ballsPocketed())
        .append(',')
        .append(p1.errorCounts().totalErrors())
        .append(',')
        .append(csv(p1.formattedTpa()))
        .append(',')
        .append(csv(s.playerTwoName()))
        .append(',')
        .append(s.playerTwoScore())
        .append(',')
        .append(p2.ballsPocketed())
        .append(',')
        .append(p2.errorCounts().totalErrors())
        .append(',')
        .append(csv(s.soloMode() ? "" : p2.formattedTpa()))
        .append(',')
        .append(s.endedEarly())
        .append(',')
        .append(csv(MatchSummaryFormatter.formatTpaRackColumn(s)))
        .append(',')
        .append(csv(s.notes()))
        .append('\n');
  }

  private static String csv(String raw) {
    String val = raw == null ? "" : raw;
    if (val.contains(",") || val.contains("\"") || val.contains("\n") || val.contains("\r")) {
      return "\"" + val.replace("\"", "\"\"") + "\"";
    }
    return val;
  }
}
