/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.ActiveMatchState;
import com.gavel.billiardtoolbox.core.model.ApaRaceCharts;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchAction;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.NineBallRackState;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaSourceType;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Stateful Scorekeeper facade coordinating APA 8-Ball, APA 9-Ball, Play-the-Ghost, 50-entry Undo,
 * linked Accu-Stats TPA archival, and full Practice Match History persistence.
 */
public final class MatchScoringService {

  /** Filter criteria for querying Match History. */
  public record MatchFilter(
      Discipline discipline,
      TableSize tableSize,
      String playerQuery,
      LocalDate fromDate,
      LocalDate toDate) {}

  private final LocalRepository repository;
  private final Clock clock;
  private final PlayerProfileService profileService;
  private ActiveMatchState currentState;
  private NineBallRackState turnStartRackState;

  /**
   * Creates a scoring service backed by {@code repository}.
   *
   * @param repository local JSON storage
   * @param clock injected deterministic clock
   * @throws IOException if initial state cannot be loaded
   */
  public MatchScoringService(LocalRepository repository, Clock clock) throws IOException {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.profileService = new PlayerProfileService(repository, clock);
    this.currentState = repository.loadActiveMatch();
    if (currentState.activeMatch() != null) {
      this.turnStartRackState = currentState.activeMatch().nineBallRackState();
    }
  }

  /** Returns current active match or null when idle. */
  public MatchRecord getActiveMatch() {
    return currentState.activeMatch();
  }

  /** Returns true when at least one action can be undone. */
  public boolean canUndo() {
    return !currentState.undoStack().isEmpty();
  }

  /** Starts a new APA 8-Ball or APA 9-Ball individual practice match. */
  public MatchRecord startApaMatch(MatchSetupRequest request) throws IOException {
    MatchRecord created =
        request.discipline() == Discipline.APA_EIGHT_BALL
            ? ApaEightBallEngine.createMatch(request, clock.instant())
            : ApaNineBallEngine.createMatch(request, clock.instant());
    this.turnStartRackState = created.nineBallRackState();
    persistActive(new ActiveMatchState(created, List.of()));
    return created;
  }

  /** Starts a new Solo Play-the-Ghost match. */
  public MatchRecord startGhostMatch(GhostMatchEngine.GhostSetupRequest request)
      throws IOException {
    MatchRecord created = GhostMatchEngine.createMatch(request, clock.instant());
    this.turnStartRackState = null;
    persistActive(new ActiveMatchState(created, List.of()));
    return created;
  }

  /** Records a rack win in APA 8-Ball or Play-the-Ghost. */
  public MatchRecord recordRackOutcome(int winnerPlayer, boolean breakAndRun, String outcomeTag)
      throws IOException {
    MatchRecord active = requireActive();
    MatchRecord next =
        active.discipline() == Discipline.APA_EIGHT_BALL
            ? ApaEightBallEngine.recordRackWin(
                active, winnerPlayer, breakAndRun, outcomeTag, clock.instant())
            : GhostMatchEngine.recordRackOutcome(active, winnerPlayer, outcomeTag, clock.instant());
    return applyMutation("Record Rack Outcome", next);
  }

  /** Updates ball {@code 1..9} inside an APA 9-Ball match. */
  public MatchRecord setNineBallStatus(int ballNumber, BallStatus status, String outcomeTag)
      throws IOException {
    MatchRecord active = requireActive();
    MatchRecord next =
        ApaNineBallEngine.setBallStatus(active, ballNumber, status, outcomeTag, clock.instant());
    if (next.currentRackNumber() != active.currentRackNumber()) {
      this.turnStartRackState = next.nineBallRackState();
    }
    return applyMutation("Update Ball " + ballNumber, next);
  }

  /** Computes auto-filled TPA balls pocketed by the active shooter this turn in APA 9-Ball. */
  public int previewCurrentNineBallTurnBalls() {
    MatchRecord active = currentState.activeMatch();
    if (active == null || active.discipline() != Discipline.APA_NINE_BALL) {
      return 0;
    }
    return ApaNineBallEngine.countNewBallsPocketed(
        turnStartRackState, active.nineBallRackState(), active.activePlayer());
  }

  /** Records a combined APA 8-Ball or APA 9-Ball + Accu-Stats TPA turn. */
  public MatchRecord recordCombinedTpaTurn(
      TpaTurnRequest request, boolean breakAndRun, String specialTag) throws IOException {
    MatchRecord active = requireActive();
    MatchRecord next =
        active.discipline() == Discipline.APA_EIGHT_BALL
            ? ApaEightBallEngine.recordCombinedTurn(
                active, request, breakAndRun, specialTag, clock.instant())
            : ApaNineBallEngine.recordCombinedTurn(active, request, clock.instant());
    if (next.discipline() == Discipline.APA_NINE_BALL) {
      this.turnStartRackState = next.nineBallRackState();
    }
    return applyMutation("Record TPA Turn", next);
  }

