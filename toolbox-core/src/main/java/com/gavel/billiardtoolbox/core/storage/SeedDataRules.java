/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.storage;

import com.gavel.billiardtoolbox.core.model.RuleEntry;
import com.gavel.billiardtoolbox.core.model.RuleTopic;
import java.util.ArrayList;
import java.util.List;

/**
 * Package-private catalog of official 2026 APA 8-Ball, APA 9-Ball, Fouls, Scoring/Timeouts, and
 * Accu-Stats TPA offline reference entries.
 */
final class SeedDataRules {

  private SeedDataRules() {}

  static List<RuleEntry> rulesCatalog() {
    List<RuleEntry> all = new ArrayList<>(eightBallBreakRules());
    all.addAll(eightBallEndgameRules());
    all.addAll(nineBallCoreRules());
    all.addAll(nineBallScoringRules());
    all.addAll(foulCoreRules());
    all.addAll(foulTableAndCueRules());
    all.addAll(scoringRules());
    all.addAll(tpaRules());
    return List.copyOf(all);
  }

  private static List<RuleEntry> eightBallBreakRules() {
    return List.of(
        entry(
            "rule:8b-rack",
            RuleTopic.APA_EIGHT_BALL,
            "8-Ball Rack Setup & Legal Break Requirements",
            "Rack 15 balls in a triangle with the 8-ball in the center; remaining 14 balls may be"
                + " placed in any order (no corner solid/stripe rule in APA). The loser racks and"
                + " the breaker may request a rerack. The rack must be struck before a foul can"
                + " occur. Strike the head ball or 2nd row first (failure is not a foul) and pocket"
                + " a ball or drive 4 object balls to rails; cue ball cannot hit a rail first."
                + " Illegal break without scratch = same breaker re-breaks; illegal break with"
                + " scratch = opposite player breaks. Soft/safe breaks are prohibited.",
            "rack setup triangle 8-ball break 4 rails illegal rerack soft safe"),
        entry(
            "rule:8b-open",
            RuleTopic.APA_EIGHT_BALL,
            "After the Break: Take What You Make vs. Open Table",
            "APA 8-Ball uses 'take what you make' on the break: legally pocketing balls from only"
                + " one category establishes that category immediately. The table stays open only"
                + " on a dry break, break foul, or if balls from both categories are pocketed"
                + " (8-ball is never neutral in an open-table combo). On break-scratch BIH behind"
                + " the head string, a cue ball dead-center on the head string is 'out' (readjust"
                + " with no foul), while an object ball dead-center is 'out' (playable).",
            "open closed break take what you make solids stripes head string in out"));
  }

  private static List<RuleEntry> eightBallEndgameRules() {
    return List.of(
        entry(
            "rule:8b-8ob",
            RuleTopic.APA_EIGHT_BALL,
            "8-on-the-Break (8OB) & Scratch on 8OB",
            "Pocketing the 8-ball on a legal break without fouling wins the rack immediately. If"
                + " the breaker fouls the cue ball while making the 8-ball on the break, it is an"
                + " immediate loss of game.",
            "8ob 8 on the break win loss scratch"),
        entry(
            "rule:8b-losses",
            RuleTopic.APA_EIGHT_BALL,
            "8-Ball Loss Conditions, Table Scratch & Pocket Marking",
            "Loss of game: Early 8 or knocking 8-ball on floor, pocketing 8 on the same shot as"
                + " your last category ball, wrong pocket, unmarked pocket (when called), fouling"
                + " while pocketing 8, altering 8 or cue ball to prevent loss, or scratching / cue"
                + " ball off table while shooting the 8 (loss even if 8 is NOT pocketed). A table"
                + " scratch (missing the 8 without pocketing it) is Ball-in-Hand only, NOT a loss."
                + " Mark the 8-ball pocket with a coaster or marker (chalk is not recommended);"
                + " APA is not call-shot except the marked 8-ball.",
            "early 8 e8 8s 8wp scratch table scratch wrong unmarked pocket mark coaster chalk"
                + " loss"),
        entry(
            "rule:8b-stalemate",
            RuleTopic.APA_EIGHT_BALL,
            "8-Ball Stalemated Game (X)",
            "When both players agree a game is stalemated (no minimum turns), mark 'X' across the"
                + " game, re-rack, and the same breaker breaks again. Innings and Defensive Shots"
                + " from the stalemated 8-Ball game do not count.",
            "stalemate x rerack same breaker innings defenses"));
  }

