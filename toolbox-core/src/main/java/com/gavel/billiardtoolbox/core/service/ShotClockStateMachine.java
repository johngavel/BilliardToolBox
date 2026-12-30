/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.ShotClockAlertLevel;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.model.ShotClockPersistedState;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.ValidationUtils;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/**
 * Deterministic pure-Java state machine managing shot countdowns, 60s APA timeouts, per-rack
 * extensions, elapsed match timing, and process-death snapshot recovery using an injected {@link
 * Clock}.
 */
public final class ShotClockStateMachine {

  /** Immutable snapshot of the current shot/timeout clock state. */
  public record Snapshot(
      long remainingMillis,
      int remainingSeconds,
      boolean running,
      boolean timeoutMode,
      ShotClockAlertLevel alertLevel,
      int activePlayer,
      int p1ExtensionsUsedThisRack,
      int p2ExtensionsUsedThisRack,
      long matchElapsedMillis,
      boolean matchTimerRunning) {}

  private final Clock clock;
  private ShotClockConfig config;
  private int shotDurationSeconds;
  private long remainingMillis;
  private boolean running;
  private boolean timeoutMode;
  private long lastTickMillis;
  private int activePlayer = 1;
  private int p1ExtensionsUsed;
  private int p2ExtensionsUsed;
  private long matchElapsedMillis;
  private boolean matchTimerRunning;
  private long matchLastTickMillis;

  /**
   * Creates a state machine using the provided {@link Clock} and configuration.
   *
   * @param clock deterministic clock source
   * @param config initial shot clock configuration
   */
  public ShotClockStateMachine(Clock clock, ShotClockConfig config) {
    this.clock = Objects.requireNonNull(clock, "clock");
    this.config = Objects.requireNonNull(config, "config");
    this.shotDurationSeconds = config.defaultShotSeconds();
    this.remainingMillis = (long) shotDurationSeconds * ToolboxConstants.MILLIS_PER_SECOND;
    long now = clock.millis();
    this.lastTickMillis = now;
    this.matchLastTickMillis = now;
  }

  /**
   * Updates timer configuration cleanly without losing active player state, paused mid-shot
   * countdowns, or custom presets.
   *
   * @param updated new configuration
   */
  public void updateConfig(ShotClockConfig updated) {
    syncTimers();
    Objects.requireNonNull(updated, "updated");
    int oldDefault = this.config.defaultShotSeconds();
    this.config = updated;
    if (updated.defaultShotSeconds() != oldDefault && shotDurationSeconds == oldDefault) {
      this.shotDurationSeconds = updated.defaultShotSeconds();
      if (!running
          && !timeoutMode
          && remainingMillis == (long) oldDefault * ToolboxConstants.MILLIS_PER_SECOND) {
        this.remainingMillis = (long) shotDurationSeconds * ToolboxConstants.MILLIS_PER_SECOND;
      }
    }
  }

  /**
   * Resets match timer, per-rack extensions, and active shot duration back to {@code updated}
   * defaults (used when reloading after backup restore or clearing local data).
   *
   * @param updated reloaded configuration
   */
  public void resetToConfig(ShotClockConfig updated) {
    this.config = Objects.requireNonNull(updated, "updated");
    this.shotDurationSeconds = updated.defaultShotSeconds();
    resetMatchTimer();
  }

  /** Returns the configured per-shot duration in seconds. */
  public int shotDurationSeconds() {
    return shotDurationSeconds;
  }

  /**
   * Selects a new base shot duration preset ({@code 20/30/45/60} or custom) and resets shot clock.
   *
   * @param seconds shot duration in seconds ({@code 10..180})
   */
  public void setShotDurationSeconds(int seconds) {
    syncTimers();
    if (seconds < ToolboxConstants.MIN_SHOT_SECONDS
        || seconds > ToolboxConstants.MAX_SHOT_SECONDS) {
      throw new IllegalArgumentException("Shot duration out of range: " + seconds);
    }
    this.shotDurationSeconds = seconds;
    this.timeoutMode = false;
    this.running = false;
    this.remainingMillis = (long) seconds * ToolboxConstants.MILLIS_PER_SECOND;
  }

