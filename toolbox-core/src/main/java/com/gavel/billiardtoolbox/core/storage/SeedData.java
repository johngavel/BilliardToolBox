/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.storage;

import com.gavel.billiardtoolbox.core.model.Drill;
import com.gavel.billiardtoolbox.core.model.RuleEntry;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Deterministic built-in seed catalog for default practice drills and embedded APA/TPA rules. */
public final class SeedData {

  private static final int TARGET_TEN = 10;
  private static final int TARGET_FIFTEEN = 15;
  private static final int TARGET_TWENTY = 20;

  private SeedData() {}

  /**
   * Generates a deterministic UUID string from a stable seed key.
   *
   * @param key seed identifier
   * @return UUID string
   */
  public static String stableId(String key) {
    return UUID.nameUUIDFromBytes(("billiardtoolbox:" + key).getBytes(StandardCharsets.UTF_8))
        .toString();
  }

  /**
   * Returns the built-in 8-Ball and 9-Ball fundamental drills.
   *
   * @param now timestamp assigned to seeded drills
   * @return immutable list of built-in drills
   */
  public static List<Drill> builtInDrills(Instant now) {
    List<Drill> all = new java.util.ArrayList<>(fundamentalDrills(now));
    all.addAll(runOutDrills(now));
    return List.copyOf(all);
  }

  private static List<Drill> fundamentalDrills(Instant now) {
    return List.of(
        new Drill(
            stableId("drill:stop-shot"),
            "Straight-In Stop Shot",
            "Cue Ball Control",
            "Set object ball 2 diamonds from corner pocket, cue ball 1.5 diamonds back. Stop the"
                + " cue ball dead on contact.",
            TARGET_TWENTY,
            true,
            now),
        new Drill(
            stableId("drill:follow-draw"),
            "Center-Ball Follow & Draw",
            "Cue Ball Control",
            "Alternate clean 1-diamond follow and 1-diamond draw from center-table straight-in"
                + " shots.",
            TARGET_TWENTY,
            true,
            now),
        new Drill(
            stableId("drill:safety-speed"),
            "Safety & Speed Control",
            "Defensive Play",
            "Pocket or freeze the cue ball behind a blocker ball within 1 ball-width of the rail.",
            TARGET_FIFTEEN,
            true,
            now));
  }

  private static List<Drill> runOutDrills(Instant now) {
    return List.of(
        new Drill(
            stableId("drill:3-ball-run"),
            "3-Ball Run-Out",
            "Pattern Play",
            "Roll 3 object balls randomly onto the table, take ball-in-hand, and run in rotation.",
            TARGET_FIFTEEN,
            true,
            now),
        new Drill(
            stableId("drill:6-ball-ghost"),
            "6-Ball Ghost",
            "8-Ball / 9-Ball Transition",
            "Break 6 balls, take ball-in-hand, and run out cleanly to beat the ghost.",
            TARGET_TEN,
            true,
            now),
        new Drill(
            stableId("drill:9-ball-ghost"),
            "9-Ball Ghost",
            "Full Rack Run-Out",
            "Break a 9-ball rack, take ball-in-hand after the break, and run 1-9 without missing.",
            TARGET_TEN,
            true,
            now));
  }

  /**
   * Returns the complete offline APA 8-Ball, APA 9-Ball, Fouls, Timeouts, and Accu-Stats TPA
   * quick-reference entries.
   *
   * @return immutable list of rule entries
   */
  public static List<RuleEntry> rulesCatalog() {
    return SeedDataRules.rulesCatalog();
  }
}
