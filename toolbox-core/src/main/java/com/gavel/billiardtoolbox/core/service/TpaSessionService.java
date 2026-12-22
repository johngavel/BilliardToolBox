/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaAction;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaSourceType;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Stateful service managing standalone 1-Player Solo and 2-Player Accu-Stats TPA sessions plus
 * unified TPA History queries (combining standalone + linked APA matches).
 */
public final class TpaSessionService {

  /** Setup request for starting a standalone Accu-Stats TPA session. */
  public record TpaSetupRequest(
      boolean soloMode,
      String disciplineLabel,
      TableSize tableSize,
      String playerOneProfileId,
      String playerTwoProfileId,
      String playerOneName,
      String playerTwoName,
      int startingPlayer,
      LocalDate sessionDate,
      String notes) {}

  /** Filter criteria for unified TPA History queries. */
  public record TpaFilter(
      TpaSourceType sourceType,
      TableSize tableSize,
      String playerQuery,
      LocalDate fromDate,
      LocalDate toDate) {}

  private final LocalRepository repository;
  private final Clock clock;
  private final PlayerProfileService profileService;
  private TpaAction.ActiveTpaState activeState;

  /**
   * Creates a TPA session service backed by {@code repository}.
   *
   * @param repository local JSON storage
   * @param clock injected deterministic clock
   * @throws IOException if active session load fails
   */
  public TpaSessionService(LocalRepository repository, Clock clock) throws IOException {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.profileService = new PlayerProfileService(repository, clock);
    this.activeState = repository.loadActiveTpa();
  }

  /** Returns current active standalone TPA session or null when idle. */
  public TpaMatchRecord getActiveSession() {
    return activeState.activeSession();
  }

  /** Returns true if an active TPA turn can be undone. */
  public boolean canUndo() {
    return !activeState.undoStack().isEmpty();
  }

  /** Starts a new standalone 1-Player Solo or 2-Player 1v1 TPA session. */
  public TpaMatchRecord startSession(TpaSetupRequest request) throws IOException {
    Instant now = clock.instant();
    TpaSourceType source =
        request.soloMode() ? TpaSourceType.STANDALONE_SOLO : TpaSourceType.STANDALONE_1V1;
    TpaMatchRecord session =
        new TpaMatchRecord(
            UUID.randomUUID().toString(),
            null,
            source,
            request.disciplineLabel(),
            request.tableSize(),
            request.playerOneProfileId(),
            request.soloMode() ? null : request.playerTwoProfileId(),
            request.playerOneName(),
            request.soloMode() ? "" : request.playerTwoName(),
            0,
            0,
            request.soloMode() ? 1 : request.startingPlayer(),
            1,
            1,
            List.of(),
            request.soloMode(),
            false,
            false,
            request.notes(),
            request.sessionDate(),
            now,
            now);
    persist(new TpaAction.ActiveTpaState(session, List.of()));
    return session;
  }

  /** Logs an inning frame inside the active standalone TPA session and updates undo atomically. */
  public TpaMatchRecord recordTurn(TpaTurnRequest turn) throws IOException {
    TpaMatchRecord active = requireActive();
    int shooter = active.soloMode() ? 1 : turn.player();
    List<TpaInningEntry> innings = new ArrayList<>(active.innings());
    innings.add(buildEntry(active, shooter, turn));

    int p1Score = active.playerOneScore() + (shooter == 1 && turn.rackWon() ? 1 : 0);
    int p2Score = active.playerTwoScore() + (shooter == 2 && turn.rackWon() ? 1 : 0);
    int nextRack = turn.rackWon() ? active.currentRackNumber() + 1 : active.currentRackNumber();
    int nextActive = resolveNextActive(active, shooter, turn.rackWon());
    int nextInning = resolveNextInning(active, shooter, turn.rackWon());

    TpaMatchRecord updated =
        new TpaMatchRecord(
            active.id(),
            null,
            active.sourceType(),
            active.disciplineLabel(),
            active.tableSize(),
            active.playerOneProfileId(),
            active.playerTwoProfileId(),
            active.playerOneName(),
            active.playerTwoName(),
            p1Score,
            p2Score,
            nextActive,
            nextRack,
            nextInning,
            innings,
            active.soloMode(),
            false,
            false,
            active.notes(),
            active.sessionDate(),
            active.startedAt(),
            clock.instant());

    pushUndoAndPersist(active, updated);
    return updated;
  }

  /** Reverts the last TPA turn from the 50-entry undo stack. */
  public TpaMatchRecord undoLastTurn() throws IOException {
    List<TpaAction> stack = new ArrayList<>(activeState.undoStack());
    if (stack.isEmpty()) {
      throw new IllegalStateException("Nothing to undo");
    }
    TpaMatchRecord previous = stack.remove(stack.size() - 1).previousState();
    persist(new TpaAction.ActiveTpaState(previous, stack));
    return previous;
  }

