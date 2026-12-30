/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.Spinner;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaFoulCategory;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import java.util.List;
import java.util.function.Consumer;

/** Standalone Accu-Stats TPA turn-entry card using -/+ steppers and compact modifier chips. */
final class TpaTurnEntryCard {

  private static final int MAX_STANDALONE_BALLS = 15;
  private static final String KEY_PRE_SAFETY = "x";
  private static final String KEY_SOLO_SAFE_OK = "solo";
  private static final String KEY_PUSH_OUT = "p";
  private static final String KEY_EASY_MISS = "n";
  private static final String KEY_MISCUE = "q";
  private static final String KEY_KICK_FIRST = "kf";
  private static final String KEY_KICK_MID = "km";

  private record TurnControls(
      TpaUiWidgets.BallStepper breakStepper,
      TpaUiWidgets.BallStepper runStepper,
      Spinner foulSpinner,
      TpaUiWidgets.ModifierPanel modifiers) {}

  private TpaTurnEntryCard() {}

  static LinearLayout build(
      Context context, TpaMatchRecord session, Consumer<TpaTurnRequest> onSubmit) {
    LinearLayout card = UiSupport.makeCard(context);
    String shooter =
        session.activePlayer() == 1 ? session.playerOneName() : session.playerTwoName();
    card.addView(UiSupport.makeSectionTitle(context, "Record Turn - " + shooter));

    TurnControls c = buildControls(context, session, card);
    addActionButtons(context, session, card, c, onSubmit);
    return card;
  }

