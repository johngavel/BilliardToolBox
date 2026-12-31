/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.app;

import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatDelegate;
import com.gavel.billiardtoolbox.android.service.TimerController;
import com.gavel.billiardtoolbox.core.model.ActiveMatchState;
import com.gavel.billiardtoolbox.core.model.AppSettings;
import com.gavel.billiardtoolbox.core.model.ThemePreference;
import com.gavel.billiardtoolbox.core.model.TpaAction;
import com.gavel.billiardtoolbox.core.service.BackupRestoreService;
import com.gavel.billiardtoolbox.core.service.BreakLogService;
import com.gavel.billiardtoolbox.core.service.DrillStatsService;
import com.gavel.billiardtoolbox.core.service.MatchScoringService;
import com.gavel.billiardtoolbox.core.service.PlayerProfileService;
import com.gavel.billiardtoolbox.core.service.PracticeAnalyticsService;
import com.gavel.billiardtoolbox.core.service.RulesCatalog;
import com.gavel.billiardtoolbox.core.service.TpaSessionService;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import com.gavel.billiardtoolbox.core.storage.SeedData;
import java.io.IOException;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** Application container wiring local storage, pure-Java services, settings, and timers. */
public class BilliardToolBoxApp extends Application {

  /** Immutable token-tagged SAF export payload snapshot. */
  public record PendingExport(long token, String payload) {}

  private static final int MAX_TAB_INDEX = 4;
  private static final int DRILL_DRAFT_LEN = 4;

  private final Clock clock = Clock.systemDefaultZone();
  private final Handler mainHandler = new Handler(Looper.getMainLooper());
  private final Map<String, int[]> drillDrafts = new HashMap<>();
  private Executor ioExecutor = Executors.newSingleThreadExecutor();
  private AndroidPaths paths;
  private DiagnosticLogManager logger;
  private LocalRepository repository;
  private PlayerProfileService playerService;
  private MatchScoringService matchService;
  private TpaSessionService tpaService;
  private BreakLogService breakLogService;
  private DrillStatsService drillService;
  private PracticeAnalyticsService analyticsService;
  private BackupRestoreService backupService;
  private RulesCatalog rulesCatalog;
  private TimerController timerController;
  private AppSettings settings;
  private final java.util.concurrent.atomic.AtomicReference<PendingExport> pendingExport =
      new java.util.concurrent.atomic.AtomicReference<>(new PendingExport(0L, ""));
  private final java.util.concurrent.atomic.AtomicLong exportToken =
      new java.util.concurrent.atomic.AtomicLong();

  @Override
  public void onCreate() {
    super.onCreate();
    paths = new AndroidPaths(this);
    logger = new DiagnosticLogManager(paths.logFile(), clock);
    repository = new LocalRepository(paths.dataDir());
    initializeServices();
    applyTheme(settings.themePreference());
    logger.log("INFO", "BilliardToolBox initialized");
  }

  private void initializeServices() {
    try {
      settings = repository.loadSettings(clock.instant());
    } catch (IOException ex) {
      logger.log("ERROR", "Failed loading settings, falling back to defaults: " + ex.getMessage());
      settings = AppSettings.defaults(clock.instant());
    }
    playerService = new PlayerProfileService(repository, clock);
    breakLogService = new BreakLogService(repository, clock);
    drillService = new DrillStatsService(repository, clock);
    analyticsService = new PracticeAnalyticsService(repository, clock);
    backupService = new BackupRestoreService(repository, clock);
    rulesCatalog = new RulesCatalog();
    try {
      matchService = new MatchScoringService(repository, clock);
      tpaService = new TpaSessionService(repository, clock);
    } catch (IOException ex) {
      logger.log("ERROR", "Failed initializing scoring services: " + ex.getMessage());
      throw new IllegalStateException("Unable to initialize scoring storage", ex);
    }
    if (timerController == null) {
      timerController =
          new TimerController(this, clock, settings.shotClockConfig(), repository, logger);
    } else {
      timerController.reloadFromStorage(settings.shotClockConfig());
    }
  }

  public static BilliardToolBoxApp from(Context context) {
    return (BilliardToolBoxApp) context.getApplicationContext();
  }

  public Clock clock() {
    return clock;
  }

