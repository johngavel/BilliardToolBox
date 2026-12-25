/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.PlayerProfile;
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
      Integer raceTarget,
      LocalDate sessionDate,
      String notes) {

    /** Convenience constructor for open-ended standalone sessions without a race target. */
    public TpaSetupRequest(
        boolean soloMode,
        String disciplineLabel,
        TableSize tableSize,
        String playerOneProfileId,
        String playerTwoProfileId,
        String playerOneName,
        String playerTwoName,
        int startingPlayer,
        LocalDate sessionDate,
        String notes) {
      this(
          soloMode,
          disciplineLabel,
          tableSize,
          playerOneProfileId,
          playerTwoProfileId,
          playerOneName,
          playerTwoName,
          startingPlayer,
          null,
          sessionDate,
          notes);
    }
  }

  /** Filter criteria for unified TPA History queries. */
  public record TpaFilter(
      TpaSourceType sourceType,
      TableSize tableSize,
      String playerQuery,
      LocalDate fromDate,
      LocalDate toDate) {}

  private final LocalRepository repository;
  private final Clock clock;
  private final TpaHistoryHelper historyHelper;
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
    this.historyHelper =
        new TpaHistoryHelper(repository, new PlayerProfileService(repository, clock));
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
    String[] ids = validateAndNormalizeProfileIds(request);
    Instant now = clock.instant();
    TpaSourceType source =
        request.soloMode() ? TpaSourceType.STANDALONE_SOLO : TpaSourceType.STANDALONE_1V1;
    int starter = request.soloMode() ? 1 : request.startingPlayer();
    String p1Name = resolveSetupName(ids[0], request.playerOneName());
    String p2Name = request.soloMode() ? "" : resolveSetupName(ids[1], request.playerTwoName());
    TpaMatchRecord session =
        new TpaMatchRecord(
            UUID.randomUUID().toString(),
            null,
            source,
            request.disciplineLabel(),
            request.tableSize(),
            ids[0],
            ids[1],
            p1Name,
            p2Name,
            0,
            0,
            request.raceTarget(),
            starter,
            starter,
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

  private static String[] validateAndNormalizeProfileIds(TpaSetupRequest request) {
    String p1Id = PlayerProfile.normalizeProfileId(request.playerOneProfileId());
    String p2Id =
        request.soloMode() ? null : PlayerProfile.normalizeProfileId(request.playerTwoProfileId());
    if (request.soloMode() && PlayerProfile.isGenericId(p1Id)) {
      throw new IllegalArgumentException("Generic player ID is not allowed in Solo TPA mode");
    }
    if (!request.soloMode() && p1Id != null && p1Id.equals(p2Id)) {
      throw new IllegalArgumentException(
          "Player 1 and Player 2 cannot use the same player profile");
    }
    return new String[] {p1Id, p2Id};
  }

  private static String resolveSetupName(String profileId, String rawName) {
    return PlayerProfile.isGenericId(profileId) ? ToolboxConstants.GENERIC_PLAYER_NAME : rawName;
  }

  /** Logs an inning frame inside the active standalone TPA session and updates undo atomically. */
  public TpaMatchRecord recordTurn(TpaTurnRequest turn) throws IOException {
    TpaMatchRecord active = requireActive();
    if (active.completed()) {
      throw new IllegalStateException("TPA session reached race target; undo or save/archive");
    }
    TpaMatchRecord updated = buildRecordAfterTurn(active, turn, clock.instant());
    pushUndoAndPersist(active, updated);
    return updated;
  }

  private static TpaMatchRecord buildRecordAfterTurn(
      TpaMatchRecord active, TpaTurnRequest turn, Instant now) {
    int shooter = active.soloMode() ? 1 : turn.player();
    List<TpaInningEntry> innings = new ArrayList<>(active.innings());
    innings.add(buildEntry(active, shooter, turn));

    int p1Score = active.playerOneScore() + (shooter == 1 && turn.rackWon() ? 1 : 0);
    int p2Score = active.playerTwoScore() + (shooter == 2 && turn.rackWon() ? 1 : 0);
    boolean targetHit = isTargetReached(active.raceTarget(), p1Score, p2Score);
    int nextRack =
        (turn.rackWon() && !targetHit)
            ? active.currentRackNumber() + 1
            : active.currentRackNumber();
    int nextActive = resolveNextActive(active, shooter, turn.rackWon());
    int nextInning = resolveNextInning(active, shooter, turn.rackWon(), targetHit);
    return new TpaMatchRecord(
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
        active.raceTarget(),
        active.startingBreakerPlayer(),
        nextActive,
        nextRack,
        nextInning,
        innings,
        active.soloMode(),
        false,
        targetHit,
        active.notes(),
        active.sessionDate(),
        active.startedAt(),
        now);
  }

  private static boolean isTargetReached(Integer raceTarget, int p1Score, int p2Score) {
    return raceTarget != null && (p1Score >= raceTarget || p2Score >= raceTarget);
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
    boolean finalCompleted = active.raceTarget() != null ? active.completed() : !endedEarly;
    boolean finalEarly = !finalCompleted;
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
            active.raceTarget(),
            active.startingBreakerPlayer(),
            active.activePlayer(),
            active.currentRackNumber(),
            active.currentInningNumber(),
            active.innings(),
            active.soloMode(),
            finalEarly,
            finalCompleted,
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
    return historyHelper.listHistory(filter);
  }

  /**
   * Updates editable {@code sessionDate} and {@code notes} on a saved TPA session (and syncs back
   * to the parent match record when linked).
   */
  public TpaMatchRecord updateMetadata(String id, LocalDate sessionDate, String notes)
      throws IOException {
    return historyHelper.updateMetadata(id, sessionDate, notes, clock.instant());
  }

  /** Deletes a saved TPA session by ID, detaching any linked parent match record. */
  public void deleteSession(String id) throws IOException {
    historyHelper.deleteSession(id, clock.instant());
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
        !active.soloMode() && turn.pushOut(),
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

  private static int resolveNextInning(
      TpaMatchRecord active, int shooter, boolean rackWon, boolean targetHit) {
    if (targetHit) {
      return active.currentInningNumber();
    }
    int secondShooter = active.startingBreakerPlayer() == 2 ? 1 : 2;
    if (rackWon || active.soloMode() || shooter == secondShooter) {
      return active.currentInningNumber() + 1;
    }
    return active.currentInningNumber();
  }
}
