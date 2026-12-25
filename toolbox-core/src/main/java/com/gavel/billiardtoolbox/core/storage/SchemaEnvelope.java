/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.storage;

import com.gavel.billiardtoolbox.core.model.ValidationUtils;
import java.util.List;

/** Versioned JSON container wrapping serialized entity lists cleanly on disk. */
public record SchemaEnvelope<T>(int schemaVersion, List<T> items) {

  /** Validates positive schema version and creates a defensive immutable list copy. */
  public SchemaEnvelope {
    schemaVersion = ValidationUtils.requirePositive(schemaVersion, "schemaVersion");
    items = items == null ? List.of() : List.copyOf(items);
  }
}
