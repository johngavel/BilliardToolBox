/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Per-player scorecard state inside a {@link MatchRecord}. */
public record PlayerSlot(
    String profileId,
    String name,
    int skillLevel,
    int target,
    int score,
    int matchPoints,
    int defenses,
    int breakAndRuns,
    int snapWins,
    int timeoutsUsedThisRack) {

  /** Validates player slot invariants cleanly. */
  public PlayerSlot {
    name =
        ValidationUtils.requireSingleLine(
            name, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "PlayerSlot.name");
    target = ValidationUtils.requirePositive(target, "PlayerSlot.target");
    score = ValidationUtils.requireNonNegative(score, "PlayerSlot.score");
    matchPoints = ValidationUtils.requireNonNegative(matchPoints, "PlayerSlot.matchPoints");
    defenses = ValidationUtils.requireNonNegative(defenses, "PlayerSlot.defenses");
    breakAndRuns = ValidationUtils.requireNonNegative(breakAndRuns, "PlayerSlot.breakAndRuns");
    snapWins = ValidationUtils.requireNonNegative(snapWins, "PlayerSlot.snapWins");
    timeoutsUsedThisRack =
        ValidationUtils.requireNonNegative(timeoutsUsedThisRack, "PlayerSlot.timeoutsUsedThisRack");
  }

  /**
   * Returns a copy with updated display name.
   *
   * @param updatedName new name
   * @return updated slot
   */
  public PlayerSlot withName(String updatedName) {
    return new PlayerSlot(
        profileId,
        updatedName,
        skillLevel,
        target,
        score,
        matchPoints,
        defenses,
        breakAndRuns,
        snapWins,
        timeoutsUsedThisRack);
  }

  /**
   * Returns a copy with updated score, B&amp;R, snap count, and timeout reset.
   *
   * @param newScore updated score
   * @param addBnr break-and-run delta
   * @param addSnap snap-win delta
   * @param resetTimeouts whether to reset per-rack timeouts to zero
   * @return updated slot
   */
  public PlayerSlot advanceRackWin(int newScore, int addBnr, int addSnap, boolean resetTimeouts) {
    return new PlayerSlot(
        profileId,
        name,
        skillLevel,
        target,
        newScore,
        matchPoints,
        defenses,
        breakAndRuns + addBnr,
        snapWins + addSnap,
        resetTimeouts ? 0 : timeoutsUsedThisRack);
  }

  /**
   * Returns a copy with updated score and APA match points.
   *
   * @param newScore updated ball score
   * @param newMatchPoints updated 20-0 match points
   * @return updated slot
   */
  public PlayerSlot withScoreAndMatchPoints(int newScore, int newMatchPoints) {
    return new PlayerSlot(
        profileId,
        name,
        skillLevel,
        target,
        newScore,
        newMatchPoints,
        defenses,
        breakAndRuns,
        snapWins,
        timeoutsUsedThisRack);
  }

  /**
   * Returns a copy with updated skill level and target points/racks.
   *
   * @param newSl updated skill level
   * @param newTarget updated target
   * @return updated slot
   */
  public PlayerSlot withSkillAndTarget(int newSl, int newTarget) {
    return new PlayerSlot(
        profileId,
        name,
        newSl,
        newTarget,
        score,
        0,
        defenses,
        breakAndRuns,
        snapWins,
        timeoutsUsedThisRack);
  }

  /**
   * Returns a copy with incremented defense count.
   *
   * @return updated slot
   */
  public PlayerSlot incrementDefenses() {
    return new PlayerSlot(
        profileId,
        name,
        skillLevel,
        target,
        score,
        matchPoints,
        defenses + 1,
        breakAndRuns,
        snapWins,
        timeoutsUsedThisRack);
  }

  /**
   * Returns a copy with incremented timeout count.
   *
   * @return updated slot
   */
  public PlayerSlot incrementTimeouts() {
    return new PlayerSlot(
        profileId,
        name,
        skillLevel,
        target,
        score,
        matchPoints,
        defenses,
        breakAndRuns,
        snapWins,
        timeoutsUsedThisRack + 1);
  }

  /**
   * Returns a copy with defensive shots rolled back to {@code nextDefenses} and rack timeouts reset
   * to zero (used on APA 8-Ball stalemates).
   *
   * @param nextDefenses rolled-back defensive shot total
   * @return updated slot
   */
  public PlayerSlot withDefensesAndTimeoutReset(int nextDefenses) {
    return new PlayerSlot(
        profileId,
        name,
        skillLevel,
        target,
        score,
        matchPoints,
        nextDefenses,
        breakAndRuns,
        snapWins,
        0);
  }

  /**
   * Returns a copy with per-rack timeouts reset to zero (used on APA 9-Ball stalemates).
   *
   * @return updated slot
   */
  public PlayerSlot resetTimeouts() {
    return new PlayerSlot(
        profileId,
        name,
        skillLevel,
        target,
        score,
        matchPoints,
        defenses,
        breakAndRuns,
        snapWins,
        0);
  }
}
