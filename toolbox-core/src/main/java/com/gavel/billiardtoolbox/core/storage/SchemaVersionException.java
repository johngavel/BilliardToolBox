/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.storage;

/** Raised when a persisted JSON store carries a newer schema version than this app supports. */
public class SchemaVersionException extends RuntimeException {

  private final int schemaVersion;

  /**
   * Creates a schema version mismatch exception.
   *
   * @param schemaVersion encountered schema version
   * @param supportedVersion maximum version supported by this release
   */
  public SchemaVersionException(int schemaVersion, int supportedVersion) {
    super(
        "Unsupported schemaVersion "
            + schemaVersion
            + " (max supported: "
            + supportedVersion
            + ")");
    this.schemaVersion = schemaVersion;
  }

  /**
   * Returns the incompatible schema version read from disk.
   *
   * @return schema version number
   */
  public int getSchemaVersion() {
    return schemaVersion;
  }
}
