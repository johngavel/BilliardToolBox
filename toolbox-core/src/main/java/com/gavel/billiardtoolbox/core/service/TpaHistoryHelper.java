/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** Package-private helper managing TPA history filtering, live profile names, and match sync. */
final class TpaHistoryHelper {

  private final LocalRepository repository;
  private final PlayerProfileService profileService;

  TpaHistoryHelper(LocalRepository repository, PlayerProfileService profileService) {
    this.repository = repository;
    this.profileService = profileService;
  }

  List<TpaMatchRecord> listHistory(TpaSessionService.TpaFilter filter) throws IOException {
    Map<String, String> names = profileService.nameMap();
    List<TpaMatchRecord> out = new ArrayList<>();
    for (TpaMatchRecord r : repository.loadTpaHistory()) {
      TpaMatchRecord resolved = resolveNames(r, names);
      if (matchesFilter(resolved, filter)) {
        out.add(resolved);
      }
    }
    return out;
  }

  TpaMatchRecord updateMetadata(String id, LocalDate sessionDate, String notes, Instant now)
      throws IOException {
    List<TpaMatchRecord> history = new ArrayList<>(repository.loadTpaHistory());
    for (int i = 0; i < history.size(); i++) {
      TpaMatchRecord r = history.get(i);
      if (r.id().equals(id)) {
        TpaMatchRecord updated = copyMeta(r, sessionDate, notes, now);
        history.set(i, updated);
        repository.saveTpaHistory(history);
        if (updated.linkedMatchId() != null) {
          syncLinkedMatchMetadata(updated.linkedMatchId(), sessionDate, notes, now);
        }
        return updated;
      }
    }
    throw new IllegalArgumentException("TPA session not found: " + id);
  }

  void deleteSession(String id, Instant now) throws IOException {
    List<TpaMatchRecord> existing = repository.loadTpaHistory();
    String linkedMatchId = findLinkedMatchId(existing, id);
    repository.saveTpaHistory(
        existing.stream().filter(r -> !r.id().equals(id)).collect(Collectors.toList()));
    if (linkedMatchId != null) {
      detachLinkedMatchTpa(linkedMatchId, now);
    }
  }

  private static String findLinkedMatchId(List<TpaMatchRecord> existing, String id) {
    for (TpaMatchRecord r : existing) {
      if (r.id().equals(id)) {
        return r.linkedMatchId();
      }
    }
    return null;
  }

  private void syncLinkedMatchMetadata(String matchId, LocalDate date, String notes, Instant now)
      throws IOException {
    List<MatchRecord> matches = new ArrayList<>(repository.loadMatchHistory());
    for (int i = 0; i < matches.size(); i++) {
      MatchRecord m = matches.get(i);
      if (m.id().equals(matchId)) {
        matches.set(i, m.withMetadata(m.elapsedMillis(), date, notes, now));
        repository.saveMatchHistory(matches);
        return;
      }
    }
  }

  private void detachLinkedMatchTpa(String matchId, Instant now) throws IOException {
    List<MatchRecord> matches = new ArrayList<>(repository.loadMatchHistory());
    for (int i = 0; i < matches.size(); i++) {
      MatchRecord m = matches.get(i);
      if (m.id().equals(matchId)) {
        matches.set(i, m.withTpaDetached(now));
        repository.saveMatchHistory(matches);
        return;
      }
    }
  }

  private static TpaMatchRecord copyMeta(
      TpaMatchRecord r, LocalDate date, String notes, Instant now) {
    return new TpaMatchRecord(
        r.id(),
        r.linkedMatchId(),
        r.sourceType(),
        r.disciplineLabel(),
        r.tableSize(),
        r.playerOneProfileId(),
        r.playerTwoProfileId(),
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
        notes,
        date,
        r.startedAt(),
        now);
  }

  private static TpaMatchRecord resolveNames(TpaMatchRecord r, Map<String, String> names) {
    String p1 = PlayerProfileService.resolveName(names, r.playerOneProfileId(), r.playerOneName());
    String p2 =
        r.soloMode()
            ? ""
            : PlayerProfileService.resolveName(names, r.playerTwoProfileId(), r.playerTwoName());
    if (p1.equals(r.playerOneName()) && p2.equals(r.playerTwoName())) {
      return r;
    }
    return new TpaMatchRecord(
        r.id(),
        r.linkedMatchId(),
        r.sourceType(),
        r.disciplineLabel(),
        r.tableSize(),
        r.playerOneProfileId(),
        r.playerTwoProfileId(),
        p1,
        p2,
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

  private static boolean matchesFilter(TpaMatchRecord r, TpaSessionService.TpaFilter f) {
    if (f == null) {
      return true;
    }
    boolean scopeOk =
        (f.sourceType() == null || r.sourceType() == f.sourceType())
            && (f.tableSize() == null || r.tableSize() == f.tableSize());
    return scopeOk
        && matchesDateRange(r.sessionDate(), f.fromDate(), f.toDate())
        && matchesPlayer(r, f.playerQuery());
  }

  private static boolean matchesDateRange(LocalDate date, LocalDate from, LocalDate to) {
    boolean afterFrom = from == null || !date.isBefore(from);
    boolean beforeTo = to == null || !date.isAfter(to);
    return afterFrom && beforeTo;
  }

  private static boolean matchesPlayer(TpaMatchRecord r, String query) {
    if (query == null || query.isBlank()) {
      return true;
    }
    String q = query.trim().toLowerCase(Locale.ROOT);
    boolean p1 =
        !PlayerProfile.isGenericId(r.playerOneProfileId())
            && r.playerOneName().toLowerCase(Locale.ROOT).contains(q);
    boolean p2 =
        !r.soloMode()
            && !PlayerProfile.isGenericId(r.playerTwoProfileId())
            && r.playerTwoName().toLowerCase(Locale.ROOT).contains(q);
    return p1 || p2;
  }
}