  private static TurnControls buildControls(
      Context context, TpaMatchRecord session, LinearLayout card) {
    TpaUiWidgets.BallStepper[] steppers = addBallSteppers(context, session, card);
    Spinner foulSpinner = UiSupport.makeSpinner(context, TpaCardSupport.FOUL_LABELS);
    UiSupport.addLabeledField(
        card,
        context,
        "Foul Modifier (combines with Miss / Kick / Safety / Foul Only)",
        foulSpinner);

    TpaUiWidgets.ModifierPanel modifiers = buildModifierPanel(context, session.soloMode());
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_XS));
    card.addView(modifiers.view());
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    return new TurnControls(steppers[0], steppers[1], foulSpinner, modifiers);
  }

  private static TpaUiWidgets.ModifierPanel buildModifierPanel(Context context, boolean soloMode) {
    TpaUiWidgets.ModifierOption modeOption =
        soloMode
            ? new TpaUiWidgets.ModifierOption(
                KEY_SOLO_SAFE_OK, context.getString(R.string.tpa_solo_safety_ok), true)
            : new TpaUiWidgets.ModifierOption(
                KEY_PUSH_OUT, context.getString(R.string.tpa_push_out_p), false);
    return new TpaUiWidgets.ModifierPanel(
        context,
        List.of(
            new TpaUiWidgets.ModifierOption(
                KEY_PRE_SAFETY, context.getString(R.string.tpa_preplanned_safety_x), false),
            modeOption,
            new TpaUiWidgets.ModifierOption(
                KEY_EASY_MISS, context.getString(R.string.tpa_easier_spot_n), false),
            new TpaUiWidgets.ModifierOption(
                KEY_MISCUE, context.getString(R.string.tpa_miscue_q), false),
            new TpaUiWidgets.ModifierOption(
                KEY_KICK_FIRST, context.getString(R.string.tpa_kick_first), false),
            new TpaUiWidgets.ModifierOption(
                KEY_KICK_MID, context.getString(R.string.tpa_kick_mid), false)));
  }

  private static TpaUiWidgets.BallStepper[] addBallSteppers(
      Context context, TpaMatchRecord session, LinearLayout card) {
    boolean isBreakTurn = TpaCardSupport.isStandaloneBreakTurn(session);
    TpaUiWidgets.BallStepper breakStepper =
        new TpaUiWidgets.BallStepper(
            context,
            isBreakTurn ? "Break Balls" : "Break (Not Break)",
            0,
            MAX_STANDALONE_BALLS,
            isBreakTurn);
    TpaUiWidgets.BallStepper runStepper =
        new TpaUiWidgets.BallStepper(context, "Run Balls", 0, MAX_STANDALONE_BALLS, true);
    LinearLayout countsRow = UiSupport.makeRow(context);
    countsRow.addView(breakStepper.view(), UiSupport.weightedParams(context, UiSupport.GAP_LG));
    countsRow.addView(runStepper.view(), UiSupport.weightedParams(context, 0));
    card.addView(countsRow);
    return new TpaUiWidgets.BallStepper[] {breakStepper, runStepper};
  }

  private static void addActionButtons(
      Context context,
      TpaMatchRecord session,
      LinearLayout card,
      TurnControls c,
      Consumer<TpaTurnRequest> onSubmit) {
    String shooter =
        session.activePlayer() == 1 ? session.playerOneName() : session.playerTwoName();
    TpaUiWidgets.addSubSectionHeader(context, card, "End Turn", true);
    LinearLayout r1 = UiSupport.makeRow(context);
    r1.addView(
        UiSupport.makePrimaryButton(
            context,
            "Miss (M)",
            v -> onSubmit.accept(toRequest(session, c, TpaEndCategory.MISS, false))),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r1.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Safety (S)",
            v -> onSubmit.accept(toRequest(session, c, TpaEndCategory.SAFETY, false))),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r1.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Kick (K)",
            v -> onSubmit.accept(toRequest(session, c, TpaEndCategory.KICK, false))),
        UiSupport.weightedParams(context, 0));
    card.addView(r1);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    addSecondaryActionRow(context, session, card, c, onSubmit);
    TpaUiWidgets.addSubSectionHeader(context, card, "End Rack (" + shooter + ")", true);
    card.addView(
        UiSupport.makePrimaryButton(
            context,
            "Won Rack (*)",
            v -> onSubmit.accept(toRequest(session, c, TpaEndCategory.WON_RACK, true))));
  }

  private static void addSecondaryActionRow(
      Context context,
      TpaMatchRecord session,
      LinearLayout card,
      TurnControls c,
      Consumer<TpaTurnRequest> onSubmit) {
    LinearLayout r2 = UiSupport.makeRow(context);
    if (TpaCardSupport.isStandaloneBreakTurn(session)) {
      android.widget.Button dryBtn =
          UiSupport.makeSecondaryButton(
              context, "Dry Break", v -> submitDryBreak(context, session, c, onSubmit));
      Runnable syncDry =
          () ->
              TpaCardSupport.setEnabledDimmed(
                  dryBtn, c.breakStepper().value() == 0 && c.runStepper().value() == 0);
      syncDry.run();
      c.breakStepper().setOnChangeListener(syncDry);
      c.runStepper().setOnChangeListener(syncDry);
      r2.addView(dryBtn, UiSupport.weightedParams(context, UiSupport.GAP_XS));
    }
    r2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Foul Only",
            v -> onSubmit.accept(toRequest(session, c, TpaEndCategory.NONE, false))),
        UiSupport.weightedParams(context, 0));
    card.addView(r2);
  }

  private static void submitDryBreak(
      Context context, TpaMatchRecord session, TurnControls c, Consumer<TpaTurnRequest> onSubmit) {
    if (c.breakStepper().value() > 0 || c.runStepper().value() > 0) {
      UiSupport.showToast(context, "Dry Break requires 0 pocketed balls");
      return;
    }
    onSubmit.accept(toDryBreakRequest(session));
  }

  private static TpaTurnRequest toDryBreakRequest(TpaMatchRecord session) {
    return new TpaTurnRequest(
        session.activePlayer(),
        0,
        0,
        false,
        TpaEndCategory.NONE,
        TpaFoulCategory.NONE,
        null,
        false,
        false,
        false,
        false,
        false,
        false);
  }

  private static TpaTurnRequest toRequest(
      TpaMatchRecord session, TurnControls c, TpaEndCategory endCat, boolean rackWon) {
    TpaFoulCategory foul = TpaCardSupport.selectedFoul(c.foulSpinner(), endCat, rackWon);
    TpaUiWidgets.ModifierPanel mods = c.modifiers();
    Boolean soloSuccess =
        session.soloMode() && endCat == TpaEndCategory.SAFETY
            ? mods.isSelected(KEY_SOLO_SAFE_OK)
            : null;
    return new TpaTurnRequest(
        session.activePlayer(),
        c.breakStepper().value(),
        c.runStepper().value(),
        rackWon,
        endCat,
        foul,
        soloSuccess,
        endCat == TpaEndCategory.MISS && mods.isSelected(KEY_EASY_MISS),
        endCat == TpaEndCategory.SAFETY && mods.isSelected(KEY_PRE_SAFETY),
        !session.soloMode() && endCat == TpaEndCategory.SAFETY && mods.isSelected(KEY_PUSH_OUT),
        endCat == TpaEndCategory.MISS && mods.isSelected(KEY_MISCUE),
        mods.isSelected(KEY_KICK_FIRST),
        mods.isSelected(KEY_KICK_MID));
  }
}
