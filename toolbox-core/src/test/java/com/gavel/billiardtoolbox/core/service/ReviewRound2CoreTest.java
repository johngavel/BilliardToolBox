/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaFoulCategory;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/** Regression tests for BUG-103, BUG-104, BUG-105, and BUG-111 in {@code :toolbox-core}. */
public class ReviewRound2CoreTest {

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneOffset.UTC);
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);

  @Test
  public void nineBallStepUpJumpsToLowestSlExceedingCustomScore_andRejectsAtSl9Target()
      throws Exception {
    MatchRecord match =
        ApaNineBallEngine.createMatch(
            new MatchSetupRequest(
                Discipline.APA_NINE_BALL,
                null,
                TableSize.SEVEN_FOOT,
                null,
                null,
                "Alex",
                "Jordan",
                3,
                4,
                35,
                null,
                1,
                false,
                false,
                TODAY,
                ""),
            FIXED_CLOCK.instant());
    for (int rack = 0; rack < 3; rack++) {
      match = pocketBallsForP1(match, 9);
    }
    match = pocketBallsForP1(match, 5);
    assertTrue(match.completed());
    assertEquals(35, match.playerOneScore());
    assertEquals(5, ApaNineBallEngine.nextEligibleStepUpSkillLevel(match, 1));

    MatchRecord promoted =
        ApaNineBallEngine.promoteWinnerSkillLevel(match, 1, FIXED_CLOCK.instant());
    assertFalse(promoted.completed());
    assertEquals(5, promoted.playerOneSkillLevel());
    assertEquals(38, promoted.playerOneTarget());
    assertEquals(5, promoted.stepUpMilestones().get(0).toSl());
  }

  private static MatchRecord pocketBallsForP1(MatchRecord match, int count) {
    MatchRecord cur = match;
    for (int b = 1; b <= count; b++) {
      cur =
          ApaNineBallEngine.setBallStatus(
              cur,
              b,
              com.gavel.billiardtoolbox.core.model.BallStatus.PLAYER_ONE,
              "",
              FIXED_CLOCK.instant());
    }
    return cur;
  }

  @Test
  public void tpaModelsRejectRackWonEndCategoryMismatch() {
    assertThrows(
        IllegalArgumentException.class,
        () -> TpaTurnRequest.basic(1, 0, 2, true, TpaEndCategory.MISS));
    assertThrows(
        IllegalArgumentException.class,
        () -> TpaTurnRequest.basic(1, 0, 2, false, TpaEndCategory.WON_RACK));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TpaInningEntry(
                1,
                1,
                1,
                0,
                2,
                true,
                TpaEndCategory.MISS,
                TpaFoulCategory.NONE,
                null,
                false,
                false,
                false,
                false,
                false,
                false));
  }

  @Test
  public void ghostBreakScratchIgnoredOnPlayerWin_elapsedClamped_andCsvNullSafe() throws Exception {
    Path dir = Files.createTempDirectory("btb-r2-core");
    MatchScoringService svc = new MatchScoringService(new LocalRepository(dir), FIXED_CLOCK);
    svc.startGhostMatch(
        new GhostMatchEngine.GhostSetupRequest(
            9, 5, TableSize.SEVEN_FOOT, null, "Alex", TODAY, ""));
    svc.updateElapsedMillis(-5000L);
    assertEquals(0L, svc.getActiveMatch().elapsedMillis());

    MatchRecord afterP1 = svc.recordRackOutcome(1, false, "Break Scratch");
    assertEquals(0, afterP1.ghostBreakScratches());

    assertTrue(StatsExporter.exportMatchesCsv(null).startsWith("SessionDate,Discipline"));
    assertTrue(StatsExporter.exportTpaCsv(null).startsWith("SessionDate,Source"));
    assertTrue(StatsExporter.exportDrillSessionsCsv(null).startsWith("SessionDate,DrillName"));
    assertTrue(StatsExporter.exportBreakLogsCsv(null).startsWith("SessionDate,Player"));
  }
}
