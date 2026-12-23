/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.billiardtoolbox.core.model.AnalyticsDisciplineFilter;
import com.gavel.billiardtoolbox.core.model.BackupBundle;
import com.gavel.billiardtoolbox.core.model.BackupRestoreMode;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.BreakControl;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.Drill;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.ShotClockPersistedState;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.storage.JsonStore;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import com.gavel.billiardtoolbox.core.storage.SchemaVersionException;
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

class StorageAndAnalyticsTest {

  private static final Instant T0 = Instant.parse("2026-12-20T12:00:00Z");
  private static final LocalDate D0 = LocalDate.of(2026, 12, 20);

  @TempDir Path tempDir;
  @TempDir Path secondDir;

  @Test
  void jsonStore_corruptPrimaryRecoversFromBak_andRejectsFutureSchema() throws IOException {
    JsonStore store = new JsonStore();
    Path file = tempDir.resolve("players.json");
    PlayerProfile p1 = new PlayerProfile("p1", "Alice", 4, 4, true, T0);
    PlayerProfile p2 = new PlayerProfile("p1", "Alice Updated", 5, 5, true, T0.plusSeconds(10));

    store.writeList(file, List.of(p1), PlayerProfile.class);
    store.writeList(file, List.of(p2), PlayerProfile.class);
    Files.writeString(file, "{corrupt-json", StandardCharsets.UTF_8);

    List<PlayerProfile> recovered = store.readList(file, PlayerProfile.class);
    assertEquals(1, recovered.size());
    assertEquals("Alice", recovered.get(0).name());

    Files.writeString(file, "{\"schemaVersion\": 99, \"items\": []}", StandardCharsets.UTF_8);
    assertThrows(SchemaVersionException.class, () -> store.readList(file, PlayerProfile.class));
  }

  @Test
  void dynamicProfileRenameAndAnalytics_deduplicatesCombinedApaTpa() throws IOException {
    Clock clock = Clock.fixed(T0, ZoneOffset.UTC);
    LocalRepository repo = new LocalRepository(tempDir);
    PlayerProfileService profiles = new PlayerProfileService(repo, clock);
    PlayerProfile p1 = profiles.createProfile("John", 4, 4, true);

    MatchScoringService scoring = new MatchScoringService(repo, clock);
    MatchRecord saved = playTwoRackCombinedMatch(scoring, p1);
    profiles.updateProfile(p1.id(), "John G.", 5, 5, true);
    List<MatchRecord> listed = scoring.listMatches(null);
    assertEquals("John G.", listed.get(0).playerOneName());

    PracticeAnalyticsService analytics = new PracticeAnalyticsService(repo, clock);
    PracticeAnalyticsService.EqualizerDashboard dash =
        analytics.computeDashboard("John G.", TableSize.SEVEN_FOOT, null, null);
    assertEquals(1, dash.eightBall().matches());
    assertEquals(1, dash.careerTpa().sessionCount());
    assertEquals(16, dash.careerTpa().totalBallsPocketed());

    assertTrue(MatchSummaryFormatter.formatMatchSummary(saved).contains("Rack-by-Rack Summary:"));
    assertTrue(StatsExporter.exportMatchesCsv(listed).contains("R1:P1(1-0)"));
  }

  private static MatchRecord playTwoRackCombinedMatch(MatchScoringService scoring, PlayerProfile p1)
      throws IOException {
    scoring.startApaMatch(
        new MatchSetupRequest(
            Discipline.APA_EIGHT_BALL,
            null,
            TableSize.SEVEN_FOOT,
            p1.id(),
            null,
            p1.name(),
            "Opponent",
            2,
            2,
            null,
            null,
            1,
            true,
            D0,
            "Practice"));
    scoring.recordCombinedTpaTurn(
        TpaTurnRequest.basic(1, 1, 7, true, TpaEndCategory.WON_RACK), true, "");
    scoring.recordCombinedTpaTurn(
        TpaTurnRequest.basic(1, 0, 8, true, TpaEndCategory.WON_RACK), false, "");
    return scoring.archiveActiveMatch(false, D0, "Done");
  }

