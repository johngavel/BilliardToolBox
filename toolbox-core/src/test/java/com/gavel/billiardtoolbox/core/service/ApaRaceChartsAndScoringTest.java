/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.billiardtoolbox.core.model.ApaRaceCharts;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.GhostMatchState;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.NineBallRackState;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ApaRaceChartsAndScoringTest {

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"), ZoneOffset.UTC);
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

  @TempDir Path tempDir;

  @Test
  void apaCharts_officialEightBallAndNineBallTables_matchSpecification() {
    assertArrayEquals(new int[] {5, 3}, ApaRaceCharts.eightBallRace(6, 4));
    assertArrayEquals(new int[] {2, 7}, ApaRaceCharts.eightBallRace(2, 7));
    assertArrayEquals(new int[] {4, 5}, ApaRaceCharts.eightBallRace(6, 7));
    assertEquals(14, ApaRaceCharts.nineBallTargetPoints(1));
    assertEquals(38, ApaRaceCharts.nineBallTargetPoints(5));
    assertEquals(75, ApaRaceCharts.nineBallTargetPoints(9));
    assertArrayEquals(new int[] {20, 0}, ApaRaceCharts.nineBallMatchPoints(4, 5));
    assertArrayEquals(new int[] {12, 8}, ApaRaceCharts.nineBallMatchPoints(4, 30));
    assertArrayEquals(new int[] {13, 7}, ApaRaceCharts.nineBallMatchPoints(3, 21));
    assertArrayEquals(new int[] {12, 8}, ApaRaceCharts.nineBallMatchPoints(3, 23));
    assertEquals(2, ApaRaceCharts.timeoutsForSkillLevel(3));
    assertEquals(1, ApaRaceCharts.timeoutsForSkillLevel(4));
  }

  @Test
  void nineBallRack_nineBallAlwaysSpotsOnFoul_andStepUpRecordsMilestone() throws IOException {
    MatchScoringService service =
        new MatchScoringService(new LocalRepository(tempDir), FIXED_CLOCK);
    MatchRecord won = playNineBallTo14(service);
    assertTrue(won.completed());
    assertEquals(14, won.playerOneScore());

    NineBallRackState deadNine = NineBallRackState.freshRack().withBallStatus(9, BallStatus.DEAD);
    assertEquals(BallStatus.UNPOCKETED, deadNine.statusOf(9));

    MatchRecord steppedUp = service.promoteNineBallWinnerAndContinue(1);
    assertFalse(steppedUp.completed());
    assertEquals(2, steppedUp.playerOneSkillLevel());
    assertEquals(19, steppedUp.playerOneTarget());
    assertEquals(1, steppedUp.stepUpMilestones().size());
    assertEquals(1, steppedUp.stepUpMilestones().get(0).winnerPlayer());
  }

  @Test
  void eightBall_winnerBreaksInningsAndUndo_behavePerApaRules() throws IOException {
    MatchScoringService service =
        new MatchScoringService(new LocalRepository(tempDir), FIXED_CLOCK);
    MatchRecord eightBall =
        service.startApaMatch(
            new MatchSetupRequest(
                Discipline.APA_EIGHT_BALL,
                null,
                TableSize.EIGHT_FOOT,
                null,
                null,
                "Alice",
                "Bob",
                3,
                4,
                null,
                null,
                1,
                false,
                TODAY,
                ""));
    assertEquals(2, eightBall.playerOneTarget());
    assertEquals(3, eightBall.playerTwoTarget());

    service.advanceTurn();
    assertEquals(0, service.getActiveMatch().inningCount());
    service.advanceTurn();
    assertEquals(1, service.getActiveMatch().inningCount());
    service.recordRackOutcome(2, false, "");
    assertEquals(2, service.getActiveMatch().breakerPlayer());
    service.undoLastAction();
    assertEquals(0, service.getActiveMatch().playerTwoScore());
  }

  @Test
  void ghostMatch_breakScratchAndSnapWin_trackRunOutPercent() throws IOException {
    MatchScoringService service =
        new MatchScoringService(new LocalRepository(tempDir), FIXED_CLOCK);
    service.startGhostMatch(
        new GhostMatchEngine.GhostSetupRequest(
            9, 3, TableSize.NINE_FOOT, null, "Alice", TODAY, ""));
    service.recordRackOutcome(1, true, "B&R");
    service.recordRackOutcome(2, false, "Break Scratch");
    MatchRecord ghost = service.recordRackOutcome(1, false, "Snap");
    GhostMatchState summary = GhostMatchEngine.summarize(ghost);
    assertEquals(2, summary.playerRacksWon());
    assertEquals(1, summary.ghostRacksWon());
    assertEquals(1, summary.breakAndRuns());
    assertEquals(1, summary.breakScratches());
    assertTrue(summary.runOutPercent() > 66.0);
  }

  @Test
  void eightBallSpecialTags_recordSnapAndFoulWinOutcomes() throws IOException {
    MatchScoringService service =
        new MatchScoringService(new LocalRepository(tempDir), FIXED_CLOCK);
    service.startApaMatch(setup(Discipline.APA_EIGHT_BALL, 2, 2));
    MatchRecord eightOb = service.recordRackOutcome(1, false, "8OB");
    assertEquals(1, eightOb.playerOneSnapWins());
    MatchRecord scratch8 = service.recordRackOutcome(2, false, "Scratch on 8");
    assertEquals("Scratch on 8", scratch8.rackHistory().get(1).outcomeTag());
  }

  @Test
  void nineBallSl9Cap_tracksSnapDeadPointsAndRejectsFurtherStepUp() throws IOException {
    MatchScoringService nineSvc =
        new MatchScoringService(new LocalRepository(tempDir.resolve("nb")), FIXED_CLOCK);
    nineSvc.startApaMatch(setup(Discipline.APA_NINE_BALL, 9, 2));
    MatchRecord snap = nineSvc.setNineBallStatus(9, BallStatus.PLAYER_ONE, "9OS");
    assertEquals(1, snap.playerOneSnapWins());
    assertEquals(8, snap.rackHistory().get(0).deadPoints());
    assertThrows(IllegalStateException.class, () -> nineSvc.promoteNineBallWinnerAndContinue(1));
  }

  @Test
  void lagPending_resolvesOpeningBreakerAndFirstTurn_andSupportsUndo() throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    Clock fixed = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"), ZoneOffset.UTC);
    MatchScoringService service = new MatchScoringService(repo, fixed);

    MatchRecord started =
        service.startApaMatch(
            new MatchSetupRequest(
                Discipline.APA_EIGHT_BALL,
                null,
                TableSize.EIGHT_FOOT,
                null,
                null,
                "Alice",
                "Bob",
                4,
                4,
                null,
                null,
                0,
                false,
                TODAY,
                ""));
    assertTrue(started.lagPending());
    assertEquals(0, started.lagWinnerPlayer());
    assertThrows(IllegalStateException.class, () -> service.recordRackOutcome(1, false, ""));

    MatchRecord afterLag = service.resolveLagWinner(2);
    assertFalse(afterLag.lagPending());
    assertEquals(2, afterLag.lagWinnerPlayer());
    assertEquals(2, afterLag.breakerPlayer());
    assertEquals(2, afterLag.activePlayer());
    assertTrue(MatchSummaryFormatter.formatMatchSummary(afterLag).contains("Lag Winner: Bob"));

    MatchRecord reverted = service.undoLastAction();
    assertTrue(reverted.lagPending());
    assertEquals(0, reverted.lagWinnerPlayer());
  }

  @Test
  void combinedNineBallRackWin_persistsTurnStartAcrossReload_andRecordsBreakRunSplit()
      throws IOException {
    LocalRepository repo = new LocalRepository(tempDir.resolve("nb-tpa"));
    MatchScoringService svc = new MatchScoringService(repo, FIXED_CLOCK);
    svc.startApaMatch(setupTpa(Discipline.APA_NINE_BALL, 4, 4, 1));
    svc.setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
    svc.setNineBallStatus(2, BallStatus.PLAYER_ONE, "");
    svc.setNineBallStatus(3, BallStatus.PLAYER_ONE, "");

    MatchScoringService reloaded = new MatchScoringService(repo, FIXED_CLOCK);
    assertEquals(3, reloaded.previewCurrentNineBallTurnBalls());
    assertTrue(reloaded.isBreakTurnOfCurrentRack());
    reloaded.undoLastAction();
    assertEquals(2, reloaded.previewCurrentNineBallTurnBalls());

    MatchRecord afterWin =
        reloaded.completeNineBallRackWithTpa(
            new MatchScoringService.NineBallRackWinTpa(
                BallStatus.PLAYER_ONE, "B&R", 1, false, false));
    assertEquals(2, afterWin.currentRackNumber());
    assertEquals(1, afterWin.tpaInnings().size());
    assertEquals(1, afterWin.tpaInnings().get(0).rackNumber());
    assertEquals(1, afterWin.tpaInnings().get(0).breakBallsMade());
    assertEquals(2, afterWin.tpaInnings().get(0).runBallsCredited());
    assertTrue(afterWin.tpaInnings().get(0).rackWon());
  }

  @Test
  void lagWinnerP2_incrementsInningOnP1Turn_andEightBallLossCreditsOpponent() throws IOException {
    MatchScoringService svc =
        new MatchScoringService(new LocalRepository(tempDir.resolve("lag2")), FIXED_CLOCK);
    svc.startApaMatch(setupTpa(Discipline.APA_EIGHT_BALL, 2, 2, 2));
    svc.advanceTurn();
    assertEquals(0, svc.getActiveMatch().inningCount());
    svc.advanceTurn();
    assertEquals(1, svc.getActiveMatch().inningCount());

    MatchRecord afterEarly8 =
        svc.recordCombinedTpaTurn(
            new ApaEightBallEngine.CombinedEightBallTurn(
                TpaTurnRequest.basic(2, 0, 2, false, TpaEndCategory.MISS), false, true, "Early 8"));
    assertEquals(1, afterEarly8.playerOneScore());
    assertEquals(0, afterEarly8.playerTwoScore());
    assertFalse(afterEarly8.tpaInnings().get(0).rackWon());

    svc.recordRackOutcome(1, false, "");
    assertTrue(svc.getActiveMatch().completed());
    assertThrows(IllegalStateException.class, () -> svc.recordRackOutcome(1, false, ""));
    assertThrows(IllegalStateException.class, svc::advanceTurn);
  }

  @Test
  void nineBallStepUpAfterNineBallWin_advancesRack_andMidRackIncludesFinalInSummary()
      throws IOException {
    MatchScoringService svc =
        new MatchScoringService(new LocalRepository(tempDir.resolve("step")), FIXED_CLOCK);
    playNineBallTo14(svc);
    MatchRecord stepped = svc.promoteNineBallWinnerAndContinue(1);
    assertEquals(3, stepped.currentRackNumber());

    MatchScoringService midSvc =
        new MatchScoringService(new LocalRepository(tempDir.resolve("mid")), FIXED_CLOCK);
    midSvc.startApaMatch(setup(Discipline.APA_NINE_BALL, 1, 2));
    for (int b = 1; b <= 9; b++) {
      midSvc.setNineBallStatus(b, BallStatus.PLAYER_ONE, "");
    }
    for (int b = 1; b <= 4; b++) {
      midSvc.setNineBallStatus(b, BallStatus.PLAYER_ONE, "");
    }
    assertTrue(midSvc.getActiveMatch().completed());
    String summary = MatchSummaryFormatter.formatMatchSummary(midSvc.getActiveMatch());
    assertTrue(summary.contains("R2 (Final): P1 +4"));
  }

  @Test
  void ghostValidationAndSummary_separatesBreakScratchesFromDefenses_andRejectsDuplicateProfile()
      throws IOException {
    MatchScoringService svc =
        new MatchScoringService(new LocalRepository(tempDir.resolve("gh")), FIXED_CLOCK);
    assertThrows(
        IllegalArgumentException.class,
        () ->
            svc.startGhostMatch(
                new GhostMatchEngine.GhostSetupRequest(
                    7, 3, TableSize.NINE_FOOT, null, "Al", TODAY, "")));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new MatchSetupRequest(
                Discipline.APA_EIGHT_BALL,
                null,
                TableSize.SEVEN_FOOT,
                "same-id",
                "same-id",
                "A",
                "B",
                4,
                4,
                null,
                null,
                1,
                false,
                TODAY,
                ""));
    svc.startGhostMatch(
        new GhostMatchEngine.GhostSetupRequest(9, 3, TableSize.NINE_FOOT, null, "Al", TODAY, ""));
    svc.recordRackOutcome(1, false, "Snap");
    MatchRecord rec = svc.recordRackOutcome(2, false, "Break Scratch");
    assertEquals(1, rec.ghostBreakScratches());
    assertEquals(0, rec.playerTwoDefenses());
    assertEquals(1, GhostMatchEngine.summarize(rec).snapWins());
    String recap = MatchSummaryFormatter.formatMatchSummary(rec);
    assertTrue(recap.contains("Break Scratches: 1"));
    assertFalse(recap.contains("Defenses:"));
  }

  private static MatchSetupRequest setupTpa(Discipline disc, int sl1, int sl2, int lagWinner) {
    return new MatchSetupRequest(
        disc,
        null,
        TableSize.SEVEN_FOOT,
        null,
        null,
        "Max",
        "Opp",
        sl1,
        sl2,
        null,
        null,
        lagWinner,
        true,
        TODAY,
        "");
  }

  private static MatchSetupRequest setup(Discipline disc, int sl1, int sl2) {
    return new MatchSetupRequest(
        disc,
        null,
        TableSize.SEVEN_FOOT,
        null,
        null,
        "Max",
        "Opp",
        sl1,
        sl2,
        null,
        null,
        1,
        false,
        TODAY,
        "");
  }

  private static MatchRecord playNineBallTo14(MatchScoringService service) throws IOException {
    service.startApaMatch(
        new MatchSetupRequest(
            Discipline.APA_NINE_BALL,
            null,
            TableSize.SEVEN_FOOT,
            null,
            null,
            "Alice",
            "Bob",
            1,
            2,
            null,
            null,
            1,
            true,
            TODAY,
            ""));
    for (int b = 1; b <= 6; b++) {
      service.setNineBallStatus(b, BallStatus.PLAYER_ONE, "");
    }
    assertEquals(6, service.previewCurrentNineBallTurnBalls());
    service.recordCombinedTpaTurn(
        TpaTurnRequest.basic(1, 1, 5, false, TpaEndCategory.SAFETY), false, "");
    assertEquals(1, service.getActiveMatch().playerOneDefenses());
    service.setNineBallStatus(7, BallStatus.PLAYER_ONE, "");
    service.setNineBallStatus(8, BallStatus.DEAD, "");
    service.setNineBallStatus(9, BallStatus.PLAYER_ONE, "B&R");
    service.setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
    service.setNineBallStatus(2, BallStatus.PLAYER_ONE, "");
    service.setNineBallStatus(3, BallStatus.PLAYER_ONE, "");
    return service.setNineBallStatus(9, BallStatus.PLAYER_ONE, "");
  }
}