  public DiagnosticLogManager logger() {
    return logger;
  }

  public LocalRepository repository() {
    return repository;
  }

  public PlayerProfileService playerService() {
    return playerService;
  }

  public MatchScoringService matchService() {
    return matchService;
  }

  public TpaSessionService tpaService() {
    return tpaService;
  }

  public BreakLogService breakLogService() {
    return breakLogService;
  }

  public DrillStatsService drillService() {
    return drillService;
  }

  public PracticeAnalyticsService analyticsService() {
    return analyticsService;
  }

  public BackupRestoreService backupService() {
    return backupService;
  }

  public RulesCatalog rulesCatalog() {
    return rulesCatalog;
  }

  public TimerController timerController() {
    return timerController;
  }

  public AppSettings settings() {
    return settings;
  }

  public PendingExport pendingExport() {
    return pendingExport.get();
  }

  public String pendingExportPayload() {
    return pendingExport.get().payload();
  }

  public long setPendingExportPayload(String payload) {
    long token = exportToken.incrementAndGet();
    pendingExport.set(new PendingExport(token, payload == null ? "" : payload));
    return token;
  }

  public long currentExportToken() {
    return pendingExport.get().token();
  }

  public boolean clearPendingExportPayloadIfTokenMatches(long token) {
    PendingExport current = pendingExport.get();
    return current.token() == token
        && pendingExport.compareAndSet(current, new PendingExport(token, ""));
  }

  public void runIo(Runnable task) {
    ioExecutor.execute(task);
  }

  public void runOnMain(Runnable task) {
    if (Looper.myLooper() == Looper.getMainLooper()) {
      task.run();
    } else {
      mainHandler.post(task);
    }
  }

  public void setIoExecutorForTesting(Executor executor) {
    this.ioExecutor = executor == null ? Executors.newSingleThreadExecutor() : executor;
  }

  public int[] getOrCreateDrillDraft(String drillId) {
    return drillDrafts.computeIfAbsent(drillId, k -> new int[DRILL_DRAFT_LEN]);
  }

  public void clearDrillDraft(String drillId) {
    drillDrafts.remove(drillId);
  }

  public void updateSettings(AppSettings updated) throws IOException {
    repository.saveSettings(updated);
    this.settings = updated;
    timerController.updateConfig(updated.shotClockConfig());
    applyTheme(updated.themePreference());
  }

  public void recordLastTabIndex(int index) {
    int clamped = Math.max(0, Math.min(MAX_TAB_INDEX, index));
    if (settings.lastActiveTabIndex() == clamped) {
      return;
    }
    AppSettings updated =
        new AppSettings(
            settings.themePreference(),
            settings.defaultStartupTab(),
            clamped,
            settings.defaultTableSize(),
            settings.keepScreenOn(),
            settings.shotClockConfig(),
            clock.instant());
    try {
      repository.saveSettings(updated);
      this.settings = updated;
    } catch (IOException ex) {
      logger.log("WARN", "Unable to persist last tab index: " + ex.getMessage());
    }
  }

  public void reloadAfterRestore() {
    initializeServices();
    applyTheme(settings.themePreference());
    logger.log("INFO", "Reloaded local repository after backup restore");
  }

  public void clearAllData() throws IOException {
    repository.saveActiveMatch(ActiveMatchState.empty());
    repository.saveMatchHistory(List.of());
    repository.saveActiveTpa(TpaAction.ActiveTpaState.empty());
    repository.saveTpaHistory(List.of());
    repository.saveBreakLogs(List.of());
    repository.saveDrillSessions(List.of());
    repository.saveDrills(SeedData.builtInDrills(clock.instant()));
    repository.savePlayers(List.of());
    repository.saveTimerState(null);
    AppSettings defaults = AppSettings.defaults(clock.instant());
    repository.saveSettings(defaults);
    initializeServices();
    applyTheme(settings.themePreference());
    logger.log("INFO", "Cleared all local user data");
  }

  public static void applyTheme(ThemePreference preference) {
    int mode =
        switch (preference) {
          case LIGHT -> AppCompatDelegate.MODE_NIGHT_NO;
          case DARK -> AppCompatDelegate.MODE_NIGHT_YES;
          case SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        };
    AppCompatDelegate.setDefaultNightMode(mode);
  }
}
