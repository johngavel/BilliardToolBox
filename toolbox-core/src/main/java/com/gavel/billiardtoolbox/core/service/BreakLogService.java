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
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/** Manages break performance logging, profile name resolution, metadata edits, and break stats. */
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
  private final PlayerProfileService profileService;

  /**
   * Creates a break log service backed by {@code repository}.
   *
   * @param repository local JSON repository
   * @param clock injected clock
   */
  public BreakLogService(LocalRepository repository, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.profileService = new PlayerProfileService(repository, clock);
  }

  /**
   * Lists all saved break log entries newest-first by session date with live profile name
   * resolution.
   *
   * @return immutable break logs list
   * @throws IOException if storage fails
   */
  public List<BreakLogEntry> listLogs() throws IOException {
    Map<String, String> names = profileService.nameMap();
    List<BreakLogEntry> raw = repository.loadBreakLogs();
    List<BreakLogEntry> resolved = new ArrayList<>(raw.size());
    for (BreakLogEntry entry : raw) {
      resolved.add(resolveName(entry, names));
    }
    return List.copyOf(resolved);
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
   * Updates editable {@code sessionDate} and {@code notes} on a saved break log entry.
   *
   * @param entryId entry UUID
   * @param sessionDate updated session date
   * @param notes updated notes
   * @return updated entry
   * @throws IOException if storage fails
   */
  public BreakLogEntry updateMetadata(String entryId, LocalDate sessionDate, String notes)
      throws IOException {
    List<BreakLogEntry> all = new ArrayList<>(repository.loadBreakLogs());
    for (int i = 0; i < all.size(); i++) {
      BreakLogEntry e = all.get(i);
      if (e.id().equals(entryId)) {
        BreakLogEntry updated =
            new BreakLogEntry(
                e.id(),
                e.linkedMatchId(),
                e.playerProfileId(),
                e.playerName(),
                e.discipline(),
                e.tableSize(),
                e.ballsMade(),
                e.wetBreak(),
                e.instantMoneyBallWin(),
                e.cueBallControl(),
                notes,
                sessionDate,
                e.recordedAt(),
                clock.instant());
        all.set(i, updated);
        repository.saveBreakLogs(all);
        return updated;
      }
    }
    throw new IllegalArgumentException("Break log entry not found: " + entryId);
  }

  /**
   * Deletes a break log entry by ID.
   *
   * @param entryId entry ID
   * @throws IOException if storage fails
   */
  public void deleteLog(String entryId) throws IOException {
    List<BreakLogEntry> remaining =
        repository.loadBreakLogs().stream()
            .filter(b -> !b.id().equals(entryId))
            .collect(Collectors.toList());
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

  private static BreakLogEntry resolveName(BreakLogEntry e, Map<String, String> names) {
    String live = PlayerProfileService.resolveName(names, e.playerProfileId(), e.playerName());
    if (live.equals(e.playerName())) {
      return e;
    }
    return new BreakLogEntry(
        e.id(),
        e.linkedMatchId(),
        e.playerProfileId(),
        live,
        e.discipline(),
        e.tableSize(),
        e.ballsMade(),
        e.wetBreak(),
        e.instantMoneyBallWin(),
        e.cueBallControl(),
        e.notes(),
        e.sessionDate(),
        e.recordedAt(),
        e.updatedAt());
  }
}
