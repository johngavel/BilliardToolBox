/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.RuleEntry;
import com.gavel.billiardtoolbox.core.model.RuleTopic;
import com.gavel.billiardtoolbox.core.storage.SeedData;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Offline searchable catalog of APA-based rules, fouls, timeouts, and Accu-Stats TPA reference. */
public final class RulesCatalog {

  private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");

  private final List<RuleEntry> entries;

  /** Creates a catalog loaded with the built-in offline APA &amp; TPA rule entries. */
  public RulesCatalog() {
    this.entries = SeedData.rulesCatalog();
  }

  /**
   * Filters embedded rule cards by optional {@link RuleTopic} and accent-insensitive keyword query.
   *
   * @param topic optional topic filter (null for all topics)
   * @param query optional keyword query (blank returns all matching topic entries)
   * @return immutable list of matching rule entries
   */
  public List<RuleEntry> search(RuleTopic topic, String query) {
    String normalized = fold(query == null ? "" : query.trim());
    return entries.stream()
        .filter(e -> topic == null || e.topic() == topic)
        .filter(e -> normalized.isEmpty() || matches(e, normalized))
        .collect(Collectors.toList());
  }

  private static boolean matches(RuleEntry entry, String query) {
    return fold(entry.title()).contains(query)
        || fold(entry.summary()).contains(query)
        || fold(entry.keywords()).contains(query);
  }

  private static String fold(String raw) {
    String decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD);
    return COMBINING_MARKS.matcher(decomposed).replaceAll("").toLowerCase(Locale.ROOT);
  }
}
