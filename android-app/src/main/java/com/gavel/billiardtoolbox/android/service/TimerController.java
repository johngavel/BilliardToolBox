/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.service;

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import com.gavel.billiardtoolbox.android.app.DiagnosticLogManager;
import com.gavel.billiardtoolbox.core.model.ShotClockAlertLevel;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.service.ShotClockStateMachine;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Drives {@link ShotClockStateMachine} ticks, non-interrupting audio/haptic threshold alerts, and
 * UI listeners cleanly on the Android main thread.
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
          if (snap.running()) {
            handler.postDelayed(this, TICK_INTERVAL_MS);
          }
        }
      };

  public TimerController(
      Context context, Clock clock, ShotClockConfig config, DiagnosticLogManager logger) {
    this.context = context.getApplicationContext();
    this.config = config;
    this.logger = logger;
    this.stateMachine = new ShotClockStateMachine(clock, config);
  }

  public void addListener(Listener listener) {
    if (listener != null && !listeners.contains(listener)) {
      listeners.add(listener);
      listener.onTimerTick(stateMachine.snapshot());
    }
  }

  public void removeListener(Listener listener) {
    listeners.remove(listener);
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
    notifyListeners(stateMachine.snapshot());
  }

  public void setShotDurationSeconds(int seconds) {
    stateMachine.setShotDurationSeconds(seconds);
    lastCueLevel = ShotClockAlertLevel.NORMAL;
    handler.removeCallbacks(tickRunnable);
    notifyListeners(stateMachine.snapshot());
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
    handler.removeCallbacks(tickRunnable);
    handler.post(tickRunnable);
  }

  public void pause() {
    stateMachine.pause();
    handler.removeCallbacks(tickRunnable);
    notifyListeners(stateMachine.snapshot());
  }

  public void resetShot() {
    stateMachine.resetShot();
    lastCueLevel = ShotClockAlertLevel.NORMAL;
    handler.removeCallbacks(tickRunnable);
    notifyListeners(stateMachine.snapshot());
  }

  public void startCoachingTimeout() {
    stateMachine.startCoachingTimeout();
    lastCueLevel = ShotClockAlertLevel.NORMAL;
    handler.removeCallbacks(tickRunnable);
    handler.post(tickRunnable);
  }

  public boolean grantExtension() {
    boolean ok = stateMachine.grantExtension();
    notifyListeners(stateMachine.snapshot());
    return ok;
  }

  public void onTurnAdvanced() {
    stateMachine.onTurnAdvanced();
    lastCueLevel = ShotClockAlertLevel.NORMAL;
    handler.removeCallbacks(tickRunnable);
    notifyListeners(stateMachine.snapshot());
  }

  public void onNewRack() {
    stateMachine.onNewRack();
    lastCueLevel = ShotClockAlertLevel.NORMAL;
    handler.removeCallbacks(tickRunnable);
    notifyListeners(stateMachine.snapshot());
  }

  private void notifyListeners(ShotClockStateMachine.Snapshot snap) {
    for (Listener listener : listeners) {
      listener.onTimerTick(snap);
    }
  }

  private void maybeTriggerCue(ShotClockStateMachine.Snapshot snap) {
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
            case WARNING -> ToneGenerator.TONE_PROP_BEEP;
            case NORMAL -> ToneGenerator.TONE_PROP_BEEP;
          };
      int duration = level == ShotClockAlertLevel.EXPIRED ? EXPIRE_TONE_MS : WARN_TONE_MS;
      toneGenerator.startTone(tone, duration);
    } catch (RuntimeException ex) {
      logger.log("WARN", "Audio cue skipped: " + ex.getMessage());
    }
  }

  private void pulseHaptic(int durationMs) {
    try {
      Vibrator vibrator = context.getSystemService(Vibrator.class);
      if (vibrator == null || !vibrator.hasVibrator()) {
        return;
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(
            VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE));
      }
    } catch (RuntimeException ex) {
      logger.log("WARN", "Haptic cue skipped: " + ex.getMessage());
    }
  }
}