  private static List<RuleEntry> nineBallCoreRules() {
    return List.of(
        entry(
            "rule:9b-rack",
            RuleTopic.APA_NINE_BALL,
            "9-Ball Diamond Rack, Break & Lowest Ball First",
            "Rack balls 1-9 in a diamond with the 1-ball at the apex on the foot spot, 9-ball in"
                + " center, others in any order (coin-op tables may optionally substitute unused"
                + " 10-15 balls in numerical order after short games). Strike the 1-ball first on"
                + " the break (same illegal-break re-break rules as 8-Ball) and always contact the"
                + " lowest-numbered ball first. Balls 1-8 = 1 pt each; 9-ball = 2 pts (10/rack).",
            "rack diamond 1-ball 9-ball lowest ball first rotation points 10 coin-op"),
        entry(
            "rule:9b-apa-vs-bca",
            RuleTopic.APA_NINE_BALL,
            "APA vs. BCA/WPA & Masters 9-Ball (No Push-Out, No 3-Foul Loss)",
            "Unlike BCA/WPA and APA Masters / U.S. Amateur Championship, handicapped APA 9-Ball"
                + " has NO push-out rule after the break and NO 3-foul loss-of-game rule. Every"
                + " foul simply awards Ball-in-Hand anywhere on the table.",
            "push out bca wpa masters 3 foul three foul apa distinction"));
  }

  private static List<RuleEntry> nineBallScoringRules() {
    return List.of(
        entry(
            "rule:9b-9os-spot",
            RuleTopic.APA_NINE_BALL,
            "9-on-the-Snap (9OS), Dead Balls & Spotting",
            "Legally pocketing the 9-ball on the break (9OS) wins the rack (2 pts + 1 pt per"
                + " other legal ball; remaining unpocketed balls become Dead Balls worth 0 pts)."
                + " The 9-ball is never dead during play — it always spots on the foot spot on a"
                + " foul or when knocked off the table. Balls 1-8 pocketed on a foul become Dead"
                + " Balls; balls 1-8 knocked on the floor spot immediately.",
            "9os 9 on the snap spot foul dead ball floor"),
        entry(
            "rule:9b-targets",
            RuleTopic.APA_NINE_BALL,
            "APA 9-Ball SL 1-9 Targets, 20-0 Points & Stalemates",
            "Targets: SL1=14, SL2=19, SL3=25, SL4=31, SL5=38, SL6=46, SL7=55, SL8=65, SL9=75."
                + " Match points split 20-0 to 12-8 from loser points. Official APA scoresheets do"
                + " not mark excess points above target (practice mode keeps target+1 for SL"
                + " Step-Up). On a 9-Ball Stalemate, points earned, innings, and Defensive Shots"
                + " stand, remaining balls become Dead Balls, and the same breaker breaks next.",
            "target points 20-0 12-8 sl equalizer match points stalemate excess cap"));
  }

  private static List<RuleEntry> foulCoreRules() {
    return List.of(
        entry(
            "rule:foul-bih",
            RuleTopic.FOULS_AND_BIH,
            "Exclusive Ball-in-Hand Fouls (§15) & Break Scratches",
            "Only these fouls award Ball-in-Hand (Local Bylaws cannot create BIH fouls): cue ball"
                + " pocketed/off table; wrong ball first; no rail/pocket after contact; frozen-rail"
                + " failure; intentional scoop; advice from a non-designated teammate during a"
                + " timeout; moving cue ball outside BIH; altering moving cue ball / double-hit;"
                + " cue ball contacting an accidentally moved ball; missing all object balls;"
                + " touching another ball while placing cue ball during BIH. Break scratch = behind"
                + " head string in 8-Ball, anywhere in 9-Ball.",
            "bih ball in hand double hit scratch head string exclusive foul"),
        entry(
            "rule:foul-legal-hit",
            RuleTopic.FOULS_AND_BIH,
            "Frozen Balls (Rail & Cue-to-Object) & Push Shots",
            "A frozen ball must be declared and verified before the shot. Object ball frozen to a"
                + " rail: drive cue ball to any rail, or frozen ball to another rail/pocket (on"
                + " simultaneous ball+rail hit, must reach a different rail). Cue ball frozen to"
                + " own/lowest ball: shooting into it is legal (push shots are NOT fouls in APA);"
                + " shooting away is not legal contact even if it wiggles. Cue ball frozen to"
                + " opponent's/non-lowest ball: must shoot away.",
            "rail cushion foul legal hit frozen ball push shot simultaneous"));
  }

