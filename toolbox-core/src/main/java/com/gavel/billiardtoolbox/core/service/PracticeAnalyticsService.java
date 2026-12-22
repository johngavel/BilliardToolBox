/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.BreakLogEntry;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaErrorCounts;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaPlayerSummary;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Aggregates lifetime Career TPA (without double counting combined APA sessions) and Equalizer
 * Practice Analytics across Match History, TPA History, Break Logs, and Player Profiles.
 */
public final class PracticeAnalyticsService {

  /** Chronological TPA data point for match-by-match progression charts/lists. */
  public record TpaProgressionPoint(
      String sessionId,
      LocalDate sessionDate,
      String sourceLabel,
      double matchTpa,
      double cumulativeTpa) {}

  /** Aggregated lifetime/filtered Career TPA summary and 5-error category shares. */
  public record CareerTpaSummary(
      int sessionCount,
      int totalBallsPocketed,
      TpaErrorCounts errorCounts,
      double careerTpa,
      double missErrorSharePercent,
      double breakErrorSharePercent,
      double kickErrorSharePercent,
      double safetyErrorSharePercent,
      double positionErrorSharePercent,
      List<TpaProgressionPoint> progression) {

    /** Ensures defensive immutable progression copy. */
    public CareerTpaSummary {
      errorCounts = Objects.requireNonNull(errorCounts, "errorCounts");
      progression = progression == null ? List.of() : List.copyOf(progression);
    }
  }

  /** Aggregated APA 8-Ball metrics across practice matches. */
  public record EightBallStats(
      int matches,
      double winPercent,
      double avgInningsPerRack,
      double defensesPerMatch,
      int breakAndRuns,
      int eightOnBreak) {}

  /** Aggregated APA 9-Ball metrics across practice matches. */
  public record NineBallStats(
      int matches,
      double winPercent,
      double pointsPerInning,
      double avgMatchPoints,
      double defensesPerMatch,
      int breakAndRuns,
      int nineOnSnap) {}

  /** Combined Equalizer practice analytics dashboard snapshot. */
  public record EqualizerDashboard(
      EightBallStats eightBall,
      NineBallStats nineBall,
      int ghostMatches,
      double ghostRunOutPercent,
      BreakLogService.BreakSummary breakSummary,
      CareerTpaSummary careerTpa) {}

  private final LocalRepository repository;
  private final PlayerProfileService profileService;

  /**
   * Creates an analytics service backed by {@code repository}.
   *
   * @param repository local JSON storage
   * @param clock injected clock
   */
  public PracticeAnalyticsService(LocalRepository repository, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.profileService =
        new PlayerProfileService(repository, Objects.requireNonNull(clock, "clock"));
  }

  /**
   * Builds the full Practice Analytics &amp; Equalizer Trends Dashboard across optional player,
   * table size, and date-range filters.
   *
   * @param playerQuery optional player substring filter
   * @param tableSize optional table size filter
   * @param fromDate optional inclusive start date
   * @param toDate optional inclusive end date
   * @return aggregated {@link EqualizerDashboard}
   * @throws IOException if storage cannot be read
   */
  public EqualizerDashboard computeDashboard(
      String playerQuery, TableSize tableSize, LocalDate fromDate, LocalDate toDate)
      throws IOException {
    Map<String, String> names = profileService.nameMap();
    String query = normalizeQuery(playerQuery);
    List<MatchRecord> matches = loadFilteredMatches(names, query, tableSize, fromDate, toDate);
    List<TpaMatchRecord> tpaRecords =
        repository.loadTpaHistory().stream()
            .filter(t -> tableSize == null || t.tableSize() == tableSize)
            .filter(t -> inDateRange(t.sessionDate(), fromDate, toDate))
            .toList();
    List<BreakLogEntry> breaks =
        repository.loadBreakLogs().stream()
            .filter(b -> tableSize == null || b.tableSize() == tableSize)
            .filter(b -> inDateRange(b.sessionDate(), fromDate, toDate))
            .filter(b -> matchesPlayer(names, b.playerProfileId(), b.playerName(), query))
            .toList();

    EightBallStats eight = computeEightBallStats(matches, names, query);
    NineBallStats nine = computeNineBallStats(matches, names, query);
    List<MatchRecord> ghosts =
        matches.stream().filter(m -> m.discipline() == Discipline.PLAY_THE_GHOST).toList();
    return new EqualizerDashboard(
        eight,
        nine,
        ghosts.size(),
        computeGhostRunOut(ghosts),
        BreakLogService.summarize(breaks),
        computeCareerTpa(tpaRecords, query, names));
  }

