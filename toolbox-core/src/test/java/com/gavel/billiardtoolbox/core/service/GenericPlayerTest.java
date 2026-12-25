/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.billiardtoolbox.core.model.AnalyticsDisciplineFilter;
import com.gavel.billiardtoolbox.core.model.BackupRestoreMode;
import com.gavel.billiardtoolbox.core.model.BreakControl;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Unit tests verifying the built-in {@code generic} untracked player ID across all services. */
class GenericPlayerTest {

  private static final Instant T0 = Instant.parse("2026-12-25T17:00:00Z");
  private static final Clock FIXED = Clock.fixed(T0, ZoneOffset.UTC);
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);

  @TempDir Path tempDir;

  @Test
  void reservedGenericProfileRejected_inProfileCrudGhostSoloTpaBreakLogAndDualGeneric()
      throws IOException {
    LocalRepository repo = new LocalRepository(tempDir.resolve("guards"));
    PlayerProfileService profiles = new PlayerProfileService(repo, FIXED);
    assertThrows(
        IllegalArgumentException.class,
        () -> new PlayerProfile(ToolboxConstants.GENERIC_PLAYER_ID, "Someone", 3, 3, false, T0));
    assertThrows(
        IllegalArgumentException.class, () -> profiles.createProfile("Generic", 3, 3, false));
    assertThrows(
        IllegalArgumentException.class, () -> profiles.createProfile("  generic ", 3, 3, true));
    assertThrows(IllegalArgumentException.class, () -> apaSetup("generic", "GENERIC", 1, false));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            GhostMatchEngine.createMatch(
                new GhostMatchEngine.GhostSetupRequest(
                    9, 5, TableSize.SEVEN_FOOT, "generic", "Generic", TODAY, ""),
                T0));

    TpaSessionService tpa = new TpaSessionService(repo, FIXED);
    assertThrows(
        IllegalArgumentException.class, () -> tpa.startSession(tpaSetup(true, "generic", null)));
    assertThrows(
        IllegalArgumentException.class,
        () -> tpa.startSession(tpaSetup(false, "generic", "GENERIC")));
    BreakLogService breaks = new BreakLogService(repo, FIXED);
    assertThrows(IllegalArgumentException.class, () -> breaks.logBreak(genericBreakReq()));
  }

  @Test
  void genericOpponentMatch_keepsUserHistory_excludesGenericFromSearchAndDefaultAnalytics()
      throws IOException {
    LocalRepository repo = new LocalRepository(tempDir.resolve("match-gen"));
    PlayerProfile john = new PlayerProfileService(repo, FIXED).createProfile("John", 4, 4, false);
    MatchScoringService svc = new MatchScoringService(repo, FIXED);

    MatchRecord started = svc.startApaMatch(apaSetup("GENERIC", john.id(), 2, true));
    assertEquals(ToolboxConstants.GENERIC_PLAYER_ID, started.playerOneProfileId());
    assertEquals(ToolboxConstants.GENERIC_PLAYER_NAME, started.playerOneName());
    recordThreeWinsForPlayerTwo(svc);
    svc.archiveActiveMatch(false, TODAY, "");

    assertTrue(
        svc.listMatches(new MatchScoringService.MatchFilter(null, null, "gen", null, null))
            .isEmpty());
    assertEquals(
        1,
        svc.listMatches(new MatchScoringService.MatchFilter(null, null, "John", null, null))
            .size());

    PracticeAnalyticsService analytics = new PracticeAnalyticsService(repo, FIXED);
    PracticeAnalyticsService.EqualizerDashboard genDash =
        analytics.computeDashboard("generic", AnalyticsDisciplineFilter.ALL, null, null, null);
    assertEquals(0, genDash.eightBall().matches());
    assertEquals(0, genDash.careerTpa().sessionCount());

    PracticeAnalyticsService.EqualizerDashboard defaultDash =
        analytics.computeDashboard("", AnalyticsDisciplineFilter.ALL, null, null, null);
    assertEquals(1, defaultDash.eightBall().matches());
    assertEquals(100.0, defaultDash.eightBall().winPercent(), 0.01);
    assertEquals(1, defaultDash.careerTpa().sessionCount());
    assertEquals(1.0, defaultDash.careerTpa().careerTpa(), 0.001);
  }

  @Test
  void genericOpponentTpa_excludesGenericFromSearch_andBackupPreservesGenericReference()
      throws IOException {
    LocalRepository repo = new LocalRepository(tempDir.resolve("tpa-gen"));
    PlayerProfile alex = new PlayerProfileService(repo, FIXED).createProfile("Alex", 4, 4, true);
    TpaSessionService tpa = new TpaSessionService(repo, FIXED);
    tpa.startSession(tpaSetup(false, alex.id(), "generic"));
    tpa.recordTurn(TpaTurnRequest.basic(1, 1, 5, true, TpaEndCategory.WON_RACK));
    tpa.recordTurn(TpaTurnRequest.basic(2, 0, 0, false, TpaEndCategory.MISS));
    tpa.saveAndArchive(false, TODAY, "");

    assertTrue(
        tpa.listHistory(new TpaSessionService.TpaFilter(null, null, "generic", null, null))
            .isEmpty());
    assertEquals(
        1, tpa.listHistory(new TpaSessionService.TpaFilter(null, null, "Alex", null, null)).size());
    assertEquals(
        0,
        PracticeAnalyticsService.computeCareerTpa(
                tpa.listHistory(null), "generic", Map.of(alex.id(), alex.name()), alex.id())
            .sessionCount());

    String json = new BackupRestoreService(repo, FIXED).exportBackupJson();
    LocalRepository restored = new LocalRepository(tempDir.resolve("restored"));
    new BackupRestoreService(restored, FIXED).restoreBackupJson(json, BackupRestoreMode.REPLACE);
    assertEquals(1, restored.loadPlayers().size());
    TpaMatchRecord restoredRec = restored.loadTpaHistory().get(0);
    assertEquals(ToolboxConstants.GENERIC_PLAYER_ID, restoredRec.playerTwoProfileId());
    assertEquals(ToolboxConstants.GENERIC_PLAYER_NAME, restoredRec.playerTwoName());
  }

  private static MatchSetupRequest apaSetup(String p1Id, String p2Id, int starter, boolean tpa) {
    return new MatchSetupRequest(
        Discipline.APA_EIGHT_BALL,
        null,
        TableSize.SEVEN_FOOT,
        p1Id,
        p2Id,
        "Any",
        "John",
        3,
        4,
        null,
        null,
        starter,
        tpa,
        TODAY,
        "");
  }

  private static TpaSessionService.TpaSetupRequest tpaSetup(
      boolean solo, String p1Id, String p2Id) {
    return new TpaSessionService.TpaSetupRequest(
        solo, "9-Ball", TableSize.NINE_FOOT, p1Id, p2Id, "Alex", solo ? "" : "Opp", 1, TODAY, "");
  }

  private static BreakLogService.BreakLogRequest genericBreakReq() {
    return new BreakLogService.BreakLogRequest(
        null,
        "generic",
        "Generic",
        Discipline.APA_NINE_BALL,
        TableSize.SEVEN_FOOT,
        1,
        false,
        BreakControl.CENTER_PARK,
        "",
        TODAY);
  }

  private static void recordThreeWinsForPlayerTwo(MatchScoringService svc) throws IOException {
    for (int i = 0; i < 3; i++) {
      svc.recordCombinedTpaTurn(
          TpaTurnRequest.basic(2, 1, 4, true, TpaEndCategory.WON_RACK), false, "");
    }
  }
}
