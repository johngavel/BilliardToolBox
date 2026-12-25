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
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaFoulCategory;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaPlayerSummary;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Regression tests for Scoring, TPA, Analytics, and Summary/Export fixes (BUG-042..BUG-049). */
class CodeReviewRegressionTest {

  private static final Instant T0 = Instant.parse("2026-12-25T15:00:00Z");
  private static final Clock FIXED = Clock.fixed(T0, ZoneOffset.UTC);
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);

  @TempDir Path tempDir;

  @Test
  void midRackNineBallCombinedTpa_recordsWinningTurnAndPreservesStepUpState() throws IOException {
    MatchScoringService svc =
        new MatchScoringService(new LocalRepository(tempDir.resolve("mid-tpa")), FIXED);
    svc.startApaMatch(setupNineBall(true, 1, 2));
    for (int b = 1; b <= 8; b++) {
      svc.setNineBallStatus(b, BallStatus.PLAYER_ONE, "");
    }
    svc.completeNineBallRackWithTpa(
        new MatchScoringService.NineBallRackWinTpa(BallStatus.PLAYER_ONE, "B&R", 2, false, false));
    svc.recordCombinedTpaTurn(TpaTurnRequest.basic(1, 0, 0, false, TpaEndCategory.MISS), false, "");
    svc.recordCombinedTpaTurn(
        TpaTurnRequest.basic(2, 0, 0, false, TpaEndCategory.SAFETY), false, "");
    for (int b = 1; b <= 3; b++) {
      svc.setNineBallStatus(b, BallStatus.PLAYER_ONE, "");
    }
    assertTrue(svc.willCompleteMatchOnNineBallTap(4, BallStatus.PLAYER_ONE));
    MatchRecord won =
        svc.completeNineBallMidRackWithTpa(
            4,
            new MatchScoringService.NineBallRackWinTpa(BallStatus.PLAYER_ONE, "", 0, false, false));
    assertTrue(won.completed());
    List<TpaPlayerSummary> sums = TpaCalculatorEngine.evaluate(won.tpaInnings(), "P1", "P2");
    assertEquals(13, sums.get(0).ballsPocketed());
    assertEquals(1, sums.get(1).errorCounts().safetyErrors());
    assertTrue(StatsExporter.exportMatchesCsv(List.of(won)).contains("R2(Final:P1+4,P2+0,D0)"));

    svc.undoLastAction();
    svc.setNineBallStatus(4, BallStatus.PLAYER_ONE, "");
    MatchRecord stepped = svc.promoteNineBallWinnerAndContinue(1);
    assertFalse(stepped.completed());
    assertEquals(4, svc.previewCurrentNineBallTurnBalls(1));
    assertFalse(svc.isBreakTurnOfCurrentRack());
  }

  @Test
  void nineBallTpaValidation_rejectsInvalidNineStatus_andSeparatesPlayerPreview()
      throws IOException {
    assertThrows(
        IllegalArgumentException.class,
        () -> new MatchScoringService.NineBallRackWinTpa(BallStatus.DEAD, "", 0, false, false));
    MatchScoringService svc =
        new MatchScoringService(new LocalRepository(tempDir.resolve("opp")), FIXED);
    svc.startApaMatch(setupNineBall(true, 4, 4));
    svc.setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
    svc.setNineBallStatus(2, BallStatus.PLAYER_ONE, "");
    assertEquals(2, svc.previewCurrentNineBallTurnBalls(1));
    assertEquals(0, svc.previewCurrentNineBallTurnBalls(2));

    MatchRecord afterOppWin =
        svc.completeNineBallRackWithTpa(
            new MatchScoringService.NineBallRackWinTpa(BallStatus.PLAYER_TWO, "", 1, false, false));
    TpaInningEntry entry = afterOppWin.tpaInnings().get(0);
    assertEquals(2, entry.player());
    assertEquals(0, entry.breakBallsMade());
    assertEquals(1, entry.runBallsCredited());
  }

  @Test
  void apaNineBallSl2Thresholds_andMatchScoringGuards_enforceSpecification() throws IOException {
    assertArrayEquals(new int[] {15, 5}, ApaRaceCharts.nineBallMatchPoints(2, 11));
    assertArrayEquals(new int[] {15, 5}, ApaRaceCharts.nineBallMatchPoints(2, 12));
    assertArrayEquals(new int[] {14, 6}, ApaRaceCharts.nineBallMatchPoints(2, 13));
    assertArrayEquals(new int[] {14, 6}, ApaRaceCharts.nineBallMatchPoints(2, 14));
    assertArrayEquals(new int[] {13, 7}, ApaRaceCharts.nineBallMatchPoints(2, 15));
    assertArrayEquals(new int[] {13, 7}, ApaRaceCharts.nineBallMatchPoints(2, 16));
    assertArrayEquals(new int[] {12, 8}, ApaRaceCharts.nineBallMatchPoints(2, 17));
    assertArrayEquals(new int[] {12, 8}, ApaRaceCharts.nineBallMatchPoints(2, 18));

    MatchScoringService svc =
        new MatchScoringService(new LocalRepository(tempDir.resolve("guards")), FIXED);
    assertThrows(
        IllegalArgumentException.class,
        () -> svc.startApaMatch(setupDiscipline(Discipline.PLAY_THE_GHOST)));
    svc.startGhostMatch(
        new GhostMatchEngine.GhostSetupRequest(9, 3, TableSize.SEVEN_FOOT, null, "Al", TODAY, ""));
    assertThrows(IllegalStateException.class, () -> svc.adjustInnings(1));
    assertThrows(IllegalStateException.class, svc::advanceTurn);
    assertThrows(IllegalStateException.class, () -> svc.recordDefense(1));
    assertThrows(IllegalStateException.class, () -> svc.useTimeout(1));

    svc.startApaMatch(setupNineBall(false, 2, 2));
    assertThrows(IllegalStateException.class, () -> svc.promoteNineBallWinnerAndContinue(1));
    MatchRecord early = svc.archiveActiveMatch(false, TODAY, "Unfinished");
    assertTrue(early.endedEarly());
    assertFalse(early.completed());
  }

  @Test
  void tpaEngineNonBreakScratchAndScopedModifiers_computeAccurateErrorsAndDualKickIn() {
    List<TpaInningEntry> frames =
        List.of(
            frame(new int[] {1, 1, 0}, TpaEndCategory.NONE, TpaFoulCategory.NONE, false),
            frame(new int[] {1, 2, 0}, TpaEndCategory.NONE, TpaFoulCategory.POCKET_FOUL, false),
            frame(new int[] {2, 1, 2}, TpaEndCategory.MISS, TpaFoulCategory.NONE, true));
    List<TpaPlayerSummary> sums = TpaCalculatorEngine.evaluate(frames, "P1", "P2");
    assertEquals(0, sums.get(0).errorCounts().breakErrors());
    assertEquals(1, sums.get(0).errorCounts().positionErrors());
    assertEquals(0, sums.get(1).errorCounts().breakErrors());
    assertEquals(1, sums.get(1).errorCounts().positionErrors());
    assertTrue(frames.get(2).formatNotation().contains("(KI) KI"));
  }

  @Test
  void tpaTargetArchiveValidation_andSummaryFiveErrorsAndZeroBallRacks() throws IOException {
    TpaSessionService tpa =
        new TpaSessionService(new LocalRepository(tempDir.resolve("tpa-tgt")), FIXED);
    assertThrows(
        IllegalArgumentException.class,
        () ->
            tpa.startSession(
                new TpaSessionService.TpaSetupRequest(
                    false, "9B", null, null, null, "A", "Bad\nName", 1, 5, TODAY, "")));
    tpa.startSession(
        new TpaSessionService.TpaSetupRequest(
            false, "9B", null, null, null, "A", "B", 1, 5, TODAY, ""));
    tpa.recordTurn(TpaTurnRequest.basic(1, 0, 0, true, TpaEndCategory.WON_RACK));
    TpaMatchRecord archived = tpa.saveAndArchive(false, TODAY, "");
    assertTrue(archived.endedEarly());
    assertFalse(archived.completed());
    String summary = MatchSummaryFormatter.formatTpaSummary(archived);
    assertTrue(summary.contains("Saved Early") && summary.contains("Race to 5"));
    assertTrue(summary.contains("[M:0 B:0 K:0 S:0 P:0]"));
    assertTrue(summary.contains("R1(0-0)"));
  }

  @Test
  void analyticsIgnoresGhostName_andTieBreaksDualMatchQueries() throws IOException {
    LocalRepository repo = new LocalRepository(tempDir.resolve("an-tie"));
    PlayerProfile john = new PlayerProfileService(repo, FIXED).createProfile("John", 4, 4, true);
    MatchScoringService ms = new MatchScoringService(repo, FIXED);
    ms.startGhostMatch(
        new GhostMatchEngine.GhostSetupRequest(
            9, 2, TableSize.SEVEN_FOOT, null, "Alice", TODAY, ""));
    ms.recordRackOutcome(1, false, "Run-Out");
    ms.archiveActiveMatch(true, TODAY, "");

    ms.startApaMatch(
        new MatchSetupRequest(
            Discipline.APA_EIGHT_BALL,
            null,
            TableSize.SEVEN_FOOT,
            null,
            john.id(),
            "John Smith",
            "John",
            2,
            2,
            null,
            null,
            1,
            false,
            TODAY,
            ""));
    ms.recordRackOutcome(2, false, "8OB");
    ms.recordRackOutcome(2, false, "");
    MatchRecord archived = ms.archiveActiveMatch(false, TODAY, "");
    assertTrue(MatchSummaryFormatter.formatMatchSummary(archived).contains("8OB: 0-1"));

    PracticeAnalyticsService an = new PracticeAnalyticsService(repo, FIXED);
    assertEquals(0, an.computeDashboard("ghost", null, null, null).ghostMatches());
    assertEquals(
        100.0, an.computeDashboard("John", null, null, null).eightBall().winPercent(), 0.01);
  }

  private static TpaInningEntry frame(
      int[] innPlayerRun, TpaEndCategory end, TpaFoulCategory foul, boolean preSafeAndDualKi) {
    return new TpaInningEntry(
        innPlayerRun[0],
        innPlayerRun[1],
        1,
        0,
        innPlayerRun[2],
        false,
        end,
        foul,
        null,
        false,
        preSafeAndDualKi,
        false,
        false,
        preSafeAndDualKi,
        preSafeAndDualKi);
  }

  private static MatchSetupRequest setupNineBall(boolean tpa, int sl1, int sl2) {
    return new MatchSetupRequest(
        Discipline.APA_NINE_BALL,
        null,
        TableSize.SEVEN_FOOT,
        null,
        null,
        "P1",
        "P2",
        sl1,
        sl2,
        null,
        null,
        1,
        tpa,
        TODAY,
        "");
  }

  private static MatchSetupRequest setupDiscipline(Discipline disc) {
    return new MatchSetupRequest(
        disc,
        null,
        TableSize.SEVEN_FOOT,
        null,
        null,
        "P1",
        "P2",
        4,
        4,
        null,
        null,
        1,
        false,
        TODAY,
        "");
  }
}
