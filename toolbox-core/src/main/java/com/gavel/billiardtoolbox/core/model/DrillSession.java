/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/** Logged practice drill session with hit/attempt accuracy, high run, and custom session date. */
public record DrillSession(
    String id,
    String drillId,
    String drillNameSnapshot,
    int successCount,
    int attemptCount,
    int highRun,
    String notes,
    LocalDate sessionDate,
    Instant completedAt,
    Instant updatedAt) {

  /** Validates drill session totals and constraints. */
  public DrillSession {
    id = ValidationUtils.requireId(id, "DrillSession.id");
    drillId = ValidationUtils.requireId(drillId, "DrillSession.drillId");
    drillNameSnapshot =
        ValidationUtils.requireSingleLine(
            drillNameSnapshot, ToolboxConstants.MAX_DRILL_NAME_LENGTH, "drillNameSnapshot");
    successCount = ValidationUtils.requireNonNegative(successCount, "successCount");
    attemptCount = ValidationUtils.requirePositive(attemptCount, "attemptCount");
    if (successCount > attemptCount) {
      throw new IllegalArgumentException("successCount cannot exceed attemptCount");
    }
    highRun = ValidationUtils.requireNonNegative(highRun, "highRun");
    if (highRun > successCount) {
      throw new IllegalArgumentException("highRun cannot exceed successCount");
    }
    notes = ValidationUtils.normalizeNotes(notes);
    sessionDate = Objects.requireNonNull(sessionDate, "sessionDate");
    completedAt = Objects.requireNonNull(completedAt, "completedAt");
    updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
  }

  /**
   * Computes success accuracy percentage ({@code 0..100}).
   *
   * @return hit rate percentage
   */
  public double successPercent() {
    return (successCount * ToolboxConstants.PERCENT_SCALE) / attemptCount;
  }
}
