/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.billiardtoolbox.core.model.AnalyticsDisciplineFilter;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.RackRecord;
import com.gavel.billiardtoolbox.core.model.RuleEntry;
import com.gavel.billiardtoolbox.core.model.RuleTopic;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import com.gavel.billiardtoolbox.core.storage.SeedData;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests verifying official 2026 APA rule alignment: 8-Ball &amp; 9-Ball stalemate scoring,
 * 20s/45s APA shot clock defaults, and updated offline APA rulebook accuracy.
 */
class ApaOfficialRulesAndStalemateTest {

  private static final Clock FIXED =
      Clock.fixed(Instant.parse("2026-12-25T16:00:00Z"), ZoneOffset.UTC);
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);

  @TempDir Path tempDir;

  @Test
  void eightBallStalemate_excludesRackInningsAndDefenses_keepsBreaker_andUndoesCleanly()
      throws IOException {
    LocalRepository repo = new LocalRepository(tempDir.resolve("8b-stale"));
    MatchScoringService svc = new MatchScoringService(repo, FIXED);
    seedEightBallBeforeRackTwoStalemate(svc);

    MatchRecord stalemated = svc.recordStalemateRack();
    assertEightBallStalemateState(stalemated);

    MatchRecord undone = svc.undoLastAction();
    assertEquals(5, undone.inningCount());
    assertEquals(3, undone.playerOneDefenses());
    assertEquals(2, undone.playerTwoDefenses());
    assertEquals(1, undone.timeoutsUsedThisRackP1());
    assertEquals(2, undone.currentRackNumber());

    svc.recordStalemateRack();
    svc.recordRackOutcome(1, false, "");
    svc.recordRackOutcome(1, false, "");
    svc.archiveActiveMatch(false, TODAY, "");
    PracticeAnalyticsService.EqualizerDashboard dash =
        new PracticeAnalyticsService(repo, FIXED)
            .computeDashboard("", AnalyticsDisciplineFilter.APA_EIGHT_BALL, null, null, null);
    assertEquals(2.0 / 3.0, dash.eightBall().avgInningsPerRack(), 0.01);
  }

  @Test
  void nineBallStalemate_preservesPointsInningsDefenses_marksRemainingDead_andGuardsModes()
      throws IOException {
    LocalRepository repo = new LocalRepository(tempDir.resolve("9b-stale"));
    MatchScoringService svc = new MatchScoringService(repo, FIXED);
    svc.startApaMatch(setup(Discipline.APA_NINE_BALL, 0, false));
    assertThrows(IllegalStateException.class, svc::recordStalemateRack);
    svc.resolveLagWinner(2);
    seedNineBallBeforeStalemate(svc);

    MatchRecord stalemated = svc.recordStalemateRack();
    assertNineBallStalemateState(stalemated);

    MatchRecord restored = svc.undoLastAction();
    assertEquals(1, restored.currentRackNumber());
    assertEquals(BallStatus.DEAD, restored.nineBallRackState().statusOf(4));

    MatchScoringService ghostSvc =
        new MatchScoringService(new LocalRepository(tempDir.resolve("ghost")), FIXED);
    ghostSvc.startGhostMatch(
        new GhostMatchEngine.GhostSetupRequest(9, 5, TableSize.SEVEN_FOOT, null, "Al", TODAY, ""));
    assertThrows(IllegalStateException.class, ghostSvc::recordStalemateRack);
  }

  @Test
  void apaDefaultShotClock_combinedEightBallStalemateTpa_and2026RulebookMatchManual()
      throws IOException {
    ShotClockConfig defaults = ShotClockConfig.defaults();
    assertEquals(20, defaults.defaultShotSeconds());
    assertEquals(25, defaults.extensionSeconds());
    assertEquals(60, defaults.timeoutSeconds());
    ShotClockStateMachine sm = new ShotClockStateMachine(FIXED, defaults);
    assertEquals(20, sm.snapshot().remainingSeconds());
    assertTrue(sm.grantExtension());
    assertEquals(45, sm.snapshot().remainingSeconds());

    assertCombinedEightBallStalemateIsolatesTpaRacks();
    assertOfficial2026RulebookEntries();
  }

  @Test
  void shotClockEnabled_defaultsFalseAndPersistsAcrossMutations() throws IOException {
    LocalRepository repo = new LocalRepository(tempDir.resolve("clock-flag"));
    MatchScoringService svc = new MatchScoringService(repo, FIXED);
    assertFalse(svc.startApaMatch(setup(Discipline.APA_EIGHT_BALL, 1, false)).shotClockEnabled());

    MatchSetupRequest enabledReq =
        new MatchSetupRequest(
            Discipline.APA_NINE_BALL,
            null,
            TableSize.SEVEN_FOOT,
            null,
            null,
            "Alice",
            "Bob",
            4,
            4,
            null,
            null,
            0,
            true,
            true,
            TODAY,
            "");
    assertTrue(svc.startApaMatch(enabledReq).shotClockEnabled());
    assertTrue(svc.resolveLagWinner(1).shotClockEnabled());
    assertTrue(svc.setNineBallStatus(1, BallStatus.PLAYER_ONE, "").shotClockEnabled());
    assertTrue(svc.recordStalemateRack().shotClockEnabled());

    MatchScoringService reloaded = new MatchScoringService(repo, FIXED);
    assertTrue(reloaded.getActiveMatch().shotClockEnabled());

    MatchRecord ghost =
        svc.startGhostMatch(
            new GhostMatchEngine.GhostSetupRequest(
                9, 5, TableSize.NINE_FOOT, null, "Alice", true, TODAY, ""));
    assertTrue(ghost.shotClockEnabled());
    assertTrue(svc.recordRackOutcome(1, false, "Run-Out").shotClockEnabled());
  }

  private void seedEightBallBeforeRackTwoStalemate(MatchScoringService svc) throws IOException {
    svc.startApaMatch(setup(Discipline.APA_EIGHT_BALL, 1, false));
    svc.adjustInnings(2);
    svc.recordDefense(1);
    svc.recordDefense(2);
    svc.recordRackOutcome(1, false, "");
    svc.adjustInnings(3);
    svc.recordDefense(1);
    svc.recordDefense(1);
    svc.recordDefense(2);
    svc.useTimeout(1);
  }

  private static void assertEightBallStalemateState(MatchRecord m) {
    assertEquals(2, m.inningCount());
    assertEquals(1, m.playerOneDefenses());
    assertEquals(1, m.playerTwoDefenses());
    assertEquals(1, m.playerOneScore());
    assertEquals(0, m.playerTwoScore());
    assertEquals(1, m.breakerPlayer());
    assertEquals(1, m.activePlayer());
    assertEquals(0, m.timeoutsUsedThisRackP1());
    assertEquals(3, m.currentRackNumber());
    RackRecord rec = m.rackHistory().get(1);
    assertEquals(0, rec.winnerPlayer());
    assertEquals("Stalemate", rec.outcomeTag());
    assertTrue(MatchSummaryFormatter.formatMatchSummary(m).contains("R2: Stalemate (X)"));
    assertTrue(MatchSummaryFormatter.formatRackColumn(m).contains("R2:Stalemate(1-0)"));
  }

  private static void seedNineBallBeforeStalemate(MatchScoringService svc) throws IOException {
    svc.setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
    svc.setNineBallStatus(2, BallStatus.PLAYER_ONE, "");
    svc.setNineBallStatus(3, BallStatus.PLAYER_TWO, "");
    svc.setNineBallStatus(4, BallStatus.DEAD, "");
    svc.adjustInnings(2);
    svc.recordDefense(1);
    svc.recordDefense(2);
    svc.useTimeout(2);
  }

  private static void assertNineBallStalemateState(MatchRecord m) {
    assertEquals(2, m.playerOneScore());
    assertEquals(1, m.playerTwoScore());
    assertEquals(2, m.inningCount());
    assertEquals(1, m.playerOneDefenses());
    assertEquals(1, m.playerTwoDefenses());
    assertEquals(2, m.breakerPlayer());
    assertEquals(2, m.activePlayer());
    assertEquals(0, m.timeoutsUsedThisRackP2());
    assertEquals(2, m.currentRackNumber());
    assertEquals(0, m.nineBallRackState().playerOnePoints());
    RackRecord rec = m.rackHistory().get(0);
    assertEquals(0, rec.winnerPlayer());
    assertEquals(2, rec.p1RackPoints());
    assertEquals(1, rec.p2RackPoints());
    assertEquals(7, rec.deadPoints());
    assertTrue(MatchSummaryFormatter.formatMatchSummary(m).contains("R1: Stalemate (2-1, Dead 7)"));
    assertTrue(MatchSummaryFormatter.formatRackColumn(m).contains("R1:Stalemate(2-1)"));
  }

  private void assertCombinedEightBallStalemateIsolatesTpaRacks() throws IOException {
    MatchScoringService tpaSvc =
        new MatchScoringService(new LocalRepository(tempDir.resolve("8b-tpa")), FIXED);
    tpaSvc.startApaMatch(setup(Discipline.APA_EIGHT_BALL, 1, true));
    tpaSvc.recordCombinedTpaTurn(
        TpaTurnRequest.basic(1, 0, 0, false, TpaEndCategory.SAFETY), false, "");
    MatchRecord postStale = tpaSvc.recordStalemateRack();
    assertEquals(0, postStale.playerOneDefenses());
    assertEquals(2, postStale.currentRackNumber());
    tpaSvc.recordCombinedTpaTurn(
        TpaTurnRequest.basic(1, 1, 2, false, TpaEndCategory.MISS), false, "");
    assertEquals(
        0,
        TpaCalculatorEngine.evaluate(tpaSvc.getActiveMatch().tpaInnings(), "Alice", "Bob")
            .get(0)
            .errorCounts()
            .safetyErrors());
  }

  private static void assertOfficial2026RulebookEntries() {
    RulesCatalog rules = new RulesCatalog();
    RuleEntry openRule = findRule(rules, "rule:8b-open");
    assertTrue(openRule.summary().contains("take what you make"));
    assertFalse(openRule.summary().contains("stays open after the break even if"));
    assertTrue(findRule(rules, "rule:8b-rack").summary().contains("any order"));
    assertTrue(findRule(rules, "rule:8b-losses").summary().contains("even if 8 is NOT pocketed"));
    assertTrue(findRule(rules, "rule:8b-losses").summary().contains("chalk is not recommended"));
    assertFalse(rules.search(RuleTopic.APA_EIGHT_BALL, "stalemate").isEmpty());
    assertFalse(rules.search(RuleTopic.APA_NINE_BALL, "stalemate").isEmpty());
    assertFalse(rules.search(RuleTopic.FOULS_AND_BIH, "cue-ball fouls only").isEmpty());
    assertFalse(rules.search(RuleTopic.FOULS_AND_BIH, "push shots").isEmpty());
    assertFalse(rules.search(RuleTopic.FOULS_AND_BIH, "break cues").isEmpty());
    assertFalse(rules.search(RuleTopic.SCORING_AND_TIMEOUTS, "20s").isEmpty());
    assertFalse(rules.search(RuleTopic.SCORING_AND_TIMEOUTS, "SL 3").isEmpty());
  }

  private static MatchSetupRequest setup(Discipline disc, int lagWinner, boolean tpa) {
    return new MatchSetupRequest(
        disc,
        null,
        TableSize.SEVEN_FOOT,
        null,
        null,
        "Alice",
        "Bob",
        4,
        4,
        null,
        null,
        lagWinner,
        tpa,
        TODAY,
        "");
  }

  private static RuleEntry findRule(RulesCatalog rules, String key) {
    String id = SeedData.stableId(key);
    return rules.search(null, "").stream().filter(r -> r.id().equals(id)).findFirst().orElseThrow();
  }
}
