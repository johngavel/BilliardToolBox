/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.ApaRaceCharts;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.model.RackRecord;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.model.ValidationUtils;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Pure stateless rules engine for individual practice matches under APA 8-Ball scoring. */
public final class ApaEightBallEngine {

  private ApaEightBallEngine() {}

  /**
   * Initializes a new APA 8-Ball practice match using official SL 2–7 race targets or optional
   * manual overrides.
   *
   * @param request setup parameters
   * @param now creation timestamp
   * @return active initial {@link MatchRecord}
   */
  public static MatchRecord createMatch(MatchSetupRequest request, Instant now) {
    int sl1 = validateSl(request.playerOneSkillLevel(), "playerOneSkillLevel");
    int sl2 = validateSl(request.playerTwoSkillLevel(), "playerTwoSkillLevel");
    int[] race = ApaRaceCharts.eightBallRace(sl1, sl2);
    int target1 = pickTarget(request.customTargetOne(), race[0], "customTargetOne");
    int target2 = pickTarget(request.customTargetTwo(), race[1], "customTargetTwo");

    PlayerSlot p1 =
        new PlayerSlot(
            request.playerOneProfileId(), request.playerOneName(), sl1, target1, 0, 0, 0, 0, 0, 0);
    PlayerSlot p2 =
        new PlayerSlot(
            request.playerTwoProfileId(), request.playerTwoName(), sl2, target2, 0, 0, 0, 0, 0, 0);
    return new MatchRecord(
        UUID.randomUUID().toString(),
        Discipline.APA_EIGHT_BALL,
        null,
        request.tableSize(),
        p1,
        p2,
        request.startingBreakerPlayer(),
        request.startingBreakerPlayer(),
        1,
        0,
        null,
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
   * Records a rack win in APA 8-Ball (`Winner Breaks`, resets rack timeouts, checks target).
   *
   * @param match active match
   * @param winnerPlayer winning player (`1` or `2`)
   * @param breakAndRun whether rack was a Break &amp; Run
   * @param specialTag optional outcome tag ({@code 8OB}, {@code Early 8}, {@code Scratch on 8})
   * @param now action timestamp
   * @return updated {@link MatchRecord}
   */
  public static MatchRecord recordRackWin(
      MatchRecord match, int winnerPlayer, boolean breakAndRun, String specialTag, Instant now) {
    ensureEightBall(match);
    int winner = ValidationUtils.requirePlayerNumber(winnerPlayer, "winnerPlayer");
    String tag = resolveTag(breakAndRun, specialTag);
    PlayerSlot nextP1 = updatedRackSlot(match.playerOne(), winner == 1, breakAndRun, tag);
    PlayerSlot nextP2 = updatedRackSlot(match.playerTwo(), winner == 2, breakAndRun, tag);
    List<RackRecord> history =
        appendRackHistory(match, new int[] {nextP1.score(), nextP2.score()}, winner, tag, now);
    boolean wonMatch = nextP1.score() >= nextP1.target() || nextP2.score() >= nextP2.target();
    int matchWinner = wonMatch ? resolveWinner(nextP1, nextP2) : 0;
    int nextRack = wonMatch ? match.currentRackNumber() : match.currentRackNumber() + 1;

    return new MatchRecord(
        match.id(),
        match.discipline(),
        null,
        match.tableSize(),
        nextP1,
        nextP2,
        winner,
        winner,
        nextRack,
        match.inningCount(),
        null,
        history,
        match.stepUpMilestones(),
        match.tpaEnabled(),
        match.tpaInnings(),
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
   * Records a combined APA 8-Ball + Accu-Stats TPA turn (shooter's group + 8-ball), syncing
   * defenses, auto-innings on Player 2 non-winning turn ends, and rack wins when {@code rackWon}.
   *
   * @param match active match with {@code tpaEnabled == true}
   * @param turn turn parameters ({@code pushOut} ignored in APA mode)
   * @param breakAndRun optional B&amp;R modifier on won rack
   * @param specialTag optional outcome tag ({@code 8OB}, {@code Early 8}, {@code Scratch on 8})
   * @param now action timestamp
   * @return updated match
   */
  public static MatchRecord recordCombinedTurn(
      MatchRecord match, TpaTurnRequest turn, boolean breakAndRun, String specialTag, Instant now) {
    ensureEightBall(match);
    if (!match.tpaEnabled()) {
      throw new IllegalStateException("Combined TPA is not enabled for this match");
    }
    int shooter = turn.player();
    List<TpaInningEntry> updatedInnings = appendTurnEntry(match, turn);
    PlayerSlot nextP1 = applySafetyIfNeeded(match.playerOne(), shooter == 1, turn);
    PlayerSlot nextP2 = applySafetyIfNeeded(match.playerTwo(), shooter == 2, turn);
    int nextInnings = computeNextInnings(match.inningCount(), shooter, turn.rackWon());
    int nextActive = turn.rackWon() ? shooter : opponent(shooter);

    MatchRecord updated =
        new MatchRecord(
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
            null,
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
    return turn.rackWon() ? recordRackWin(updated, shooter, breakAndRun, specialTag, now) : updated;
  }

  private static PlayerSlot updatedRackSlot(
      PlayerSlot slot, boolean isWin, boolean breakAndRun, String tag) {
    if (!isWin) {
      return slot.advanceRackWin(slot.score(), 0, 0, true);
    }
    int addBnr = breakAndRun ? 1 : 0;
    int add8ob = "8OB".equalsIgnoreCase(tag) ? 1 : 0;
    return slot.advanceRackWin(slot.score() + 1, addBnr, add8ob, true);
  }

  private static List<RackRecord> appendRackHistory(
      MatchRecord match, int[] scores, int winner, String tag, Instant now) {
    List<RackRecord> history = new ArrayList<>(match.rackHistory());
    history.add(
        new RackRecord(match.currentRackNumber(), winner, 0, 0, 0, scores[0], scores[1], tag, now));
    return history;
  }

  private static List<TpaInningEntry> appendTurnEntry(MatchRecord match, TpaTurnRequest turn) {
    TpaInningEntry entry =
        new TpaInningEntry(
            match.inningCount() + 1,
            turn.player(),
            match.currentRackNumber(),
            turn.breakBallsMade(),
            turn.runBallsCredited(),
            turn.rackWon(),
            turn.endCategory(),
            turn.foulCategory(),
            null,
            turn.easierThanSpotShot(),
            turn.preplannedSafety(),
            false,
            turn.miscue(),
            turn.kickInFirstBall(),
            turn.kickInMidRun());
    List<TpaInningEntry> list = new ArrayList<>(match.tpaInnings());
    list.add(entry);
    return list;
  }

  private static PlayerSlot applySafetyIfNeeded(
      PlayerSlot slot, boolean isShooter, TpaTurnRequest turn) {
    boolean safety = isShooter && turn.endCategory() == TpaEndCategory.SAFETY;
    return safety ? slot.incrementDefenses() : slot;
  }

  private static int computeNextInnings(int innings, int shooter, boolean rackWon) {
    return (!rackWon && shooter == 2) ? innings + 1 : innings;
  }

  private static int resolveWinner(PlayerSlot p1, PlayerSlot p2) {
    return p1.score() >= p1.target() ? 1 : 2;
  }

  private static int opponent(int player) {
    return player == 1 ? 2 : 1;
  }

  private static String resolveTag(boolean breakAndRun, String specialTag) {
    if (specialTag != null && !specialTag.isBlank()) {
      return specialTag.trim();
    }
    return breakAndRun ? "B&R" : "";
  }

  private static int validateSl(int sl, String label) {
    return ValidationUtils.requireRange(
        sl, ToolboxConstants.EIGHT_BALL_MIN_SL, ToolboxConstants.EIGHT_BALL_MAX_SL, label);
  }

  private static int pickTarget(Integer custom, int fallback, String label) {
    return custom != null ? ValidationUtils.requirePositive(custom, label) : fallback;
  }

  private static void ensureEightBall(MatchRecord match) {
    if (match.discipline() != Discipline.APA_EIGHT_BALL) {
      throw new IllegalArgumentException("Expected APA_EIGHT_BALL match");
    }
  }
}
