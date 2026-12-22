/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.ApaRaceCharts;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.NineBallRackState;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.model.RackRecord;
import com.gavel.billiardtoolbox.core.model.StepUpMilestone;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.model.ValidationUtils;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Pure stateless rules engine for APA 9-Ball matches (`1–8 = 1pt`, `9 = 2pts`, `9` spots on foul,
 * `20-0` match points, SL step-up milestones, and optional combined TPA ball tracking).
 */
public final class ApaNineBallEngine {

  private ApaNineBallEngine() {}

  /**
   * Initializes a new APA 9-Ball practice match with SL 1–9 targets (`14–75`) or custom overrides.
   *
   * @param request setup parameters
   * @param now creation timestamp
   * @return active initial {@link MatchRecord}
   */
  public static MatchRecord createMatch(MatchSetupRequest request, Instant now) {
    int sl1 = validateSl(request.playerOneSkillLevel(), "playerOneSkillLevel");
    int sl2 = validateSl(request.playerTwoSkillLevel(), "playerTwoSkillLevel");
    int target1 = pickTarget(request.customTargetOne(), sl1, "customTargetOne");
    int target2 = pickTarget(request.customTargetTwo(), sl2, "customTargetTwo");

    PlayerSlot p1 =
        new PlayerSlot(
            request.playerOneProfileId(), request.playerOneName(), sl1, target1, 0, 0, 0, 0, 0, 0);
    PlayerSlot p2 =
        new PlayerSlot(
            request.playerTwoProfileId(), request.playerTwoName(), sl2, target2, 0, 0, 0, 0, 0, 0);
    return new MatchRecord(
        UUID.randomUUID().toString(),
        Discipline.APA_NINE_BALL,
        null,
        request.tableSize(),
        p1,
        p2,
        request.startingBreakerPlayer(),
        request.startingBreakerPlayer(),
        1,
        0,
        NineBallRackState.freshRack(),
        List.of(),
        List.of(),
        request.tpaEnabled(),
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
   * Updates the status of ball {@code 1..9} inside the current rack (recomputing live match points)
   * and finalizes the rack automatically when the 9-ball is pocketed.
   *
   * @param match active APA 9-Ball match
   * @param ballNumber ball number ({@code 1..9})
   * @param status new status (`9` + {@link BallStatus#DEAD} spots back to {@code UNPOCKETED})
   * @param outcomeTag optional tag (`B&R`, `9OS`, or empty)
   * @param now timestamp
   * @return updated {@link MatchRecord}
   */
  public static MatchRecord setBallStatus(
      MatchRecord match, int ballNumber, BallStatus status, String outcomeTag, Instant now) {
    ensureNineBall(match);
    NineBallRackState prev =
        match.nineBallRackState() == null
            ? NineBallRackState.freshRack()
            : match.nineBallRackState();
    NineBallRackState next = prev.withBallStatus(ballNumber, status);

    int newP1Score = match.playerOneScore() + (next.playerOnePoints() - prev.playerOnePoints());
    int newP2Score = match.playerTwoScore() + (next.playerTwoPoints() - prev.playerTwoPoints());

    if (!next.isNinePocketed()) {
      return applyInRackScore(match, newP1Score, newP2Score, next, now);
    }
    return finalizeCompletedRack(match, next, new int[] {newP1Score, newP2Score}, outcomeTag, now);
  }

  /**
   * Counts legal object balls pocketed by {@code player} between {@code before} and {@code after}
   * rack states (used to auto-fill combined APA 9-Ball TPA turn ball counts).
   *
   * @param before rack state at turn start
   * @param after current rack state
   * @param player active shooter ({@code 1} or {@code 2})
   * @return number of balls newly credited to {@code player}
   */
  public static int countNewBallsPocketed(
      NineBallRackState before, NineBallRackState after, int player) {
    if (before == null || after == null) {
      return 0;
    }
    BallStatus target = player == 1 ? BallStatus.PLAYER_ONE : BallStatus.PLAYER_TWO;
    int count = 0;
    for (int b = 1; b <= ToolboxConstants.NINE_BALL_NUMBER; b++) {
      if (before.statusOf(b) != target && after.statusOf(b) == target) {
        count++;
      }
    }
    return count;
  }

  /**
   * Records a combined APA 9-Ball + Accu-Stats TPA turn (`pushOut` always false in APA 9-Ball),
   * incrementing defenses on {@code SAFETY} and innings when Player 2 ends without winning a rack.
   *
   * @param match active match
   * @param turn turn parameters with auto-filled ball counts
   * @param now action timestamp
   * @return updated {@link MatchRecord}
   */
  public static MatchRecord recordCombinedTurn(
      MatchRecord match, TpaTurnRequest turn, Instant now) {
    ensureNineBall(match);
    if (!match.tpaEnabled()) {
      throw new IllegalStateException("Combined TPA is not enabled for this match");
    }
    int shooter = turn.player();
    List<TpaInningEntry> updatedInnings = appendTurnEntry(match, turn);
    PlayerSlot nextP1 = applySafetyIfNeeded(match.playerOne(), shooter == 1, turn);
    PlayerSlot nextP2 = applySafetyIfNeeded(match.playerTwo(), shooter == 2, turn);
    int nextInnings =
        (!turn.rackWon() && shooter == 2) ? match.inningCount() + 1 : match.inningCount();
    int nextActive = turn.rackWon() ? shooter : opponent(shooter);

    return new MatchRecord(
        match.id(),
        match.discipline(),
        null,
        match.tableSize(),
        nextP1,
        nextP2,
        nextActive,
        match.breakerPlayer(),
        match.currentRackNumber(),
        nextInnings,
        match.nineBallRackState(),
        match.rackHistory(),
        match.stepUpMilestones(),
        true,
        updatedInnings,
        match.elapsedMillis(),
        match.completed(),
        match.endedEarly(),
        match.winnerPlayer(),
        match.notes(),
        match.sessionDate(),
        match.startedAt(),
        now);
  }

  /**
   * Increases the winning player's SL by {@code +1} (`SL < 9`), logs a {@link StepUpMilestone}
   * preserving who won at that point, and resumes the active match cleanly.
   *
   * @param match active or completed 9-Ball match whose winner has SL &lt; 9
   * @param winnerPlayer winning player (`1` or `2`)
   * @param now timestamp
   * @return resumed active match with incremented SL and target
   */
  public static MatchRecord promoteWinnerSkillLevel(
      MatchRecord match, int winnerPlayer, Instant now) {
    ensureNineBall(match);
    int winner = ValidationUtils.requirePlayerNumber(winnerPlayer, "winnerPlayer");
    int currentSl = winner == 1 ? match.playerOneSkillLevel() : match.playerTwoSkillLevel();
    if (currentSl >= ToolboxConstants.NINE_BALL_MAX_SL) {
      throw new IllegalStateException("Player is already at maximum APA 9-Ball Skill Level (SL 9)");
    }
    int nextSl = currentSl + 1;
    int nextTarget = ApaRaceCharts.nineBallTargetPoints(nextSl);
    List<StepUpMilestone> milestones = appendMilestone(match, winner, currentSl, now);
    PlayerSlot nextP1 =
        winner == 1
            ? match.playerOne().withSkillAndTarget(nextSl, nextTarget)
            : match.playerOne().withScoreAndMatchPoints(match.playerOneScore(), 0);
    PlayerSlot nextP2 =
        winner == 2
            ? match.playerTwo().withSkillAndTarget(nextSl, nextTarget)
            : match.playerTwo().withScoreAndMatchPoints(match.playerTwoScore(), 0);
    return match.withStepUp(nextP1, nextP2, milestones, now);
  }

  private static MatchRecord applyInRackScore(
      MatchRecord m, int p1Score, int p2Score, NineBallRackState rack, Instant now) {
    int winner = resolveMatchWinner(m, p1Score, p2Score);
    boolean won = winner > 0;
    int[] pts = computeMatchPointPair(m, p1Score, p2Score, winner);
    PlayerSlot p1 = m.playerOne().withScoreAndMatchPoints(p1Score, pts[0]);
    PlayerSlot p2 = m.playerTwo().withScoreAndMatchPoints(p2Score, pts[1]);
    return new MatchRecord(
        m.id(),
        m.discipline(),
        null,
        m.tableSize(),
        p1,
        p2,
        m.activePlayer(),
        m.breakerPlayer(),
        m.currentRackNumber(),
        m.inningCount(),
        rack,
        m.rackHistory(),
        m.stepUpMilestones(),
        m.tpaEnabled(),
        m.tpaInnings(),
        m.elapsedMillis(),
        won,
        false,
        winner,
        m.notes(),
        m.sessionDate(),
        m.startedAt(),
        now);
  }

  private static MatchRecord finalizeCompletedRack(
      MatchRecord m, NineBallRackState rack, int[] scores, String outcomeTag, Instant now) {
    int s1 = scores[0];
    int s2 = scores[1];
    int rackWinner =
        rack.statusOf(ToolboxConstants.NINE_BALL_NUMBER) == BallStatus.PLAYER_ONE ? 1 : 2;
    String tag = outcomeTag == null ? "" : outcomeTag.trim();
    List<RackRecord> history = buildRackHistory(m, rack, scores, tag, now);

    int matchWinner = resolveMatchWinner(m, s1, s2);
    boolean won = matchWinner > 0;
    int[] pts = computeMatchPointPair(m, s1, s2, matchWinner);
    PlayerSlot p1 = updateSlotAfterRack(m.playerOne(), rackWinner == 1, s1, pts[0], tag);
    PlayerSlot p2 = updateSlotAfterRack(m.playerTwo(), rackWinner == 2, s2, pts[1], tag);
    int nextRack = won ? m.currentRackNumber() : m.currentRackNumber() + 1;

    return new MatchRecord(
        m.id(),
        m.discipline(),
        null,
        m.tableSize(),
        p1,
        p2,
        rackWinner,
        rackWinner,
        nextRack,
        m.inningCount(),
        NineBallRackState.freshRack(),
        history,
        m.stepUpMilestones(),
        m.tpaEnabled(),
        m.tpaInnings(),
        m.elapsedMillis(),
        won,
        false,
        matchWinner,
        m.notes(),
        m.sessionDate(),
        m.startedAt(),
        now);
  }

  private static List<RackRecord> buildRackHistory(
      MatchRecord m, NineBallRackState rack, int[] scores, String tag, Instant now) {
    int rackWinner =
        rack.statusOf(ToolboxConstants.NINE_BALL_NUMBER) == BallStatus.PLAYER_ONE ? 1 : 2;
    int deadTotal = rack.deadPoints() + rack.remainingPoints();
    List<RackRecord> history = new ArrayList<>(m.rackHistory());
    history.add(
        new RackRecord(
            m.currentRackNumber(),
            rackWinner,
            rack.playerOnePoints(),
            rack.playerTwoPoints(),
            deadTotal,
            scores[0],
            scores[1],
            tag,
            now));
    return history;
  }

  private static PlayerSlot updateSlotAfterRack(
      PlayerSlot slot, boolean isRackWinner, int newScore, int matchPts, String tag) {
    int addBnr = (isRackWinner && "B&R".equalsIgnoreCase(tag)) ? 1 : 0;
    int addSnap = (isRackWinner && "9OS".equalsIgnoreCase(tag)) ? 1 : 0;
    return slot.advanceRackWin(newScore, addBnr, addSnap, true)
        .withScoreAndMatchPoints(newScore, matchPts);
  }

  private static int[] computeMatchPointPair(MatchRecord m, int s1, int s2, int matchWinner) {
    if (matchWinner == 0) {
      return new int[] {0, 0};
    }
    int loserSl = matchWinner == 1 ? m.playerTwoSkillLevel() : m.playerOneSkillLevel();
    int loserScore = matchWinner == 1 ? s2 : s1;
    int[] split = ApaRaceCharts.nineBallMatchPoints(loserSl, loserScore);
    return matchWinner == 1 ? new int[] {split[0], split[1]} : new int[] {split[1], split[0]};
  }

  private static List<StepUpMilestone> appendMilestone(
      MatchRecord m, int winner, int fromSl, Instant now) {
    int toSl = fromSl + 1;
    int oldTarget = winner == 1 ? m.playerOneTarget() : m.playerTwoTarget();
    int nextTarget = ApaRaceCharts.nineBallTargetPoints(toSl);
    List<StepUpMilestone> list = new ArrayList<>(m.stepUpMilestones());
    list.add(
        new StepUpMilestone(
            winner,
            fromSl,
            toSl,
            oldTarget,
            nextTarget,
            m.playerOneScore(),
            m.playerTwoScore(),
            m.inningCount(),
            now));
    return list;
  }

  private static List<TpaInningEntry> appendTurnEntry(MatchRecord m, TpaTurnRequest turn) {
    return TpaCalculatorEngine.appendApaTurnEntry(
        m.tpaInnings(), m.inningCount() + 1, m.currentRackNumber(), turn);
  }

  private static PlayerSlot applySafetyIfNeeded(
      PlayerSlot slot, boolean isShooter, TpaTurnRequest turn) {
    return (isShooter && turn.endCategory() == TpaEndCategory.SAFETY)
        ? slot.incrementDefenses()
        : slot;
  }

  private static int resolveMatchWinner(MatchRecord m, int s1, int s2) {
    if (s1 >= m.playerOneTarget()) {
      return 1;
    }
    return s2 >= m.playerTwoTarget() ? 2 : 0;
  }

  private static int opponent(int player) {
    return player == 1 ? 2 : 1;
  }

  private static int validateSl(int sl, String label) {
    return ValidationUtils.requireRange(
        sl, ToolboxConstants.NINE_BALL_MIN_SL, ToolboxConstants.NINE_BALL_MAX_SL, label);
  }

  private static int pickTarget(Integer custom, int sl, String label) {
    return custom != null
        ? ValidationUtils.requirePositive(custom, label)
        : ApaRaceCharts.nineBallTargetPoints(sl);
  }

  private static void ensureNineBall(MatchRecord match) {
    if (match.discipline() != Discipline.APA_NINE_BALL) {
      throw new IllegalArgumentException("Expected APA_NINE_BALL match");
    }
  }
}
