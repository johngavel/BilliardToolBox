/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.time.Instant;
import java.util.Objects;

/** Built-in or user-defined practice drill template. */
public record Drill(
    String id,
    String name,
    String skillArea,
    String instructions,
    int targetAttempts,
    boolean builtIn,
    Instant updatedAt) {

  /** Validates drill metadata and bounds. */
  public Drill {
    id = ValidationUtils.requireId(id, "Drill.id");
    name =
        ValidationUtils.requireSingleLine(
            name, ToolboxConstants.MAX_DRILL_NAME_LENGTH, "Drill.name");
    skillArea =
        ValidationUtils.requireSingleLine(
            skillArea, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "Drill.skillArea");
    instructions = ValidationUtils.normalizeNotes(instructions);
    targetAttempts = ValidationUtils.requirePositive(targetAttempts, "targetAttempts");
    updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
  }
}