  /**
   * Aggregates Career TPA (`sum(Balls) / (sum(Balls) + sum(Errors))`) cleanly across {@code
   * tpaSessions} without duplicate counting.
   *
   * @param tpaSessions filtered TPA history records
   * @param playerQuery optional player filter
   * @param names live profile names lookup
   * @return cumulative {@link CareerTpaSummary}
   */
  public static CareerTpaSummary computeCareerTpa(
      List<TpaMatchRecord> tpaSessions, String playerQuery, Map<String, String> names) {
    String q = normalizeQuery(playerQuery);
    List<TpaMatchRecord> chronological =
        tpaSessions.stream()
            .sorted(
                Comparator.comparing(TpaMatchRecord::sessionDate)
                    .thenComparing(TpaMatchRecord::startedAt))
            .toList();

    int totalBalls = 0;
    TpaErrorCounts totalErrors = TpaErrorCounts.zero();
    List<TpaProgressionPoint> progression = new ArrayList<>();
    for (TpaMatchRecord session : chronological) {
      TpaPlayerSummary summary = pickMatchingPlayerSummary(session, q, names);
      if (summary == null) {
        continue;
      }
      totalBalls += summary.ballsPocketed();
      totalErrors = totalErrors.plus(summary.errorCounts());
      progression.add(buildPoint(session, summary, totalBalls, totalErrors));
    }
    return buildCareerSummary(progression.size(), totalBalls, totalErrors, progression);
  }

  private List<MatchRecord> loadFilteredMatches(
      Map<String, String> names, String query, TableSize tableSize, LocalDate from, LocalDate to)
      throws IOException {
    return repository.loadMatchHistory().stream()
        .filter(m -> tableSize == null || m.tableSize() == tableSize)
        .filter(m -> inDateRange(m.sessionDate(), from, to))
        .filter(
            m ->
                matchesPlayer(names, m.playerOneProfileId(), m.playerOneName(), query)
                    || matchesPlayer(names, m.playerTwoProfileId(), m.playerTwoName(), query))
        .toList();
  }

  private static TpaProgressionPoint buildPoint(
      TpaMatchRecord session, TpaPlayerSummary summary, int balls, TpaErrorCounts errors) {
    int denom = balls + errors.totalErrors();
    double running = denom == 0 ? 0.0 : (double) balls / denom;
    return new TpaProgressionPoint(
        session.id(), session.sessionDate(), session.sourceType().label(), summary.tpa(), running);
  }

  private static CareerTpaSummary buildCareerSummary(
      int count, int balls, TpaErrorCounts err, List<TpaProgressionPoint> points) {
    int errSum = err.totalErrors();
    int total = balls + errSum;
    double career = total == 0 ? 0.0 : (double) balls / total;
    return new CareerTpaSummary(
        count,
        balls,
        err,
        career,
        share(err.missErrors(), errSum),
        share(err.breakErrors(), errSum),
        share(err.kickErrors(), errSum),
        share(err.safetyErrors(), errSum),
        share(err.positionErrors(), errSum),
        points);
  }

