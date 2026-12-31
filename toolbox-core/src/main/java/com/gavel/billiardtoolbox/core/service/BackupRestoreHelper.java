/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.ActiveMatchState;
import com.gavel.billiardtoolbox.core.model.BreakLogEntry;
import com.gavel.billiardtoolbox.core.model.Drill;
import com.gavel.billiardtoolbox.core.model.MatchAction;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.model.TpaAction;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.storage.SeedData;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Package-private normalization, deduplication, built-in drill protection, and profile-ID remapping
 * helpers for {@link BackupRestoreService}.
 */
final class BackupRestoreHelper {

  record NormalizedPlayers(List<PlayerProfile> profiles, Map<String, String> idRemap) {}

  private BackupRestoreHelper() {}

  static <T> List<T> mergeById(
      List<T> local, List<T> incoming, Function<T, String> idFn, Function<T, Instant> updatedFn) {
    Map<String, T> merged = new LinkedHashMap<>();
    for (T item : local) {
      putIfNewer(merged, item, idFn, updatedFn);
    }
    for (T candidate : incoming) {
      putIfNewer(merged, candidate, idFn, updatedFn);
    }
    return new ArrayList<>(merged.values());
  }

  static <T> List<T> dedupeById(
      List<T> items, Function<T, String> idFn, Function<T, Instant> updatedFn) {
    return mergeById(List.of(), items, idFn, updatedFn);
  }

  static List<Drill> normalizeDrills(List<Drill> candidates, Instant now) {
    List<Drill> canonical = SeedData.builtInDrills(now);
    Map<String, Drill> out = new LinkedHashMap<>();
    for (Drill builtIn : canonical) {
      out.put(builtIn.id(), builtIn);
    }
    Map<String, Drill> customById = new LinkedHashMap<>();
    for (Drill d : candidates) {
      if (!out.containsKey(d.id()) && !d.builtIn()) {
        putIfNewer(customById, d, Drill::id, Drill::updatedAt);
      }
    }
    out.putAll(customById);
    return new ArrayList<>(out.values());
  }

  static NormalizedPlayers normalizePlayers(List<PlayerProfile> candidates) {
    List<PlayerProfile> allowed =
        candidates.stream()
            .filter(
                p ->
                    !PlayerProfile.isGenericId(p.id())
                        && !PlayerProfile.isReservedGenericName(p.name()))
            .collect(Collectors.toList());
    List<PlayerProfile> uniqueById =
        dedupeById(allowed, PlayerProfile::id, PlayerProfile::updatedAt);
    Map<String, PlayerProfile> byLowerName = new LinkedHashMap<>();
    Map<String, String> idRemap = new LinkedHashMap<>();
    for (PlayerProfile p : uniqueById) {
      String key = p.name().toLowerCase(Locale.ROOT);
      PlayerProfile existing = byLowerName.get(key);
      if (existing == null) {
        byLowerName.put(key, p);
      } else if (p.updatedAt().isAfter(existing.updatedAt())) {
        recordRemap(idRemap, existing.id(), p.id());
        byLowerName.put(key, p);
      } else {
        recordRemap(idRemap, p.id(), existing.id());
      }
    }
    List<PlayerProfile> singlePrimary = enforceSinglePrimary(new ArrayList<>(byLowerName.values()));
    return new NormalizedPlayers(singlePrimary, idRemap);
  }

  static List<MatchRecord> remapMatches(List<MatchRecord> matches, Map<String, String> idRemap) {
    if (idRemap.isEmpty()) {
      return matches;
    }
    List<MatchRecord> out = new ArrayList<>(matches.size());
    for (MatchRecord m : matches) {
      out.add(remapMatch(m, idRemap));
    }
    return out;
  }

  static ActiveMatchState remapActiveMatch(ActiveMatchState state, Map<String, String> idRemap) {
    if (idRemap.isEmpty() || state == null || state.activeMatch() == null) {
      return state;
    }
    MatchRecord active = remapMatch(state.activeMatch(), idRemap);
    List<MatchAction> stack = new ArrayList<>(state.undoStack().size());
    for (MatchAction a : state.undoStack()) {
      stack.add(
          new MatchAction(
              a.description(),
              remapMatch(a.previousState(), idRemap),
              a.previousTurnStartRackState(),
              a.previousBreakTurnOfCurrentRack(),
              a.previousRackBaseline()));
    }
    return new ActiveMatchState(
        active,
        stack,
        state.turnStartRackState(),
        state.breakTurnOfCurrentRack(),
        state.rackBaseline());
  }

  static List<TpaMatchRecord> remapTpaRecords(
      List<TpaMatchRecord> records, Map<String, String> idRemap) {
    if (idRemap.isEmpty()) {
      return records;
    }
    List<TpaMatchRecord> out = new ArrayList<>(records.size());
    for (TpaMatchRecord r : records) {
      out.add(remapTpa(r, idRemap));
    }
    return out;
  }

