/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.model.ShotClockPersistedState;
import com.gavel.billiardtoolbox.core.model.StepUpMilestone;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.storage.JsonStore;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Regression tests for BUG-120, BUG-125, BUG-126, BUG-127, BUG-129, BUG-132, and BUG-133. */
public class ReviewRound3CoreTest {

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-12-30T12:00:00Z"), ZoneOffset.UTC);
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 30);

  @TempDir Path tempDir;

  @Test
  public void deleteWithBackupRemovesPrimaryAndBackup_andSingleCharWriteSucceeds()
      throws Exception {
    JsonStore store = new JsonStore();
    Path singleChar = tempDir.resolve("a");
    store.writeObject(singleChar, "first", String.class);
    store.writeObject(singleChar, "second", String.class);
    assertTrue(Files.exists(singleChar));
    assertTrue(Files.exists(tempDir.resolve("a.bak")));
    assertEquals("second", store.readObject(singleChar, String.class, null));

    store.deleteWithBackup(singleChar);
    assertFalse(Files.exists(singleChar));
    assertFalse(Files.exists(tempDir.resolve("a.bak")));

    LocalRepository repo = new LocalRepository(tempDir);
    repo.saveTimerState(
        new ShotClockPersistedState(
            20,
            20000L,
            false,
            false,
            FIXED_CLOCK.instant(),
            1,
            0,
            0,
            5000L,
            false,
            FIXED_CLOCK.instant()));
    assertNotNull(repo.loadTimerState());
    repo.saveTimerState(null);
    assertNull(repo.loadTimerState());
  }

  @Test
  public void earlyArchiveCombinedNineBallFlushesUnloggedCurrentTurnBalls() throws Exception {
    LocalRepository repo = new LocalRepository(tempDir);
    MatchScoringService svc = new MatchScoringService(repo, FIXED_CLOCK);
    svc.startApaMatch(
        new MatchSetupRequest(
            Discipline.APA_NINE_BALL,
            null,
            TableSize.SEVEN_FOOT,
            null,
            null,
            "Alex",
            "Jordan",
            4,
            4,
            null,
            null,
            1,
            true,
            false,
            TODAY,
            ""));
    svc.setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
    svc.setNineBallStatus(2, BallStatus.PLAYER_ONE, "");
    svc.setNineBallStatus(3, BallStatus.PLAYER_ONE, "");

    MatchRecord archived = svc.archiveActiveMatch(true, TODAY, "Saved early");
    assertTrue(archived.endedEarly());
    assertFalse(archived.completed());
    assertEquals(1, archived.tpaInnings().size());
    assertEquals(3, archived.tpaInnings().get(0).totalBallsPocketed());

    List<TpaMatchRecord> tpaHistory = repo.loadTpaHistory();
    assertEquals(1, tpaHistory.size());
    assertEquals(3, tpaHistory.get(0).innings().get(0).totalBallsPocketed());
  }

  @Test
  public void shotClockUpdateConfigMidShotUpdatesFutureResetsWithoutClobberingCountdown() {
    long[] nowMs = {1_000_000L};
    Clock mutableClock =
        new Clock() {
          @Override
          public ZoneOffset getZone() {
            return ZoneOffset.UTC;
          }

          @Override
          public Clock withZone(java.time.ZoneId zone) {
            return this;
          }

          @Override
          public Instant instant() {
            return Instant.ofEpochMilli(nowMs[0]);
          }
        };

    ShotClockStateMachine machine =
        new ShotClockStateMachine(mutableClock, ShotClockConfig.defaults());
    machine.start();
    nowMs[0] += 5_000L;
    machine.pause();
    assertEquals(15_000L, machine.snapshot().remainingMillis());

    machine.updateConfig(new ShotClockConfig(30, 60, 25, false, true, 10, 5, true, true));
    assertEquals(15_000L, machine.snapshot().remainingMillis());

    machine.resetShot();
    assertEquals(30_000L, machine.snapshot().remainingMillis());

    machine.syncActivePlayerAndResetShot(2);
    assertEquals(2, machine.snapshot().activePlayer());
    assertFalse(machine.snapshot().running());
    assertEquals(30_000L, machine.snapshot().remainingMillis());
  }

  @Test
  public void resolveTrackedMatchSideExcludesGenericAndGhostAndBreaksTiesCleanly() {
    MatchRecord genericVsEric =
        eightBallMatch(ToolboxConstants.GENERIC_PLAYER_ID, "p-eric", "Generic", "Eric");
    assertEquals(2, PracticeAnalyticsService.resolveTrackedMatchSide(genericVsEric, "er", null));

    MatchRecord dualAlex = eightBallMatch("p1", "p2", "Alex Smith", "Alex");
    assertEquals(2, PracticeAnalyticsService.resolveTrackedMatchSide(dualAlex, "alex", null));
    assertEquals(2, PracticeAnalyticsService.resolveTrackedMatchSide(dualAlex, "", "p2"));
  }

  private static MatchRecord eightBallMatch(
      String p1Id, String p2Id, String p1Name, String p2Name) {
    return ApaEightBallEngine.createMatch(
        new MatchSetupRequest(
            Discipline.APA_EIGHT_BALL,
            null,
            TableSize.SEVEN_FOOT,
            p1Id,
            p2Id,
            p1Name,
            p2Name,
            4,
            4,
            null,
            null,
            1,
            false,
            false,
            TODAY,
            ""),
        FIXED_CLOCK.instant());
  }

  @Test
  public void nineBallStepUpEligibilityRequiresCompletedWinner_andMilestoneRequiresHigherSl() {
    MatchRecord active =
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
                null,
                null,
                1,
                false,
                false,
                TODAY,
                ""),
            FIXED_CLOCK.instant());
    assertEquals(-1, ApaNineBallEngine.nextEligibleStepUpSkillLevel(active, 0));
    assertEquals(-1, ApaNineBallEngine.nextEligibleStepUpSkillLevel(active, 1));
    assertEquals(-1, ApaNineBallEngine.nextEligibleStepUpSkillLevel(active, 2));

    assertThrows(
        IllegalArgumentException.class,
        () -> new StepUpMilestone(1, 5, 4, 38, 31, 38, 10, 5, FIXED_CLOCK.instant()));
    assertThrows(
        IllegalArgumentException.class,
        () -> new StepUpMilestone(1, 5, 5, 38, 38, 38, 10, 5, FIXED_CLOCK.instant()));
  }

  @Test
  public void jsonStoreRecoversZeroByteFilePreservesBackupAndChainsSuppressedErrors()
      throws IOException {
    JsonStore store = new JsonStore();
    Path file = tempDir.resolve("sample.json");
    Path backup = tempDir.resolve("sample.json.bak");
    store.writeObject(file, "DARK_VAL", String.class);
    store.writeObject(file, "LIGHT_VAL", String.class);

    Files.write(file, new byte[0]);
    assertEquals("DARK_VAL", store.readObject(file, String.class, null));

    store.writeObject(file, "SYSTEM_VAL", String.class);
    String backupContent = new String(Files.readAllBytes(backup), StandardCharsets.UTF_8);
    assertTrue(backupContent.contains("DARK_VAL"));

    Files.write(file, "{bad".getBytes(StandardCharsets.UTF_8));
    Files.write(backup, "{also-bad".getBytes(StandardCharsets.UTF_8));
    IOException failure =
        assertThrows(IOException.class, () -> store.readObject(file, String.class, null));
    assertEquals(1, failure.getCause().getSuppressed().length);
  }
}
