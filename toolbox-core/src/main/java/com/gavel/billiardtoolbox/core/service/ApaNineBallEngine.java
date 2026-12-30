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
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.model.ValidationUtils;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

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
    if (request.discipline() != Discipline.APA_NINE_BALL) {
      throw new IllegalArgumentException("Expected APA_NINE_BALL setup request");
    }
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
    return request.toInitialRecord(p1, p2, NineBallRackState.freshRack(), now);
  }

  /**
   * Updates the status of ball {@code 1..9} inside the current rack (recomputing live match points)
   * and finalizes the rack automatically when the 9-ball is pocketed.
   *
   * @param match active APA 9-Ball match
   * @param ballNumber ball number ({@code 1..9})
   * @param status new status (`9` + {@link BallStatus#DEAD} spots back to {@code UNPOCKETED})
   * @param outcomeTag optional tag ({@code B&R}, {@code 9OS}, or empty)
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
   * Records a mutually agreed APA 9-Ball stalemated rack: earned points, innings, and defensive
   * shots stand, remaining balls become Dead Balls (10 pts/rack), and the same breaker breaks next.
   */
  public static MatchRecord recordStalemate(MatchRecord match, Instant now) {
    ensureNineBall(match);
    NineBallRackState rack =
        match.nineBallRackState() == null
            ? NineBallRackState.freshRack()
            : match.nineBallRackState();
    int[] scoresAndWinner = {match.playerOneScore(), match.playerTwoScore(), 0};
    List<RackRecord> history = buildRackHistory(match, rack, scoresAndWinner, "Stalemate", now);
    PlayerSlot[] slots = {match.playerOne().resetTimeouts(), match.playerTwo().resetTimeouts()};
    return buildFinalizedRackRecord(
        match, slots, new int[] {match.breakerPlayer(), 0}, history, now);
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
   * incrementing defenses on {@code SAFETY} and innings when the bottom-of-inning player ends
   * without winning a rack.
   *
   * @param match active match
   * @param turn turn parameters with auto-filled ball counts
   * @param now action timestamp
   * @return updated {@link MatchRecord}
   */
  public static MatchRecord recordCombinedTurn(
      MatchRecord match, TpaTurnRequest turn, Instant now) {
    return NineBallTpaHelper.recordCombinedTurn(match, turn, now);
  }

  /**
   * Returns the lowest APA 9-Ball Skill Level (up to SL 9) whose official target strictly exceeds
   * the winner's current score, or {@code -1} if none exists.
   *
   * @param match 9-Ball match
   * @param winnerPlayer winning player ({@code 1} or {@code 2})
   * @return eligible next SL ({@code 2..9}) or {@code -1}
   */
  public static int nextEligibleStepUpSkillLevel(MatchRecord match, int winnerPlayer) {
    if (!isEligibleForStepUp(match, winnerPlayer)) {
      return -1;
    }
    int currentSl = winnerPlayer == 1 ? match.playerOneSkillLevel() : match.playerTwoSkillLevel();
    int winnerScore = winnerPlayer == 1 ? match.playerOneScore() : match.playerTwoScore();
    for (int sl = currentSl + 1; sl <= ToolboxConstants.NINE_BALL_MAX_SL; sl++) {
      if (ApaRaceCharts.nineBallTargetPoints(sl) > winnerScore) {
        return sl;
      }
    }
    return -1;
  }

  private static boolean isEligibleForStepUp(MatchRecord match, int winnerPlayer) {
    return match != null
        && match.discipline() == Discipline.APA_NINE_BALL
        && (winnerPlayer == 1 || winnerPlayer == 2)
        && !match.lagPending()
        && match.completed()
        && match.winnerPlayer() == winnerPlayer;
  }

  /**
   * Promotes the winning player to the lowest SL (up to SL 9) whose target exceeds their current
   * score, logs a {@link StepUpMilestone}, advances {@code currentRackNumber} if the winning point
   * finalized the rack on the 9-ball, and resumes the active match cleanly.
   *
   * @param match completed 9-Ball match whose winner has an eligible higher SL
   * @param winnerPlayer winning player (`1` or `2`)
   * @param now timestamp
   * @return resumed active match with promoted SL and target
   */
  public static MatchRecord promoteWinnerSkillLevel(
      MatchRecord match, int winnerPlayer, Instant now) {
    ensureNineBall(match);
    int winner = ValidationUtils.requirePlayerNumber(winnerPlayer, "winnerPlayer");
    int currentSl = winner == 1 ? match.playerOneSkillLevel() : match.playerTwoSkillLevel();
    validateStepUpEligibility(match, winner, currentSl);
    int nextSl = nextEligibleStepUpSkillLevel(match, winner);
    if (nextSl < 0) {
      throw new IllegalStateException(
          "Winner's score already meets or exceeds the maximum APA 9-Ball target (SL 9)");
    }
    int nextTarget = ApaRaceCharts.nineBallTargetPoints(nextSl);
    List<StepUpMilestone> milestones = appendMilestone(match, winner, currentSl, nextSl, now);
    PlayerSlot nextP1 = updatedSlotForStepUp(match.playerOne(), winner == 1, nextSl, nextTarget);
    PlayerSlot nextP2 = updatedSlotForStepUp(match.playerTwo(), winner == 2, nextSl, nextTarget);
    int nextRack =
        isCurrentRackAlreadyArchived(match)
            ? match.currentRackNumber() + 1
            : match.currentRackNumber();
    return match.withStepUp(nextP1, nextP2, nextRack, milestones, now);
  }

  private static void validateStepUpEligibility(MatchRecord match, int winner, int currentSl) {
    if (currentSl >= ToolboxConstants.NINE_BALL_MAX_SL) {
      throw new IllegalStateException("Player is already at maximum APA 9-Ball Skill Level (SL 9)");
    }
    if (match.lagPending() || !match.completed() || match.winnerPlayer() != winner) {
      throw new IllegalStateException(
          "Only the winning player of a completed 9-Ball match can step up Skill Level");
    }
  }

  private static PlayerSlot updatedSlotForStepUp(
      PlayerSlot slot, boolean promoted, int nextSl, int nextTarget) {
    return promoted
        ? slot.withSkillAndTarget(nextSl, nextTarget)
        : slot.withScoreAndMatchPoints(slot.score(), 0);
  }

  private static boolean isCurrentRackAlreadyArchived(MatchRecord match) {
    for (RackRecord rack : match.rackHistory()) {
      if (rack.rackNumber() == match.currentRackNumber()) {
        return true;
      }
    }
    return false;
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
        0,
        m.tableSize(),
        p1,
        p2,
        m.activePlayer(),
        m.breakerPlayer(),
        m.lagWinnerPlayer(),
        m.lagPending(),
        m.currentRackNumber(),
        m.inningCount(),
        rack,
        m.rackHistory(),
        m.stepUpMilestones(),
        m.tpaEnabled(),
        m.shotClockEnabled(),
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
    int rackWinner =
        rack.statusOf(ToolboxConstants.NINE_BALL_NUMBER) == BallStatus.PLAYER_ONE ? 1 : 2;
    String tag = outcomeTag == null ? "" : outcomeTag.trim();
    int[] scoresAndWinner = {scores[0], scores[1], rackWinner};
    List<RackRecord> history = buildRackHistory(m, rack, scoresAndWinner, tag, now);
    int matchWinner = resolveMatchWinner(m, scores[0], scores[1]);
    int[] pts = computeMatchPointPair(m, scores[0], scores[1], matchWinner);
    PlayerSlot p1 = updateSlotAfterRack(m.playerOne(), rackWinner == 1, scores[0], pts[0], tag);
    PlayerSlot p2 = updateSlotAfterRack(m.playerTwo(), rackWinner == 2, scores[1], pts[1], tag);
    return buildFinalizedRackRecord(
        m, new PlayerSlot[] {p1, p2}, new int[] {rackWinner, matchWinner}, history, now);
  }

  private static MatchRecord buildFinalizedRackRecord(
      MatchRecord m, PlayerSlot[] slots, int[] winners, List<RackRecord> history, Instant now) {
    boolean won = winners[1] > 0;
    int nextRack = won ? m.currentRackNumber() : m.currentRackNumber() + 1;
    return new MatchRecord(
        m.id(),
        m.discipline(),
        null,
        0,
        m.tableSize(),
        slots[0],
        slots[1],
        winners[0],
        winners[0],
        m.lagWinnerPlayer(),
        m.lagPending(),
        nextRack,
        m.inningCount(),
        NineBallRackState.freshRack(),
        history,
        m.stepUpMilestones(),
        m.tpaEnabled(),
        m.shotClockEnabled(),
        m.tpaInnings(),
        m.elapsedMillis(),
        won,
        false,
        winners[1],
        m.notes(),
        m.sessionDate(),
        m.startedAt(),
        now);
  }

  private static List<RackRecord> buildRackHistory(
      MatchRecord m, NineBallRackState rack, int[] scoresAndWinner, String tag, Instant now) {
    int deadTotal = rack.deadPoints() + rack.remainingPoints();
    List<RackRecord> history = new ArrayList<>(m.rackHistory());
    history.add(
        new RackRecord(
            m.currentRackNumber(),
            scoresAndWinner[2],
            rack.playerOnePoints(),
            rack.playerTwoPoints(),
            deadTotal,
            scoresAndWinner[0],
            scoresAndWinner[1],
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
      MatchRecord m, int winner, int fromSl, int toSl, Instant now) {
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

  private static int resolveMatchWinner(MatchRecord m, int s1, int s2) {
    if (s1 >= m.playerOneTarget()) {
      return 1;
    }
    return s2 >= m.playerTwoTarget() ? 2 : 0;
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