  static TpaAction.ActiveTpaState remapActiveTpa(
      TpaAction.ActiveTpaState state, Map<String, String> idRemap) {
    if (idRemap.isEmpty() || state == null || state.activeSession() == null) {
      return state;
    }
    TpaMatchRecord active = remapTpa(state.activeSession(), idRemap);
    List<TpaAction> stack = new ArrayList<>(state.undoStack().size());
    for (TpaAction a : state.undoStack()) {
      stack.add(new TpaAction(a.description(), remapTpa(a.previousState(), idRemap)));
    }
    return new TpaAction.ActiveTpaState(active, stack);
  }

  static List<BreakLogEntry> remapBreakLogs(List<BreakLogEntry> logs, Map<String, String> idRemap) {
    if (idRemap.isEmpty()) {
      return logs;
    }
    List<BreakLogEntry> out = new ArrayList<>(logs.size());
    for (BreakLogEntry b : logs) {
      String mapped = remapId(b.playerProfileId(), idRemap);
      if (mapped == null || mapped.equals(b.playerProfileId())) {
        out.add(b);
      } else {
        out.add(
            new BreakLogEntry(
                b.id(),
                b.linkedMatchId(),
                mapped,
                b.playerName(),
                b.discipline(),
                b.tableSize(),
                b.ballsMade(),
                b.wetBreak(),
                b.instantMoneyBallWin(),
                b.cueBallControl(),
                b.notes(),
                b.sessionDate(),
                b.recordedAt(),
                b.updatedAt()));
      }
    }
    return out;
  }

  private static MatchRecord remapMatch(MatchRecord m, Map<String, String> idRemap) {
    PlayerSlot p1 = remapSlot(m.playerOne(), idRemap);
    PlayerSlot p2 = remapSlot(m.playerTwo(), idRemap);
    if (p1 == m.playerOne() && p2 == m.playerTwo()) {
      return m;
    }
    return m.withPlayersAndTurns(p1, p2, m.activePlayer(), m.inningCount(), m.updatedAt());
  }

  private static PlayerSlot remapSlot(PlayerSlot s, Map<String, String> idRemap) {
    String mapped = remapId(s.profileId(), idRemap);
    if (mapped == null || mapped.equals(s.profileId())) {
      return s;
    }
    return new PlayerSlot(
        mapped,
        s.name(),
        s.skillLevel(),
        s.target(),
        s.score(),
        s.matchPoints(),
        s.defenses(),
        s.breakAndRuns(),
        s.snapWins(),
        s.timeoutsUsedThisRack());
  }

  private static TpaMatchRecord remapTpa(TpaMatchRecord r, Map<String, String> idRemap) {
    String p1 = remapId(r.playerOneProfileId(), idRemap);
    String p2 = remapId(r.playerTwoProfileId(), idRemap);
    if (equalsNullable(p1, r.playerOneProfileId()) && equalsNullable(p2, r.playerTwoProfileId())) {
      return r;
    }
    return new TpaMatchRecord(
        r.id(),
        r.linkedMatchId(),
        r.sourceType(),
        r.disciplineLabel(),
        r.tableSize(),
        p1,
        p2,
        r.playerOneName(),
        r.playerTwoName(),
        r.playerOneScore(),
        r.playerTwoScore(),
        r.raceTarget(),
        r.startingBreakerPlayer(),
        r.activePlayer(),
        r.currentRackNumber(),
        r.currentInningNumber(),
        r.innings(),
        r.soloMode(),
        r.endedEarly(),
        r.completed(),
        r.notes(),
        r.sessionDate(),
        r.startedAt(),
        r.updatedAt());
  }

  private static void recordRemap(Map<String, String> remap, String fromId, String toId) {
    if (fromId.equals(toId)) {
      return;
    }
    for (Map.Entry<String, String> entry : remap.entrySet()) {
      if (entry.getValue().equals(fromId)) {
        entry.setValue(toId);
      }
    }
    remap.put(fromId, toId);
  }

  private static String remapId(String id, Map<String, String> remap) {
    return id == null ? null : remap.getOrDefault(id, id);
  }

  private static boolean equalsNullable(String a, String b) {
    return a == null ? b == null : a.equals(b);
  }

  private static <T> void putIfNewer(
      Map<String, T> map, T candidate, Function<T, String> idFn, Function<T, Instant> updatedFn) {
    String id = idFn.apply(candidate);
    T existing = map.get(id);
    if (existing == null || updatedFn.apply(candidate).isAfter(updatedFn.apply(existing))) {
      map.put(id, candidate);
    }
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
}
