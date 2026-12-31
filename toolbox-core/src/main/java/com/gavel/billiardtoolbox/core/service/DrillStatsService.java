/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.Drill;
import com.gavel.billiardtoolbox.core.model.DrillSession;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/** Manages practice drill templates, drill session logging, and hit-rate analytics. */
public final class DrillStatsService {

  private static final double PERCENT_SCALE = 100.0;
  private static final int RECENT_TREND_WINDOW = 5;

  /** Aggregated stats for a single drill across logged sessions. */
  public record DrillSummary(
      int sessionCount,
      int totalAttempts,
      int totalSuccesses,
      double overallPercent,
      int bestHighRun,
      double recentPercent) {}

  /** Input payload for logging a drill session. */
  public record DrillSessionRequest(
      String drillId,
      String drillNameSnapshot,
      int successCount,
      int attemptCount,
      int highRun,
      String notes,
      LocalDate sessionDate) {}

  private final LocalRepository repository;
  private final Clock clock;

  /**
   * Creates a drill statistics service.
   *
   * @param repository local JSON storage
   * @param clock injected clock
   */
  public DrillStatsService(LocalRepository repository, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /**
   * Lists built-in and custom drills (seeding defaults on first call).
   *
   * @return immutable list of drills
   * @throws IOException if storage fails
   */
  public List<Drill> listDrills() throws IOException {
    return repository.loadOrSeedDrills(clock.instant());
  }

  /**
   * Creates a custom practice drill.
   *
   * @param name drill title
   * @param skillArea skill focus category
   * @param instructions description/setup notes
   * @param targetAttempts target attempts per session
   * @return created drill
   * @throws IOException if storage fails
   */
  public Drill createCustomDrill(
      String name, String skillArea, String instructions, int targetAttempts) throws IOException {
    List<Drill> drills = new ArrayList<>(listDrills());
    Drill created =
        new Drill(
            UUID.randomUUID().toString(),
            name,
            skillArea,
            instructions,
            targetAttempts,
            false,
            clock.instant());
    drills.add(created);
    repository.saveDrills(drills);
    return created;
  }

  /**
   * Updates an existing custom drill template (refuses editing built-in drills).
   *
   * @param drillId target drill UUID
   * @param name updated title
   * @param skillArea updated skill area
   * @param instructions updated setup instructions
   * @param targetAttempts updated attempt target
   * @return updated drill
   * @throws IOException if storage fails
   */
  public Drill updateCustomDrill(
      String drillId, String name, String skillArea, String instructions, int targetAttempts)
      throws IOException {
    List<Drill> drills = new ArrayList<>(listDrills());
    for (int i = 0; i < drills.size(); i++) {
      Drill existing = drills.get(i);
      if (existing.id().equals(drillId)) {
        if (existing.builtIn()) {
          throw new IllegalArgumentException("Built-in drills cannot be modified");
        }
        Drill updated =
            new Drill(
                existing.id(),
                name,
                skillArea,
                instructions,
                targetAttempts,
                false,
                clock.instant());
        drills.set(i, updated);
        repository.saveDrills(drills);
        return updated;
      }
    }
    throw new IllegalArgumentException("Drill not found: " + drillId);
  }

  /**
   * Deletes a custom drill by ID (refuses removing built-in drills).
   *
   * @param drillId target drill UUID
   * @throws IOException if storage fails
   */
  public void deleteCustomDrill(String drillId) throws IOException {
    List<Drill> current = listDrills();
    for (Drill d : current) {
      if (d.id().equals(drillId) && d.builtIn()) {
        throw new IllegalArgumentException("Built-in drills cannot be deleted");
      }
    }
    repository.saveDrills(
        current.stream().filter(d -> !d.id().equals(drillId)).collect(Collectors.toList()));
  }

  /**
   * Logs a completed practice drill session with custom session date.
   *
   * @param request session parameters
   * @return saved drill session
   * @throws IOException if storage fails
   */
  public DrillSession logSession(DrillSessionRequest request) throws IOException {
    Instant now = clock.instant();
    DrillSession session =
        new DrillSession(
            UUID.randomUUID().toString(),
            request.drillId(),
            request.drillNameSnapshot(),
            request.successCount(),
            request.attemptCount(),
            request.highRun(),
            request.notes(),
            request.sessionDate(),
            now,
            now);
    List<DrillSession> sessions = new ArrayList<>(repository.loadDrillSessions());
    sessions.add(session);
    repository.saveDrillSessions(sessions);
    return session;
  }

  /**
   * Lists all saved drill sessions newest-first by {@code sessionDate}.
   *
   * @return immutable list of sessions
   * @throws IOException if storage fails
   */
  public List<DrillSession> listSessions() throws IOException {
    return repository.loadDrillSessions();
  }

  /**
   * Updates the session date and notes on a saved drill session.
   *
   * @param sessionId session UUID
   * @param sessionDate updated session date
   * @param notes updated notes
   * @return updated record
   * @throws IOException if storage fails
   */
  public DrillSession updateSessionDateAndNotes(
      String sessionId, LocalDate sessionDate, String notes) throws IOException {
    List<DrillSession> sessions = new ArrayList<>(repository.loadDrillSessions());
    for (int i = 0; i < sessions.size(); i++) {
      DrillSession s = sessions.get(i);
      if (s.id().equals(sessionId)) {
        DrillSession updated =
            new DrillSession(
                s.id(),
                s.drillId(),
                s.drillNameSnapshot(),
                s.successCount(),
                s.attemptCount(),
                s.highRun(),
                notes,
                sessionDate,
                s.completedAt(),
                clock.instant());
        sessions.set(i, updated);
        repository.saveDrillSessions(sessions);
        return updated;
      }
    }
    throw new IllegalArgumentException("DrillSession not found: " + sessionId);
  }

  /**
   * Deletes a drill session by ID.
   *
   * @param sessionId session UUID
   * @throws IOException if storage fails
   */
  public void deleteSession(String sessionId) throws IOException {
    repository.saveDrillSessions(
        repository.loadDrillSessions().stream()
            .filter(s -> !s.id().equals(sessionId))
            .collect(Collectors.toList()));
  }

  /**
   * Computes aggregate accuracy and personal best metrics across {@code sessions}.
   *
   * @param sessions filtered drill sessions
   * @return summary statistics
   */
  public static DrillSummary summarize(List<DrillSession> sessions) {
    if (sessions == null || sessions.isEmpty()) {
      return new DrillSummary(0, 0, 0, 0.0, 0, 0.0);
    }
    List<DrillSession> newestFirst =
        sessions.stream()
            .sorted(
                Comparator.comparing(DrillSession::sessionDate, Comparator.reverseOrder())
                    .thenComparing(DrillSession::completedAt, Comparator.reverseOrder()))
            .collect(Collectors.toList());
    int attempts = 0;
    int successes = 0;
    int bestHighRun = 0;
    int recentAttempts = 0;
    int recentSuccesses = 0;
    for (int i = 0; i < newestFirst.size(); i++) {
      DrillSession s = newestFirst.get(i);
      attempts += s.attemptCount();
      successes += s.successCount();
      if (s.highRun() > bestHighRun) {
        bestHighRun = s.highRun();
      }
      if (i < RECENT_TREND_WINDOW) {
        recentAttempts += s.attemptCount();
        recentSuccesses += s.successCount();
      }
    }
    double pct = attempts == 0 ? 0.0 : (successes * PERCENT_SCALE) / attempts;
    double recentPct =
        recentAttempts == 0 ? 0.0 : (recentSuccesses * PERCENT_SCALE) / recentAttempts;
    return new DrillSummary(newestFirst.size(), attempts, successes, pct, bestHighRun, recentPct);
  }
}
