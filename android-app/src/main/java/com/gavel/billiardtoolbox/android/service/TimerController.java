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
  private static final int WARN_TONE_MS = 140;
  private static final int EXPIRE_TONE_MS = 450;

  private final Context context;
  private final DiagnosticLogManager logger;
  private final LocalRepository repository;
  private final ShotClockStateMachine stateMachine;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final List<Listener> listeners = new CopyOnWriteArrayList<>();

  private ShotClockConfig config;
  private ShotClockAlertLevel lastCueLevel = ShotClockAlertLevel.NORMAL;
  private ToneGenerator toneGenerator;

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
    lastCueLevel = stateMachine.snapshot().alertLevel();
    persistState();
    syncTickerAndNotify();
  }

  public void reloadFromStorage(ShotClockConfig updated) {
    this.config = updated;
    stateMachine.resetToConfig(updated);
    lastCueLevel = ShotClockAlertLevel.NORMAL;
    restoreFromStorage();
    syncTickerAndNotify();
  }

  public void release() {
    handler.removeCallbacks(tickRunnable);
    releaseToneGenerator();
  }

  public void setShotDurationSeconds(int seconds) {
    stateMachine.setShotDurationSeconds(seconds);
    lastCueLevel = ShotClockAlertLevel.NORMAL;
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
    stateMachine.start();
    lastCueLevel = stateMachine.snapshot().alertLevel();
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
    lastCueLevel = ShotClockAlertLevel.NORMAL;
    persistState();
    syncTickerAndNotify();
  }

  public void resetMatchTimer() {
    stateMachine.resetMatchTimer();
    lastCueLevel = ShotClockAlertLevel.NORMAL;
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
    lastCueLevel = ShotClockAlertLevel.NORMAL;
    persistState();
    syncTickerAndNotify();
  }

  public boolean grantExtension() {
    boolean ok = stateMachine.grantExtension();
    if (ok) {
      lastCueLevel = stateMachine.snapshot().alertLevel();
      persistState();
    }
    syncTickerAndNotify();
    return ok;
  }

  public void onTurnAdvanced() {
    stateMachine.onTurnAdvanced();
    lastCueLevel = stateMachine.snapshot().alertLevel();
    persistState();
    syncTickerAndNotify();
  }

  public void onNewRack() {
    stateMachine.onNewRack();
    lastCueLevel = ShotClockAlertLevel.NORMAL;
    persistState();
    syncTickerAndNotify();
  }

  private void restoreFromStorage() {
    if (repository == null) {
      return;
    }
    try {
      ShotClockPersistedState saved = repository.loadTimerState();
      if (saved != null) {
        stateMachine.restore(saved);
        lastCueLevel = stateMachine.snapshot().alertLevel();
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

  private void maybeTriggerCue(ShotClockStateMachine.Snapshot snap) {
    if (!snap.running() && snap.alertLevel() != ShotClockAlertLevel.EXPIRED) {
      return;
    }
    ShotClockAlertLevel current = snap.alertLevel();
    if (current == lastCueLevel || current == ShotClockAlertLevel.NORMAL) {
      lastCueLevel = current;
      return;
    }
    lastCueLevel = current;
    if (config.soundEnabled()) {
      playCueSound(current);
    }
    if (config.hapticEnabled()) {
      pulseHaptic(current == ShotClockAlertLevel.EXPIRED ? EXPIRE_TONE_MS : WARN_TONE_MS);
    }
  }

  private void playCueSound(ShotClockAlertLevel level) {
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
      int duration = level == ShotClockAlertLevel.EXPIRED ? EXPIRE_TONE_MS : WARN_TONE_MS;
      toneGenerator.startTone(tone, duration);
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
