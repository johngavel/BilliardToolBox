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
    all.addAll(scoringRules());
    all.addAll(tpaRules());
    return List.copyOf(all);
  }

  private static List<RuleEntry> eightBallRules() {
    return List.of(
        new RuleEntry(
            stableId("rule:8b-rack"),
            RuleTopic.APA_EIGHT_BALL,
            "8-Ball Rack Setup & Break Requirement",
            "Rack 15 balls in a triangle with the 8-ball in the center and one solid and one stripe"
                + " in the two bottom corners. A legal break must pocket a ball or drive at least 4"
                + " object balls to a cushion.",
            "rack setup triangle 8-ball break 4 rails"),
        new RuleEntry(
            stableId("rule:8b-open"),
            RuleTopic.APA_EIGHT_BALL,
            "Open vs. Closed Table After Break",
            "Table stays open after the break even if balls are pocketed. Choice of stripes or"
                + " solids is determined only when a player legally pockets a ball after the"
                + " break.",
            "open closed break solids stripes choice group"),
        new RuleEntry(
            stableId("rule:8b-8ob"),
            RuleTopic.APA_EIGHT_BALL,
            "8-on-the-Break (8OB) & Scratch on 8OB",
            "Pocketing the 8-ball on a legal break without fouling wins the rack immediately. If"
                + " the breaker scratches or fouls while making the 8-ball on the break, the"
                + " opponent wins the rack.",
            "8ob 8 on the break win loss scratch"),
        new RuleEntry(
            stableId("rule:8b-losses"),
            RuleTopic.APA_EIGHT_BALL,
            "Early 8, Wrong Pocket & Scratch on the 8",
            "Pocketing the 8-ball out of sequence, into an unmarked/wrong pocket, or fouling while"
                + " pocketing the 8-ball (including scratching on the 8) is an immediate loss of"
                + " rack.",
            "early 8 scratch 8-ball wrong unmarked pocket mark loss"));
  }

  private static List<RuleEntry> nineBallRules() {
    return List.of(
        new RuleEntry(
            stableId("rule:9b-rack"),
            RuleTopic.APA_NINE_BALL,
            "9-Ball Diamond Rack & Lowest Ball First",
            "Rack balls 1-9 in a diamond with the 1-ball at the apex on the foot spot and the"
                + " 9-ball in the center. The cue ball must contact the lowest-numbered ball first."
                + " Balls 1-8 score 1 point each; the 9-ball scores 2 points (10 total per rack).",
            "rack diamond 1-ball 9-ball lowest ball first rotation points 10"),
        new RuleEntry(
            stableId("rule:9b-apa-vs-bca"),
            RuleTopic.APA_NINE_BALL,
            "APA vs. BCA/WPA 9-Ball (No Push-Out, No 3-Foul Loss)",
            "Unlike BCA/WPA tournament 9-ball, APA 9-Ball has NO push-out rule after the break and"
                + " NO 3-foul loss-of-game rule. Every foul simply awards Ball-in-Hand anywhere.",
            "push out bca wpa 3 foul three foul apa distinction"),
        new RuleEntry(
            stableId("rule:9b-9os-spot"),
            RuleTopic.APA_NINE_BALL,
            "9-on-the-Snap (9OS), Dead Balls & Spotting the 9-Ball",
            "Making the 9-ball legally on the break wins the rack (2 pts + 1 pt per other ball"
                + " legally pocketed; remaining unpocketed balls become Dead Balls worth 0 pts). If"
                + " the 9-ball is pocketed on any foul, it spots back onto the foot spot instead of"
                + " becoming dead.",
            "9os 9 on the snap spot foul dead ball"),
        new RuleEntry(
            stableId("rule:9b-targets"),
            RuleTopic.APA_NINE_BALL,
            "APA 9-Ball SL 1–9 Targets & 20-0 Points",
            "Ball-point targets: SL1=14, SL2=19, SL3=25, SL4=31, SL5=38, SL6=46, SL7=55, SL8=65,"
                + " SL9=75. Match points split 20-0 down to 12-8 based on loser points scored.",
            "target points 20-0 12-8 sl equalizer match points"));
  }

  private static List<RuleEntry> foulRules() {
    return List.of(
        new RuleEntry(
            stableId("rule:foul-legal-hit"),
            RuleTopic.FOULS_AND_BIH,
            "Legal Hit, Frozen Ball & Rail Requirement",
            "After striking a legal object ball first, either an object ball must be pocketed OR"
                + " any ball must contact a cushion. If the object ball is frozen to a rail, either"
                + " the cue ball must hit a rail or the object ball must be driven to a different"
                + " rail (or pocketed).",
            "rail cushion foul ball in hand legal hit frozen ball"),
        new RuleEntry(
            stableId("rule:foul-bih"),
            RuleTopic.FOULS_AND_BIH,
            "Ball-in-Hand (BIH), Double Hits & Break Scratches",
            "Scratches, cue ball off table, wrong ball first, double hits, and no-rail fouls award"
                + " Ball-in-Hand anywhere on the table (behind the head string only on a break"
                + " scratch in APA 8-Ball; anywhere in APA 9-Ball).",
            "bih ball in hand double hit scratch head string"),
        new RuleEntry(
            stableId("rule:foul-jump-masse"),
            RuleTopic.FOULS_AND_BIH,
            "Jump Shots & Massé Cue Rules",
            "APA requires legal jump and massé shots to be executed with your regular full-length"
                + " playing cue — dedicated short jump cues are NOT permitted in APA. Scooping"
                + " under the cue ball is a foul.",
            "jump cue masse full playing cue scoop foul"));
  }

  private static List<RuleEntry> scoringRules() {
    return List.of(
        new RuleEntry(
            stableId("rule:lag-break"),
            RuleTopic.SCORING_AND_TIMEOUTS,
            "Lagging for the Break & Winner Breaks",
            "8-Ball and 9-Ball matches start by lagging toward the head rail. Whoever stops closest"
                + " to the head rail wins the lag and breaks first in Rack 1; the lag loser shoots"
                + " at the bottom of each inning. Winner breaks subsequent racks.",
            "lag closest rail break first turn opening winner breaks"),
        new RuleEntry(
            stableId("rule:timeout-apa"),
            RuleTopic.SCORING_AND_TIMEOUTS,
            "APA Timeouts, Coaching Etiquette & Shot Pace",
            "SL 1-3 receive 2 coaching timeouts per rack (max 1 minute each); SL 4-9 receive 1 per"
                + " rack. Only the designated coach may approach the table during a timeout, and"
                + " neither player nor coach may place markers on the table (chalk on the rail is"
                + " permitted to mark the 8-ball pocket).",
            "timeout coaching etiquette 60s 1 minute shot clock sl"),
        new RuleEntry(
            stableId("rule:scoring-defenses"),
            RuleTopic.SCORING_AND_TIMEOUTS,
            "Innings & Defensive Shots",
            "An inning completes whenever the bottom-of-inning player (the lag loser) ends a turn"
                + " without winning the rack or match. Log intentional defensive shots (safeties)"
                + " accurately to separate tactical play from misses.",
            "inning defensive shot safety equalizer bottom lag"));
  }

  private static List<RuleEntry> tpaRules() {
    return List.of(
        new RuleEntry(
            stableId("rule:tpa-notation"),
            RuleTopic.TPA_REFERENCE,
            "Accu-Stats TPA Notation (M/K/S/P/N/n/x/p/q & Kick-In)",
            "Main ends: M=Miss (can see target, tried to pocket), K=Kick (rail-first/massé/jump),"
                + " S=Safety, *=Won Rack. Fouls: P=Pocket/off-table foul, N=No-hit foul."
                + " Modifiers: n=miss easier than spot shot (Mn), x=preplanned safety (Sx),"
                + " p=push out (Sp, standalone only), q=miscue (Mq, 1 Miss Error), (KI)=first-ball"
                + " circled kick-in, KI=mid-run kick-in.",
            "tpa accu-stats notation m k s p n x q push out miscue kick in masse"),
        new RuleEntry(
            stableId("rule:tpa-formula"),
            RuleTopic.TPA_REFERENCE,
            "Accu-Stats TPA Formula & 5 Errors (AS-inst.pdf)",
            "TPA = Balls / (Balls + Errors), 3 decimals (.776; .000 when 0/0). Balls pocketed on a"
                + " break scratch or foul are not credited. Five errors: (1) Miss (1; 2 for Mn),"
                + " (2) Break (Break+P), (3) Kick (K+N), (4) Safety (S excluding Sp when opponent"
                + " scores/Mn next turn in same rack unless first-ball kick-in), (5) Position (5a"
                + " scratch except K/Break; 5b non-break ball made without win unless n, x, or"
                + " single-ball circled kick-in; 5a+5b stack on M/S+P, while NONE+P is 1 error).",
            "tpa accu-stats formula miss break kick safety position 5a 5b"));
  }
}