  /** Adjusts match innings manually (`+1` or `-1` floored at `0`). */
  public MatchRecord adjustInnings(int delta) throws IOException {
    MatchRecord active = requireActive();
    int nextInnings = Math.max(0, active.inningCount() + delta);
    MatchRecord next =
        active.withPlayersAndTurns(
            active.playerOne(),
            active.playerTwo(),
            active.activePlayer(),
            nextInnings,
            clock.instant());
    return applyMutation("Adjust Inning", next);
  }

  /** Advances turn in non-TPA matches, auto-incrementing innings when Player 2 ends their turn. */
  public MatchRecord advanceTurn() throws IOException {
    MatchRecord active = requireActive();
    int nextInnings = active.activePlayer() == 2 ? active.inningCount() + 1 : active.inningCount();
    int nextActive = active.activePlayer() == 1 ? 2 : 1;
    MatchRecord next =
        active.withPlayersAndTurns(
            active.playerOne(), active.playerTwo(), nextActive, nextInnings, clock.instant());
    this.turnStartRackState = next.nineBallRackState();
    return applyMutation("Next Turn", next);
  }

  /** Increments defensive shot (safety) count for {@code player}. */
  public MatchRecord recordDefense(int player) throws IOException {
    MatchRecord active = requireActive();
    PlayerSlot p1 = player == 1 ? active.playerOne().incrementDefenses() : active.playerOne();
    PlayerSlot p2 = player == 2 ? active.playerTwo().incrementDefenses() : active.playerTwo();
    MatchRecord next =
        active.withPlayersAndTurns(
            p1, p2, active.activePlayer(), active.inningCount(), clock.instant());
    return applyMutation("Record Safety", next);
  }

  /** Consumes one per-rack coaching timeout for {@code player} if remaining. */
  public MatchRecord useTimeout(int player) throws IOException {
    MatchRecord active = requireActive();
    PlayerSlot slot = player == 1 ? active.playerOne() : active.playerTwo();
    int allowed = ApaRaceCharts.timeoutsForSkillLevel(slot.skillLevel());
    if (slot.timeoutsUsedThisRack() >= allowed) {
      throw new IllegalStateException("No timeouts remaining this rack for Player " + player);
    }
    PlayerSlot p1 = player == 1 ? active.playerOne().incrementTimeouts() : active.playerOne();
    PlayerSlot p2 = player == 2 ? active.playerTwo().incrementTimeouts() : active.playerTwo();
    MatchRecord next =
        active.withPlayersAndTurns(
            p1, p2, active.activePlayer(), active.inningCount(), clock.instant());
    return applyMutation("Use Timeout", next);
  }

  /** Promotes an APA 9-Ball winner's Skill Level by {@code +1}, logs milestone, and continues. */
  public MatchRecord promoteNineBallWinnerAndContinue(int winnerPlayer) throws IOException {
    MatchRecord active = requireActive();
    MatchRecord next =
        ApaNineBallEngine.promoteWinnerSkillLevel(active, winnerPlayer, clock.instant());
    return applyMutation("Step Up SL (+1)", next);
  }

  /** Updates elapsed match duration on the active match. */
  public void updateElapsedMillis(long elapsedMillis) throws IOException {
    MatchRecord active = currentState.activeMatch();
    if (active == null) {
      return;
    }
    MatchRecord updated =
        active.withMetadata(elapsedMillis, active.sessionDate(), active.notes(), clock.instant());
    persistActive(new ActiveMatchState(updated, currentState.undoStack()));
  }

  /** Reverts the most recent active match action (up to 50 undo levels). */
  public MatchRecord undoLastAction() throws IOException {
    List<MatchAction> stack = new ArrayList<>(currentState.undoStack());
    if (stack.isEmpty()) {
      throw new IllegalStateException("Nothing to undo");
    }
    MatchRecord restored = stack.remove(stack.size() - 1).previousState();
    this.turnStartRackState = restored.nineBallRackState();
    persistActive(new ActiveMatchState(restored, stack));
    return restored;
  }

  /** Archives the active match to Match History (and syncs linked TPA History if enabled). */
  public MatchRecord archiveActiveMatch(boolean endedEarly, LocalDate sessionDate, String notes)
      throws IOException {
    MatchRecord active = requireActive();
    boolean completed = !endedEarly && active.completed();
    MatchRecord finalized =
        active.withArchiveStatus(sessionDate, notes, completed, endedEarly, clock.instant());
    List<MatchRecord> history = new ArrayList<>(repository.loadMatchHistory());
    history.add(finalized);
    repository.saveMatchHistory(history);
    if (finalized.tpaEnabled()) {
      archiveLinkedTpa(finalized);
    }
    this.turnStartRackState = null;
    persistActive(ActiveMatchState.empty());
    return finalized;
  }

