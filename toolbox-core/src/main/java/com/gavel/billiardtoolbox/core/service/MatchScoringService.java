/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.ActiveMatchState;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.NineBallRackState;
import com.gavel.billiardtoolbox.core.model.RackBaseline;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.model.ValidationUtils;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Stateful Scorekeeper facade coordinating APA 8-Ball, APA 9-Ball, Play-the-Ghost, 50-entry Undo,
 * persisted 9-ball turn state, linked Accu-Stats TPA archival, and Practice Match History.
 */
public final class MatchScoringService {

  /** Filter criteria for querying Match History. */
  public record MatchFilter(
      Discipline discipline,
      TableSize tableSize,
      String playerQuery,
      LocalDate fromDate,
      LocalDate toDate) {}

  /** Atomic bundle for completing an APA 9-Ball rack or match while logging Combined TPA. */
  public record NineBallRackWinTpa(
      BallStatus nineStatus,
      String outcomeTag,
      int breakBallsMade,
      boolean kickInFirstBall,
      boolean kickInMidRun) {

    /** Validates winning player status and non-negative break ball count. */
    public NineBallRackWinTpa {
      if (nineStatus != BallStatus.PLAYER_ONE && nineStatus != BallStatus.PLAYER_TWO) {
        throw new IllegalArgumentException(
            "nineStatus must be PLAYER_ONE or PLAYER_TWO; got " + nineStatus);
      }
      breakBallsMade = ValidationUtils.requireNonNegative(breakBallsMade, "breakBallsMade");
      outcomeTag = outcomeTag == null ? "" : outcomeTag.trim();
    }
  }

  private final LocalRepository repository;
  private final Clock clock;
  private final MatchHistoryHelper historyHelper;
  private ActiveMatchState currentState;

  /** Creates a scoring service backed by {@code repository}. */
  public MatchScoringService(LocalRepository repository, Clock clock) throws IOException {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.historyHelper =
        new MatchHistoryHelper(repository, new PlayerProfileService(repository, clock));
    this.currentState = repository.loadActiveMatch();
  }

  /** Returns current active match or null when idle. */
  public MatchRecord getActiveMatch() {
    return currentState.activeMatch();
  }

  /** Returns true when at least one action can be undone. */
  public boolean canUndo() {
    return !currentState.undoStack().isEmpty();
  }

  /** Returns true when the current turn is the opening break turn of the active rack. */
  public boolean isBreakTurnOfCurrentRack() {
    return currentState.breakTurnOfCurrentRack();
  }

  /** Starts a new APA 8-Ball or APA 9-Ball individual practice match. */
  public MatchRecord startApaMatch(MatchSetupRequest request) throws IOException {
    if (request.discipline() == Discipline.PLAY_THE_GHOST) {
      throw new IllegalArgumentException("Use startGhostMatch for Play-the-Ghost");
    }
    MatchRecord created =
        request.discipline() == Discipline.APA_EIGHT_BALL
            ? ApaEightBallEngine.createMatch(request, clock.instant())
            : ApaNineBallEngine.createMatch(request, clock.instant());
    persistActive(
        new ActiveMatchState(
            created, List.of(), created.nineBallRackState(), true, RackBaseline.ZERO));
    return created;
  }

  /** Starts a new Solo Play-the-Ghost match. */
  public MatchRecord startGhostMatch(GhostMatchEngine.GhostSetupRequest request)
      throws IOException {
    MatchRecord created = GhostMatchEngine.createMatch(request, clock.instant());
    persistActive(new ActiveMatchState(created, List.of(), null, true, RackBaseline.ZERO));
    return created;
  }

  /** Records who won the pre-match lag (closest to head rail) and opens Rack 1. */
  public MatchRecord resolveLagWinner(int winnerPlayer) throws IOException {
    MatchRecord active = requireActive();
    if (active.discipline() == Discipline.PLAY_THE_GHOST) {
      throw new IllegalStateException("Play-the-Ghost does not use a lag");
    }
    if (!active.lagPending()) {
      throw new IllegalStateException("Lag has already been resolved");
    }
    MatchRecord next = active.withLagWinner(winnerPlayer, clock.instant());
    return applyRackMutation("Lag Winner P" + winnerPlayer, next);
  }

