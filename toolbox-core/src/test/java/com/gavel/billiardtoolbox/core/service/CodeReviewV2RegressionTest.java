/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.billiardtoolbox.core.model.BackupBundle;
import com.gavel.billiardtoolbox.core.model.BackupRestoreMode;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaPlayerSummary;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CodeReviewV2RegressionTest {

  private static final int SL_FIVE = 5;
  private static final int THREE_BALL = 3;
  private static final long MATCH_TICK_MS = 12_000L;

  private static final class MutableClock extends Clock {
    private Instant current;

    MutableClock(Instant initial) {
      this.current = initial;
    }

    void advance(Duration delta) {
      current = current.plus(delta);
    }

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
      return current;
    }
  }

  @Test
  void startMatchTimer_ticksElapsedWithoutStartingShotCountdown_andRestoresCleanly() {
    MutableClock clock = new MutableClock(Instant.parse("2026-12-27T12:00:00Z"));
    ShotClockStateMachine sm = new ShotClockStateMachine(clock, ShotClockConfig.defaults());
    sm.resetMatchTimer();
    sm.startMatchTimer();

    clock.advance(Duration.ofMillis(MATCH_TICK_MS));
    ShotClockStateMachine.Snapshot snap = sm.snapshot();
    assertFalse(snap.running());
    assertTrue(snap.matchTimerRunning());
    assertEquals(MATCH_TICK_MS, snap.matchElapsedMillis());

    ShotClockStateMachine restored = new ShotClockStateMachine(clock, ShotClockConfig.defaults());
    restored.restore(sm.toPersistedState());
    clock.advance(Duration.ofSeconds(SL_FIVE));
    assertEquals(
        MATCH_TICK_MS + SL_FIVE * ToolboxConstants.MILLIS_PER_SECOND,
        restored.snapshot().matchElapsedMillis());
  }

  @Test
  void restoreBackupJson_stripsLegacyGenericPlayerEntries_whilePreservingMatchReferences(
      @TempDir Path tempDir) throws Exception {
    Clock clock = Clock.fixed(Instant.parse("2026-12-27T12:00:00Z"), ZoneOffset.UTC);
    LocalRepository repo = new LocalRepository(tempDir);
    PlayerProfileService profiles = new PlayerProfileService(repo, clock);
    var john = profiles.createProfile("John", SL_FIVE, SL_FIVE, true);

    MatchScoringService scoring = new MatchScoringService(repo, clock);
    scoring.startApaMatch(
        new MatchSetupRequest(
            Discipline.APA_EIGHT_BALL,
            null,
            TableSize.SEVEN_FOOT,
            john.id(),
            ToolboxConstants.GENERIC_PLAYER_ID,
            "John",
            ToolboxConstants.GENERIC_PLAYER_NAME,
            SL_FIVE,
            SL_FIVE,
            null,
            null,
            1,
            false,
            false,
            LocalDate.of(2026, 12, 27),
            ""));
    scoring.archiveActiveMatch(true, LocalDate.of(2026, 12, 27), "");

    BackupRestoreService backup = new BackupRestoreService(repo, clock);
    JsonObject root = JsonParser.parseString(backup.exportBackupJson()).getAsJsonObject();
    JsonArray players = root.getAsJsonArray("players");
    players.add(legacyProfileJson(ToolboxConstants.GENERIC_PLAYER_ID, "Legacy Opponent"));
    players.add(legacyProfileJson("legacy-uuid-1", "generic"));

    BackupBundle.BackupRestoreResult replaced =
        backup.restoreBackupJson(root.toString(), BackupRestoreMode.REPLACE);
    assertEquals(1, replaced.playersRestored());
    assertEquals(1, repo.loadPlayers().size());
    assertEquals(
        ToolboxConstants.GENERIC_PLAYER_ID, repo.loadMatchHistory().get(0).playerTwoProfileId());

    BackupBundle.BackupRestoreResult merged =
        backup.restoreBackupJson(root.toString(), BackupRestoreMode.MERGE_BY_ID);
    assertEquals(1, merged.playersRestored());
  }

  private static JsonObject legacyProfileJson(String id, String name) {
    JsonObject obj = new JsonObject();
    obj.addProperty("id", id);
    obj.addProperty("name", name);
    obj.addProperty("eightBallSl", THREE_BALL);
    obj.addProperty("nineBallSl", THREE_BALL);
    obj.addProperty("primaryUser", false);
    obj.addProperty("updatedAt", "2026-12-27T12:00:00Z");
    return obj;
  }

  @Test
  void combinedNineBallStalemate_flushesUnloggedPocketedBallsWithZeroErrors_andUndoesCleanly(
      @TempDir Path tempDir) throws Exception {
    Clock clock = Clock.fixed(Instant.parse("2026-12-27T12:00:00Z"), ZoneOffset.UTC);
    LocalRepository repo = new LocalRepository(tempDir);
    MatchScoringService scoring = new MatchScoringService(repo, clock);
    scoring.startApaMatch(
        new MatchSetupRequest(
            Discipline.APA_NINE_BALL,
            null,
            TableSize.SEVEN_FOOT,
            null,
            null,
            "Alice",
            "Bob",
            SL_FIVE,
            SL_FIVE,
            null,
            null,
            1,
            true,
            false,
            LocalDate.of(2026, 12, 27),
            ""));

    scoring.setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
    scoring.setNineBallStatus(2, BallStatus.PLAYER_ONE, "");
    MatchRecord stalemated = scoring.recordStalemateRack();

    assertEquals(2, stalemated.playerOneScore());
    assertEquals(1, stalemated.tpaInnings().size());
    List<TpaPlayerSummary> summaries =
        TpaCalculatorEngine.evaluate(stalemated.tpaInnings(), "Alice", "Bob");
    assertEquals(2, summaries.get(0).ballsPocketed());
    assertEquals(0, summaries.get(0).errorCounts().totalErrors());
    assertEquals("1.000", summaries.get(0).formattedTpa());

    MatchRecord undone = scoring.undoLastAction();
    assertEquals(0, undone.tpaInnings().size());
    assertEquals(2, scoring.previewCurrentNineBallTurnBalls());
  }

  @Test
  void combinedNineBallStalemate_withZeroUnloggedBalls_doesNotAddEmptyTpaEntry(
      @TempDir Path tempDir) throws Exception {
    Clock clock = Clock.fixed(Instant.parse("2026-12-27T12:00:00Z"), ZoneOffset.UTC);
    LocalRepository repo = new LocalRepository(tempDir);
    MatchScoringService scoring = new MatchScoringService(repo, clock);
    scoring.startApaMatch(
        new MatchSetupRequest(
            Discipline.APA_NINE_BALL,
            null,
            TableSize.SEVEN_FOOT,
            null,
            null,
            "Alice",
            "Bob",
            SL_FIVE,
            SL_FIVE,
            null,
            null,
            1,
            true,
            false,
            LocalDate.of(2026, 12, 27),
            ""));

    MatchRecord stalemated = scoring.recordStalemateRack();
    assertTrue(stalemated.tpaInnings().isEmpty());
  }
}