  /** Starts or resumes both the shot/timeout clock and elapsed match timer. */
  public void start() {
    syncTimers();
    long now = clock.millis();
    if (remainingMillis <= 0) {
      remainingMillis =
          (long) (timeoutMode ? config.timeoutSeconds() : shotDurationSeconds)
              * ToolboxConstants.MILLIS_PER_SECOND;
    }
    this.running = true;
    this.lastTickMillis = now;
    if (!matchTimerRunning) {
      this.matchTimerRunning = true;
      this.matchLastTickMillis = now;
    }
  }

  /** Pauses the shot/timeout countdown while preserving remaining milliseconds. */
  public void pause() {
    syncTimers();
    this.running = false;
  }

  /** Resets the clock back to standard shot mode and duration, stopping countdown. */
  public void resetShot() {
    syncTimers();
    this.timeoutMode = false;
    this.running = false;
    this.remainingMillis = (long) shotDurationSeconds * ToolboxConstants.MILLIS_PER_SECOND;
  }

  /** Switches immediately to the 60s coaching timeout countdown and starts ticking. */
  public void startCoachingTimeout() {
    syncTimers();
    this.timeoutMode = true;
    this.remainingMillis = (long) config.timeoutSeconds() * ToolboxConstants.MILLIS_PER_SECOND;
    this.running = true;
    this.lastTickMillis = clock.millis();
    if (!matchTimerRunning) {
      this.matchTimerRunning = true;
      this.matchLastTickMillis = this.lastTickMillis;
    }
  }

  /**
   * Grants a shot extension for the active player when permitted ({@code 1/rack} by default or
   * unlimited practice setting; disabled during timeout mode).
   *
   * @return true if the extension was applied
   */
  public boolean grantExtension() {
    syncTimers();
    if (timeoutMode) {
      return false;
    }
    int used = activePlayer == 1 ? p1ExtensionsUsed : p2ExtensionsUsed;
    if (!config.unlimitedPracticeExtensions() && used >= 1) {
      return false;
    }
    if (activePlayer == 1) {
      p1ExtensionsUsed++;
    } else {
      p2ExtensionsUsed++;
    }
    remainingMillis += (long) config.extensionSeconds() * ToolboxConstants.MILLIS_PER_SECOND;
    return true;
  }

  /**
   * Advances turn to the other player and resets the shot clock to paused/ready when {@code
   * autoResetOnTurnChange} is enabled.
   */
  public void onTurnAdvanced() {
    syncTimers();
    activePlayer = activePlayer == 1 ? 2 : 1;
    if (config.autoResetOnTurnChange()) {
      timeoutMode = false;
      running = false;
      remainingMillis = (long) shotDurationSeconds * ToolboxConstants.MILLIS_PER_SECOND;
    }
  }

  /**
   * Synchronizes active player to {@code player} and resets the shot clock to paused full duration
   * (used when undoing a turn change or lag resolution in Scorekeeper).
   *
   * @param player active player ({@code 1} or {@code 2})
   */
  public void syncActivePlayerAndResetShot(int player) {
    int validated = ValidationUtils.requirePlayerNumber(player, "player");
    syncTimers();
    this.activePlayer = validated;
    resetShot();
  }

  /** Resets per-rack extension counts and returns to shot mode. */
  public void onNewRack() {
    syncTimers();
    p1ExtensionsUsed = 0;
    p2ExtensionsUsed = 0;
    resetShot();
  }

  /** Resets elapsed match timer to zero and stops all timers. */
  public void resetMatchTimer() {
    this.matchElapsedMillis = 0;
    this.matchTimerRunning = false;
    this.p1ExtensionsUsed = 0;
    this.p2ExtensionsUsed = 0;
    this.activePlayer = 1;
    resetShot();
  }

