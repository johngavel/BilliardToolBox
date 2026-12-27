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
import com.gavel.billiardtoolbox.core.model.RackBaseline;
import com.gavel.billiardtoolbox.core.model.RackRecord;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.model.ValidationUtils;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Pure stateless rules engine for individual practice matches under APA 8-Ball scoring. */
public final class ApaEightBallEngine {

  /**
   * Parameter bundle for combined APA 8-Ball + TPA turn recording (keeps method params {@code <=
   * 5}).
   */
  public record CombinedEightBallTurn(
      TpaTurnRequest turn, boolean breakAndRun, boolean opponentWonRack, String specialTag) {

    /** Validates non-null turn request. */
    public CombinedEightBallTurn {
      turn = Objects.requireNonNull(turn, "turn");
      specialTag = specialTag == null ? "" : specialTag.trim();
    }
  }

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
    if (request.discipline() != Discipline.APA_EIGHT_BALL) {
      throw new IllegalArgumentException("Expected APA_EIGHT_BALL setup request");
    }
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
    return request.toInitialRecord(p1, p2, null, now);
  }

  /**
   * Records a rack win in APA 8-Ball ({@code Winner Breaks}, resets rack timeouts, checks target).
   *
   * @param match active match
   * @param winnerPlayer winning player ({@code 1} or {@code 2})
   * @param breakAndRun whether rack was a Break &amp; Run
   * @param specialTag optional outcome tag ({@code 8OB}, {@code Early 8}, {@code Scratch on 8},
   *     {@code Wrong Pocket 8}, {@code Scratch on 8OB})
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
        0,
        match.tableSize(),
        nextP1,
        nextP2,
        winner,
        winner,
        match.lagWinnerPlayer(),
        match.lagPending(),
        nextRack,
        match.inningCount(),
        null,
        history,
        match.stepUpMilestones(),
        match.tpaEnabled(),
        match.shotClockEnabled(),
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
   * Records a mutually agreed APA 8-Ball stalemated rack ({@code X}): no rack win is awarded,
   * innings and defensive shots accrued during the stalemated rack are excluded via {@code
   * baseline}, per-rack timeouts reset, and the same breaker re-breaks the next rack.
   *
   * @param match active APA 8-Ball match
   * @param baseline cumulative inning and defense counts at the start of the stalemated rack
   * @param now action timestamp
   * @return updated {@link MatchRecord} ready for re-break
   */
  public static MatchRecord recordStalemate(MatchRecord match, RackBaseline baseline, Instant now) {
    ensureEightBall(match);
    RackBaseline base = baseline == null ? RackBaseline.ZERO : baseline;
    int nextInnings = Math.min(match.inningCount(), base.innings());
    PlayerSlot nextP1 =
        match
            .playerOne()
            .withDefensesAndTimeoutReset(Math.min(match.playerOneDefenses(), base.p1Defenses()));
    PlayerSlot nextP2 =
        match
            .playerTwo()
            .withDefensesAndTimeoutReset(Math.min(match.playerTwoDefenses(), base.p2Defenses()));
    List<RackRecord> history =
        appendRackHistory(match, new int[] {nextP1.score(), nextP2.score()}, 0, "Stalemate", now);
    return buildStalemateRecord(
        match, new PlayerSlot[] {nextP1, nextP2}, nextInnings, history, now);
  }

  private static MatchRecord buildStalemateRecord(
      MatchRecord match,
      PlayerSlot[] slots,
      int nextInnings,
      List<RackRecord> history,
      Instant now) {
    return new MatchRecord(
        match.id(),
        match.discipline(),
        null,
        0,
        match.tableSize(),
        slots[0],
        slots[1],
        match.breakerPlayer(),
        match.breakerPlayer(),
        match.lagWinnerPlayer(),
        match.lagPending(),
        match.currentRackNumber() + 1,
        nextInnings,
        null,
        history,
        match.stepUpMilestones(),
        match.tpaEnabled(),
        match.shotClockEnabled(),
        match.tpaInnings(),
        match.elapsedMillis(),
        false,
        false,
        0,
        match.notes(),
        match.sessionDate(),
        match.startedAt(),
        now);
  }

  /**
   * Records a combined APA 8-Ball + Accu-Stats TPA turn (shooter's group + 8-ball), supporting both
   * shooter rack wins and shooter 8-ball foul losses that credit the opponent.
   *
   * @param match active match with {@code tpaEnabled == true}
   * @param input turn request plus optional rack win/loss flags and special tag
   * @param now action timestamp
   * @return updated match
   */
  public static MatchRecord recordCombinedTurn(
      MatchRecord match, CombinedEightBallTurn input, Instant now) {
    ensureEightBall(match);
    if (!match.tpaEnabled()) {
      throw new IllegalStateException("Combined TPA is not enabled for this match");
    }
    TpaTurnRequest turn = input.turn();
    int shooter = turn.player();
    boolean shooterWon = turn.rackWon() && !input.opponentWonRack();
    boolean rackEnded = shooterWon || input.opponentWonRack();
    TpaTurnRequest sanitized = input.opponentWonRack() ? withoutRackWon(turn) : turn;

    List<TpaInningEntry> updatedInnings =
        TpaCalculatorEngine.appendApaTurnEntry(
            match.tpaInnings(), match.inningCount() + 1, match.currentRackNumber(), sanitized);
    PlayerSlot nextP1 = applySafetyIfNeeded(match.playerOne(), shooter == 1, sanitized);
    PlayerSlot nextP2 = applySafetyIfNeeded(match.playerTwo(), shooter == 2, sanitized);
    int nextInnings = computeNextInnings(match, shooter, rackEnded);
    int nextActive = shooterWon ? shooter : opponent(shooter);
    MatchRecord updated =
        buildTurnRecord(
            match,
            new PlayerSlot[] {nextP1, nextP2},
            new int[] {nextActive, nextInnings},
            updatedInnings,
            now);
    if (shooterWon) {
      return recordRackWin(updated, shooter, input.breakAndRun(), input.specialTag(), now);
    }
    if (input.opponentWonRack()) {
      return recordRackWin(updated, opponent(shooter), false, input.specialTag(), now);
    }
    return updated;
  }

  private static MatchRecord buildTurnRecord(
      MatchRecord match,
      PlayerSlot[] slots,
      int[] turnState,
      List<TpaInningEntry> innings,
      Instant now) {
    return new MatchRecord(
        match.id(),
        match.discipline(),
        null,
        0,
        match.tableSize(),
        slots[0],
        slots[1],
        turnState[0],
        match.breakerPlayer(),
        match.lagWinnerPlayer(),
        match.lagPending(),
        match.currentRackNumber(),
        turnState[1],
        null,
        match.rackHistory(),
        match.stepUpMilestones(),
        true,
        match.shotClockEnabled(),
        innings,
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
   * Convenience overload for standard shooter-win or non-winning combined APA 8-Ball TPA turns.
   *
   * @param match active match with {@code tpaEnabled == true}
   * @param turn turn parameters ({@code pushOut} ignored in APA mode)
   * @param breakAndRun optional B&amp;R modifier on won rack
   * @param specialTag optional outcome tag ({@code 8OB}, etc.)
   * @param now action timestamp
   * @return updated match
   */
  public static MatchRecord recordCombinedTurn(
      MatchRecord match, TpaTurnRequest turn, boolean breakAndRun, String specialTag, Instant now) {
    return recordCombinedTurn(
        match, new CombinedEightBallTurn(turn, breakAndRun, false, specialTag), now);
  }

  private static TpaTurnRequest withoutRackWon(TpaTurnRequest t) {
    TpaEndCategory end =
        t.endCategory() == TpaEndCategory.WON_RACK ? TpaEndCategory.MISS : t.endCategory();
    return new TpaTurnRequest(
        t.player(),
        t.breakBallsMade(),
        t.runBallsCredited(),
        false,
        end,
        t.foulCategory(),
        t.soloSafetySuccessful(),
        t.easierThanSpotShot(),
        t.preplannedSafety(),
        false,
        t.miscue(),
        t.kickInFirstBall(),
        t.kickInMidRun());
  }

  private static PlayerSlot updatedRackSlot(
      PlayerSlot slot, boolean isWin, boolean breakAndRun, String tag) {
    if (!isWin) {
      return slot.advanceRackWin(slot.score(), 0, 0, true);
    }
    boolean is8ob = "8OB".equalsIgnoreCase(tag);
    int addBnr = (!is8ob && (breakAndRun || "B&R".equalsIgnoreCase(tag))) ? 1 : 0;
    int add8ob = is8ob ? 1 : 0;
    return slot.advanceRackWin(slot.score() + 1, addBnr, add8ob, true);
  }

  private static List<RackRecord> appendRackHistory(
      MatchRecord match, int[] scores, int winner, String tag, Instant now) {
    List<RackRecord> history = new ArrayList<>(match.rackHistory());
    history.add(
        new RackRecord(match.currentRackNumber(), winner, 0, 0, 0, scores[0], scores[1], tag, now));
    return history;
  }

  private static PlayerSlot applySafetyIfNeeded(
      PlayerSlot slot, boolean isShooter, TpaTurnRequest turn) {
    boolean safety = isShooter && turn.endCategory() == TpaEndCategory.SAFETY;
    return safety ? slot.incrementDefenses() : slot;
  }

  private static int computeNextInnings(MatchRecord match, int shooter, boolean rackEnded) {
    return (!rackEnded && shooter == match.bottomInningPlayer())
        ? match.inningCount() + 1
        : match.inningCount();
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
