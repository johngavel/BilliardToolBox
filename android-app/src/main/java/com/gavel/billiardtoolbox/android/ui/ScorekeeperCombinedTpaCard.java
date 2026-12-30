/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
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

/**
 * Combined APA 8-Ball / 9-Ball + Accu-Stats TPA turn-entry card with steppers &amp; compact tags.
 */
final class ScorekeeperCombinedTpaCard {

  private static final int EIGHT_BALL_MAX_RUN = 8;
  private static final String KEY_PRE_SAFETY = "x";
  private static final String KEY_EASY_MISS = "n";
  private static final String KEY_MISCUE = "q";
  private static final String KEY_KICK_FIRST = "kf";
  private static final String KEY_KICK_MID = "km";
  private static final List<String> EIGHT_BALL_WIN_TAGS = List.of("Standard Win", "B&R", "8OB");
  private static final List<String> EIGHT_BALL_NON_BREAK_WIN_TAGS = List.of("Standard Win");
  private static final List<String> EIGHT_BALL_LOSS_TAGS =
      List.of("Early 8", "Scratch on 8", "Wrong Pocket 8", "Scratch on 8OB");
  private static final List<String> EIGHT_BALL_NON_BREAK_LOSS_TAGS =
      List.of("Early 8", "Scratch on 8", "Wrong Pocket 8");