  /** Starts the elapsed match timer independently of whether the per-shot countdown is running. */
  public void startMatchTimer() {
    syncTimers();
    if (!matchTimerRunning) {
      this.matchTimerRunning = true;
      this.matchLastTickMillis = clock.millis();
    }
  }

  /**
   * Captures an atomic anchor-timestamped snapshot for persistence across process death.
   *
   * @return persisted timer state
   */
  public ShotClockPersistedState toPersistedState() {
    syncTimers();
    Instant now = clock.instant();
    return new ShotClockPersistedState(
        shotDurationSeconds,
        remainingMillis,
        running,
        timeoutMode,
        now,
        activePlayer,
        p1ExtensionsUsed,
        p2ExtensionsUsed,
        matchElapsedMillis,
        matchTimerRunning,
        now);
  }

  /**
   * Restores timer state after process death by applying elapsed delta from UTC anchor timestamps.
   *
   * @param saved previously persisted timer state (null is a no-op)
   */
  public void restore(ShotClockPersistedState saved) {
    if (saved == null) {
      return;
    }
    long now = clock.millis();
    this.shotDurationSeconds = saved.shotDurationSeconds();
    this.timeoutMode = saved.timeoutMode();
    this.activePlayer = saved.activePlayer();
    this.p1ExtensionsUsed = saved.p1ExtensionsUsed();
    this.p2ExtensionsUsed = saved.p2ExtensionsUsed();

    long shotDelta = Math.max(0L, now - saved.shotAnchorInstant().toEpochMilli());
    if (saved.running()) {
      this.remainingMillis = Math.max(0L, saved.remainingMillisAtAnchor() - shotDelta);
      this.running = this.remainingMillis > 0L;
    } else {
      this.remainingMillis = saved.remainingMillisAtAnchor();
      this.running = false;
    }
    this.lastTickMillis = now;

    long matchDelta = Math.max(0L, now - saved.matchAnchorInstant().toEpochMilli());
    this.matchTimerRunning = saved.matchTimerRunning();
    this.matchElapsedMillis =
        saved.matchTimerRunning()
            ? saved.matchElapsedMillisAtAnchor() + matchDelta
            : saved.matchElapsedMillisAtAnchor();
    this.matchLastTickMillis = now;
  }

  /**
   * Evaluates current remaining time, alert level, and match elapsed time from {@link Clock}.
   *
   * @return deterministic clock snapshot
   */
  public Snapshot snapshot() {
    syncTimers();
    int secs = (int) Math.ceil((double) remainingMillis / ToolboxConstants.MILLIS_PER_SECOND);
    ShotClockAlertLevel level = resolveAlertLevel(secs);
    return new Snapshot(
        remainingMillis,
        Math.max(0, secs),
        running,
        timeoutMode,
        level,
        activePlayer,
        p1ExtensionsUsed,
        p2ExtensionsUsed,
        matchElapsedMillis,
        matchTimerRunning);
  }

  private void syncTimers() {
    long now = clock.millis();
    if (running) {
      long delta = Math.max(0L, now - lastTickMillis);
      remainingMillis = Math.max(0L, remainingMillis - delta);
      lastTickMillis = now;
      if (remainingMillis == 0L) {
        running = false;
      }
    }
    if (matchTimerRunning) {
      long mDelta = Math.max(0L, now - matchLastTickMillis);
      matchElapsedMillis += mDelta;
      matchLastTickMillis = now;
    }
  }

  private ShotClockAlertLevel resolveAlertLevel(int secs) {
    if (remainingMillis <= 0L) {
      return ShotClockAlertLevel.EXPIRED;
    }
    if (secs <= config.criticalSeconds()) {
      return ShotClockAlertLevel.CRITICAL;
    }
    if (secs <= config.warningSeconds()) {
      return ShotClockAlertLevel.WARNING;
    }
    return ShotClockAlertLevel.NORMAL;
  }
}
