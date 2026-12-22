/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.Instant;
import java.util.Objects;

/** Undoable rack summary entry captured for match history and summary sharing. */
public record RackRecord(
    int rackNumber,
    int winnerPlayer,
    int p1RackPoints,
    int p2RackPoints,
    int deadPoints,
    int runningP1Score,
    int runningP2Score,
    String outcomeTag,
    Instant recordedAt) {

  /** Validates rack summary invariants. */
  public RackRecord {
    rackNumber = ValidationUtils.requirePositive(rackNumber, "rackNumber");
    winnerPlayer = ValidationUtils.requireRange(winnerPlayer, 0, 2, "winnerPlayer");
    p1RackPoints = ValidationUtils.requireNonNegative(p1RackPoints, "p1RackPoints");
    p2RackPoints = ValidationUtils.requireNonNegative(p2RackPoints, "p2RackPoints");
    deadPoints = ValidationUtils.requireNonNegative(deadPoints, "deadPoints");
    runningP1Score = ValidationUtils.requireNonNegative(runningP1Score, "runningP1Score");
    runningP2Score = ValidationUtils.requireNonNegative(runningP2Score, "runningP2Score");
    outcomeTag = outcomeTag == null ? "" : outcomeTag.trim();
    recordedAt = Objects.requireNonNull(recordedAt, "recordedAt");
  }
}