  @Test
  void backupRestore_replaceAndMergeByNewerTimestamp_preservesAllData() throws IOException {
    Clock c1 = Clock.fixed(T0, ZoneOffset.UTC);
    Clock c2 = Clock.fixed(T0.plusSeconds(120), ZoneOffset.UTC);
    LocalRepository r1 = new LocalRepository(tempDir);
    BreakLogService b1 = new BreakLogService(r1, c1);
    b1.logBreak(
        new BreakLogService.BreakLogRequest(
            null,
            null,
            "John",
            Discipline.APA_NINE_BALL,
            TableSize.NINE_FOOT,
            2,
            false,
            BreakControl.CENTER_PARK,
            "",
            D0));

    BackupRestoreService svc1 = new BackupRestoreService(r1, c1);
    String json = svc1.exportBackupJson();

    LocalRepository r2 = new LocalRepository(secondDir);
    BackupRestoreService svc2 = new BackupRestoreService(r2, c2);
    BackupBundle.BackupRestoreResult replaceRes =
        svc2.restoreBackupJson(json, BackupRestoreMode.REPLACE);
    assertEquals(1, replaceRes.breakLogsRestored());

    PlayerProfileService p2 = new PlayerProfileService(r2, c2);
    p2.createProfile("Sarah", 3, 3, false);
    BackupBundle.BackupRestoreResult mergeRes =
        svc2.restoreBackupJson(json, BackupRestoreMode.MERGE_BY_ID);
    assertEquals(1, mergeRes.playersRestored());
  }

  @Test
  void filteredNineBallMatchExport_returnsCsvAndJsonRows() throws IOException {
    Clock c = Clock.fixed(T0, ZoneOffset.UTC);
    MatchScoringService scoring = new MatchScoringService(new LocalRepository(tempDir), c);
    scoring.startApaMatch(
        new MatchSetupRequest(
            Discipline.APA_NINE_BALL,
            null,
            TableSize.NINE_FOOT,
            null,
            null,
            "Al",
            "Bo",
            1,
            2,
            null,
            null,
            1,
            false,
            D0,
            ""));
    scoring.setNineBallStatus(9, BallStatus.PLAYER_ONE, "9OS");
    scoring.archiveActiveMatch(true, D0, "Early stop");

    List<MatchRecord> filtered =
        scoring.listMatches(
            new MatchScoringService.MatchFilter(
                Discipline.APA_NINE_BALL, TableSize.NINE_FOOT, "Al", D0, D0));
    assertEquals(1, filtered.size());
    assertTrue(StatsExporter.exportJson(filtered).contains("APA_NINE_BALL"));
  }

  @Test
  void tpaDrillAndBreakExporters_formatCsvAndSummariesCleanly() throws IOException {
    Clock c = Clock.fixed(T0, ZoneOffset.UTC);
    LocalRepository repo = new LocalRepository(tempDir);
    TpaSessionService tpa = new TpaSessionService(repo, c);
    tpa.startSession(
        new TpaSessionService.TpaSetupRequest(
            true, "8-Ball", TableSize.NINE_FOOT, null, null, "Al", "", 1, D0, ""));
    tpa.recordTurn(TpaTurnRequest.basic(1, 1, 4, true, TpaEndCategory.WON_RACK));
    TpaMatchRecord savedTpa = tpa.saveAndArchive(false, D0, "");
    assertTrue(MatchSummaryFormatter.formatTpaSummary(savedTpa).contains("Racks Won: 1"));
    assertTrue(StatsExporter.exportTpaCsv(List.of(savedTpa)).contains("Standalone Solo"));

    DrillStatsService ds = new DrillStatsService(repo, c);
    Drill first = ds.listDrills().get(0);
    ds.logSession(
        new DrillStatsService.DrillSessionRequest(first.id(), first.name(), 9, 10, 5, "", D0));
    assertTrue(StatsExporter.exportDrillSessionsCsv(ds.listSessions()).contains("90.0"));
    assertTrue(StatsExporter.exportBreakLogsCsv(repo.loadBreakLogs()).contains("SessionDate"));
  }

  @Test
  void jsonStoreInvalidDateRecovery_andBackupReplaceClearsActiveAndDeduplicatesProfiles()
      throws IOException {
    JsonStore store = new JsonStore();
    Path file = tempDir.resolve("bad-date.json");
    store.writeList(
        file, List.of(new PlayerProfile("p1", "Alice", 4, 4, true, T0)), PlayerProfile.class);
    store.writeList(
        file, List.of(new PlayerProfile("p1", "Alice2", 4, 4, true, T0)), PlayerProfile.class);
    Files.writeString(
        file,
        "{\"schemaVersion\":1,\"items\":[{\"id\":\"p1\",\"name\":\"Bad\",\"eightBallSl\":4,"
            + "\"nineBallSl\":4,\"primaryUser\":true,\"updatedAt\":\"not-an-instant\"}]}",
        StandardCharsets.UTF_8);
    assertEquals("Alice", store.readList(file, PlayerProfile.class).get(0).name());

    Clock c1 = Clock.fixed(T0, ZoneOffset.UTC);
    Clock c2 = Clock.fixed(T0.plusSeconds(60), ZoneOffset.UTC);
    LocalRepository r1 = new LocalRepository(tempDir.resolve("b1"));
    new PlayerProfileService(r1, c1).createProfile("John", 5, 5, true);
    String backup = new BackupRestoreService(r1, c1).exportBackupJson();

    LocalRepository r2 = new LocalRepository(secondDir.resolve("b2"));
    MatchScoringService ms = new MatchScoringService(r2, c2);
    ms.startGhostMatch(
        new GhostMatchEngine.GhostSetupRequest(9, 5, TableSize.SEVEN_FOOT, null, "X", D0, ""));
    r2.saveTimerState(
        new ShotClockPersistedState(30, 10_000L, false, false, T0, 1, 0, 0, 5_000L, true, T0));
    new BackupRestoreService(r2, c2).restoreBackupJson(backup, BackupRestoreMode.REPLACE);
    assertNull(r2.loadActiveMatch().activeMatch());
    assertNull(r2.loadTimerState());

    LocalRepository r3 = new LocalRepository(secondDir.resolve("b3"));
    new PlayerProfileService(r3, c2).createProfile("john", 6, 6, true);
    new BackupRestoreService(r3, c2).restoreBackupJson(backup, BackupRestoreMode.MERGE_BY_ID);
    List<PlayerProfile> merged = r3.loadPlayers();
    assertEquals(1, merged.size());
    assertEquals(6, merged.get(0).eightBallSl());
  }