  private static List<RuleEntry> foulTableAndCueRules() {
    return List.of(
        entry(
            "rule:foul-cue-only",
            RuleTopic.FOULS_AND_BIH,
            "Cue-Ball Fouls Only, Floor Balls, Wrong Balls & Close Hits",
            "APA is cue-ball fouls only: accidentally moving an object ball is NOT a foul unless"
                + " it touches the cue ball (opponent replaces it). Knocking object balls on the"
                + " floor is not a foul (except 8-ball = loss): 8-Ball spots after turn/group,"
                + " 9-Ball spots immediately. Wrong-ball fouls must be called before the next legal"
                + " shot; shooter may ask honestly. Bounced-out balls are not pocketed; motionless"
                + " hanging balls that drop are replaced; wedged jaw balls leaning off slate are"
                + " pocketed. Close hits: request agreed 3rd party; ties favor shooter. One foot"
                + " off floor and marking cloth are sportsmanship violations, not BIH fouls.",
            "cue ball fouls only accidental moved floor wrong ball close hit hanging wedged"
                + " jaw foot cloth"),
        entry(
            "rule:foul-jump-masse",
            RuleTopic.FOULS_AND_BIH,
            "Equipment: Jump, Break & Massé Cue Rules",
            "In handicapped APA, legal jump and massé shots require your regular full-length"
                + " playing cue — you may NOT break down your playing cue to jump. Separate jump"
                + " cues are Masters-only, and break cues / jump-break cues may NOT be used for"
                + " jump or massé shots in handicapped APA. Bridges, extenders, and cue/shaft swaps"
                + " are legal; lasers and training aids are banned; scooping is a BIH foul.",
            "jump cue break cue masse full playing cue breakdown equipment scoop foul"));
  }

  private static List<RuleEntry> scoringRules() {
    return List.of(
        entry(
            "rule:lag-break",
            RuleTopic.SCORING_AND_TIMEOUTS,
            "Lagging for Break & Winner Breaks",
            "Lag simultaneously from behind the head string to the foot rail and back closest to"
                + " the head rail (touching head rail is legal). Missing the foot rail or hitting a"
                + " side rail or pocket loses the lag; colliding balls, both missing the foot rail,"
                + " or stopping in a pocket jaw requires a re-lag. Lagging with the cue ball is"
                + " discouraged. Lag winner breaks Rack 1 and shoots top of inning; winner breaks"
                + " won racks, same breaker breaks stalemated racks.",
            "lag closest rail foot head break first turn winner breaks relag"),
        entry(
            "rule:timeout-apa",
            RuleTopic.SCORING_AND_TIMEOUTS,
            "APA Timeouts, Coaching Etiquette & Time Guidelines",
            "SL 1-3 & unrated receive 2 timeouts/rack (1 min max); SL 4-9 receive 1/rack (1/rack"
                + " for all SLs at World Championships; 0 in Masters). Timeouts apply only after"
                + " the rack is struck (pre-break advice/placement is free). Coach may place cue"
                + " ball on BIH and rest chalk on unfelted rail (never mark cloth); coach may"
                + " refuse shooter's request (no charge), teammate suggesting charges one. APA Time"
                + " Guidelines: 20s avg shot, 45s special situation, 60s timeout, 8-10 min/rack"
                + " 8-Ball, 30-40 min 9-Ball (sportsmanship pace, not a foul).",
            "timeout coaching etiquette 20s 45s 60s 1 minute time guidelines shot clock sl"),
        entry(
            "rule:scoring-defenses",
            RuleTopic.SCORING_AND_TIMEOUTS,
            "Innings, Defensive Shots & Starting Skill Levels",
            "Mark complete innings only when the bottom-of-inning player (lag loser) misses or"
                + " fouls. Defensive Shots include ethical (safety, legal-contact-only, conceding"
                + " BIH, intentionally shooting wrong ball) and unethical (intentional miss) shots,"
                + " excluding two-way shots. Accidentally pocketing a legal ball on a Defensive"
                + " Shot continues the shooter's turn and still marks a Defensive Shot. New players"
                + " start at SL 3; cross-format transfers map 9-Ball SL 1->8-Ball SL 2 and SL"
                + " 8/9->SL 7.",
            "inning defensive shot safety two-way equalizer bottom lag sl3 starting skill"));
  }

  private static List<RuleEntry> tpaRules() {
    return List.of(
        entry(
            "rule:tpa-notation",
            RuleTopic.TPA_REFERENCE,
            "Accu-Stats TPA Notation (M/K/S/P/N/n/x/p/q & Kick-In)",
            "Main ends: M=Miss (can see target, tried to pocket), K=Kick (rail-first/massé/jump),"
                + " S=Safety, *=Won Rack. Fouls: P=Pocket/off-table foul, N=No-hit foul."
                + " Modifiers: n=miss easier than spot shot (Mn), x=preplanned safety (Sx),"
                + " p=push out (Sp, standalone only), q=miscue (Mq, 1 Miss Error), (KI)=first-ball"
                + " circled kick-in, KI=mid-run kick-in.",
            "tpa accu-stats notation m k s p n x q push out miscue kick in masse"),
        entry(
            "rule:tpa-formula",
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

  private static RuleEntry entry(
      String key, RuleTopic topic, String title, String summary, String keywords) {
    return new RuleEntry(SeedData.stableId(key), topic, title, summary, keywords);
  }
}
