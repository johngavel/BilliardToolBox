/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.Objects;

/** Shared validation helpers enforcing non-null identifiers, bounds, and clean text. */
public final class ValidationUtils {

  private ValidationUtils() {}

  /**
   * Validates a required non-blank identifier.
   *
   * @param value identifier text
   * @param fieldName diagnostic field label
   * @return trimmed identifier
   */
  public static String requireId(String value, String fieldName) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value.trim();
  }

  /**
   * Validates a single-line non-blank name capped at {@code maxLength}.
   *
   * @param value candidate name
   * @param maxLength maximum allowed characters
   * @param fieldName diagnostic field label
   * @return trimmed valid name
   */
  public static String requireSingleLine(String value, int maxLength, String fieldName) {
    if (value == null) {
      throw new IllegalArgumentException(fieldName + " must not be null");
    }
    String trimmed = value.trim();
    if (trimmed.isEmpty()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    if (trimmed.contains("\n") || trimmed.contains("\r")) {
      throw new IllegalArgumentException(fieldName + " must be single-line");
    }
    return enforceLength(trimmed, maxLength, fieldName);
  }

  private static String enforceLength(String trimmed, int maxLength, String fieldName) {
    if (trimmed.length() > maxLength) {
      throw new IllegalArgumentException(
          fieldName + " exceeds max length of " + maxLength + " characters");
    }
    return trimmed;
  }

  /**
   * Normalizes and validates an optional multi-line note string.
   *
   * @param note optional note text (may be null or empty)
   * @return trimmed note text (empty string when null)
   */
  public static String normalizeNotes(String note) {
    if (note == null) {
      return "";
    }
    String trimmed = note.trim();
    if (trimmed.length() > ToolboxConstants.MAX_NOTE_LENGTH) {
      throw new IllegalArgumentException(
          "Notes exceed max length of " + ToolboxConstants.MAX_NOTE_LENGTH + " characters");
    }
    return trimmed;
  }

  /**
   * Validates an inclusive integer range.
   *
   * @param value integer value
   * @param min minimum allowed value
   * @param max maximum allowed value
   * @param fieldName diagnostic label
   * @return validated value
   */
  public static int requireRange(int value, int min, int max, String fieldName) {
    if (value < min || value > max) {
      throw new IllegalArgumentException(
          fieldName + " must be between " + min + " and " + max + ", got " + value);
    }
    return value;
  }

  /**
   * Validates a non-negative integer value.
   *
   * @param value integer value
   * @param fieldName diagnostic label
   * @return validated value
   */
  public static int requireNonNegative(int value, String fieldName) {
    if (value < 0) {
      throw new IllegalArgumentException(fieldName + " must not be negative");
    }
    return value;
  }

  /**
   * Validates a non-negative long value.
   *
   * @param value long value
   * @param fieldName diagnostic label
   * @return validated value
   */
  public static long requireNonNegative(long value, String fieldName) {
    if (value < 0L) {
      throw new IllegalArgumentException(fieldName + " must not be negative");
    }
    return value;
  }

  /**
   * Validates a strictly positive integer value.
   *
   * @param value integer value
   * @param fieldName diagnostic label
   * @return validated value
   */
  public static int requirePositive(int value, String fieldName) {
    if (value <= 0) {
      throw new IllegalArgumentException(fieldName + " must be positive");
    }
    return value;
  }

  /**
   * Validates that {@code player} is {@code 1} or {@code 2}.
   *
   * @param player player index
   * @param fieldName diagnostic label
   * @return validated player number ({@code 1} or {@code 2})
   */
  public static int requirePlayerNumber(int player, String fieldName) {
    return requireRange(player, 1, 2, Objects.requireNonNull(fieldName));
  }
}
