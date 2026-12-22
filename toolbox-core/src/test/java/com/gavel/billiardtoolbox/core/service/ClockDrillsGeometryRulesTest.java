/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.billiardtoolbox.core.model.BreakControl;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.Drill;
import com.gavel.billiardtoolbox.core.model.RuleEntry;
import com.gavel.billiardtoolbox.core.model.RuleTopic;
import com.gavel.billiardtoolbox.core.model.ShotClockAlertLevel;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ClockDrillsGeometryRulesTest {

  @TempDir Path tempDir;

  @Test
  void shotClock_transitionsWarningsExtensionsTimeoutAndAutoResetDeterministically() {
    MutableClock clock = new MutableClock(Instant.parse("2026-12-22T15:00:00Z"));
    ShotClockConfig cfg = ShotClockConfig.defaults();
    ShotClockStateMachine machine = new ShotClockStateMachine(clock, cfg);

    assertEquals(30, machine.snapshot().remainingSeconds());
    machine.start();
    clock.advanceSeconds(20);
    assertEquals(ShotClockAlertLevel.WARNING, machine.snapshot().alertLevel());
    assertTrue(machine.grantExtension());
    assertFalse(machine.grantExtension());

    clock.advanceSeconds(30);
    assertEquals(ShotClockAlertLevel.CRITICAL, machine.snapshot().alertLevel());
    clock.advanceSeconds(6);
    assertEquals(ShotClockAlertLevel.EXPIRED, machine.snapshot().alertLevel());

    machine.onNewRack();
    assertTrue(machine.grantExtension());
    machine.onTurnAdvanced();
    assertEquals(2, machine.snapshot().activePlayer());
    assertEquals(30, machine.snapshot().remainingSeconds());

    machine.startCoachingTimeout();
    assertTrue(machine.snapshot().timeoutMode());
    assertEquals(60, machine.snapshot().remainingSeconds());
  }

  @Test
  void geometryBreaksDrillsAndRules_returnAccurateCalculationsAndQueries() throws IOException {
    GeometryCalculatorService.CornerFiveResult c5 =
        GeometryCalculatorService.calculateCornerFive(50.0, 20.0);
    assertEquals(30.0, c5.railAimDiamond());
    assertEquals(4.0, GeometryCalculatorService.calculateMirrorAimOffset(2.0, 2.0, 8.0));
    assertEquals(
        90.0, GeometryCalculatorService.calculateCutAngleGuide(30.0).stunTangentAngleDegrees());

    Clock fixed = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"), ZoneOffset.UTC);
    LocalRepository repo = new LocalRepository(tempDir);
    DrillStatsService drills = new DrillStatsService(repo, fixed);
    Drill custom = drills.createCustomDrill("Rail Cut", "Cut Shots", "Thin cuts", 10);
    drills.logSession(
        new DrillStatsService.DrillSessionRequest(
            custom.id(), custom.name(), 8, 10, 5, "Good focus", LocalDate.of(2026, 12, 18)));
    assertEquals(80.0, DrillStatsService.summarize(drills.listSessions()).overallPercent());

    BreakLogService breaks = new BreakLogService(repo, fixed);
    breaks.logBreak(
        new BreakLogService.BreakLogRequest(
            null,
            null,
            "John",
            Discipline.APA_NINE_BALL,
            TableSize.SEVEN_FOOT,
            2,
            false,
            BreakControl.CENTER_PARK,
            "",
            LocalDate.of(2026, 12, 22)));
    assertEquals(100.0, BreakLogService.summarize(breaks.listLogs()).wetBreakPercent());

    RulesCatalog rules = new RulesCatalog();
    List<RuleEntry> hit = rules.search(RuleTopic.APA_NINE_BALL, "spot");
    assertFalse(hit.isEmpty());
    assertFalse(rules.search(RuleTopic.SCORING_AND_TIMEOUTS, "closest").isEmpty());
    assertEquals(4.0, GeometryCalculatorService.calculatePlusTwoRailAim(4.0, 2.0));
  }

  @Test
  void updateCustomDrill_updatesEditableTemplate_andRejectsBuiltIn() throws IOException {
    Clock fixed = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"), ZoneOffset.UTC);
    DrillStatsService drills = new DrillStatsService(new LocalRepository(tempDir), fixed);
    Drill custom = drills.createCustomDrill("Old Name", "Banks", "Cross bank", 10);
    Drill updated = drills.updateCustomDrill(custom.id(), "New Name", "Banks", "Cross side", 20);
    assertEquals("New Name", updated.name());
    assertEquals(20, updated.targetAttempts());

    Drill builtIn = drills.listDrills().get(0);
    assertThrows(
        IllegalArgumentException.class,
        () -> drills.updateCustomDrill(builtIn.id(), "Hack", "Area", "Desc", 5));
    assertFalse(new RulesCatalog().search(RuleTopic.TPA_REFERENCE, "Safety").isEmpty());
  }

  private static final class MutableClock extends Clock {
    private Instant current;

    MutableClock(Instant start) {
      this.current = start;
    }

    void advanceSeconds(long seconds) {
      current = current.plusSeconds(seconds);
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return current;
    }
  }
}
