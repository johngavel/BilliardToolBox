/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.BreakControl;
import com.gavel.billiardtoolbox.core.model.BreakLogEntry;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Manages break performance logging and aggregate break statistics cleanly. */
public final class BreakLogService {

  private static final double PERCENT_SCALE = 100.0;

  /** Parameter object for recording a break shot entry. */
  public record BreakLogRequest(
      String linkedMatchId,
      String playerProfileId,
      String playerName,
      Discipline discipline,
      TableSize tableSize,
      int ballsMade,
      boolean instantMoneyBallWin,
      BreakControl cueBallControl,
      String notes,
      LocalDate sessionDate) {}

  /** Aggregate break statistics across a filtered list of entries. */
  public record BreakSummary(
      int totalBreaks,
      double wetBreakPercent,
      double avgBallsMade,
      double centerParkPercent,
      double scratchPercent) {}

  private final LocalRepository repository;
  private final Clock clock;

  /**
   * Creates a break log service backed by {@code repository}.
   *
   * @param repository local JSON repository
   * @param clock injected clock
   */
  public BreakLogService(LocalRepository repository, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /**
   * Lists all saved break log entries newest-first by session date.
   *
   * @return immutable break logs list
   * @throws IOException if storage fails
   */
  public List<BreakLogEntry> listLogs() throws IOException {
    return repository.loadBreakLogs();
  }

  /**
   * Persists a new break performance log entry.
   *
   * @param request break parameters
   * @return saved entry
   * @throws IOException if storage fails
   */
  public BreakLogEntry logBreak(BreakLogRequest request) throws IOException {
    Instant now = clock.instant();
    boolean wet = request.ballsMade() > 0 && request.cueBallControl() != BreakControl.SCRATCH;
    BreakLogEntry entry =
        new BreakLogEntry(
            UUID.randomUUID().toString(),
            request.linkedMatchId(),
            request.playerProfileId(),
            request.playerName(),
            request.discipline(),
            request.tableSize(),
            request.ballsMade(),
            wet,
            request.instantMoneyBallWin(),
            request.cueBallControl(),
            request.notes(),
            request.sessionDate(),
            now,
            now);
    List<BreakLogEntry> all = new ArrayList<>(repository.loadBreakLogs());
    all.add(entry);
    repository.saveBreakLogs(all);
    return entry;
  }

  /**
   * Deletes a break log entry by ID.
   *
   * @param entryId entry ID
   * @throws IOException if storage fails
   */
  public void deleteLog(String entryId) throws IOException {
    List<BreakLogEntry> remaining =
        repository.loadBreakLogs().stream().filter(b -> !b.id().equals(entryId)).toList();
    repository.saveBreakLogs(remaining);
  }

  /**
   * Computes aggregate break metrics across {@code entries}.
   *
   * @param entries filtered break log entries
   * @return summary metrics
   */
  public static BreakSummary summarize(List<BreakLogEntry> entries) {
    if (entries == null || entries.isEmpty()) {
      return new BreakSummary(0, 0.0, 0.0, 0.0, 0.0);
    }
    int total = entries.size();
    int wet = 0;
    int balls = 0;
    int center = 0;
    int scratches = 0;
    for (BreakLogEntry entry : entries) {
      balls += entry.ballsMade();
      if (entry.wetBreak()) {
        wet++;
      }
      if (entry.cueBallControl() == BreakControl.CENTER_PARK) {
        center++;
      } else if (entry.cueBallControl() == BreakControl.SCRATCH) {
        scratches++;
      }
    }
    return new BreakSummary(
        total,
        (wet * PERCENT_SCALE) / total,
        (double) balls / total,
        (center * PERCENT_SCALE) / total,
        (scratches * PERCENT_SCALE) / total);
  }
}