  @Test
  void analyticsPrimarySideCompletedDenominator_linkedTpaSync_andCsvColumns() throws IOException {
    Clock c = Clock.fixed(T0, ZoneOffset.UTC);
    LocalRepository repo = new LocalRepository(tempDir.resolve("an"));
    PlayerProfile john = new PlayerProfileService(repo, c).createProfile("John", 2, 2, true);
    MatchScoringService ms = new MatchScoringService(repo, c);
    MatchRecord won = playCombinedAsPlayerTwo(ms, john, false);
    playCombinedAsPlayerTwo(ms, john, true);

    PracticeAnalyticsService.EqualizerDashboard dash =
        new PracticeAnalyticsService(repo, c)
            .computeDashboard("", AnalyticsDisciplineFilter.APA_EIGHT_BALL, null, null, null);
    assertEquals(2, dash.eightBall().matches());
    assertEquals(100.0, dash.eightBall().winPercent(), 0.01);

    TpaSessionService tpa = new TpaSessionService(repo, c);
    TpaMatchRecord linked = tpa.listHistory(null).get(0);
    LocalDate nextDay = D0.plusDays(1);
    tpa.updateMetadata(linked.id(), nextDay, "Synced");
    assertEquals(nextDay, ms.listMatches(null).get(0).sessionDate());
    assertTrue(StatsExporter.exportTpaCsv(List.of(linked)).contains("R1(0-8); R2(0-8)"));
    assertTrue(StatsExporter.exportMatchesCsv(List.of(won)).contains("StepUpMilestones"));
    tpa.deleteSession(linked.id());
    assertFalse(ms.listMatches(null).get(0).tpaEnabled());
  }

  @Test
  void breakLog_resolvesRenamedPlayerProfile_andEditsMetadata() throws IOException {
    Clock c = Clock.fixed(T0, ZoneOffset.UTC);
    LocalRepository repo = new LocalRepository(tempDir.resolve("brk"));
    PlayerProfileService ps = new PlayerProfileService(repo, c);
    PlayerProfile john = ps.createProfile("John", 2, 2, true);
    BreakLogService bs = new BreakLogService(repo, c);
    var brk =
        bs.logBreak(
            new BreakLogService.BreakLogRequest(
                "match-1",
                john.id(),
                john.name(),
                Discipline.APA_EIGHT_BALL,
                TableSize.SEVEN_FOOT,
                1,
                false,
                BreakControl.CENTER_PARK,
                "ok",
                D0));
    ps.updateProfile(john.id(), "John G.", 3, 3, true);
    assertEquals("John G.", bs.listLogs().get(0).playerName());
    LocalDate nextDay = D0.plusDays(1);
    bs.updateMetadata(brk.id(), nextDay, "Edited");
    assertEquals(nextDay, bs.listLogs().get(0).sessionDate());
  }

  private static MatchRecord playCombinedAsPlayerTwo(
      MatchScoringService ms, PlayerProfile p2, boolean early) throws IOException {
    ms.startApaMatch(
        new MatchSetupRequest(
            Discipline.APA_EIGHT_BALL,
            null,
            TableSize.SEVEN_FOOT,
            null,
            p2.id(),
            "Opp",
            p2.name(),
            2,
            2,
            null,
            null,
            2,
            true,
            D0,
            ""));
    ms.recordCombinedTpaTurn(
        TpaTurnRequest.basic(2, 1, 7, true, TpaEndCategory.WON_RACK), false, "");
    if (!early) {
      ms.recordCombinedTpaTurn(
          TpaTurnRequest.basic(2, 0, 8, true, TpaEndCategory.WON_RACK), false, "");
    }
    return ms.archiveActiveMatch(early, D0, "");
  }
}
