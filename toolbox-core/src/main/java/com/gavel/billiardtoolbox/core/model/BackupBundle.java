/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** Versioned full-backup archive bundle aggregating all local user stores. */
public record BackupBundle(
    int schemaVersion,
    Instant exportedAt,
    List<MatchRecord> matchHistory,
    List<TpaMatchRecord> tpaHistory,
    List<BreakLogEntry> breakLogs,
    List<Drill> drills,
    List<DrillSession> drillSessions,
    List<PlayerProfile> players,
    AppSettings appSettings) {

  /** Validates schema version and creates defensive immutable list copies. */
  public BackupBundle {
    schemaVersion = ValidationUtils.requirePositive(schemaVersion, "schemaVersion");
    exportedAt = Objects.requireNonNull(exportedAt, "exportedAt");
    matchHistory = matchHistory == null ? List.of() : List.copyOf(matchHistory);
    tpaHistory = tpaHistory == null ? List.of() : List.copyOf(tpaHistory);
    breakLogs = breakLogs == null ? List.of() : List.copyOf(breakLogs);
    drills = drills == null ? List.of() : List.copyOf(drills);
    drillSessions = drillSessions == null ? List.of() : List.copyOf(drillSessions);
    players = players == null ? List.of() : List.copyOf(players);
    appSettings = Objects.requireNonNull(appSettings, "appSettings");
  }

  /** Summary counts returned after restoring a backup archive. */
  public record BackupRestoreResult(
      int matchesRestored,
      int tpaSessionsRestored,
      int breakLogsRestored,
      int drillsRestored,
      int drillSessionsRestored,
      int playersRestored) {}
}
