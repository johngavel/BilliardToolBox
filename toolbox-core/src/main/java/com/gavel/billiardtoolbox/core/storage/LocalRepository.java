/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.storage;

import com.gavel.billiardtoolbox.core.model.ActiveMatchState;
import com.gavel.billiardtoolbox.core.model.AppSettings;
import com.gavel.billiardtoolbox.core.model.BreakLogEntry;
import com.gavel.billiardtoolbox.core.model.Drill;
import com.gavel.billiardtoolbox.core.model.DrillSession;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.ShotClockPersistedState;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaAction;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Local file-backed repository managing all JSON data files inside the application data directory.
 */
public final class LocalRepository {

  private final Path dataDir;
  private final JsonStore jsonStore;

  /**
   * Creates a repository rooted at {@code dataDir}.
   *
   * @param dataDir directory for all persisted JSON files
   */
  public LocalRepository(Path dataDir) {
    this(dataDir, new JsonStore());
  }

  /**
   * Creates a repository with an explicit {@link JsonStore}.
   *
   * @param dataDir directory for JSON storage
   * @param jsonStore JSON store helper
   */
  public LocalRepository(Path dataDir, JsonStore jsonStore) {
    this.dataDir = Objects.requireNonNull(dataDir, "dataDir");
    this.jsonStore = Objects.requireNonNull(jsonStore, "jsonStore");
  }

  /**
   * Resolves a file path inside {@code dataDir}.
   *
   * @param filename file name
   * @return resolved path
   */
  public Path resolve(String filename) {
    return dataDir.resolve(Objects.requireNonNull(filename, "filename"));
  }

  /**
   * Returns the root storage directory path.
   *
   * @return directory path
   */
  public Path getDataDir() {
    return dataDir;
  }

  /**
   * Loads the active in-progress match and undo stack, or empty when none exists.
   *
   * @return active match state
   * @throws IOException if storage cannot be read
   */
  public ActiveMatchState loadActiveMatch() throws IOException {
    return jsonStore.readObject(
        resolve(ToolboxConstants.ACTIVE_MATCH_FILE),
        ActiveMatchState.class,
        ActiveMatchState.empty());
  }

  /**
   * Persists the active in-progress match and undo stack.
   *
   * @param state active match state
   * @throws IOException if storage fails
   */
  public void saveActiveMatch(ActiveMatchState state) throws IOException {
    jsonStore.writeObject(
        resolve(ToolboxConstants.ACTIVE_MATCH_FILE),
        Objects.requireNonNull(state, "state"),
        ActiveMatchState.class);
  }

  /**
   * Loads full saved match history sorted newest-first by {@code sessionDate} then {@code
   * updatedAt}.
   *
   * @return immutable list of matches
   * @throws IOException if storage cannot be read
   */
  public List<MatchRecord> loadMatchHistory() throws IOException {
    return jsonStore
        .readList(resolve(ToolboxConstants.MATCH_HISTORY_FILE), MatchRecord.class)
        .stream()
        .sorted(
            Comparator.comparing(MatchRecord::sessionDate, Comparator.reverseOrder())
                .thenComparing(MatchRecord::updatedAt, Comparator.reverseOrder()))
        .collect(Collectors.toList());
  }

  /**
   * Persists full match history cleanly without truncation.
   *
   * @param matches list of matches
   * @throws IOException if write fails
   */
  public void saveMatchHistory(List<MatchRecord> matches) throws IOException {
    jsonStore.writeList(resolve(ToolboxConstants.MATCH_HISTORY_FILE), matches, MatchRecord.class);
  }

  /**
   * Loads the active standalone Accu-Stats TPA session and undo stack.
   *
   * @return active TPA state
   * @throws IOException if storage fails
   */
  public TpaAction.ActiveTpaState loadActiveTpa() throws IOException {
    return jsonStore.readObject(
        resolve(ToolboxConstants.TPA_ACTIVE_FILE),
        TpaAction.ActiveTpaState.class,
        TpaAction.ActiveTpaState.empty());
  }

  /**
   * Persists the active standalone TPA session and undo stack.
   *
   * @param state active TPA state
   * @throws IOException if write fails
   */
  public void saveActiveTpa(TpaAction.ActiveTpaState state) throws IOException {
    jsonStore.writeObject(
        resolve(ToolboxConstants.TPA_ACTIVE_FILE),
        Objects.requireNonNull(state, "state"),
        TpaAction.ActiveTpaState.class);
  }

  /**
   * Loads full standalone and linked TPA match history sorted newest-first.
   *
   * @return immutable list of TPA sessions
   * @throws IOException if storage fails
   */
  public List<TpaMatchRecord> loadTpaHistory() throws IOException {
    return jsonStore
        .readList(resolve(ToolboxConstants.TPA_HISTORY_FILE), TpaMatchRecord.class)
        .stream()
        .sorted(
            Comparator.comparing(TpaMatchRecord::sessionDate, Comparator.reverseOrder())
                .thenComparing(TpaMatchRecord::updatedAt, Comparator.reverseOrder()))
        .collect(Collectors.toList());
  }

  /**
   * Persists TPA match history cleanly without truncation.
   *
   * @param records TPA sessions
   * @throws IOException if write fails
   */
  public void saveTpaHistory(List<TpaMatchRecord> records) throws IOException {
    jsonStore.writeList(resolve(ToolboxConstants.TPA_HISTORY_FILE), records, TpaMatchRecord.class);
  }

  /**
   * Loads persisted shot-clock and elapsed match timer state, or null when none saved.
   *
   * @return persisted timer state or null
   * @throws IOException if storage cannot be read
   */
  public ShotClockPersistedState loadTimerState() throws IOException {
    return jsonStore.readObject(
        resolve(ToolboxConstants.TIMER_STATE_FILE), ShotClockPersistedState.class, null);
  }

