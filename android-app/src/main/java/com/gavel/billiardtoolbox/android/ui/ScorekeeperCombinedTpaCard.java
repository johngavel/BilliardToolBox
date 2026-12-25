/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaErrorCounts;
import com.gavel.billiardtoolbox.core.model.TpaFoulCategory;
import com.gavel.billiardtoolbox.core.model.TpaPlayerSummary;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.service.ApaEightBallEngine;
import com.gavel.billiardtoolbox.core.service.TpaCalculatorEngine;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;

/** Combined APA 8-Ball / 9-Ball + Accu-Stats TPA turn-entry card with orthogonal fouls & errors. */
final class ScorekeeperCombinedTpaCard {

  private static final List<String> FOUL_LABELS =
      List.of("No Foul", "Pocket / Scratch Foul (P)", "No-Hit Foul (N)");
  private static final List<String> EIGHT_BALL_WIN_TAGS = List.of("Standard Win", "B&R", "8OB");
  private static final List<String> EIGHT_BALL_LOSS_TAGS =
      List.of("Early 8", "Scratch on 8", "Wrong Pocket 8", "Scratch on 8OB");

  private record CombinedFields(
      EditText breakInput,
      EditText runInput,
      Spinner foulSpinner,
      Spinner eightWinTag,
      Spinner eightLossTag,
      CheckBox preSafety,
      CheckBox easierSpot,
      CheckBox miscue,
      CheckBox kickFirst,
      CheckBox kickMid) {}

  private record CardHost(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      ScorekeeperEightBallControls.MutationRunner mutate) {}

  private record TurnOutcome(
      TpaEndCategory endCat, TpaFoulCategory foul, boolean rackWon, boolean zeroRun) {}

  private ScorekeeperCombinedTpaCard() {}

  static LinearLayout build(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      ScorekeeperEightBallControls.MutationRunner mutate) {
    CardHost host = new CardHost(context, app, match, mutate);
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(UiSupport.makeSectionTitle(context, "Linked Accu-Stats TPA Turn"));
    appendLiveTpaStats(context, match, card);

    CombinedFields fields = buildFields(context, app, match, card);
    addEndTurnButtons(host, card, fields);
    if (match.discipline() == Discipline.APA_EIGHT_BALL) {
      addEightBallOutcomeButtons(host, card, fields);
    }
    return card;
  }

