/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.storage;

import java.util.List;

/** Versioned JSON container wrapping serialized entity lists cleanly on disk. */
public record SchemaEnvelope<T>(int schemaVersion, List<T> items) {

  /** Ensures defensive list copy when present. */
  public SchemaEnvelope {
    items = items == null ? List.of() : List.copyOf(items);
  }
}