  private record CombinedFields(
      TpaUiWidgets.BallStepper breakStepper,
      TpaUiWidgets.BallStepper runStepper,
      Spinner foulSpinner,
      Spinner eightWinTag,
      Spinner eightLossTag,
      TpaUiWidgets.ModifierPanel modifiers) {}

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
      TpaUiWidgets.TurnDraft draft,
      ScorekeeperEightBallControls.MutationRunner mutate) {
    CardHost host = new CardHost(context, app, match, mutate);
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(UiSupport.makeSectionTitle(context, "Linked Accu-Stats TPA Turn"));
    appendLiveTpaStats(context, match, card);

    CombinedFields fields = buildFields(context, app, match, draft, card);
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
    return TpaUiWidgets.formatErrorSummary(name, e);
  }

  private static CombinedFields buildFields(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      TpaUiWidgets.TurnDraft draft,
      LinearLayout card) {
    TpaUiWidgets.BallStepper[] steppers = addBallSteppers(context, app, match, draft, card);
    Spinner foulSpinner = UiSupport.makeSpinner(context, TpaCardSupport.FOUL_LABELS);
    TpaUiWidgets.bindSpinnerSelection(foulSpinner, draft.foulPos, pos -> draft.foulPos = pos);
    UiSupport.addLabeledField(
        card,
        context,
        "Foul Modifier (combines with Miss / Safety / Kick / Foul Only)",
        foulSpinner);

    boolean isBreakTurn = app.matchService().isBreakTurnOfCurrentRack();
    Spinner winTag =
        UiSupport.makeSpinner(
            context, isBreakTurn ? EIGHT_BALL_WIN_TAGS : EIGHT_BALL_NON_BREAK_WIN_TAGS);
    TpaUiWidgets.bindSpinnerSelection(winTag, draft.eightWinPos, pos -> draft.eightWinPos = pos);
    Spinner lossTag =
        UiSupport.makeSpinner(
            context, isBreakTurn ? EIGHT_BALL_LOSS_TAGS : EIGHT_BALL_NON_BREAK_LOSS_TAGS);
    TpaUiWidgets.bindSpinnerSelection(lossTag, draft.eightLossPos, pos -> draft.eightLossPos = pos);
    if (match.discipline() == Discipline.APA_EIGHT_BALL) {
      UiSupport.addLabeledField(card, context, "8-Ball Rack Win Tag", winTag);
      UiSupport.addLabeledField(card, context, "8-Ball Rack Loss Tag (Opponent Wins)", lossTag);
    }

    TpaUiWidgets.ModifierPanel modifiers = buildModifierPanel(context, draft);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_XS));
    card.addView(modifiers.view());
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    return new CombinedFields(steppers[0], steppers[1], foulSpinner, winTag, lossTag, modifiers);
  }

  private static TpaUiWidgets.ModifierPanel buildModifierPanel(
      Context context, TpaUiWidgets.TurnDraft draft) {
    return new TpaUiWidgets.ModifierPanel(
        context,
        List.of(
            new TpaUiWidgets.ModifierOption(
                KEY_PRE_SAFETY,
                context.getString(R.string.tpa_preplanned_safety_x),
                draft.selectedModifiers.contains(KEY_PRE_SAFETY)),
            new TpaUiWidgets.ModifierOption(
                KEY_EASY_MISS,
                context.getString(R.string.tpa_easier_spot_n),
                draft.selectedModifiers.contains(KEY_EASY_MISS)),
            new TpaUiWidgets.ModifierOption(
                KEY_MISCUE,
                context.getString(R.string.tpa_miscue_q),
                draft.selectedModifiers.contains(KEY_MISCUE)),
            new TpaUiWidgets.ModifierOption(
                KEY_KICK_FIRST,
                context.getString(R.string.tpa_kick_first),
                draft.selectedModifiers.contains(KEY_KICK_FIRST)),
            new TpaUiWidgets.ModifierOption(
                KEY_KICK_MID,
                context.getString(R.string.tpa_kick_mid),
                draft.selectedModifiers.contains(KEY_KICK_MID))),
        draft.modifiersExpanded,
        exp -> draft.modifiersExpanded = exp,
        (key, selected) -> {
          if (selected) {
            draft.selectedModifiers.add(key);
          } else {
            draft.selectedModifiers.remove(key);
          }
        });
  }

  private static TpaUiWidgets.BallStepper[] addBallSteppers(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      TpaUiWidgets.TurnDraft draft,
      LinearLayout card) {
    boolean isNineBall = match.discipline() == Discipline.APA_NINE_BALL;
    boolean isBreakTurn = app.matchService().isBreakTurnOfCurrentRack();
    int autoBalls = isNineBall ? app.matchService().previewCurrentNineBallTurnBalls() : 0;

    boolean breakEnabled = isBreakTurn && (!isNineBall || autoBalls > 0);
    int breakMax = isNineBall ? autoBalls : EIGHT_BALL_MAX_RUN;
    draft.breakBalls = breakEnabled ? Math.min(draft.breakBalls, breakMax) : 0;
    int runMax = isNineBall ? autoBalls : EIGHT_BALL_MAX_RUN;
    int initialRun = isNineBall ? autoBalls : Math.min(draft.runBalls, EIGHT_BALL_MAX_RUN);

    TpaUiWidgets.BallStepper breakStepper =
        new TpaUiWidgets.BallStepper(
            context,
            isBreakTurn ? "Break Balls" : "Break (Not Break)",
            draft.breakBalls,
            breakMax,
            breakEnabled,
            v -> draft.breakBalls = v);
    TpaUiWidgets.BallStepper runStepper =
        new TpaUiWidgets.BallStepper(
            context,
            isNineBall ? "Turn Balls (Auto)" : "Run Balls",
            initialRun,
            runMax,
            !isNineBall,
            v -> draft.runBalls = v);

    LinearLayout ballsRow = UiSupport.makeRow(context);
    ballsRow.addView(breakStepper.view(), UiSupport.weightedParams(context, UiSupport.GAP_LG));
    ballsRow.addView(runStepper.view(), UiSupport.weightedParams(context, 0));
    card.addView(ballsRow);
    return new TpaUiWidgets.BallStepper[] {breakStepper, runStepper};
  }

  private static void addEndTurnButtons(CardHost host, LinearLayout card, CombinedFields f) {
    Context context = host.context();
    TpaUiWidgets.addSubSectionHeader(context, card, "End Turn", true);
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
    boolean isBreakTurn = host.app().matchService().isBreakTurnOfCurrentRack();
    if (isBreakTurn) {
      android.widget.Button dryBtn =
          UiSupport.makeSecondaryButton(context, "Dry Break (0 Err)", v -> submitDryBreak(host, f));
      Runnable syncDry =
          () ->
              TpaCardSupport.setEnabledDimmed(
                  dryBtn, f.breakStepper().value() == 0 && f.runStepper().value() == 0);
      syncDry.run();
      f.breakStepper().setOnChangeListener(syncDry);
      f.runStepper().setOnChangeListener(syncDry);
      row2.addView(dryBtn, UiSupport.weightedParams(context, UiSupport.GAP_XS));
    }
    row2.addView(
        UiSupport.makeSecondaryButton(
            context,
            isBreakTurn ? "Foul Only (Scratch / Break)" : "Foul Only (Scratch)",
            v -> submitNonWin(host, f, TpaEndCategory.NONE)),
        UiSupport.weightedParams(context, 0));
    card.addView(row2);
  }

  private static void addEightBallOutcomeButtons(
      CardHost host, LinearLayout card, CombinedFields f) {
    Context context = host.context();
    String shooterName =
        host.match().activePlayer() == 1
            ? host.match().playerOneName()
            : host.match().playerTwoName();
    TpaUiWidgets.addSubSectionHeader(context, card, "End Rack (" + shooterName + ")", true);
    LinearLayout row = UiSupport.makeRow(context);
    row.addView(
        UiSupport.makePrimaryButton(context, "Won Rack (*)", v -> submitEightBallWin(host, f)),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    String oppName =
        host.match().activePlayer() == 1
            ? host.match().playerTwoName()
            : host.match().playerOneName();
    row.addView(
        TpaUiWidgets.makeDangerSecondaryButton(
            context, "8-Ball Loss (" + oppName + " Wins)", v -> submitEightBallLoss(host, f)),
        UiSupport.weightedParams(context, 0));
    card.addView(row);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    card.addView(
        UiSupport.makeSmallButton(
            context,
            "Stalemate Rack (X)",
            v ->
                ScorekeeperEightBallControls.confirmStalemate(
                    context, host.app(), host.match(), null, host.mutate())));
  }

  private static void submitDryBreak(CardHost host, CombinedFields f) {
    if (f.breakStepper().value() > 0 || f.runStepper().value() > 0) {
      UiSupport.showToast(host.context(), "Dry Break requires 0 pocketed balls");
      return;
    }
    TpaTurnRequest req =
        buildRequest(
            host, f, new TurnOutcome(TpaEndCategory.NONE, TpaFoulCategory.NONE, false, false));
    runCombined(host, new ApaEightBallEngine.CombinedEightBallTurn(req, false, false, ""));
  }

  private static void submitNonWin(CardHost host, CombinedFields f, TpaEndCategory endCat) {
    TpaFoulCategory foul = TpaCardSupport.selectedFoul(f.foulSpinner(), endCat, false);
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
    DialogLifecycleHelper.showTracked(
        host.context(),
        new MaterialAlertDialogBuilder(host.context())
            .setTitle("Confirm 8-Ball Loss (" + lossTag + ")")
            .setMessage(
                "Award Rack " + host.match().currentRackNumber() + " win to " + oppName + "?")
            .setPositiveButton(
                "Award to " + oppName, (d, w) -> commitEightBallLoss(host, f, lossTag))
            .setNegativeButton("Cancel", null)
            .create());
  }

  private static void commitEightBallLoss(CardHost host, CombinedFields f, String lossTag) {
    boolean scratchOn8ob = "Scratch on 8OB".equals(lossTag);
    boolean scratchLoss = lossTag.startsWith("Scratch");
    TpaEndCategory endCat = scratchOn8ob ? TpaEndCategory.NONE : TpaEndCategory.MISS;
    TpaFoulCategory foul =
        scratchLoss
            ? TpaFoulCategory.POCKET_FOUL
            : TpaCardSupport.selectedFoul(f.foulSpinner(), TpaEndCategory.MISS, false);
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
    boolean isBreakTurn = app.matchService().isBreakTurnOfCurrentRack();
    int breakBalls = isBreakTurn ? f.breakStepper().value() : 0;
    int runBalls;
    if (outcome.zeroRun()) {
      runBalls = 0;
    } else if (match.discipline() == Discipline.APA_NINE_BALL) {
      int totalTurn = app.matchService().previewCurrentNineBallTurnBalls();
      breakBalls = isBreakTurn ? Math.min(breakBalls, totalTurn) : 0;
      runBalls = Math.max(0, totalTurn - breakBalls);
    } else {
      runBalls = f.runStepper().value();
    }
    TpaEndCategory endCat = outcome.endCat();
    TpaUiWidgets.ModifierPanel mods = f.modifiers();
    return new TpaTurnRequest(
        match.activePlayer(),
        breakBalls,
        runBalls,
        outcome.rackWon(),
        endCat,
        outcome.foul(),
        null,
        endCat == TpaEndCategory.MISS && mods.isSelected(KEY_EASY_MISS),
        endCat == TpaEndCategory.SAFETY && mods.isSelected(KEY_PRE_SAFETY),
        false,
        endCat == TpaEndCategory.MISS && mods.isSelected(KEY_MISCUE),
        mods.isSelected(KEY_KICK_FIRST),
        mods.isSelected(KEY_KICK_MID));
  }
}
