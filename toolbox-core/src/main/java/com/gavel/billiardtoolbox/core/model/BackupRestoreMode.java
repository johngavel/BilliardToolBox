/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Restore strategy when importing a full JSON backup archive. */
public enum BackupRestoreMode {
  REPLACE,
  MERGE_BY_ID
}