  /** Records a rack win in APA 8-Ball or Play-the-Ghost. */
  public MatchRecord recordRackOutcome(int winnerPlayer, boolean breakAndRun, String outcomeTag)
      throws IOException {
    MatchRecord active = requireReadyForRackScoring();
    String ghostTag =
        breakAndRun && (outcomeTag == null || outcomeTag.isBlank()) ? "B&R" : outcomeTag;
    MatchRecord next =
        active.discipline() == Discipline.APA_EIGHT_BALL
            ? ApaEightBallEngine.recordRackWin(
                active, winnerPlayer, breakAndRun, outcomeTag, clock.instant())
            : GhostMatchEngine.recordRackOutcome(active, winnerPlayer, ghostTag, clock.instant());
    return applyRackMutation("Record Rack Outcome", next);
  }

  /** Records a mutually agreed APA 8-Ball or 9-Ball stalemated rack ({@code X}). */
  public MatchRecord recordStalemateRack() throws IOException {
    MatchRecord active = requireApaReady();
    Instant now = clock.instant();
    MatchRecord next;
    if (active.discipline() == Discipline.APA_EIGHT_BALL) {
      next = ApaEightBallEngine.recordStalemate(active, currentState.rackBaseline(), now);
    } else {
      MatchRecord flushed =
          NineBallTpaHelper.flushPendingUnfinishedTurnsIfNeeded(currentState, now);
      next = ApaNineBallEngine.recordStalemate(flushed, now);
    }
    return applyRackMutation("Stalemate Rack", next);
  }

  /** Updates ball {@code 1..9} inside an APA 9-Ball match. */
  public MatchRecord setNineBallStatus(int ballNumber, BallStatus status, String outcomeTag)
      throws IOException {
    MatchRecord active = requireReadyForRackScoring();
    MatchRecord next =
        ApaNineBallEngine.setBallStatus(active, ballNumber, status, outcomeTag, clock.instant());
    boolean rackReset = next.rackHistory().size() != active.rackHistory().size();
    return rackReset
        ? applyRackMutation("Update Ball " + ballNumber, next)
        : applyTurnMutation(
            "Update Ball " + ballNumber,
            next,
            currentState.turnStartRackState(),
            currentState.breakTurnOfCurrentRack());
  }

  /** Returns true if updating {@code ballNumber} to {@code status} reaches a 9-Ball target. */
  public boolean willCompleteMatchOnNineBallTap(int ballNumber, BallStatus status) {
    return NineBallTpaHelper.willCompleteMatch(currentState.activeMatch(), ballNumber, status);
  }

  /** Pockets ball {@code 9} in Combined APA 9-Ball + TPA and logs the winning turn atomically. */
  public MatchRecord completeNineBallRackWithTpa(NineBallRackWinTpa win) throws IOException {
    requireReadyForRackScoring();
    MatchRecord next = NineBallTpaHelper.completeRackWithTpa(currentState, win, clock.instant());
    return applyRackMutation("9-Ball Rack Win + TPA", next);
  }

  /** Pockets ball {@code 1..8} on a match-clinching mid-rack Combined APA 9-Ball + TPA tap. */
  public MatchRecord completeNineBallMidRackWithTpa(int ballNumber, NineBallRackWinTpa win)
      throws IOException {
    requireReadyForRackScoring();
    MatchRecord next =
        NineBallTpaHelper.completeMidRackMatchWithTpa(
            currentState, ballNumber, win, clock.instant());
    boolean rackReset =
        next.rackHistory().size() != currentState.activeMatch().rackHistory().size();
    return rackReset
        ? applyRackMutation("9-Ball Match Win + TPA", next)
        : applyTurnMutation("9-Ball Match Win + TPA", next, next.nineBallRackState(), false);
  }

  /** Computes auto-filled TPA balls pocketed by the active shooter this turn in APA 9-Ball. */
  public int previewCurrentNineBallTurnBalls() {
    MatchRecord active = currentState.activeMatch();
    return active != null && active.discipline() == Discipline.APA_NINE_BALL
        ? previewCurrentNineBallTurnBalls(active.activePlayer())
        : 0;
  }

