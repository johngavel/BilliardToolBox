/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TpaCalculatorEngineTest {

  @TempDir Path tempDir;

  @Test
  void evaluate_accuStatsSampleMatchFromPdf_computesExactFisherAndClarkTpa() {
    List<TpaInningEntry> innings = parsePdfSampleMatch();
    List<TpaPlayerSummary> sums = TpaCalculatorEngine.evaluate(innings, "Tom Fisher", "Paul Clark");

    TpaPlayerSummary tom = sums.get(0);
    assertEquals(38, tom.ballsPocketed());
    assertEquals(4, tom.errorCounts().missErrors());
    assertEquals(2, tom.errorCounts().breakErrors());
    assertEquals(1, tom.errorCounts().kickErrors());
    assertEquals(0, tom.errorCounts().safetyErrors());
    assertEquals(4, tom.errorCounts().positionErrors());
    assertEquals(11, tom.errorCounts().totalErrors());
    assertEquals(".776", tom.formattedTpa());

    TpaPlayerSummary paul = sums.get(1);
    assertEquals(18, paul.ballsPocketed());
    assertEquals(4, paul.errorCounts().missErrors());
    assertEquals(0, paul.errorCounts().breakErrors());
    assertEquals(4, paul.errorCounts().safetyErrors());
    assertEquals(6, paul.errorCounts().positionErrors());
    assertEquals(14, paul.errorCounts().totalErrors());
    assertEquals(".563", paul.formattedTpa());
  }

  @Test
  void soloSafetyAndUndo_soloSessionTracksDirectSafetyOutcomeAndArchives() throws IOException {
    Clock clock = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"), ZoneOffset.UTC);
    TpaSessionService service = new TpaSessionService(new LocalRepository(tempDir), clock);
    service.startSession(
        new TpaSessionService.TpaSetupRequest(
            true,
            "9-Ball Practice",
            null,
            null,
            null,
            "John",
            "",
            1,
            LocalDate.of(2026, 12, 20),
            ""));
    recordSoloSafetyTurns(service);
    TpaMatchRecord archived = service.saveAndArchive(false, LocalDate.of(2026, 12, 19), "Good");
    TpaPlayerSummary sum =
        TpaCalculatorEngine.evaluatePlayer(archived.innings(), 1, archived.playerOneName());
    assertEquals(7, sum.ballsPocketed());
    assertEquals(0, sum.errorCounts().totalErrors());
    assertEquals("1.000", sum.formattedTpa());
  }

  @Test
  void standalone2P_advancesInningOnRackWin_honorsP2Starter_andLocksAtRaceTarget()
      throws IOException {
    Clock clock = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"), ZoneOffset.UTC);
    TpaSessionService svc =
        new TpaSessionService(new LocalRepository(tempDir.resolve("2p")), clock);
    assertThrows(
        IllegalArgumentException.class, () -> svc.startSession(twoPlayerSetup("dup", "dup", 1)));

    svc.startSession(twoPlayerSetup(null, null, 2));
    assertEquals(2, svc.getActiveSession().activePlayer());
    svc.recordTurn(TpaTurnRequest.basic(2, 0, 1, false, TpaEndCategory.MISS));
    assertEquals(1, svc.getActiveSession().currentInningNumber());
    svc.recordTurn(TpaTurnRequest.basic(1, 0, 0, false, TpaEndCategory.MISS));
    assertEquals(2, svc.getActiveSession().currentInningNumber());
    svc.recordTurn(TpaTurnRequest.basic(2, 0, 3, true, TpaEndCategory.WON_RACK));
    assertEquals(3, svc.getActiveSession().currentInningNumber());
    assertEquals(2, svc.getActiveSession().currentRackNumber());

    TpaMatchRecord done =
        svc.recordTurn(TpaTurnRequest.basic(2, 1, 8, true, TpaEndCategory.WON_RACK));
    assertTrue(done.completed());
    assertThrows(
        IllegalStateException.class,
        () -> svc.recordTurn(TpaTurnRequest.basic(2, 0, 0, false, TpaEndCategory.MISS)));
  }

  @Test
  void combinedEndAndFoulFrames_computeAllFiveAccuStatsErrorCategories() {
    List<TpaInningEntry> frames =
        List.of(
            decodeFrame("1,1,1,2,0,0,N,P,-"),
            decodeFrame("1,2,1,0,1,0,M,P,-"),
            decodeFrame("2,1,1,0,0,0,K,N,-"),
            decodeFrame("2,2,1,0,2,1,W,_,-"));
    List<TpaPlayerSummary> eval = TpaCalculatorEngine.evaluate(frames, "P1", "P2");
    assertEquals(0, eval.get(0).ballsPocketed());
    assertEquals(1, eval.get(0).errorCounts().breakErrors());
    assertEquals(1, eval.get(0).errorCounts().kickErrors());
    assertEquals(3, eval.get(1).ballsPocketed());
    assertEquals(1, eval.get(1).errorCounts().missErrors());
    assertEquals(2, eval.get(1).errorCounts().positionErrors());
  }

  private static TpaSessionService.TpaSetupRequest twoPlayerSetup(
      String p1Id, String p2Id, int starter) {
    return new TpaSessionService.TpaSetupRequest(
        false,
        "9-Ball",
        null,
        p1Id,
        p2Id,
        "Alice",
        "Bob",
        starter,
        2,
        LocalDate.of(2026, 12, 22),
        "");
  }

  private static void recordSoloSafetyTurns(TpaSessionService service) throws IOException {
    service.recordTurn(soloSafetyTurn(1, 2, true));
    service.recordTurn(soloSafetyTurn(0, 1, false));
    assertTrue(service.canUndo());
    service.undoLastTurn();
    service.recordTurn(TpaTurnRequest.basic(1, 0, 4, true, TpaEndCategory.WON_RACK));
  }

  private static TpaTurnRequest soloSafetyTurn(int brk, int run, boolean success) {
    return new TpaTurnRequest(
        1,
        brk,
        run,
        false,
        TpaEndCategory.SAFETY,
        TpaFoulCategory.NONE,
        success,
        false,
        true,
        false,
        false,
        false,
        false);
  }

  private static List<TpaInningEntry> parsePdfSampleMatch() {
    // Format: inning,player,rack,brk,run,won(1/0),end(W/M/K/S/N),foul(P/N/_),flags(n,x,p,k)
    String[] rows = {
      "1,1,1,1,2,0,M,_,-", "1,2,1,0,2,0,S,_,-", "2,1,1,0,4,1,W,_,-",
      "3,1,2,2,0,0,N,P,-", "3,2,2,0,0,0,S,_,-", "4,1,2,0,0,0,K,_,-",
      "4,2,2,0,2,0,N,P,-", "5,1,2,0,3,0,M,_,n", "5,2,2,0,1,1,W,_,-",
      "6,2,3,0,0,0,N,_,-", "7,1,3,0,4,1,W,_,-", "8,1,4,2,0,1,W,_,-",
      "9,1,5,2,0,0,S,_,p", "9,2,5,0,0,0,S,_,-", "10,1,5,0,1,0,K,P,-",
      "10,2,5,0,0,0,S,_,-", "11,1,5,0,0,0,K,P,-", "11,2,5,0,1,0,S,_,x",
      "12,1,5,0,0,0,K,N,-", "12,2,5,0,0,1,W,_,-", "13,2,6,1,2,0,M,_,n",
      "14,1,6,0,1,0,M,P,-", "14,2,6,0,3,0,S,P,-", "15,1,6,0,2,1,W,_,-",
      "16,1,7,3,6,1,W,_,-", "17,1,8,0,0,0,N,P,-", "17,2,8,0,3,0,M,_,-",
      "18,1,8,0,0,0,S,_,-", "18,2,8,0,0,0,S,_,-", "19,1,8,0,1,1,W,_,-",
      "20,1,9,2,0,0,S,_,-", "20,2,9,0,3,0,M,N,k", "21,1,9,0,4,1,W,_,-"
    };
    List<TpaInningEntry> out = new ArrayList<>(rows.length);
    for (String r : rows) {
      out.add(decodeFrame(r));
    }
    return out;
  }

  private static TpaInningEntry decodeFrame(String spec) {
    String[] p = spec.split(",");
    TpaEndCategory end =
        switch (p[6]) {
          case "W" -> TpaEndCategory.WON_RACK;
          case "M" -> TpaEndCategory.MISS;
          case "K" -> TpaEndCategory.KICK;
          case "S" -> TpaEndCategory.SAFETY;
          default -> TpaEndCategory.NONE;
        };
    TpaFoulCategory foul =
        "P".equals(p[7])
            ? TpaFoulCategory.POCKET_FOUL
            : ("N".equals(p[7]) ? TpaFoulCategory.NO_HIT_FOUL : TpaFoulCategory.NONE);
    String flags = p[8];
    return new TpaInningEntry(
        Integer.parseInt(p[0]),
        Integer.parseInt(p[1]),
        Integer.parseInt(p[2]),
        Integer.parseInt(p[3]),
        Integer.parseInt(p[4]),
        "1".equals(p[5]),
        end,
        foul,
        null,
        flags.contains("n"),
        flags.contains("x"),
        flags.contains("p"),
        false,
        flags.contains("k"),
        false);
  }
}
