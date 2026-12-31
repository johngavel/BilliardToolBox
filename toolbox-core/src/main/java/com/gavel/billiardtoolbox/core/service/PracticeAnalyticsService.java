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
import java.util.stream.Collectors;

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

  private record QueryScope(
      String query,
      AnalyticsDisciplineFilter discipline,
      TableSize tableSize,
      LocalDate from,
      LocalDate to) {}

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
   * Builds the full Practice Analytics dashboard across all disciplines with optional player, table
   * size, and date-range filters.
   */
  public EqualizerDashboard computeDashboard(
      String playerQuery, TableSize tableSize, LocalDate fromDate, LocalDate toDate)
      throws IOException {
    return computeDashboard(
        playerQuery, AnalyticsDisciplineFilter.ALL, tableSize, fromDate, toDate);
  }

  /**
   * Builds the Practice Analytics &amp; Equalizer Trends Dashboard across optional player,
   * discipline, table size, and date-range filters.
   */
  public EqualizerDashboard computeDashboard(
      String playerQuery,
      AnalyticsDisciplineFilter disciplineFilter,
      TableSize tableSize,
      LocalDate fromDate,
      LocalDate toDate)
      throws IOException {
    QueryScope scope =
        new QueryScope(
            normalizeQuery(playerQuery),
            disciplineFilter == null ? AnalyticsDisciplineFilter.ALL : disciplineFilter,
            tableSize,
            fromDate,
            toDate);
    Map<String, String> names = profileService.nameMap();
    String primaryId = findPrimaryProfileId();

    List<MatchRecord> matches = loadFilteredMatches(names, scope);
    List<TpaMatchRecord> tpaRecords = loadFilteredTpa(scope);
    List<BreakLogEntry> breaks = loadFilteredBreaks(names, scope);

    EightBallStats eight =
        EqualizerMetricsHelper.computeEightBallStats(matches, names, scope.query(), primaryId);
    NineBallStats nine =
        EqualizerMetricsHelper.computeNineBallStats(matches, names, scope.query(), primaryId);
    List<MatchRecord> ghosts =
        matches.stream()
            .filter(m -> m.discipline() == Discipline.PLAY_THE_GHOST)
            .collect(Collectors.toList());
    return new EqualizerDashboard(
        eight,
        nine,
        ghosts.size(),
        EqualizerMetricsHelper.computeGhostRunOut(ghosts),
        BreakLogService.summarize(breaks),
        computeCareerTpa(tpaRecords, scope.query(), names, primaryId));
  }

  /**
   * Aggregates Career TPA cleanly without duplicate counting (defaults primary profile to null).
   */
  public static CareerTpaSummary computeCareerTpa(
      List<TpaMatchRecord> tpaSessions, String playerQuery, Map<String, String> names) {
    return computeCareerTpa(tpaSessions, playerQuery, names, null);
  }

  /** Aggregates Career TPA cleanly across {@code tpaSessions} with optional primary-user side. */
  public static CareerTpaSummary computeCareerTpa(
      List<TpaMatchRecord> tpaSessions,
      String playerQuery,
      Map<String, String> names,
      String primaryProfileId) {
    String q = normalizeQuery(playerQuery);
    List<TpaMatchRecord> chronological =
        tpaSessions.stream()
            .sorted(
                Comparator.comparing(TpaMatchRecord::sessionDate)
                    .thenComparing(TpaMatchRecord::startedAt))
            .collect(Collectors.toList());

    int totalBalls = 0;
    TpaErrorCounts totalErrors = TpaErrorCounts.zero();
    List<TpaProgressionPoint> progression = new ArrayList<>();
    for (TpaMatchRecord session : chronological) {
      TpaPlayerSummary summary = pickMatchingPlayerSummary(session, q, names, primaryProfileId);
      if (summary == null) {
        continue;
      }
      totalBalls += summary.ballsPocketed();
      totalErrors = totalErrors.plus(summary.errorCounts());
      progression.add(buildPoint(session, summary, totalBalls, totalErrors));
    }
    return buildCareerSummary(progression.size(), totalBalls, totalErrors, progression);
  }

  private String findPrimaryProfileId() throws IOException {
    for (PlayerProfile profile : profileService.listProfiles()) {
      if (profile.primaryUser()) {
        return profile.id();
      }
    }
    return null;
  }

  private List<MatchRecord> loadFilteredMatches(Map<String, String> names, QueryScope s)
      throws IOException {
    return repository.loadMatchHistory().stream()
        .filter(m -> EqualizerMetricsHelper.matchesDisciplineMatch(m, s.discipline()))
        .filter(m -> s.tableSize() == null || m.tableSize() == s.tableSize())
        .filter(m -> EqualizerMetricsHelper.inDateRange(m.sessionDate(), s.from(), s.to()))
        .filter(
            m ->
                EqualizerMetricsHelper.matchesPlayer(
                        names, m.playerOneProfileId(), m.playerOneName(), s.query())
                    || (m.discipline() != Discipline.PLAY_THE_GHOST
                        && EqualizerMetricsHelper.matchesPlayer(
                            names, m.playerTwoProfileId(), m.playerTwoName(), s.query())))
        .collect(Collectors.toList());
  }

  private List<TpaMatchRecord> loadFilteredTpa(QueryScope s) throws IOException {
    return repository.loadTpaHistory().stream()
        .filter(t -> EqualizerMetricsHelper.matchesDisciplineTpa(t, s.discipline()))
        .filter(t -> s.tableSize() == null || t.tableSize() == s.tableSize())
        .filter(t -> EqualizerMetricsHelper.inDateRange(t.sessionDate(), s.from(), s.to()))
        .collect(Collectors.toList());
  }

  private List<BreakLogEntry> loadFilteredBreaks(Map<String, String> names, QueryScope s)
      throws IOException {
    return repository.loadBreakLogs().stream()
        .filter(b -> EqualizerMetricsHelper.matchesDisciplineBreak(b, s.discipline()))
        .filter(b -> s.tableSize() == null || b.tableSize() == s.tableSize())
        .filter(b -> EqualizerMetricsHelper.inDateRange(b.sessionDate(), s.from(), s.to()))
        .filter(
            b ->
                EqualizerMetricsHelper.matchesPlayer(
                    names, b.playerProfileId(), b.playerName(), s.query()))
        .collect(Collectors.toList());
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

  private static TpaPlayerSummary pickMatchingPlayerSummary(
      TpaMatchRecord session, String query, Map<String, String> names, String primaryId) {
    String p1 =
        PlayerProfileService.resolveName(
            names, session.playerOneProfileId(), session.playerOneName());
    String p2 =
        session.soloMode()
            ? ""
            : PlayerProfileService.resolveName(
                names, session.playerTwoProfileId(), session.playerTwoName());
    List<TpaPlayerSummary> evaluated = TpaCalculatorEngine.evaluate(session.innings(), p1, p2);
    if (query.isEmpty()) {
      return pickDefaultSummary(session, evaluated, primaryId);
    }
    EqualizerMetricsHelper.MatchSides sides =
        new EqualizerMetricsHelper.MatchSides(
            p1,
            session.soloMode() ? "" : p2,
            session.playerOneProfileId(),
            session.soloMode() ? null : session.playerTwoProfileId());
    int side = EqualizerMetricsHelper.resolveQueriedSide(sides, query, primaryId);
    if (side == 0) {
      return null;
    }
    return evaluated.get(side - 1);
  }

  private static TpaPlayerSummary pickDefaultSummary(
      TpaMatchRecord session, List<TpaPlayerSummary> evaluated, String primaryId) {
    int side =
        EqualizerMetricsHelper.resolveDefaultSide(
            primaryId,
            session.playerOneProfileId(),
            session.playerTwoProfileId(),
            session.soloMode());
    return side == 0 ? null : evaluated.get(side - 1);
  }

  /**
   * Resolves which player side ({@code 1}, {@code 2}, or {@code 0} if none) is tracked for {@code
   * match} given an optional {@code playerQuery} and {@code primaryProfileId}, excluding {@code
   * generic} and Play-the-Ghost opponent slots.
   */
  public static int resolveTrackedMatchSide(
      MatchRecord match, String playerQuery, String primaryProfileId) {
    Objects.requireNonNull(match, "match");
    String q = normalizeQuery(playerQuery);
    boolean ghost = match.discipline() == Discipline.PLAY_THE_GHOST;
    if (q.isEmpty()) {
      return EqualizerMetricsHelper.resolveDefaultSide(
          primaryProfileId, match.playerOneProfileId(), match.playerTwoProfileId(), ghost);
    }
    EqualizerMetricsHelper.MatchSides sides =
        new EqualizerMetricsHelper.MatchSides(
            match.playerOneName(),
            ghost ? "" : match.playerTwoName(),
            match.playerOneProfileId(),
            ghost ? ToolboxConstants.GENERIC_PLAYER_ID : match.playerTwoProfileId());
    return EqualizerMetricsHelper.resolveQueriedSide(sides, q, primaryProfileId);
  }

  private static String normalizeQuery(String query) {
    return query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
  }

  private static double share(int part, int total) {
    return total == 0 ? 0.0 : (part * ToolboxConstants.PERCENT_SCALE) / total;
  }
}
