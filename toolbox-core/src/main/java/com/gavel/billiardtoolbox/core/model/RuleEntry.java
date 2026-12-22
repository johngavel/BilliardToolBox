/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

import java.util.Objects;

/** Offline quick-reference rule card used in the Rules tab. */
public record RuleEntry(String id, RuleTopic topic, String title, String summary, String keywords) {

  /** Validates rule card fields. */
  public RuleEntry {
    id = ValidationUtils.requireId(id, "RuleEntry.id");
    topic = Objects.requireNonNull(topic, "topic");
    title =
        ValidationUtils.requireSingleLine(
            title, ToolboxConstants.MAX_DRILL_NAME_LENGTH, "RuleEntry.title");
    summary = summary == null ? "" : summary.trim();
    keywords = keywords == null ? "" : keywords.trim();
  }
}