  /**
   * Atomically persists or clears shot-clock and elapsed match timer state.
   *
   * @param state persisted timer snapshot (null deletes saved timer state)
   * @throws IOException if storage fails
   */
  public void saveTimerState(ShotClockPersistedState state) throws IOException {
    Path path = resolve(ToolboxConstants.TIMER_STATE_FILE);
    if (state == null) {
      jsonStore.deleteWithBackup(path);
      return;
    }
    jsonStore.writeObject(path, state, ShotClockPersistedState.class);
  }

  /**
   * Loads break performance logs sorted newest-first by {@code sessionDate} then {@code
   * recordedAt}.
   *
   * @return immutable break logs
   * @throws IOException if storage fails
   */
  public List<BreakLogEntry> loadBreakLogs() throws IOException {
    return jsonStore
        .readList(resolve(ToolboxConstants.BREAK_LOGS_FILE), BreakLogEntry.class)
        .stream()
        .sorted(
            Comparator.comparing(BreakLogEntry::sessionDate, Comparator.reverseOrder())
                .thenComparing(BreakLogEntry::recordedAt, Comparator.reverseOrder()))
        .collect(Collectors.toList());
  }

  /**
   * Persists break performance logs cleanly.
   *
   * @param logs break entries
   * @throws IOException if write fails
   */
  public void saveBreakLogs(List<BreakLogEntry> logs) throws IOException {
    jsonStore.writeList(resolve(ToolboxConstants.BREAK_LOGS_FILE), logs, BreakLogEntry.class);
  }

  /**
   * Loads practice drills, seeding built-in defaults idempotently on first launch.
   *
   * @param seedTime timestamp for initial seed creation
   * @return immutable list of drills
   * @throws IOException if storage fails
   */
  public List<Drill> loadOrSeedDrills(Instant seedTime) throws IOException {
    Path path = resolve(ToolboxConstants.DRILLS_FILE);
    List<Drill> existing = jsonStore.readList(path, Drill.class);
    if (existing.isEmpty() && !java.nio.file.Files.exists(path)) {
      List<Drill> seeded = SeedData.builtInDrills(Objects.requireNonNull(seedTime, "seedTime"));
      saveDrills(seeded);
      return seeded;
    }
    return existing;
  }

  /**
   * Persists drills catalog.
   *
   * @param drills drill list
   * @throws IOException if write fails
   */
  public void saveDrills(List<Drill> drills) throws IOException {
    jsonStore.writeList(resolve(ToolboxConstants.DRILLS_FILE), drills, Drill.class);
  }

  /**
   * Loads practice drill sessions sorted newest-first by {@code sessionDate} then {@code
   * completedAt}.
   *
   * @return immutable drill session list
   * @throws IOException if storage fails
   */
  public List<DrillSession> loadDrillSessions() throws IOException {
    return jsonStore
        .readList(resolve(ToolboxConstants.DRILL_SESSIONS_FILE), DrillSession.class)
        .stream()
        .sorted(
            Comparator.comparing(DrillSession::sessionDate, Comparator.reverseOrder())
                .thenComparing(DrillSession::completedAt, Comparator.reverseOrder()))
        .collect(Collectors.toList());
  }

  /**
   * Persists drill session history cleanly.
   *
   * @param sessions session list
   * @throws IOException if write fails
   */
  public void saveDrillSessions(List<DrillSession> sessions) throws IOException {
    jsonStore.writeList(
        resolve(ToolboxConstants.DRILL_SESSIONS_FILE), sessions, DrillSession.class);
  }

  /**
   * Loads saved player profiles sorted with primary user first then alphabetically by name.
   *
   * @return immutable list of player profiles
   * @throws IOException if storage fails
   */
  public List<PlayerProfile> loadPlayers() throws IOException {
    return jsonStore.readList(resolve(ToolboxConstants.PLAYERS_FILE), PlayerProfile.class).stream()
        .sorted(
            Comparator.comparing(PlayerProfile::primaryUser, Comparator.reverseOrder())
                .thenComparing(p -> p.name().toLowerCase(Locale.ROOT)))
        .collect(Collectors.toList());
  }

  /**
   * Persists player profiles cleanly.
   *
   * @param players player profiles
   * @throws IOException if write fails
   */
  public void savePlayers(List<PlayerProfile> players) throws IOException {
    jsonStore.writeList(resolve(ToolboxConstants.PLAYERS_FILE), players, PlayerProfile.class);
  }

  /**
   * Loads persisted application settings or null when no settings file exists yet.
   *
   * @return saved settings or null on fresh install
   * @throws IOException if storage fails
   */
  public AppSettings loadSavedSettingsOrNull() throws IOException {
    return jsonStore.readObject(
        resolve(ToolboxConstants.APP_SETTINGS_FILE), AppSettings.class, null);
  }

  /**
   * Loads application settings or defaults when absent.
   *
   * @param defaultNow timestamp for initial defaults
   * @return application settings
   * @throws IOException if storage fails
   */
  public AppSettings loadSettings(Instant defaultNow) throws IOException {
    AppSettings saved = loadSavedSettingsOrNull();
    return saved != null
        ? saved
        : AppSettings.defaults(Objects.requireNonNull(defaultNow, "defaultNow"));
  }

  /**
   * Persists application settings cleanly.
   *
   * @param settings settings to save
   * @throws IOException if write fails
   */
  public void saveSettings(AppSettings settings) throws IOException {
    jsonStore.writeObject(
        resolve(ToolboxConstants.APP_SETTINGS_FILE),
        Objects.requireNonNull(settings, "settings"),
        AppSettings.class);
  }
}
