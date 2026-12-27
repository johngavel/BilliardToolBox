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
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
    Instant now = clock.instant();
    if (mode == BackupRestoreMode.REPLACE) {
      return applyReplace(incoming, now);
    }
    return applyMerge(incoming, now);
  }

  private BackupBundle parseAndValidate(String json) throws IOException {
    if (json == null || json.isBlank()) {
      throw new IOException("Backup archive is empty");
    }
    JsonObject root = JsonStore.parseAndValidateSchemaHeader(json, "backup archive");
    if (!root.has("appSettings") || !root.get("appSettings").isJsonObject()) {
      throw new IOException("Incomplete backup archive missing appSettings");
    }
    return decodeBundle(root);
  }

  private BackupBundle decodeBundle(JsonObject root) throws IOException {
    JsonObject sanitized = stripReservedGenericPlayers(root);
    final BackupBundle bundle;
    try {
      bundle = GSON.fromJson(sanitized, BackupBundle.class);
    } catch (RuntimeException ex) {
      throw new IOException("Invalid backup archive JSON: " + ex.getMessage(), ex);
    }
    if (bundle == null || bundle.appSettings() == null) {
      throw new IOException("Incomplete backup archive missing required fields");
    }
    return bundle;
  }

  private static JsonObject stripReservedGenericPlayers(JsonObject root) {
    if (!root.has("players") || !root.get("players").isJsonArray()) {
      return root;
    }
    JsonArray filtered = new JsonArray();
    for (JsonElement elem : root.getAsJsonArray("players")) {
      if (elem != null
          && elem.isJsonObject()
          && isReservedGenericPlayerJson(elem.getAsJsonObject())) {
        continue;
      }
      filtered.add(elem);
    }
    JsonObject copy = root.deepCopy();
    copy.add("players", filtered);
    return copy;
  }

  private static boolean isReservedGenericPlayerJson(JsonObject obj) {
    JsonElement idElement = obj.get("id");
    if (idElement != null
        && idElement.isJsonPrimitive()
        && PlayerProfile.isGenericId(idElement.getAsString())) {
      return true;
    }
    JsonElement nameElement = obj.get("name");
    return nameElement != null
        && nameElement.isJsonPrimitive()
        && PlayerProfile.isReservedGenericName(nameElement.getAsString());
  }

  private BackupBundle.BackupRestoreResult applyReplace(BackupBundle incoming, Instant now)
      throws IOException {
    BackupRestoreHelper.NormalizedPlayers normPlayers =
        BackupRestoreHelper.normalizePlayers(incoming.players());
    Map<String, String> remap = normPlayers.idRemap();
    int[] histCounts = saveReplacedHistories(incoming, remap);
    List<Drill> drills = BackupRestoreHelper.normalizeDrills(incoming.drills(), now);
    List<DrillSession> drillSessions =
        BackupRestoreHelper.dedupeById(
            incoming.drillSessions(), DrillSession::id, DrillSession::updatedAt);
    repository.saveDrills(drills);
    repository.saveDrillSessions(drillSessions);
    repository.savePlayers(normPlayers.profiles());
    repository.saveSettings(incoming.appSettings());
    return new BackupBundle.BackupRestoreResult(
        histCounts[0],
        histCounts[1],
        histCounts[2],
        drills.size(),
        drillSessions.size(),
        normPlayers.profiles().size());
  }

  private int[] saveReplacedHistories(BackupBundle incoming, Map<String, String> remap)
      throws IOException {
    List<MatchRecord> matches =
        BackupRestoreHelper.remapMatches(
            BackupRestoreHelper.dedupeById(
                incoming.matchHistory(), MatchRecord::id, MatchRecord::updatedAt),
            remap);
    List<TpaMatchRecord> tpa =
        BackupRestoreHelper.remapTpaRecords(
            BackupRestoreHelper.dedupeById(
                incoming.tpaHistory(), TpaMatchRecord::id, TpaMatchRecord::updatedAt),
            remap);
    List<BreakLogEntry> breaks =
        BackupRestoreHelper.remapBreakLogs(
            BackupRestoreHelper.dedupeById(
                incoming.breakLogs(), BreakLogEntry::id, BreakLogEntry::updatedAt),
            remap);
    repository.saveActiveMatch(ActiveMatchState.empty());
    repository.saveActiveTpa(TpaAction.ActiveTpaState.empty());
    repository.saveTimerState(null);
    repository.saveMatchHistory(matches);
    repository.saveTpaHistory(tpa);
    repository.saveBreakLogs(breaks);
    return new int[] {matches.size(), tpa.size(), breaks.size()};
  }

  private BackupBundle.BackupRestoreResult applyMerge(BackupBundle incoming, Instant now)
      throws IOException {
    BackupRestoreHelper.NormalizedPlayers normPlayers =
        BackupRestoreHelper.normalizePlayers(
            BackupRestoreHelper.mergeById(
                repository.loadPlayers(),
                incoming.players(),
                PlayerProfile::id,
                PlayerProfile::updatedAt));
    Map<String, String> remap = normPlayers.idRemap();
    int[] historyCounts = mergeAndSaveHistories(incoming, remap);
    remapAndSaveActiveSessions(remap);
    return finishMerge(incoming, normPlayers.profiles(), now, historyCounts);
  }

  private int[] mergeAndSaveHistories(BackupBundle incoming, Map<String, String> remap)
      throws IOException {
    List<MatchRecord> matches =
        BackupRestoreHelper.remapMatches(
            BackupRestoreHelper.mergeById(
                repository.loadMatchHistory(),
                incoming.matchHistory(),
                MatchRecord::id,
                MatchRecord::updatedAt),
            remap);
    List<TpaMatchRecord> tpa =
        BackupRestoreHelper.remapTpaRecords(
            BackupRestoreHelper.mergeById(
                repository.loadTpaHistory(),
                incoming.tpaHistory(),
                TpaMatchRecord::id,
                TpaMatchRecord::updatedAt),
            remap);
    List<BreakLogEntry> breaks =
        BackupRestoreHelper.remapBreakLogs(
            BackupRestoreHelper.mergeById(
                repository.loadBreakLogs(),
                incoming.breakLogs(),
                BreakLogEntry::id,
                BreakLogEntry::updatedAt),
            remap);
    repository.saveMatchHistory(matches);
    repository.saveTpaHistory(tpa);
    repository.saveBreakLogs(breaks);
    return new int[] {matches.size(), tpa.size(), breaks.size()};
  }

  private void remapAndSaveActiveSessions(Map<String, String> remap) throws IOException {
    if (remap.isEmpty()) {
      return;
    }
    ActiveMatchState activeMatch = repository.loadActiveMatch();
    if (activeMatch != null && activeMatch.activeMatch() != null) {
      repository.saveActiveMatch(BackupRestoreHelper.remapActiveMatch(activeMatch, remap));
    }
    TpaAction.ActiveTpaState activeTpa = repository.loadActiveTpa();
    if (activeTpa != null && activeTpa.activeSession() != null) {
      repository.saveActiveTpa(BackupRestoreHelper.remapActiveTpa(activeTpa, remap));
    }
  }

  private BackupBundle.BackupRestoreResult finishMerge(
      BackupBundle incoming, List<PlayerProfile> players, Instant now, int[] historyCounts)
      throws IOException {
    List<Drill> drills =
        BackupRestoreHelper.normalizeDrills(
            BackupRestoreHelper.mergeById(
                repository.loadOrSeedDrills(now), incoming.drills(), Drill::id, Drill::updatedAt),
            now);
    List<DrillSession> drillSessions =
        BackupRestoreHelper.mergeById(
            repository.loadDrillSessions(),
            incoming.drillSessions(),
            DrillSession::id,
            DrillSession::updatedAt);
    AppSettings currentSettings = repository.loadSavedSettingsOrNull();
    AppSettings mergedSettings =
        (currentSettings == null
                || incoming.appSettings().updatedAt().isAfter(currentSettings.updatedAt()))
            ? incoming.appSettings()
            : currentSettings;
    repository.saveDrills(drills);
    repository.saveDrillSessions(drillSessions);
    repository.savePlayers(players);
    repository.saveSettings(mergedSettings);
    return new BackupBundle.BackupRestoreResult(
        historyCounts[0],
        historyCounts[1],
        historyCounts[2],
        drills.size(),
        drillSessions.size(),
        players.size());
  }
}