  /** Computes auto-filled TPA balls pocketed by {@code player} ({@code 1} or {@code 2}). */
  public int previewCurrentNineBallTurnBalls(int player) {
    MatchRecord active = currentState.activeMatch();
    if (active == null || active.discipline() != Discipline.APA_NINE_BALL) {
      return 0;
    }
    int validPlayer = ValidationUtils.requirePlayerNumber(player, "player");
    return ApaNineBallEngine.countNewBallsPocketed(
        currentState.turnStartRackState(), active.nineBallRackState(), validPlayer);
  }

  /** Records a combined APA 8-Ball or APA 9-Ball + Accu-Stats TPA turn. */
  public MatchRecord recordCombinedTpaTurn(
      TpaTurnRequest request, boolean breakAndRun, String specialTag) throws IOException {
    return recordCombinedTpaTurn(
        new ApaEightBallEngine.CombinedEightBallTurn(request, breakAndRun, false, specialTag));
  }

  /** Records a combined APA 8-Ball (win or 8-ball loss) or APA 9-Ball + Accu-Stats TPA turn. */
  public MatchRecord recordCombinedTpaTurn(ApaEightBallEngine.CombinedEightBallTurn input)
      throws IOException {
    MatchRecord active = requireReadyForRackScoring();
    MatchRecord next =
        active.discipline() == Discipline.APA_EIGHT_BALL
            ? ApaEightBallEngine.recordCombinedTurn(active, input, clock.instant())
            : ApaNineBallEngine.recordCombinedTurn(active, input.turn(), clock.instant());
    boolean newRack =
        next.currentRackNumber() != active.currentRackNumber()
            || next.rackHistory().size() != active.rackHistory().size();
    return newRack
        ? applyRackMutation("Record TPA Turn", next)
        : applyTurnMutation("Record TPA Turn", next, next.nineBallRackState(), false);
  }

  /** Adjusts match innings manually (`+1` or `-1` floored at `0`) in active APA matches. */
  public MatchRecord adjustInnings(int delta) throws IOException {
    MatchRecord next = MatchTurnHelper.adjustInnings(requireApaReady(), delta, clock.instant());
    return applyTurnMutation(
        "Adjust Inning",
        next,
        currentState.turnStartRackState(),
        currentState.breakTurnOfCurrentRack());
  }

  /** Advances turn in non-TPA matches, auto-incrementing innings on bottom-of-inning player end. */
  public MatchRecord advanceTurn() throws IOException {
    MatchRecord next = MatchTurnHelper.advanceTurn(requireApaReady(), clock.instant());
    return applyTurnMutation("Next Turn", next, next.nineBallRackState(), false);
  }

  /** Increments defensive shot (safety) count for {@code player}. */
  public MatchRecord recordDefense(int player) throws IOException {
    MatchRecord next = MatchTurnHelper.recordDefense(requireApaReady(), player, clock.instant());
    return applyTurnMutation(
        "Record Safety",
        next,
        currentState.turnStartRackState(),
        currentState.breakTurnOfCurrentRack());
  }

  /** Consumes one per-rack coaching timeout for {@code player} if remaining. */
  public MatchRecord useTimeout(int player) throws IOException {
    MatchRecord next = MatchTurnHelper.useTimeout(requireApaReady(), player, clock.instant());
    return applyTurnMutation(
        "Use Timeout",
        next,
        currentState.turnStartRackState(),
        currentState.breakTurnOfCurrentRack());
  }

  /**
   * Promotes an APA 9-Ball winner to the lowest SL whose target exceeds their score and continues.
   */
  public MatchRecord promoteNineBallWinnerAndContinue(int winnerPlayer) throws IOException {
    MatchRecord active = requireActive();
    MatchRecord next =
        ApaNineBallEngine.promoteWinnerSkillLevel(active, winnerPlayer, clock.instant());
    boolean advancedRack = next.currentRackNumber() != active.currentRackNumber();
    return advancedRack
        ? applyRackMutation("Step Up SL", next)
        : applyTurnMutation(
            "Step Up SL",
            next,
            currentState.turnStartRackState(),
            currentState.breakTurnOfCurrentRack());
  }

