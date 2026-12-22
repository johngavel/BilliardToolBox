/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.storage;

import com.gavel.billiardtoolbox.core.model.Drill;
import com.gavel.billiardtoolbox.core.model.RuleEntry;
import com.gavel.billiardtoolbox.core.model.RuleTopic;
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
    List<RuleEntry> all = new java.util.ArrayList<>(eightBallRules());
    all.addAll(nineBallRules());
    all.addAll(foulRules());
    all.addAll(scoringAndTpaRules());
    return List.copyOf(all);
  }

  private static List<RuleEntry> eightBallRules() {
    return List.of(
        new RuleEntry(
            stableId("rule:8b-open"),
            RuleTopic.APA_EIGHT_BALL,
            "Open vs. Closed Table After Break",
            "Table stays open after the break even if balls are pocketed. Choice of stripes or"
                + " solids is determined only when a player legally pockets a called ball.",
            "open closed break solids stripes choice group"),
        new RuleEntry(
            stableId("rule:8b-8ob"),
            RuleTopic.APA_EIGHT_BALL,
            "8-on-the-Break (8OB) & Scratch",
            "Pocketing the 8-ball on a legal break without fouling wins the rack immediately. If the"
                + " breaker scratches on the break while making the 8-ball, the opponent wins.",
            "8ob 8 on the break win loss scratch"),
        new RuleEntry(
            stableId("rule:8b-losses"),
            RuleTopic.APA_EIGHT_BALL,
            "Early 8-Ball & Scratch on the 8",
            "Pocketing the 8-ball out of sequence, in an unmarked/wrong pocket, or fouling while"
                + " pocketing the 8-ball is an immediate loss of rack.",
            "early 8 scratch 8-ball pocket mark loss"));
  }

  private static List<RuleEntry> nineBallRules() {
    return List.of(
        new RuleEntry(
            stableId("rule:9b-rotation"),
            RuleTopic.APA_NINE_BALL,
            "Lowest Ball First & Scoring (1–8 = 1pt, 9 = 2pts)",
            "Cue ball must contact the lowest-numbered ball on the table first. Balls 1-8 score 1"
                + " point each; the 9-ball scores 2 points (10 total per rack). Note: APA 9-Ball"
                + " has NO push-out rule.",
            "lowest ball first rotation points 10 push out no"),
        new RuleEntry(
            stableId("rule:9b-9os-spot"),
            RuleTopic.APA_NINE_BALL,
            "9-on-the-Snap (9OS) & Spotting the 9-Ball",
            "Making the 9-ball legally on the break wins the rack (2 pts; remaining balls stay"
                + " dead/scored per rules). If the 9-ball is pocketed on any foul, it spots back onto"
                + " the foot spot instead of becoming dead.",
            "9os 9 on the snap spot foul dead ball"),
        new RuleEntry(
            stableId("rule:9b-targets"),
            RuleTopic.APA_NINE_BALL,
            "APA 9-Ball SL 1–9 Targets & 20-0 Points",
            "Ball-point targets: SL1=14, SL2=19, SL3=25, SL4=31, SL5=38, SL6=46, SL7=55, SL8=65,"
                + " SL9=75. Match points split 20-0 down to 12-8 based on loser points scored.",
            "target points 20-0 sl equalizer match points"));
  }

  private static List<RuleEntry> foulRules() {
    return List.of(
        new RuleEntry(
            stableId("rule:foul-legal-hit"),
            RuleTopic.FOULS_AND_BIH,
            "Legal Hit & Rail Requirement",
            "After striking a legal object ball first, either an object ball must be pocketed OR"
                + " any ball (cue or object) must contact a cushion. Failure gives Ball-in-Hand.",
            "rail cushion foul ball in hand legal hit"),
        new RuleEntry(
            stableId("rule:foul-bih"),
            RuleTopic.FOULS_AND_BIH,
            "Ball-in-Hand (BIH) & Common Fouls",
            "Scratches, cue ball off table, wrong ball first, double hits, moving balls (other than"
                + " incidental touch in cue-ball-fouls-only when agreed), and no-rail fouls award"
                + " Ball-in-Hand anywhere on the table (behind head string only on break scratch in"
                + " APA 8-Ball).",
            "bih ball in hand double hit frozen scratch head string"));
  }

  private static List<RuleEntry> scoringAndTpaRules() {
    return List.of(
        new RuleEntry(
            stableId("rule:lag-break"),
            RuleTopic.SCORING_AND_TIMEOUTS,
            "Lagging for the Break",
            "8-Ball and 9-Ball matches start by lagging toward the head rail. Whoever's ball"
                + " stops closest to the rail wins the lag and breaks (goes first) in Rack 1.",
            "lag closest rail break first turn opening"),
        new RuleEntry(
            stableId("rule:timeout-apa"),
            RuleTopic.SCORING_AND_TIMEOUTS,
            "APA Timeouts & Shot Pace",
            "Skill Levels 1-3 receive 2 coaching timeouts per rack (max 1 minute each). Skill Levels"
                + " 4-9 receive 1 coaching timeout per rack. Shot clock presets: 20s/30s/45s/60s.",
            "timeout coaching 60s 1 minute shot clock sl"),
        new RuleEntry(
            stableId("rule:scoring-defenses"),
            RuleTopic.SCORING_AND_TIMEOUTS,
            "Innings & Defensive Shots",
            "An inning completes when the second shooter ends their turn without winning. Log"
                + " intentional defensive safeties to separate skill play from misses.",
            "inning defensive shot safety equalizer"),
        new RuleEntry(
            stableId("rule:tpa-formula"),
            RuleTopic.TPA_REFERENCE,
            "Accu-Stats TPA Formula & 5 Errors (AS-inst.pdf)",
            "TPA = Balls Pocketed / (Balls Pocketed + Errors), formatted to 3 decimals (.776)."
                + " Five errors: Miss (1, or 2 for n easier-than-spot), Break (Break+P), Kick (K+N),"
                + " Safety (opponent scores/Mn next turn unless opponent kicks first ball in), and"
                + " Position (5a scratch except K/Break; 5b non-break ball made without win unless"
                + " n/x/circled kick-in).",
            "tpa accu-stats formula miss break kick safety position m k s p n x q"));
  }
}
