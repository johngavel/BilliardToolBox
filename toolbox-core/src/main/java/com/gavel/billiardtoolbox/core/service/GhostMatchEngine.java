/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.GhostMatchState;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.model.RackRecord;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.ValidationUtils;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Pure stateless engine for Solo Play-the-Ghost (`6/8/9/10`-Ball) run-out scoring. */
public final class GhostMatchEngine {

  private GhostMatchEngine() {}

  /** Setup request for a Solo Play-the-Ghost match. */
  public record GhostSetupRequest(
      int ghostBallCount,
      int raceTarget,
      TableSize tableSize,
      String playerProfileId,
      String playerName,
      LocalDate sessionDate,
      String notes) {}

  /**
   * Starts a new Solo Play-the-Ghost match (`Player` vs `The Ghost`).
   *
   * @param request ghost match setup
   * @param now creation timestamp
   * @return initial {@link MatchRecord}
   */
  public static MatchRecord createMatch(GhostSetupRequest request, Instant now) {
    int balls =
        ValidationUtils.requireRange(
            request.ghostBallCount(),
            ToolboxConstants.MIN_GHOST_BALLS,
            ToolboxConstants.MAX_GHOST_BALLS,
            "ghostBallCount");
    int target = ValidationUtils.requirePositive(request.raceTarget(), "raceTarget");
    PlayerSlot p1 =
        new PlayerSlot(
            request.playerProfileId(), request.playerName(), 1, target, 0, 0, 0, 0, 0, 0);
    PlayerSlot p2 = new PlayerSlot(null, "The Ghost", 1, target, 0, 0, 0, 0, 0, 0);

    return new MatchRecord(
        UUID.randomUUID().toString(),
        Discipline.PLAY_THE_GHOST,
        balls,
        request.tableSize(),
        p1,
        p2,
        1,
        1,
        0,
        false,
        1,
        0,
        null,
        List.of(),
        List.of(),
        false,
        List.of(),
        0L,
        false,
        false,
        0,
        request.notes(),
        request.sessionDate(),
        now,
        now);
  }

  /**
   * Records a rack outcome for Play-the-Ghost (`winner == 1` Player win, `winner == 2` Ghost win).
   *
   * @param match active Ghost match
   * @param winner winning side (`1` Player, `2` Ghost)
   * @param outcomeTag tag (`B&R`, `Snap`, `Break Scratch`, or empty)
   * @param now action timestamp
   * @return updated {@link MatchRecord}
   */
  public static MatchRecord recordRackOutcome(
      MatchRecord match, int winner, String outcomeTag, Instant now) {
    if (match.discipline() != Discipline.PLAY_THE_GHOST) {
      throw new IllegalArgumentException("Expected PLAY_THE_GHOST match");
    }
    int winSide = ValidationUtils.requirePlayerNumber(winner, "winner");
    String cleanTag = outcomeTag == null ? "" : outcomeTag.trim();

    PlayerSlot nextP1 = updatedPlayerSlot(match.playerOne(), winSide == 1, cleanTag);
    PlayerSlot nextP2 = updatedGhostSlot(match.playerTwo(), winSide == 2, cleanTag);
    List<RackRecord> history =
        appendRack(match, new int[] {nextP1.score(), nextP2.score()}, winSide, cleanTag, now);

    boolean wonMatch = nextP1.score() >= nextP1.target() || nextP2.score() >= nextP2.target();
    int matchWinner = wonMatch ? (nextP1.score() >= nextP1.target() ? 1 : 2) : 0;
    int nextRack = wonMatch ? match.currentRackNumber() : match.currentRackNumber() + 1;

    return new MatchRecord(
        match.id(),
        match.discipline(),
        match.ghostBallCount(),
        match.tableSize(),
        nextP1,
        nextP2,
        1,
        1,
        match.lagWinnerPlayer(),
        match.lagPending(),
        nextRack,
        match.inningCount(),
        null,
        history,
        match.stepUpMilestones(),
        false,
        List.of(),
        match.elapsedMillis(),
        wonMatch,
        false,
        matchWinner,
        match.notes(),
        match.sessionDate(),
        match.startedAt(),
        now);
  }

  /**
   * Derives a Play-the-Ghost run-out summary from a {@link MatchRecord}.
   *
   * @param match ghost match record
   * @return derived ghost match summary
   */
  public static GhostMatchState summarize(MatchRecord match) {
    int totalRacks = match.playerOneScore() + match.playerTwoScore();
    double runOutPct =
        totalRacks == 0
            ? 0.0
            : (match.playerOneScore() * ToolboxConstants.PERCENT_SCALE) / totalRacks;
    int balls =
        match.ghostBallCount() == null ? ToolboxConstants.NINE_BALL_NUMBER : match.ghostBallCount();
    return new GhostMatchState(
        balls,
        match.playerOneScore(),
        match.playerTwoScore(),
        match.playerOneTarget(),
        match.playerOneBreakAndRuns(),
        match.playerTwoDefenses(),
        runOutPct);
  }

  private static PlayerSlot updatedPlayerSlot(PlayerSlot slot, boolean won, String tag) {
    if (!won) {
      return slot;
    }
    int addBnr = "B&R".equalsIgnoreCase(tag) ? 1 : 0;
    int addSnap = "Snap".equalsIgnoreCase(tag) ? 1 : 0;
    return slot.advanceRackWin(slot.score() + 1, addBnr, addSnap, false);
  }

  private static PlayerSlot updatedGhostSlot(PlayerSlot ghost, boolean won, String tag) {
    PlayerSlot next = won ? ghost.advanceRackWin(ghost.score() + 1, 0, 0, false) : ghost;
    return "Break Scratch".equalsIgnoreCase(tag) ? next.incrementDefenses() : next;
  }

  private static List<RackRecord> appendRack(
      MatchRecord match, int[] scores, int winSide, String tag, Instant now) {
    List<RackRecord> history = new ArrayList<>(match.rackHistory());
    history.add(
        new RackRecord(
            match.currentRackNumber(), winSide, 0, 0, 0, scores[0], scores[1], tag, now));
    return history;
  }
}