  /** Updates elapsed match duration on the active match. */
  public void updateElapsedMillis(long elapsedMillis) throws IOException {
    MatchRecord active = currentState.activeMatch();
    if (active == null) {
      return;
    }
    long safeElapsed = Math.max(0L, elapsedMillis);
    MatchRecord updated =
        active.withMetadata(safeElapsed, active.sessionDate(), active.notes(), clock.instant());
    persistActive(
        new ActiveMatchState(
            updated,
            currentState.undoStack(),
            currentState.turnStartRackState(),
            currentState.breakTurnOfCurrentRack(),
            currentState.rackBaseline()));
  }

  /** Reverts the most recent active match action (up to 50 undo levels). */
  public MatchRecord undoLastAction() throws IOException {
    ActiveMatchState restored = MatchTurnHelper.popUndo(currentState);
    persistActive(restored);
    return restored.activeMatch();
  }

  /** Archives the active match to Match History (and syncs linked TPA History if enabled). */
  public MatchRecord archiveActiveMatch(boolean endedEarly, LocalDate sessionDate, String notes)
      throws IOException {
    MatchRecord active = requireActive();
    boolean effectiveEarly = endedEarly || !active.completed();
    boolean completed = !effectiveEarly && active.completed();
    active =
        completed
            ? NineBallTpaHelper.flushPendingWinTurnIfNeeded(currentState, clock.instant())
            : NineBallTpaHelper.flushPendingUnfinishedTurnsIfNeeded(currentState, clock.instant());
    MatchRecord finalized =
        active.withArchiveStatus(sessionDate, notes, completed, effectiveEarly, clock.instant());
    historyHelper.appendArchivedMatch(finalized, clock.instant());
    persistActive(ActiveMatchState.empty());
    return finalized;
  }

  /** Discards the current active match without archiving. */
  public void discardActiveMatch() throws IOException {
    persistActive(ActiveMatchState.empty());
  }

  /** Lists saved matches filtered cleanly and resolved against live {@code PlayerProfile} names. */
  public List<MatchRecord> listMatches(MatchFilter filter) throws IOException {
    return historyHelper.listMatches(filter);
  }

  /** Updates editable {@code sessionDate} and {@code notes} on a saved match. */
  public MatchRecord updateSavedMatchMetadata(String matchId, LocalDate sessionDate, String notes)
      throws IOException {
    return historyHelper.updateSavedMatchMetadata(matchId, sessionDate, notes, clock.instant());
  }

  /** Deletes a saved match and any linked TPA entry created from it. */
  public void deleteMatch(String matchId) throws IOException {
    historyHelper.deleteMatch(matchId);
  }

  private MatchRecord applyRackMutation(String description, MatchRecord next) throws IOException {
    requireActive();
    persistActive(MatchTurnHelper.pushRackMutation(currentState, description, next));
    return next;
  }

  private MatchRecord applyTurnMutation(
      String description, MatchRecord next, NineBallRackState nextTurnStart, boolean nextBreakTurn)
      throws IOException {
    requireActive();
    persistActive(
        MatchTurnHelper.pushMutation(
            currentState, description, next, nextTurnStart, nextBreakTurn));
    return next;
  }

  private void persistActive(ActiveMatchState state) throws IOException {
    this.currentState = state;
    repository.saveActiveMatch(state);
  }

  private MatchRecord requireActive() {
    if (currentState.activeMatch() == null) {
      throw new IllegalStateException("No active match in progress");
    }
    return currentState.activeMatch();
  }

  private MatchRecord requireReadyForRackScoring() {
    MatchRecord active = requireActive();
    if (active.lagPending()) {
      throw new IllegalStateException("Select the lag winner before scoring Rack 1");
    }
    if (active.completed()) {
      throw new IllegalStateException(
          "Match is already complete; undo, step up SL (9-Ball), or archive");
    }
    return active;
  }

  private MatchRecord requireApaReady() {
    MatchRecord active = requireReadyForRackScoring();
    if (active.discipline() == Discipline.PLAY_THE_GHOST) {
      throw new IllegalStateException("Not applicable in Play-the-Ghost mode");
    }
    return active;
  }
}
