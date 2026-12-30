/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.service;

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import com.gavel.billiardtoolbox.android.app.DiagnosticLogManager;
import com.gavel.billiardtoolbox.core.model.ShotClockAlertLevel;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.model.ShotClockPersistedState;
import com.gavel.billiardtoolbox.core.service.ShotClockStateMachine;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Drives {@link ShotClockStateMachine} ticks, anchor-timestamped persistence across process death,
 * non-interrupting audio/haptic threshold alerts, and UI listeners cleanly on the main thread.
 */
public final class TimerController {

  /** Listener notified on shot/timeout/match timer ticks or state transitions. */
  public interface Listener {
    void onTimerTick(ShotClockStateMachine.Snapshot snapshot);
  }

  private static final long TICK_INTERVAL_MS = 200L;
  private static final int TONE_VOLUME = 75;
  private static final int TICK_TONE_MS = 90;
  private static final int WARN_TONE_MS = 140;
  private static final int EXPIRE_TONE_MS = 450;
  private static final int NO_CUE_SECOND = -1;

  private final Context context;
  private final DiagnosticLogManager logger;
  private final LocalRepository repository;
  private final ShotClockStateMachine stateMachine;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final List<Listener> listeners = new CopyOnWriteArrayList<>();

  private ShotClockConfig config;
  private ShotClockAlertLevel lastCueLevel = ShotClockAlertLevel.NORMAL;
  private int lastCueSecond = NO_CUE_SECOND;
  private ToneGenerator toneGenerator;
  private java.util.function.BiConsumer<ShotClockAlertLevel, Integer> cueObserverForTest;

  private final Runnable tickRunnable =
      new Runnable() {
        @Override
        public void run() {
          ShotClockStateMachine.Snapshot snap = stateMachine.snapshot();
          maybeTriggerCue(snap);
          notifyListeners(snap);
          if (snap.running() || snap.matchTimerRunning()) {
            handler.postDelayed(this, TICK_INTERVAL_MS);
          }
        }
      };

  public TimerController(
      Context context, Clock clock, ShotClockConfig config, DiagnosticLogManager logger) {
    this(context, clock, config, null, logger);
  }

  public TimerController(
      Context context,
      Clock clock,
      ShotClockConfig config,
      LocalRepository repository,
      DiagnosticLogManager logger) {
    this.context = context.getApplicationContext();
    this.config = config;
    this.repository = repository;
    this.logger = logger;
    this.stateMachine = new ShotClockStateMachine(clock, config);
    restoreFromStorage();
  }

  public void addListener(Listener listener) {
    if (listener != null && !listeners.contains(listener)) {
      listeners.add(listener);
      listener.onTimerTick(stateMachine.snapshot());
      syncTicker();
    }
  }

  public void removeListener(Listener listener) {
    listeners.remove(listener);
    if (listeners.isEmpty()) {
      releaseToneGenerator();
    }
  }

  public ShotClockStateMachine.Snapshot snapshot() {
    return stateMachine.snapshot();
  }

  public ShotClockConfig config() {
    return config;
  }

  public void updateConfig(ShotClockConfig updated) {
    this.config = updated;
    stateMachine.updateConfig(updated);
    syncCueMarkers(stateMachine.snapshot());
    persistState();
    syncTickerAndNotify();
  }

  public void reloadFromStorage(ShotClockConfig updated) {
    this.config = updated;
    stateMachine.resetToConfig(updated);
    resetCueMarkers();
    restoreFromStorage();
    syncTickerAndNotify();
  }

  public void release() {
    handler.removeCallbacks(tickRunnable);
    releaseToneGenerator();
  }

  public void setShotDurationSeconds(int seconds) {
    stateMachine.setShotDurationSeconds(seconds);
    resetCueMarkers();
    persistState();
    syncTickerAndNotify();
  }

  public void toggleStartPause() {
    if (stateMachine.snapshot().running()) {
      pause();
    } else {
      start();
    }
  }

  public void start() {
    ShotClockStateMachine.Snapshot before = stateMachine.snapshot();
    long fullMs =
        (long)
                (before.timeoutMode()
                    ? config().timeoutSeconds()
                    : stateMachine.shotDurationSeconds())
            * com.gavel.billiardtoolbox.core.model.ToolboxConstants.MILLIS_PER_SECOND;
    boolean freshStart = before.remainingMillis() <= 0L || before.remainingMillis() >= fullMs;
    stateMachine.start();
    if (freshStart) {
      syncCueMarkers(stateMachine.snapshot());
    }
    persistState();
    syncTickerAndNotify();
  }

  public void pause() {
    stateMachine.pause();
    persistState();
    syncTickerAndNotify();
  }

  public void resetShot() {
    stateMachine.resetShot();
    resetCueMarkers();
    persistState();
    syncTickerAndNotify();
  }

  public void resetMatchTimer() {
    stateMachine.resetMatchTimer();
    resetCueMarkers();
    persistState();
    syncTickerAndNotify();
  }

  public void startMatchTimer() {
    stateMachine.startMatchTimer();
    persistState();
    syncTickerAndNotify();
  }

  public void startCoachingTimeout() {
    stateMachine.startCoachingTimeout();
    resetCueMarkers();
    persistState();
    syncTickerAndNotify();
  }

  public boolean grantExtension() {
    boolean ok = stateMachine.grantExtension();
    if (ok) {
      syncCueMarkers(stateMachine.snapshot());
      persistState();
    }
    syncTickerAndNotify();
    return ok;
  }