  private static EightBallStats computeEightBallStats(
      List<MatchRecord> matches, Map<String, String> names, String query) {
    int count = 0;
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
      int side = targetSide(m, names, query);
      PlayerSlot slot = side == 1 ? m.playerOne() : m.playerTwo();
      count++;
      wins += (m.completed() && m.winnerPlayer() == side) ? 1 : 0;
      racks += m.playerOneScore() + m.playerTwoScore();
      innings += m.inningCount();
      defs += slot.defenses();
      bnr += slot.breakAndRuns();
      eightOb += slot.snapWins();
    }
    return new EightBallStats(
        count, pct(wins, count), ratio(innings, racks), ratio(defs, count), bnr, eightOb);
  }

  private static NineBallStats computeNineBallStats(
      List<MatchRecord> matches, Map<String, String> names, String query) {
    int count = 0;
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
      int side = targetSide(m, names, query);
      PlayerSlot slot = side == 1 ? m.playerOne() : m.playerTwo();
      count++;
      wins += (m.completed() && m.winnerPlayer() == side) ? 1 : 0;
      points += slot.score();
      innings += m.inningCount();
      matchPts += slot.matchPoints();
      defs += slot.defenses();
      bnr += slot.breakAndRuns();
      nineOs += slot.snapWins();
    }
    return new NineBallStats(
        count,
        pct(wins, count),
        ratio(points, innings),
        ratio(matchPts, count),
        ratio(defs, count),
        bnr,
        nineOs);
  }

  private static double computeGhostRunOut(List<MatchRecord> ghosts) {
    int won = 0;
    int total = 0;
    for (MatchRecord m : ghosts) {
      won += m.playerOneScore();
      total += m.playerOneScore() + m.playerTwoScore();
    }
    return pct(won, total);
  }

  private static TpaPlayerSummary pickMatchingPlayerSummary(
      TpaMatchRecord session, String query, Map<String, String> names) {
    String p1 =
        PlayerProfileService.resolveName(
            names, session.playerOneProfileId(), session.playerOneName());
    String p2 =
        session.soloMode()
            ? ""
            : PlayerProfileService.resolveName(
                names, session.playerTwoProfileId(), session.playerTwoName());
    boolean p1Match = query.isEmpty() || p1.toLowerCase(Locale.ROOT).contains(query);
    boolean p2Match =
        !session.soloMode() && !query.isEmpty() && p2.toLowerCase(Locale.ROOT).contains(query);
    if (!p1Match && !p2Match) {
      return null;
    }
    List<TpaPlayerSummary> evaluated = TpaCalculatorEngine.evaluate(session.innings(), p1, p2);
    return p1Match ? evaluated.get(0) : evaluated.get(1);
  }

  private static int targetSide(MatchRecord m, Map<String, String> names, String query) {
    if (query.isEmpty()) {
      return 1;
    }
    boolean p2Only =
        matchesPlayer(names, m.playerTwoProfileId(), m.playerTwoName(), query)
            && !matchesPlayer(names, m.playerOneProfileId(), m.playerOneName(), query);
    return p2Only ? 2 : 1;
  }

  private static boolean matchesPlayer(
      Map<String, String> names, String profileId, String fallback, String query) {
    if (query.isEmpty()) {
      return true;
    }
    String live = PlayerProfileService.resolveName(names, profileId, fallback);
    return live.toLowerCase(Locale.ROOT).contains(query);
  }

  private static boolean inDateRange(LocalDate date, LocalDate from, LocalDate to) {
    boolean afterFrom = from == null || !date.isBefore(from);
    boolean beforeTo = to == null || !date.isAfter(to);
    return afterFrom && beforeTo;
  }

  private static String normalizeQuery(String query) {
    return query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
  }

  private static double share(int part, int total) {
    return total == 0 ? 0.0 : (part * ToolboxConstants.PERCENT_SCALE) / total;
  }

  private static double pct(int num, int den) {
    return den == 0 ? 0.0 : (num * ToolboxConstants.PERCENT_SCALE) / den;
  }

  private static double ratio(int num, int den) {
    return den == 0 ? 0.0 : (double) num / den;
  }
}