  /** Discards the current active match without archiving. */
  public void discardActiveMatch() throws IOException {
    this.turnStartRackState = null;
    persistActive(ActiveMatchState.empty());
  }

  /** Lists saved matches filtered cleanly and resolved against live {@code PlayerProfile} names. */
  public List<MatchRecord> listMatches(MatchFilter filter) throws IOException {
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

  /** Updates editable {@code sessionDate} and {@code notes} on a saved match. */
  public MatchRecord updateSavedMatchMetadata(String matchId, LocalDate sessionDate, String notes)
      throws IOException {
    List<MatchRecord> history = new ArrayList<>(repository.loadMatchHistory());
    for (int i = 0; i < history.size(); i++) {
      MatchRecord m = history.get(i);
      if (m.id().equals(matchId)) {
        MatchRecord updated =
            m.withMetadata(m.elapsedMillis(), sessionDate, notes, clock.instant());
        history.set(i, updated);
        repository.saveMatchHistory(history);
        if (updated.tpaEnabled()) {
          archiveLinkedTpa(updated);
        }
        return updated;
      }
    }
    throw new IllegalArgumentException("Match not found: " + matchId);
  }

  /** Deletes a saved match and any linked TPA entry created from it. */
  public void deleteMatch(String matchId) throws IOException {
    repository.saveMatchHistory(
        repository.loadMatchHistory().stream().filter(m -> !m.id().equals(matchId)).toList());
    repository.saveTpaHistory(
        repository.loadTpaHistory().stream()
            .filter(t -> !matchId.equals(t.linkedMatchId()))
            .toList());
  }

  private void archiveLinkedTpa(MatchRecord m) throws IOException {
    TpaSourceType source =
        m.discipline() == Discipline.APA_EIGHT_BALL
            ? TpaSourceType.APA_EIGHT_BALL
            : TpaSourceType.APA_NINE_BALL;
    TpaMatchRecord linked =
        new TpaMatchRecord(
            "tpa-" + m.id(),
            m.id(),
            source,
            m.discipline().label(),
            m.tableSize(),
            m.playerOneProfileId(),
            m.playerTwoProfileId(),
            m.playerOneName(),
            m.playerTwoName(),
            m.playerOneScore(),
            m.playerTwoScore(),
            m.activePlayer(),
            m.currentRackNumber(),
            Math.max(1, m.inningCount()),
            m.tpaInnings(),
            false,
            m.endedEarly(),
            m.completed(),
            m.notes(),
            m.sessionDate(),
            m.startedAt(),
            clock.instant());
    List<TpaMatchRecord> history =
        new ArrayList<>(
            repository.loadTpaHistory().stream()
                .filter(t -> !m.id().equals(t.linkedMatchId()))
                .toList());
    history.add(linked);
    repository.saveTpaHistory(history);
  }

  private MatchRecord applyMutation(String description, MatchRecord next) throws IOException {
    MatchRecord prev = requireActive();
    List<MatchAction> stack = new ArrayList<>(currentState.undoStack());
    stack.add(new MatchAction(description, prev));
    while (stack.size() > ToolboxConstants.MAX_UNDO_STACK) {
      stack.remove(0);
    }
    persistActive(new ActiveMatchState(next, stack));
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

  private static boolean matchesFilter(MatchRecord m, MatchFilter f) {
    if (f == null) {
      return true;
    }
    boolean scopeOk =
        (f.discipline() == null || m.discipline() == f.discipline())
            && (f.tableSize() == null || m.tableSize() == f.tableSize());
    return scopeOk
        && matchesDateBounds(m.sessionDate(), f.fromDate(), f.toDate())
        && matchesPlayerQuery(m, f.playerQuery());
  }

  private static boolean matchesDateBounds(LocalDate date, LocalDate from, LocalDate to) {
    boolean afterFrom = from == null || !date.isBefore(from);
    boolean beforeTo = to == null || !date.isAfter(to);
    return afterFrom && beforeTo;
  }

  private static boolean matchesPlayerQuery(MatchRecord m, String query) {
    if (query == null || query.isBlank()) {
      return true;
    }
    String q = query.trim().toLowerCase(Locale.ROOT);
    return m.playerOneName().toLowerCase(Locale.ROOT).contains(q)
        || m.playerTwoName().toLowerCase(Locale.ROOT).contains(q);
  }
}
