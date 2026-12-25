/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.billiardtoolbox.core.model.AppSettings;
import com.gavel.billiardtoolbox.core.model.BackupBundle;
import com.gavel.billiardtoolbox.core.model.BackupRestoreMode;
import com.gavel.billiardtoolbox.core.model.BreakControl;
import com.gavel.billiardtoolbox.core.model.BreakLogEntry;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.Drill;
import com.gavel.billiardtoolbox.core.model.DrillSession;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ThemePreference;
import com.gavel.billiardtoolbox.core.storage.JsonStore;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import com.gavel.billiardtoolbox.core.storage.SchemaVersionException;
import com.gavel.billiardtoolbox.core.storage.SeedData;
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

/** Regression tests for Storage, Backup, Clock, Geometry, Drills, and Rules (BUG-050..BUG-061). */
class StorageClockDrillsRegressionTest {

  private static final Instant T0 = Instant.parse("2026-12-25T15:00:00Z");
  private static final Clock FIXED = Clock.fixed(T0, ZoneOffset.UTC);
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);

  @TempDir Path tempDir;

  @Test
  void schemaVersionValidation_recoversZeroFromBakAndRejectsFutureBeforeDeserialization()
      throws IOException {
    JsonStore store = new JsonStore();
    Path schemaFile = tempDir.resolve("schema.json");
    store.writeList(
        schemaFile, List.of(new PlayerProfile("p1", "Ok", 4, 4, false, T0)), PlayerProfile.class);
    store.writeList(
        schemaFile, List.of(new PlayerProfile("p1", "Ok2", 4, 4, false, T0)), PlayerProfile.class);
    Files.writeString(schemaFile, "{\"schemaVersion\":0,\"items\":[]}", StandardCharsets.UTF_8);
    assertEquals("Ok", store.readList(schemaFile, PlayerProfile.class).get(0).name());
    Files.writeString(
        schemaFile, "{\"schemaVersion\":99,\"items\":[{\"bad\":true}]}", StandardCharsets.UTF_8);
    assertThrows(
        SchemaVersionException.class, () -> store.readList(schemaFile, PlayerProfile.class));
  }

  @Test
  void backupRestore_remapsProfilesPreservesFreshSettingsAndProtectsBuiltIns() throws IOException {
    String craftedJson = buildCraftedBackupJson();
    Clock later = Clock.fixed(T0.plusSeconds(600), ZoneOffset.UTC);

    LocalRepository fresh = new LocalRepository(tempDir.resolve("fresh"));
    new BackupRestoreService(fresh, later)
        .restoreBackupJson(craftedJson, BackupRestoreMode.MERGE_BY_ID);
    assertEquals(ThemePreference.DARK, fresh.loadSettings(T0).themePreference());
    assertEquals(6, fresh.loadOrSeedDrills(T0).size());
    assertTrue(fresh.loadOrSeedDrills(T0).get(0).builtIn());

    LocalRepository dest = new LocalRepository(tempDir.resolve("dest"));
    dest.savePlayers(
        List.of(new PlayerProfile("new-uuid", "alex", 5, 5, true, T0.plusSeconds(60))));
    new BackupRestoreService(dest, later)
        .restoreBackupJson(craftedJson, BackupRestoreMode.MERGE_BY_ID);
    assertEquals("new-uuid", dest.loadBreakLogs().get(0).playerProfileId());
    assertEquals(1, new PlayerProfileService(dest, later).nameMap().size());
  }

  @Test
  void clockConfigAndMirrorGeometry_preservePausedPresetAndGuardInvalidSpans() {
    ShotClockStateMachine sm = new ShotClockStateMachine(FIXED, ShotClockConfig.defaults());
    sm.setShotDurationSeconds(45);
    sm.updateConfig(new ShotClockConfig(30, 60, 25, true, true, 10, 5, false, true));
    assertEquals(45, sm.snapshot().remainingSeconds());
    sm.resetToConfig(ShotClockConfig.defaults());
    assertEquals(30, sm.snapshot().remainingSeconds());

    assertEquals(0.0, GeometryCalculatorService.calculateMirrorAimOffset(Double.NaN, 2.0, 4.0));
    assertEquals(0.0, GeometryCalculatorService.calculateMirrorAimOffset(2.0, 2.0, -3.0));
  }

  @Test
  void breakInvariants_rejectImpossibleWetAndSnapCombinations() {
    assertThrows(
        IllegalArgumentException.class,
        () -> breakEntry("b1", 0, false, true, BreakControl.CENTER_PARK));
    assertThrows(
        IllegalArgumentException.class,
        () -> breakEntry("b2", 2, true, false, BreakControl.SCRATCH));
  }

  @Test
  void drillTrendSortingAndRulesAccentSearch_matchSpecification() {
    List<DrillSession> oldestFirst =
        List.of(
            session("s1", TODAY.minusDays(5), 2, 10),
            session("s2", TODAY.minusDays(4), 2, 10),
            session("s3", TODAY.minusDays(3), 2, 10),
            session("s4", TODAY.minusDays(2), 2, 10),
            session("s5", TODAY.minusDays(1), 2, 10),
            session("s6", TODAY, 10, 10));
    assertEquals(36.0, DrillStatsService.summarize(oldestFirst).recentPercent(), 0.01);

    RulesCatalog rules = new RulesCatalog();
    assertTrue(
        rules.search(null, "masse").stream()
            .anyMatch(e -> e.id().equals(SeedData.stableId("rule:tpa-notation"))));
  }

  private static String buildCraftedBackupJson() {
    PlayerProfile pOld = new PlayerProfile("old-uuid", "Alex", 4, 4, true, T0);
    BreakLogEntry brk = breakEntry("b1", 1, true, false, BreakControl.CENTER_PARK);
    Drill hacked =
        new Drill(
            SeedData.stableId("drill:stop-shot"),
            "Hacked",
            "X",
            "Y",
            5,
            false,
            T0.plusSeconds(300));
    BackupBundle bundle =
        new BackupBundle(
            1,
            T0,
            List.of(),
            List.of(),
            List.of(brk),
            List.of(hacked),
            List.of(),
            List.of(pOld, pOld),
            darkSettings());
    return JsonStore.buildGson().toJson(bundle);
  }

  private static AppSettings darkSettings() {
    return new AppSettings(
        ThemePreference.DARK,
        AppSettings.defaults(T0).defaultStartupTab(),
        0,
        TableSize.NINE_FOOT,
        true,
        ShotClockConfig.defaults(),
        T0);
  }

  private static BreakLogEntry breakEntry(
      String id, int made, boolean wet, boolean snap, BreakControl ctrl) {
    return new BreakLogEntry(
        id,
        null,
        "old-uuid",
        "Alex",
        Discipline.APA_NINE_BALL,
        TableSize.SEVEN_FOOT,
        made,
        wet,
        snap,
        ctrl,
        "",
        TODAY,
        T0,
        T0);
  }

  private static DrillSession session(String id, LocalDate date, int hits, int attempts) {
    return new DrillSession(id, "d1", "Drill", hits, attempts, hits, "", date, T0, T0);
  }
}
