/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** End-of-turn classification on an Accu-Stats TPA inning frame. */
public enum TpaEndCategory {
  NONE,
  WON_RACK,
  MISS,
  KICK,
  SAFETY
}
