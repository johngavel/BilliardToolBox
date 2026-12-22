/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Visual/audio warning stage for the active shot or timeout clock. */
public enum ShotClockAlertLevel {
  NORMAL,
  WARNING,
  CRITICAL,
  EXPIRED
}
