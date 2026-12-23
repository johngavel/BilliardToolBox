/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.ActiveMatchState;
import com.gavel.billiardtoolbox.core.model.AppSettings;
import com.gavel.billiardtoolbox.core.model.BackupBundle;
import com.gavel.billiardtoolbox.core.model.BackupRestoreMode;
import com.gavel.billiardtoolbox.core.model.BreakLogEntry;
import com.gavel.billiardtoolbox.core.model.Drill;
import com.gavel.billiardtoolbox.core.model.DrillSession;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaAction;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.storage.JsonStore;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import com.gavel.billiardtoolbox.core.storage.SchemaVersionException;
import com.google.gson.Gson;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Exports full local archives and restores schema-validated {@link BackupBundle} JSON files in
 * Replace or Merge-by-ID (`newer updatedAt wins`) modes.
 */
public final class BackupRestoreService {

  private static final Gson GSON = JsonStore.buildGson();

  private final LocalRepository repository;
  private final Clock clock;

  /**
   * Creates a backup/restore service.
   *
   * @param repository local JSON storage
   * @param clock injected clock
   */
  public BackupRestoreService(LocalRepository repository, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /** Serializes all local histories, drills, player profiles, and settings into one JSON string. */
  public String exportBackupJson() throws IOException {
    Instant now = clock.instant();
    BackupBundle bundle =
        new BackupBundle(
            ToolboxConstants.SCHEMA_VERSION,
            now,
            repository.loadMatchHistory(),
            repository.loadTpaHistory(),
            repository.loadBreakLogs(),
            repository.loadOrSeedDrills(now),
            repository.loadDrillSessions(),
            repository.loadPlayers(),
            repository.loadSettings(now));
    return GSON.toJson(bundle);
  }

  /** Validates and restores a JSON backup archive using {@code mode}. */
  public BackupBundle.BackupRestoreResult restoreBackupJson(
      String backupJson, BackupRestoreMode mode) throws IOException {
    Objects.requireNonNull(mode, "mode");
    BackupBundle incoming = parseAndValidate(backupJson);
    if (mode == BackupRestoreMode.REPLACE) {
      return applyReplace(incoming);
    }
    return applyMerge(incoming, clock.instant());
  }

  private BackupBundle parseAndValidate(String json) throws IOException {
    if (json == null || json.isBlank()) {
      throw new IOException("Backup archive is empty");
    }
    final BackupBundle bundle;
    try {
      bundle = GSON.fromJson(json, BackupBundle.class);
    } catch (RuntimeException ex) {
      throw new IOException("Invalid backup archive JSON: " + ex.getMessage(), ex);
    }
    return validateBundle(bundle);
  }

  private BackupBundle validateBundle(BackupBundle bundle) throws IOException {
    if (bundle == null || bundle.appSettings() == null) {
      throw new IOException("Incomplete backup archive missing required fields");
    }
    if (bundle.schemaVersion() > ToolboxConstants.SCHEMA_VERSION) {
      throw new SchemaVersionException(bundle.schemaVersion(), ToolboxConstants.SCHEMA_VERSION);
    }
    return bundle;
  }

  private BackupBundle.BackupRestoreResult applyReplace(BackupBundle incoming) throws IOException {
    repository.saveActiveMatch(ActiveMatchState.empty());
    repository.saveActiveTpa(TpaAction.ActiveTpaState.empty());
    repository.saveTimerState(null);
    repository.saveMatchHistory(incoming.matchHistory());
    repository.saveTpaHistory(incoming.tpaHistory());
    repository.saveBreakLogs(incoming.breakLogs());
    repository.saveDrills(incoming.drills());
    repository.saveDrillSessions(incoming.drillSessions());
    List<PlayerProfile> normalizedPlayers = normalizePlayers(incoming.players());
    repository.savePlayers(normalizedPlayers);
    repository.saveSettings(incoming.appSettings());
    return new BackupBundle.BackupRestoreResult(
        incoming.matchHistory().size(),
        incoming.tpaHistory().size(),
        incoming.breakLogs().size(),
        incoming.drills().size(),
        incoming.drillSessions().size(),
        normalizedPlayers.size());
  }

  private BackupBundle.BackupRestoreResult applyMerge(BackupBundle incoming, Instant now)
      throws IOException {
    List<MatchRecord> matches =
        mergeById(
            repository.loadMatchHistory(),
            incoming.matchHistory(),
            MatchRecord::id,
            MatchRecord::updatedAt);
    List<TpaMatchRecord> tpa =
        mergeById(
            repository.loadTpaHistory(),
            incoming.tpaHistory(),
            TpaMatchRecord::id,
            TpaMatchRecord::updatedAt);
    List<BreakLogEntry> breaks =
        mergeById(
            repository.loadBreakLogs(),
            incoming.breakLogs(),
            BreakLogEntry::id,
            BreakLogEntry::updatedAt);
    repository.saveMatchHistory(matches);
    repository.saveTpaHistory(tpa);
    repository.saveBreakLogs(breaks);
    return mergeDrillsPlayersAndSettings(incoming, now, matches.size(), tpa.size(), breaks.size());
  }

  private BackupBundle.BackupRestoreResult mergeDrillsPlayersAndSettings(
      BackupBundle incoming, Instant now, int matchCount, int tpaCount, int breakCount)
      throws IOException {
    List<Drill> drills =
        mergeById(repository.loadOrSeedDrills(now), incoming.drills(), Drill::id, Drill::updatedAt);
    List<DrillSession> drillSessions =
        mergeById(
            repository.loadDrillSessions(),
            incoming.drillSessions(),
            DrillSession::id,
            DrillSession::updatedAt);
    List<PlayerProfile> players =
        normalizePlayers(
            mergeById(
                repository.loadPlayers(),
                incoming.players(),
                PlayerProfile::id,
                PlayerProfile::updatedAt));
    AppSettings currentSettings = repository.loadSettings(now);
    AppSettings mergedSettings =
        incoming.appSettings().updatedAt().isAfter(currentSettings.updatedAt())
            ? incoming.appSettings()
            : currentSettings;
    repository.saveDrills(drills);
    repository.saveDrillSessions(drillSessions);
    repository.savePlayers(players);
    repository.saveSettings(mergedSettings);
    return new BackupBundle.BackupRestoreResult(
        matchCount, tpaCount, breakCount, drills.size(), drillSessions.size(), players.size());
  }

  private static List<PlayerProfile> normalizePlayers(List<PlayerProfile> merged) {
    Map<String, PlayerProfile> byLowerName = new LinkedHashMap<>();
    for (PlayerProfile p : merged) {
      String key = p.name().toLowerCase(Locale.ROOT);
      PlayerProfile existing = byLowerName.get(key);
      if (existing == null || p.updatedAt().isAfter(existing.updatedAt())) {
        byLowerName.put(key, p);
      }
    }
    return enforceSinglePrimary(new ArrayList<>(byLowerName.values()));
  }

  private static List<PlayerProfile> enforceSinglePrimary(List<PlayerProfile> profiles) {
    PlayerProfile newestPrimary = null;
    for (PlayerProfile p : profiles) {
      if (p.primaryUser()
          && (newestPrimary == null || p.updatedAt().isAfter(newestPrimary.updatedAt()))) {
        newestPrimary = p;
      }
    }
    if (newestPrimary == null) {
      return profiles;
    }
    String keepId = newestPrimary.id();
    List<PlayerProfile> out = new ArrayList<>(profiles.size());
    for (PlayerProfile p : profiles) {
      if (p.primaryUser() && !p.id().equals(keepId)) {
        out.add(
            new PlayerProfile(
                p.id(), p.name(), p.eightBallSl(), p.nineBallSl(), false, p.updatedAt()));
      } else {
        out.add(p);
      }
    }
    return out;
  }

  private static <T> List<T> mergeById(
      List<T> local, List<T> incoming, Function<T, String> idFn, Function<T, Instant> updatedFn) {
    Map<String, T> merged = new LinkedHashMap<>();
    for (T item : local) {
      merged.put(idFn.apply(item), item);
    }
    for (T candidate : incoming) {
      String id = idFn.apply(candidate);
      T existing = merged.get(id);
      if (existing == null || updatedFn.apply(candidate).isAfter(updatedFn.apply(existing))) {
        merged.put(id, candidate);
      }
    }
    return new ArrayList<>(merged.values());
  }
}