  /** Archives the active TPA session to {@code tpa-history.json} and clears active session. */
  public TpaMatchRecord saveAndArchive(boolean endedEarly, LocalDate sessionDate, String notes)
      throws IOException {
    TpaMatchRecord active = requireActive();
    TpaMatchRecord archived =
        new TpaMatchRecord(
            active.id(),
            null,
            active.sourceType(),
            active.disciplineLabel(),
            active.tableSize(),
            active.playerOneProfileId(),
            active.playerTwoProfileId(),
            active.playerOneName(),
            active.playerTwoName(),
            active.playerOneScore(),
            active.playerTwoScore(),
            active.activePlayer(),
            active.currentRackNumber(),
            active.currentInningNumber(),
            active.innings(),
            active.soloMode(),
            endedEarly,
            !endedEarly,
            notes,
            sessionDate,
            active.startedAt(),
            clock.instant());
    List<TpaMatchRecord> history = new ArrayList<>(repository.loadTpaHistory());
    history.add(archived);
    repository.saveTpaHistory(history);
    persist(TpaAction.ActiveTpaState.empty());
    return archived;
  }

  /** Discards current active standalone TPA session cleanly. */
  public void discardActiveSession() throws IOException {
    persist(TpaAction.ActiveTpaState.empty());
  }

  /** Lists unified TPA history (standalone + combined APA matches) with profile name resolution. */
  public List<TpaMatchRecord> listHistory(TpaFilter filter) throws IOException {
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

  /** Updates editable {@code sessionDate} and {@code notes} on a saved TPA session. */
  public TpaMatchRecord updateMetadata(String id, LocalDate sessionDate, String notes)
      throws IOException {
    List<TpaMatchRecord> history = new ArrayList<>(repository.loadTpaHistory());
    for (int i = 0; i < history.size(); i++) {
      TpaMatchRecord r = history.get(i);
      if (r.id().equals(id)) {
        TpaMatchRecord updated = copyMeta(r, sessionDate, notes);
        history.set(i, updated);
        repository.saveTpaHistory(history);
        return updated;
      }
    }
    throw new IllegalArgumentException("TPA session not found: " + id);
  }

  /** Deletes a saved TPA session by ID. */
  public void deleteSession(String id) throws IOException {
    repository.saveTpaHistory(
        repository.loadTpaHistory().stream().filter(r -> !r.id().equals(id)).toList());
  }

  private void pushUndoAndPersist(TpaMatchRecord prev, TpaMatchRecord next) throws IOException {
    List<TpaAction> stack = new ArrayList<>(activeState.undoStack());
    stack.add(new TpaAction("Record TPA Turn", prev));
    while (stack.size() > ToolboxConstants.MAX_UNDO_STACK) {
      stack.remove(0);
    }
    persist(new TpaAction.ActiveTpaState(next, stack));
  }

  private void persist(TpaAction.ActiveTpaState state) throws IOException {
    this.activeState = state;
    repository.saveActiveTpa(state);
  }

  private TpaMatchRecord requireActive() {
    if (activeState.activeSession() == null) {
      throw new IllegalStateException("No active TPA session in progress");
    }
    return activeState.activeSession();
  }

  private TpaMatchRecord copyMeta(TpaMatchRecord r, LocalDate date, String notes) {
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
        clock.instant());
  }

  private static TpaInningEntry buildEntry(
      TpaMatchRecord active, int shooter, TpaTurnRequest turn) {
    return new TpaInningEntry(
        active.currentInningNumber(),
        shooter,
        active.currentRackNumber(),
        turn.breakBallsMade(),
        turn.runBallsCredited(),
        turn.rackWon(),
        turn.endCategory(),
        turn.foulCategory(),
        active.soloMode() ? turn.soloSafetySuccessful() : null,
        turn.easierThanSpotShot(),
        turn.preplannedSafety(),
        turn.pushOut(),
        turn.miscue(),
        turn.kickInFirstBall(),
        turn.kickInMidRun());
  }

  private static int resolveNextActive(TpaMatchRecord active, int shooter, boolean rackWon) {
    if (active.soloMode()) {
      return 1;
    }
    return rackWon ? shooter : (shooter == 1 ? 2 : 1);
  }

  private static int resolveNextInning(TpaMatchRecord active, int shooter, boolean rackWon) {
    if (rackWon) {
      return active.currentInningNumber();
    }
    if (active.soloMode() || shooter == 2) {
      return active.currentInningNumber() + 1;
    }
    return active.currentInningNumber();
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

  private static boolean matchesFilter(TpaMatchRecord r, TpaFilter f) {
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
    return r.playerOneName().toLowerCase(Locale.ROOT).contains(q)
        || r.playerTwoName().toLowerCase(Locale.ROOT).contains(q);
  }
}
