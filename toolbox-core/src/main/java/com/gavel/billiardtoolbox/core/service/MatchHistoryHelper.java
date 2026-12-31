/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.Discipline;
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

/** Package-private helper managing Match History persistence, profile resolution, and TPA sync. */
final class MatchHistoryHelper {

  private final LocalRepository repository;
  private final PlayerProfileService profileService;

  MatchHistoryHelper(LocalRepository repository, PlayerProfileService profileService) {
    this.repository = repository;
    this.profileService = profileService;
  }

  void appendArchivedMatch(MatchRecord finalized, Instant now) throws IOException {
    List<MatchRecord> history = new ArrayList<>(repository.loadMatchHistory());
    history.add(finalized);
    repository.saveMatchHistory(history);
    if (finalized.tpaEnabled()) {
      archiveLinkedTpa(finalized, now);
    }
  }

  List<MatchRecord> listMatches(MatchScoringService.MatchFilter filter) throws IOException {
    Map<String, String> names = profileService.nameMap();
    List<MatchRecord> resolved = new ArrayList<>();
    for (MatchRecord m : repository.loadMatchHistory()) {
      MatchRecord live = resolvePlayerNames(m, names);
      if (matchesFilter(live, filter)) {
        resolved.add(live);
      }
    }
    return resolved;
  }

  private static boolean matchesFilter(MatchRecord m, MatchScoringService.MatchFilter f) {
    if (f == null) {
      return true;
    }
    boolean scope =
        (f.discipline() == null || m.discipline() == f.discipline())
            && (f.tableSize() == null || m.tableSize() == f.tableSize());
    boolean dates =
        (f.fromDate() == null || !m.sessionDate().isBefore(f.fromDate()))
            && (f.toDate() == null || !m.sessionDate().isAfter(f.toDate()));
    return scope && dates && matchesPlayer(m, f.playerQuery());
  }

  private static boolean matchesPlayer(MatchRecord m, String playerQuery) {
    if (playerQuery == null || playerQuery.isBlank()) {
      return true;
    }
    String q = playerQuery.trim().toLowerCase(Locale.ROOT);
    boolean p1 =
        !PlayerProfile.isGenericId(m.playerOneProfileId())
            && m.playerOneName().toLowerCase(Locale.ROOT).contains(q);
    boolean p2 =
        m.discipline() != Discipline.PLAY_THE_GHOST
            && !PlayerProfile.isGenericId(m.playerTwoProfileId())
            && m.playerTwoName().toLowerCase(Locale.ROOT).contains(q);
    return p1 || p2;
  }

  MatchRecord updateSavedMatchMetadata(
      String matchId, LocalDate sessionDate, String notes, Instant now) throws IOException {
    List<MatchRecord> history = new ArrayList<>(repository.loadMatchHistory());
    for (int i = 0; i < history.size(); i++) {
      MatchRecord m = history.get(i);
      if (m.id().equals(matchId)) {
        MatchRecord updated = m.withMetadata(m.elapsedMillis(), sessionDate, notes, now);
        history.set(i, updated);
        repository.saveMatchHistory(history);
        if (updated.tpaEnabled()) {
          archiveLinkedTpa(updated, now);
        }
        return updated;
      }
    }
    throw new IllegalArgumentException("Match not found: " + matchId);
  }

  void deleteMatch(String matchId) throws IOException {
    repository.saveMatchHistory(
        repository.loadMatchHistory().stream()
            .filter(m -> !m.id().equals(matchId))
            .collect(Collectors.toList()));
    repository.saveTpaHistory(
        repository.loadTpaHistory().stream()
            .filter(t -> !matchId.equals(t.linkedMatchId()))
            .collect(Collectors.toList()));
  }

  private void archiveLinkedTpa(MatchRecord match, Instant now) throws IOException {
    TpaMatchRecord linked = TpaMatchRecord.fromLinkedMatch(match, now);
    List<TpaMatchRecord> history =
        new ArrayList<>(
            repository.loadTpaHistory().stream()
                .filter(t -> !match.id().equals(t.linkedMatchId()))
                .collect(Collectors.toList()));
    history.add(linked);
    repository.saveTpaHistory(history);
  }

  private static MatchRecord resolvePlayerNames(MatchRecord m, Map<String, String> names) {
    String p1 = PlayerProfileService.resolveName(names, m.playerOneProfileId(), m.playerOneName());
    String p2 = PlayerProfileService.resolveName(names, m.playerTwoProfileId(), m.playerTwoName());
    if (p1.equals(m.playerOneName()) && p2.equals(m.playerTwoName())) {
      return m;
    }
    return m.withPlayersAndTurns(
        m.playerOne().withName(p1),
        m.playerTwo().withName(p2),
        m.activePlayer(),
        m.inningCount(),
        m.updatedAt());
  }
}
