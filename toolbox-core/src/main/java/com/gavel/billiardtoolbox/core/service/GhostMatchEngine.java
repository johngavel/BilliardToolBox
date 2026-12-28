/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.GhostMatchState;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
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
      boolean shotClockEnabled,
      LocalDate sessionDate,
      String notes) {

    /** Backward-compatible Ghost setup constructor with inline Shot Clock disabled by default. */
    public GhostSetupRequest(
        int ghostBallCount,
        int raceTarget,
        TableSize tableSize,
        String playerProfileId,
        String playerName,
        LocalDate sessionDate,
        String notes) {
      this(
          ghostBallCount,
          raceTarget,
          tableSize,
          playerProfileId,
          playerName,
          false,
          sessionDate,
          notes);
    }
  }

  /**
   * Starts a new Solo Play-the-Ghost match ({@code Player} vs {@code The Ghost}).
   *
   * @param request ghost match setup
   * @param now creation timestamp
   * @return initial {@link MatchRecord}
   */
  public static MatchRecord createMatch(GhostSetupRequest request, Instant now) {
    if (PlayerProfile.isGenericId(request.playerProfileId())) {
      throw new IllegalArgumentException(
          "Generic player ID is not allowed in Play-the-Ghost solo mode");
    }
    int balls = validateGhostBallCount(request.ghostBallCount());
    int target = ValidationUtils.requirePositive(request.raceTarget(), "raceTarget");
    PlayerSlot p1 =
        new PlayerSlot(
            request.playerProfileId(), request.playerName(), 1, target, 0, 0, 0, 0, 0, 0);
    PlayerSlot p2 = new PlayerSlot(null, "The Ghost", 1, target, 0, 0, 0, 0, 0, 0);

    return new MatchRecord(
        UUID.randomUUID().toString(),
        Discipline.PLAY_THE_GHOST,
        balls,
        0,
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
        request.shotClockEnabled(),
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
   * Records a rack outcome for Play-the-Ghost ({@code winner == 1} Player win, {@code winner == 2}
   * Ghost win).
   *
   * @param match active Ghost match
   * @param winner winning side ({@code 1} Player, {@code 2} Ghost)
   * @param outcomeTag tag ({@code Run-Out}, {@code B&R}, {@code Snap}, {@code Break Scratch}, or
   *     empty)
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
    PlayerSlot nextP2 =
        winSide == 2
            ? match.playerTwo().advanceRackWin(match.playerTwoScore() + 1, 0, 0, false)
            : match.playerTwo();
    int nextBreakScratches =
        match.ghostBreakScratches()
            + (winSide == 2 && "Break Scratch".equalsIgnoreCase(cleanTag) ? 1 : 0);
    List<RackRecord> history =
        appendRack(match, new int[] {nextP1.score(), nextP2.score()}, winSide, cleanTag, now);
    return buildOutcomeRecord(
        match, new PlayerSlot[] {nextP1, nextP2}, nextBreakScratches, history, now);
  }

  private static MatchRecord buildOutcomeRecord(
      MatchRecord match,
      PlayerSlot[] slots,
      int breakScratches,
      List<RackRecord> history,
      Instant now) {
    boolean wonMatch =
        slots[0].score() >= slots[0].target() || slots[1].score() >= slots[1].target();
    int matchWinner = wonMatch ? (slots[0].score() >= slots[0].target() ? 1 : 2) : 0;
    int nextRack = wonMatch ? match.currentRackNumber() : match.currentRackNumber() + 1;
    return new MatchRecord(
        match.id(),
        match.discipline(),
        match.ghostBallCount(),
        breakScratches,
        match.tableSize(),
        slots[0],
        slots[1],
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
        match.shotClockEnabled(),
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
        match.playerOneSnapWins(),
        match.ghostBreakScratches(),
        runOutPct);
  }

  private static int validateGhostBallCount(int count) {
    boolean valid =
        count == ToolboxConstants.MIN_GHOST_BALLS
            || count == ToolboxConstants.EIGHT_BALL_MAX_OBJECT
            || count == ToolboxConstants.NINE_BALL_NUMBER
            || count == ToolboxConstants.TEN_BALL_NUMBER;
    if (!valid) {
      throw new IllegalArgumentException("Ghost ball count must be 6, 8, 9, or 10; got " + count);
    }
    return count;
  }

  private static PlayerSlot updatedPlayerSlot(PlayerSlot slot, boolean won, String tag) {
    if (!won) {
      return slot;
    }
    int addBnr = "B&R".equalsIgnoreCase(tag) ? 1 : 0;
    int addSnap = "Snap".equalsIgnoreCase(tag) ? 1 : 0;
    return slot.advanceRackWin(slot.score() + 1, addBnr, addSnap, false);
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
