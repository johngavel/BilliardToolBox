/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.AnalyticsDisciplineFilter;
import com.gavel.billiardtoolbox.core.model.BreakLogEntry;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaSourceType;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Package-private Equalizer 8-Ball, 9-Ball, Ghost, and discipline-filter calculation helpers. */
final class EqualizerMetricsHelper {

  private EqualizerMetricsHelper() {}

  static boolean matchesDisciplineMatch(MatchRecord m, AnalyticsDisciplineFilter scope) {
    return switch (scope) {
      case ALL -> true;
      case APA_EIGHT_BALL -> m.discipline() == Discipline.APA_EIGHT_BALL;
      case APA_NINE_BALL -> m.discipline() == Discipline.APA_NINE_BALL;
      case PLAY_THE_GHOST -> m.discipline() == Discipline.PLAY_THE_GHOST;
      case STANDALONE_TPA -> false;
    };
  }

  static boolean matchesDisciplineBreak(BreakLogEntry b, AnalyticsDisciplineFilter scope) {
    return switch (scope) {
      case ALL -> true;
      case APA_EIGHT_BALL -> b.discipline() == Discipline.APA_EIGHT_BALL;
      case APA_NINE_BALL -> b.discipline() == Discipline.APA_NINE_BALL;
      case PLAY_THE_GHOST -> b.discipline() == Discipline.PLAY_THE_GHOST;
      case STANDALONE_TPA -> false;
    };
  }

  static boolean matchesDisciplineTpa(TpaMatchRecord t, AnalyticsDisciplineFilter scope) {
    return switch (scope) {
      case ALL -> true;
      case APA_EIGHT_BALL -> t.sourceType() == TpaSourceType.APA_EIGHT_BALL;
      case APA_NINE_BALL -> t.sourceType() == TpaSourceType.APA_NINE_BALL;
      case PLAY_THE_GHOST -> false;
      case STANDALONE_TPA ->
          t.sourceType() == TpaSourceType.STANDALONE_SOLO
              || t.sourceType() == TpaSourceType.STANDALONE_1V1;
    };
  }

  static PracticeAnalyticsService.EightBallStats computeEightBallStats(
      List<MatchRecord> matches, Map<String, String> names, String query, String primaryId) {
    int count = 0;
    int completedCount = 0;
    int wins = 0;
    int racks = 0;
    int innings = 0;
    int defs = 0;
    int bnr = 0;
    int eightOb = 0;
    for (MatchRecord m : matches) {
      if (m.discipline() != Discipline.APA_EIGHT_BALL) {
        continue;
      }
      int side = targetSide(m, names, query, primaryId);
      PlayerSlot slot = side == 1 ? m.playerOne() : m.playerTwo();
      count++;
      if (m.completed() && !m.endedEarly()) {
        completedCount++;
        wins += m.winnerPlayer() == side ? 1 : 0;
      }
      racks += m.playerOneScore() + m.playerTwoScore();
      innings += m.inningCount();
      defs += slot.defenses();
      bnr += slot.breakAndRuns();
      eightOb += slot.snapWins();
    }
    return new PracticeAnalyticsService.EightBallStats(
        count, pct(wins, completedCount), ratio(innings, racks), ratio(defs, count), bnr, eightOb);
  }

  static PracticeAnalyticsService.NineBallStats computeNineBallStats(
      List<MatchRecord> matches, Map<String, String> names, String query, String primaryId) {
    int count = 0;
    int completedCount = 0;
    int wins = 0;
    int points = 0;
    int innings = 0;
    int matchPts = 0;
    int defs = 0;
    int bnr = 0;
    int nineOs = 0;
    for (MatchRecord m : matches) {
      if (m.discipline() != Discipline.APA_NINE_BALL) {
        continue;
      }
      int side = targetSide(m, names, query, primaryId);
      PlayerSlot slot = side == 1 ? m.playerOne() : m.playerTwo();
      count++;
      if (m.completed() && !m.endedEarly()) {
        completedCount++;
        wins += m.winnerPlayer() == side ? 1 : 0;
        matchPts += slot.matchPoints();
      }
      points += slot.score();
      innings += m.inningCount();
      defs += slot.defenses();
      bnr += slot.breakAndRuns();
      nineOs += slot.snapWins();
    }
    return new PracticeAnalyticsService.NineBallStats(
        count,
        pct(wins, completedCount),
        ratio(points, innings),
        ratio(matchPts, completedCount),
        ratio(defs, count),
        bnr,
        nineOs);
  }

  static double computeGhostRunOut(List<MatchRecord> ghosts) {
    int won = 0;
    int total = 0;
    for (MatchRecord m : ghosts) {
      won += m.playerOneScore();
      total += m.playerOneScore() + m.playerTwoScore();
    }
    return pct(won, total);
  }

  static boolean matchesPlayer(
      Map<String, String> names, String profileId, String fallback, String query) {
    if (query.isEmpty()) {
      return true;
    }
    String live = PlayerProfileService.resolveName(names, profileId, fallback);
    return live.toLowerCase(Locale.ROOT).contains(query);
  }

  static boolean inDateRange(LocalDate date, LocalDate from, LocalDate to) {
    boolean afterFrom = from == null || !date.isBefore(from);
    boolean beforeTo = to == null || !date.isAfter(to);
    return afterFrom && beforeTo;
  }

  static boolean isSecondPlayerPrimary(String primaryId, String p1ProfileId, String p2ProfileId) {
    return primaryId != null && primaryId.equals(p2ProfileId) && !primaryId.equals(p1ProfileId);
  }

  private static int targetSide(
      MatchRecord m, Map<String, String> names, String query, String primaryId) {
    if (query.isEmpty()) {
      return isSecondPlayerPrimary(primaryId, m.playerOneProfileId(), m.playerTwoProfileId())
          ? 2
          : 1;
    }
    boolean p2Only =
        matchesPlayer(names, m.playerTwoProfileId(), m.playerTwoName(), query)
            && !matchesPlayer(names, m.playerOneProfileId(), m.playerOneName(), query);
    return p2Only ? 2 : 1;
  }

  private static double pct(int num, int den) {
    return den == 0 ? 0.0 : (num * ToolboxConstants.PERCENT_SCALE) / den;
  }

  private static double ratio(int num, int den) {
    return den == 0 ? 0.0 : (double) num / den;
  }
}