  public void onTurnAdvanced() {
    stateMachine.onTurnAdvanced();
    syncCueMarkers(stateMachine.snapshot());
    persistState();
    syncTickerAndNotify();
  }

  public void syncActivePlayerAndResetShot(int player) {
    stateMachine.syncActivePlayerAndResetShot(player);
    resetCueMarkers();
    persistState();
    syncTickerAndNotify();
  }

  public void onNewRack() {
    stateMachine.onNewRack();
    resetCueMarkers();
    persistState();
    syncTickerAndNotify();
  }

  public void setCueObserverForTest(
      java.util.function.BiConsumer<ShotClockAlertLevel, Integer> observer) {
    this.cueObserverForTest = observer;
  }

  public void evaluateCueForTest() {
    maybeTriggerCue(stateMachine.snapshot());
  }

  private void restoreFromStorage() {
    if (repository == null) {
      return;
    }
    try {
      ShotClockPersistedState saved = repository.loadTimerState();
      if (saved != null) {
        stateMachine.restore(saved);
        syncCueMarkers(stateMachine.snapshot());
        syncTicker();
      }
    } catch (IOException ex) {
      logger.log("WARN", "Unable to restore timer state: " + ex.getMessage());
    }
  }

  private void persistState() {
    if (repository == null) {
      return;
    }
    try {
      repository.saveTimerState(stateMachine.toPersistedState());
    } catch (IOException ex) {
      logger.log("WARN", "Unable to persist timer state: " + ex.getMessage());
    }
  }

  private void syncTickerAndNotify() {
    syncTicker();
    notifyListeners(stateMachine.snapshot());
  }

  private void syncTicker() {
    handler.removeCallbacks(tickRunnable);
    ShotClockStateMachine.Snapshot snap = stateMachine.snapshot();
    if (snap.running() || snap.matchTimerRunning()) {
      handler.postDelayed(tickRunnable, TICK_INTERVAL_MS);
    }
  }

  private void notifyListeners(ShotClockStateMachine.Snapshot snap) {
    for (Listener listener : listeners) {
      listener.onTimerTick(snap);
    }
  }

  private void syncCueMarkers(ShotClockStateMachine.Snapshot snap) {
    lastCueLevel = snap.alertLevel();
    lastCueSecond =
        snap.alertLevel() == ShotClockAlertLevel.CRITICAL ? snap.remainingSeconds() : NO_CUE_SECOND;
  }

  private void resetCueMarkers() {
    lastCueLevel = ShotClockAlertLevel.NORMAL;
    lastCueSecond = NO_CUE_SECOND;
  }

  private void maybeTriggerCue(ShotClockStateMachine.Snapshot snap) {
    if (!snap.running() && snap.alertLevel() != ShotClockAlertLevel.EXPIRED) {
      return;
    }
    ShotClockAlertLevel current = snap.alertLevel();
    if (current == ShotClockAlertLevel.NORMAL) {
      resetCueMarkers();
    } else if (current == ShotClockAlertLevel.CRITICAL) {
      triggerCriticalCue(snap);
    } else if (current != lastCueLevel) {
      lastCueLevel = current;
      lastCueSecond = current == ShotClockAlertLevel.EXPIRED ? 0 : NO_CUE_SECOND;
      int ms = current == ShotClockAlertLevel.EXPIRED ? EXPIRE_TONE_MS : WARN_TONE_MS;
      fireCue(current, snap.remainingSeconds(), ms);
    }
  }

  private void triggerCriticalCue(ShotClockStateMachine.Snapshot snap) {
    lastCueLevel = ShotClockAlertLevel.CRITICAL;
    int sec = snap.remainingSeconds();
    if (sec > 0 && sec != lastCueSecond) {
      lastCueSecond = sec;
      fireCue(ShotClockAlertLevel.CRITICAL, sec, TICK_TONE_MS);
    }
  }

  private void fireCue(ShotClockAlertLevel level, int remainingSeconds, int durationMs) {
    if (cueObserverForTest != null) {
      cueObserverForTest.accept(level, remainingSeconds);
    }
    if (config.soundEnabled()) {
      playCueSound(level, durationMs);
    }
    if (config.hapticEnabled()) {
      pulseHaptic(durationMs);
    }
  }

  private void playCueSound(ShotClockAlertLevel level, int durationMs) {
    try {
      if (toneGenerator == null) {
        toneGenerator = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, TONE_VOLUME);
      }
      int tone =
          switch (level) {
            case EXPIRED -> ToneGenerator.TONE_PROP_BEEP2;
            case CRITICAL -> ToneGenerator.TONE_PROP_ACK;
            case WARNING, NORMAL -> ToneGenerator.TONE_PROP_BEEP;
          };
      toneGenerator.startTone(tone, durationMs);
    } catch (RuntimeException ex) {
      releaseToneGenerator();
      logger.log("WARN", "Audio cue skipped: " + ex.getMessage());
    }
  }

  private void releaseToneGenerator() {
    if (toneGenerator != null) {
      try {
        toneGenerator.release();
      } catch (RuntimeException ex) {
        logger.log("WARN", "ToneGenerator release warning: " + ex.getMessage());
      }
      toneGenerator = null;
    }
  }

  private void pulseHaptic(int durationMs) {
    try {
      Vibrator vibrator = context.getSystemService(Vibrator.class);
      if (vibrator == null || !vibrator.hasVibrator()) {
        return;
      }
      vibrator.vibrate(
          VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE));
    } catch (RuntimeException ex) {
      logger.log("WARN", "Haptic cue skipped: " + ex.getMessage());
    }
  }
}
