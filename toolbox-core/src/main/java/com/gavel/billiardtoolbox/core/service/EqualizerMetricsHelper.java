/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.AnalyticsDisciplineFilter;
import com.gavel.billiardtoolbox.core.model.BreakLogEntry;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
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

  record MatchSides(String p1Name, String p2Name, String p1ProfileId, String p2ProfileId) {}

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
      if (side == 0) {
        continue;
      }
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
      if (side == 0) {
        continue;
      }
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
      return !PlayerProfile.isGenericId(profileId);
    }
    if (PlayerProfile.isGenericId(profileId)) {
      return false;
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

  static int resolveDefaultSide(
      String primaryId, String p1ProfileId, String p2ProfileId, boolean soloMode) {
    boolean p1Gen = PlayerProfile.isGenericId(p1ProfileId);
    boolean p2Gen = soloMode || PlayerProfile.isGenericId(p2ProfileId);
    if (p1Gen && p2Gen) {
      return 0;
    }
    if (!p2Gen && isSecondPlayerPrimary(primaryId, p1ProfileId, p2ProfileId)) {
      return 2;
    }
    if (!p1Gen && primaryId != null && primaryId.equals(p1ProfileId)) {
      return 1;
    }
    return p1Gen ? 2 : 1;
  }

  static int resolveQueriedSide(MatchSides sides, String query, String primaryId) {
    String p1Lower = sides.p1Name().toLowerCase(Locale.ROOT);
    String p2Lower = sides.p2Name().toLowerCase(Locale.ROOT);
    boolean p1Match = !PlayerProfile.isGenericId(sides.p1ProfileId()) && p1Lower.contains(query);
    boolean p2Match =
        !PlayerProfile.isGenericId(sides.p2ProfileId())
            && !p2Lower.isEmpty()
            && p2Lower.contains(query);
    if (!p1Match && !p2Match) {
      return 0;
    }
    if (p1Match != p2Match) {
      return p1Match ? 1 : 2;
    }
    return tieBreakBothMatched(sides, p1Lower, p2Lower, query, primaryId);
  }

  private static int tieBreakBothMatched(
      MatchSides sides, String p1Lower, String p2Lower, String query, String primaryId) {
    boolean p1Exact = p1Lower.equals(query);
    boolean p2Exact = p2Lower.equals(query);
    if (p1Exact != p2Exact) {
      return p2Exact ? 2 : 1;
    }
    return isSecondPlayerPrimary(primaryId, sides.p1ProfileId(), sides.p2ProfileId()) ? 2 : 1;
  }

  private static int targetSide(
      MatchRecord m, Map<String, String> names, String query, String primaryId) {
    if (query.isEmpty()) {
      return resolveDefaultSide(
          primaryId,
          m.playerOneProfileId(),
          m.playerTwoProfileId(),
          m.discipline() == Discipline.PLAY_THE_GHOST);
    }
    String p1 = PlayerProfileService.resolveName(names, m.playerOneProfileId(), m.playerOneName());
    String p2 = PlayerProfileService.resolveName(names, m.playerTwoProfileId(), m.playerTwoName());
    return resolveQueriedSide(
        new MatchSides(p1, p2, m.playerOneProfileId(), m.playerTwoProfileId()), query, primaryId);
  }

  private static double pct(int num, int den) {
    return den == 0 ? 0.0 : (num * ToolboxConstants.PERCENT_SCALE) / den;
  }

  private static double ratio(int num, int den) {
    return den == 0 ? 0.0 : (double) num / den;
  }
}
