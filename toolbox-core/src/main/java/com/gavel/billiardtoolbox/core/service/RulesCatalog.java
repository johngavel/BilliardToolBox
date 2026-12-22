/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.RuleEntry;
import com.gavel.billiardtoolbox.core.model.RuleTopic;
import com.gavel.billiardtoolbox.core.storage.SeedData;
import java.util.List;
import java.util.Locale;

/** Offline searchable catalog of APA-based rules, fouls, timeouts, and Accu-Stats TPA reference. */
public final class RulesCatalog {

  private final List<RuleEntry> entries;

  /** Creates a catalog loaded with the built-in offline APA &amp; TPA rule entries. */
  public RulesCatalog() {
    this.entries = SeedData.rulesCatalog();
  }

  /**
   * Filters embedded rule cards by optional {@link RuleTopic} and keyword query.
   *
   * @param topic optional topic filter (null for all topics)
   * @param query optional keyword query (blank returns all matching topic entries)
   * @return immutable list of matching rule entries
   */
  public List<RuleEntry> search(RuleTopic topic, String query) {
    String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    return entries.stream()
        .filter(e -> topic == null || e.topic() == topic)
        .filter(e -> normalized.isEmpty() || matches(e, normalized))
        .toList();
  }

  private static boolean matches(RuleEntry entry, String query) {
    return entry.title().toLowerCase(Locale.ROOT).contains(query)
        || entry.summary().toLowerCase(Locale.ROOT).contains(query)
        || entry.keywords().toLowerCase(Locale.ROOT).contains(query);
  }
}