  private static void appendLiveTpaStats(Context context, MatchRecord match, LinearLayout card) {
    List<TpaPlayerSummary> live =
        TpaCalculatorEngine.evaluate(
            match.tpaInnings(), match.playerOneName(), match.playerTwoName());
    if (live.size() < 2) {
      return;
    }
    card.addView(
        UiSupport.makePill(
            context,
            match.playerOneName()
                + ": "
                + live.get(0).formattedTpa()
                + "   |   "
                + match.playerTwoName()
                + ": "
                + live.get(1).formattedTpa(),
            true));
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_XS));
    card.addView(
        UiSupport.makeMutedText(
            context,
            formatErrorLine(match.playerOneName(), live.get(0).errorCounts())
                + "\n"
                + formatErrorLine(match.playerTwoName(), live.get(1).errorCounts())));
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
  }

  private static String formatErrorLine(String name, TpaErrorCounts e) {
    return name
        + " Err ("
        + e.totalErrors()
        + "): M:"
        + e.missErrors()
        + " B:"
        + e.breakErrors()
        + " K:"
        + e.kickErrors()
        + " S:"
        + e.safetyErrors()
        + " P:"
        + e.positionErrors();
  }

  private static CombinedFields buildFields(
      Context context, BilliardToolBoxApp app, MatchRecord match, LinearLayout card) {
    EditText[] ballInputs = addBallCountInputs(context, app, match, card);
    Spinner foulSpinner = UiSupport.makeSpinner(context, FOUL_LABELS);
    UiSupport.addLabeledField(
        card,
        context,
        "Foul Modifier (combines with Miss / Safety / Kick / Foul Only)",
        foulSpinner);

    Spinner winTag = UiSupport.makeSpinner(context, EIGHT_BALL_WIN_TAGS);
    Spinner lossTag = UiSupport.makeSpinner(context, EIGHT_BALL_LOSS_TAGS);
    if (match.discipline() == Discipline.APA_EIGHT_BALL) {
      UiSupport.addLabeledField(card, context, "8-Ball Rack Win Tag", winTag);
      UiSupport.addLabeledField(card, context, "8-Ball Rack Loss Tag (Opponent Wins)", lossTag);
    }

    CheckBox preSafety = makeCheck(context, R.string.tpa_preplanned_safety_x);
    CheckBox easierSpot = makeCheck(context, R.string.tpa_easier_spot_n);
    CheckBox miscue = makeCheck(context, R.string.tpa_miscue_q);
    CheckBox kickFirst = makeCheck(context, R.string.tpa_kick_first);
    CheckBox kickMid = makeCheck(context, R.string.tpa_kick_mid);
    card.addView(preSafety);
    card.addView(easierSpot);
    card.addView(miscue);
    card.addView(kickFirst);
    card.addView(kickMid);
    return new CombinedFields(
        ballInputs[0],
        ballInputs[1],
        foulSpinner,
        winTag,
        lossTag,
        preSafety,
        easierSpot,
        miscue,
        kickFirst,
        kickMid);
  }

  private static EditText[] addBallCountInputs(
      Context context, BilliardToolBoxApp app, MatchRecord match, LinearLayout card) {
    boolean isNineBall = match.discipline() == Discipline.APA_NINE_BALL;
    boolean isBreakTurn = app.matchService().isBreakTurnOfCurrentRack();
    int autoBalls = isNineBall ? app.matchService().previewCurrentNineBallTurnBalls() : 0;

    LinearLayout ballsRow = UiSupport.makeRow(context);
    EditText breakInput = UiSupport.makeNumberInput(context, "Break balls (0)", "0");
    EditText runInput =
        UiSupport.makeNumberInput(context, "Run balls (0)", String.valueOf(autoBalls));
    if (isNineBall) {
      runInput.setEnabled(false);
      breakInput.setEnabled(isBreakTurn);
    }
    ballsRow.addView(
        UiSupport.makeLabeledField(
            context,
            isNineBall && !isBreakTurn ? "Break (Not Break Turn)" : "Break Balls",
            breakInput),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    ballsRow.addView(
        UiSupport.makeLabeledField(
            context, isNineBall ? "Turn Balls (Auto)" : "Run Balls", runInput),
        UiSupport.weightedParams(context, 0));
    card.addView(ballsRow);
    return new EditText[] {breakInput, runInput};
  }

  private static void addEndTurnButtons(CardHost host, LinearLayout card, CombinedFields f) {
    Context context = host.context();
    LinearLayout row1 = UiSupport.makeRow(context);
    row1.addView(
        UiSupport.makePrimaryButton(
            context, "Miss (M)", v -> submitNonWin(host, f, TpaEndCategory.MISS)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    row1.addView(
        UiSupport.makeSecondaryButton(
            context, "Safety (S)", v -> submitNonWin(host, f, TpaEndCategory.SAFETY)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    row1.addView(
        UiSupport.makeSecondaryButton(
            context, "Kick (K)", v -> submitNonWin(host, f, TpaEndCategory.KICK)),
        UiSupport.weightedParams(context, 0));
    card.addView(row1);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    LinearLayout row2 = UiSupport.makeRow(context);
    row2.addView(
        UiSupport.makeSecondaryButton(context, "Dry Break (0 Err)", v -> submitDryBreak(host, f)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    row2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Foul Only (Scratch / Break)",
            v -> submitNonWin(host, f, TpaEndCategory.NONE)),
        UiSupport.weightedParams(context, 0));
    card.addView(row2);
  }

  private static void addEightBallOutcomeButtons(
      CardHost host, LinearLayout card, CombinedFields f) {
    Context context = host.context();
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    LinearLayout row = UiSupport.makeRow(context);
    row.addView(
        UiSupport.makePrimaryButton(context, "Won Rack (*)", v -> submitEightBallWin(host, f)),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    row.addView(
        UiSupport.makeSecondaryButton(
            context, "8-Ball Loss (Opp Wins)", v -> submitEightBallLoss(host, f)),
        UiSupport.weightedParams(context, 0));
    card.addView(row);
  }

  private static void submitDryBreak(CardHost host, CombinedFields f) {
    TpaTurnRequest req =
        buildRequest(
            host, f, new TurnOutcome(TpaEndCategory.NONE, TpaFoulCategory.NONE, false, false));
    runCombined(host, new ApaEightBallEngine.CombinedEightBallTurn(req, false, false, ""));
  }

  private static void submitNonWin(CardHost host, CombinedFields f, TpaEndCategory endCat) {
    TpaFoulCategory foul = selectedFoul(f.foulSpinner(), endCat);
    TpaTurnRequest req = buildRequest(host, f, new TurnOutcome(endCat, foul, false, false));
    runCombined(host, new ApaEightBallEngine.CombinedEightBallTurn(req, false, false, ""));
  }

  private static void submitEightBallWin(CardHost host, CombinedFields f) {
    int sel = f.eightWinTag().getSelectedItemPosition();
    boolean bnr = sel == 1;
    String tag = sel == 2 ? "8OB" : (bnr ? "B&R" : "");
    TpaTurnRequest req =
        buildRequest(
            host, f, new TurnOutcome(TpaEndCategory.WON_RACK, TpaFoulCategory.NONE, true, false));
    runCombined(host, new ApaEightBallEngine.CombinedEightBallTurn(req, bnr, false, tag));
  }

  private static void submitEightBallLoss(CardHost host, CombinedFields f) {
    String lossTag = (String) f.eightLossTag().getSelectedItem();
    int opp = host.match().activePlayer() == 1 ? 2 : 1;
    String oppName = opp == 1 ? host.match().playerOneName() : host.match().playerTwoName();
    new MaterialAlertDialogBuilder(host.context())
        .setTitle("Confirm 8-Ball Loss (" + lossTag + ")")
        .setMessage("Award Rack " + host.match().currentRackNumber() + " win to " + oppName + "?")
        .setPositiveButton("Award to " + oppName, (d, w) -> commitEightBallLoss(host, f, lossTag))
        .setNegativeButton("Cancel", null)
        .show();
  }

  private static void commitEightBallLoss(CardHost host, CombinedFields f, String lossTag) {
    boolean scratchOn8ob = "Scratch on 8OB".equals(lossTag);
    boolean scratchLoss = lossTag.startsWith("Scratch");
    TpaEndCategory endCat = scratchOn8ob ? TpaEndCategory.NONE : TpaEndCategory.MISS;
    TpaFoulCategory foul =
        scratchLoss
            ? TpaFoulCategory.POCKET_FOUL
            : selectedFoul(f.foulSpinner(), TpaEndCategory.MISS);
    TpaTurnRequest req = buildRequest(host, f, new TurnOutcome(endCat, foul, false, scratchOn8ob));
    runCombined(host, new ApaEightBallEngine.CombinedEightBallTurn(req, false, true, lossTag));
  }

  private static void runCombined(CardHost host, ApaEightBallEngine.CombinedEightBallTurn input) {
    host.mutate()
        .run(
            () -> {
              int prevRack = host.match().currentRackNumber();
              MatchRecord next = host.app().matchService().recordCombinedTpaTurn(input);
              if (next.currentRackNumber() != prevRack || next.completed()) {
                host.app().timerController().onNewRack();
              } else {
                host.app().timerController().onTurnAdvanced();
              }
            });
  }

  private static TpaTurnRequest buildRequest(CardHost host, CombinedFields f, TurnOutcome outcome) {
    MatchRecord match = host.match();
    BilliardToolBoxApp app = host.app();
    int breakBalls = parseNonNeg(f.breakInput().getText().toString());
    int runBalls;
    if (outcome.zeroRun()) {
      runBalls = 0;
    } else if (match.discipline() == Discipline.APA_NINE_BALL) {
      int totalTurn = app.matchService().previewCurrentNineBallTurnBalls();
      breakBalls =
          app.matchService().isBreakTurnOfCurrentRack() ? Math.min(breakBalls, totalTurn) : 0;
      runBalls = Math.max(0, totalTurn - breakBalls);
    } else {
      runBalls = parseNonNeg(f.runInput().getText().toString());
    }
    TpaEndCategory endCat = outcome.endCat();
    return new TpaTurnRequest(
        match.activePlayer(),
        breakBalls,
        runBalls,
        outcome.rackWon(),
        endCat,
        outcome.foul(),
        null,
        endCat == TpaEndCategory.MISS && f.easierSpot().isChecked(),
        endCat == TpaEndCategory.SAFETY && f.preSafety().isChecked(),
        false,
        endCat == TpaEndCategory.MISS && f.miscue().isChecked(),
        f.kickFirst().isChecked(),
        f.kickMid().isChecked());
  }

  private static TpaFoulCategory selectedFoul(Spinner spinner, TpaEndCategory endCat) {
    int pos = spinner.getSelectedItemPosition();
    if (pos == 1) {
      return TpaFoulCategory.POCKET_FOUL;
    }
    if (pos == 2) {
      return TpaFoulCategory.NO_HIT_FOUL;
    }
    return endCat == TpaEndCategory.NONE ? TpaFoulCategory.POCKET_FOUL : TpaFoulCategory.NONE;
  }

  private static CheckBox makeCheck(Context context, int resId) {
    CheckBox box = new CheckBox(context);
    box.setText(resId);
    return box;
  }

  private static int parseNonNeg(String raw) {
    try {
      return Math.max(0, Integer.parseInt(raw.trim()));
    } catch (Exception ex) {
      return 0;
    }
  }
}
