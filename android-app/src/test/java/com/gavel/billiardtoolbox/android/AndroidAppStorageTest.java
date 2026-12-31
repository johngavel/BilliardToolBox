/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import com.gavel.billiardtoolbox.android.app.AndroidPaths;
import com.gavel.billiardtoolbox.android.app.DiagnosticLogManager;
import com.gavel.billiardtoolbox.android.service.TimerController;
import com.gavel.billiardtoolbox.core.model.ShotClockAlertLevel;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Tests Android storage paths, rotating diagnostic logs, and shot clock controller state. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AndroidAppStorageTest {

  @Test
  public void pathsAndLoggerPersistEntriesCleanly() {
    Context ctx = RuntimeEnvironment.getApplication();
    AndroidPaths paths = new AndroidPaths(ctx);
    assertTrue(paths.logFile().endsWith("logs/billiardtoolbox.log"));

    Clock fixed = Clock.fixed(Instant.parse("2026-12-31T09:00:00Z"), ZoneOffset.UTC);
    DiagnosticLogManager logger = new DiagnosticLogManager(paths.logFile(), fixed);
    logger.log("INFO", "Robolectric storage check");
    assertTrue(Files.exists(paths.logFile()));
    String content = logger.readAll();
    assertTrue(content.contains("2026-12-31T09:00:00Z [INFO] Robolectric storage check"));
  }

  @Test
  public void timerControllerSupportsTimeoutAndPresets() {
    Context ctx = RuntimeEnvironment.getApplication();
    AndroidPaths paths = new AndroidPaths(ctx);
    DiagnosticLogManager logger = new DiagnosticLogManager(paths.logFile());
    Clock clock = Clock.fixed(Instant.parse("2026-12-22T12:00:00Z"), ZoneOffset.UTC);

    TimerController controller =
        new TimerController(ctx, clock, ShotClockConfig.defaults(), logger);
    controller.setShotDurationSeconds(45);
    assertEquals(45, controller.snapshot().remainingSeconds());
    assertEquals(ShotClockAlertLevel.NORMAL, controller.snapshot().alertLevel());

    controller.startCoachingTimeout();
    assertTrue(controller.snapshot().timeoutMode());
    assertEquals(60, controller.snapshot().remainingSeconds());
    assertFalse(controller.grantExtension());
  }

  @Test
  public void timerControllerPersistsAcrossRecreationAndResetsMatchTimer() throws Exception {
    Context ctx = RuntimeEnvironment.getApplication();
    Path tempDir = Files.createTempDirectory("btb-timer-test");
    LocalRepository repo = new LocalRepository(tempDir);
    DiagnosticLogManager logger = new DiagnosticLogManager(tempDir.resolve("test.log"));
    Clock t0 = Clock.fixed(Instant.parse("2026-12-22T12:00:00Z"), ZoneOffset.UTC);
    Clock t1 = Clock.fixed(Instant.parse("2026-12-22T12:00:15Z"), ZoneOffset.UTC);

    TimerController first = new TimerController(ctx, t0, ShotClockConfig.defaults(), repo, logger);
    first.start();
    TimerController second = new TimerController(ctx, t1, ShotClockConfig.defaults(), repo, logger);
    assertEquals(5, second.snapshot().remainingSeconds());
    assertEquals(15_000L, second.snapshot().matchElapsedMillis());

    second.resetMatchTimer();
    assertEquals(0L, second.snapshot().matchElapsedMillis());
    assertFalse(second.snapshot().matchTimerRunning());
  }
}
