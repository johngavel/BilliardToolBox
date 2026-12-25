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
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaFoulCategory;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import java.util.List;
import java.util.function.Consumer;

/** Standalone Accu-Stats TPA turn-entry card supporting orthogonal end-category + foul frames. */
final class TpaTurnEntryCard {

  private static final List<String> FOUL_LABELS =
      List.of("No Foul", "Pocket / Scratch Foul (P)", "No-Hit Foul (N)");

  private record TurnControls(
      EditText breakInput,
      EditText runInput,
      Spinner foulSpinner,
      CheckBox soloSafeOk,
      CheckBox easierSpot,
      CheckBox preSafety,
      CheckBox pushOut,
      CheckBox miscue,
      CheckBox kickFirst,
      CheckBox kickMid) {}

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
    EditText[] counts = addCountsRow(context, card);
    Spinner foulSpinner = UiSupport.makeSpinner(context, FOUL_LABELS);
    UiSupport.addLabeledField(
        card,
        context,
        "Foul Modifier (combines with Miss / Kick / Safety / Foul Only)",
        foulSpinner);

    CheckBox preSafety = makeCheck(context, R.string.tpa_preplanned_safety_x, false);
    CheckBox soloSafeOk = makeCheck(context, R.string.tpa_solo_safety_ok, true);
    CheckBox easierSpot = makeCheck(context, R.string.tpa_easier_spot_n, false);
    CheckBox pushOut = makeCheck(context, R.string.tpa_push_out_p, false);
    CheckBox miscue = makeCheck(context, R.string.tpa_miscue_q, false);
    CheckBox kickFirst = makeCheck(context, R.string.tpa_kick_first, false);
    CheckBox kickMid = makeCheck(context, R.string.tpa_kick_mid, false);

    card.addView(preSafety);
    card.addView(session.soloMode() ? soloSafeOk : pushOut);
    card.addView(easierSpot);
    card.addView(miscue);
    card.addView(kickFirst);
    card.addView(kickMid);
    return new TurnControls(
        counts[0],
        counts[1],
        foulSpinner,
        soloSafeOk,
        easierSpot,
        preSafety,
        pushOut,
        miscue,
        kickFirst,
        kickMid);
  }

  private static EditText[] addCountsRow(Context context, LinearLayout card) {
    LinearLayout countsRow = UiSupport.makeRow(context);
    EditText breakInput = UiSupport.makeNumberInput(context, "Break balls (0)", "0");
    EditText runInput = UiSupport.makeNumberInput(context, "Run balls (0)", "0");
    countsRow.addView(
        UiSupport.makeLabeledField(context, "Break Balls", breakInput),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    countsRow.addView(
        UiSupport.makeLabeledField(context, "Run Balls", runInput),
        UiSupport.weightedParams(context, 0));
    card.addView(countsRow);
    return new EditText[] {breakInput, runInput};
  }

  private static void addActionButtons(
      Context context,
      TpaMatchRecord session,
      LinearLayout card,
      TurnControls c,
      Consumer<TpaTurnRequest> onSubmit) {
    LinearLayout r1 = UiSupport.makeRow(context);
    r1.addView(
        UiSupport.makePrimaryButton(
            context,
            "Won Rack (*)",
            v -> onSubmit.accept(toRequest(session, c, TpaEndCategory.WON_RACK, true))),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r1.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Miss (M)",
            v -> onSubmit.accept(toRequest(session, c, TpaEndCategory.MISS, false))),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r1.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Safety (S)",
            v -> onSubmit.accept(toRequest(session, c, TpaEndCategory.SAFETY, false))),
        UiSupport.weightedParams(context, 0));
    card.addView(r1);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    addSecondaryActionRow(context, session, card, c, onSubmit);
  }

  private static void addSecondaryActionRow(
      Context context,
      TpaMatchRecord session,
      LinearLayout card,
      TurnControls c,
      Consumer<TpaTurnRequest> onSubmit) {
    LinearLayout r2 = UiSupport.makeRow(context);
    r2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Kick (K)",
            v -> onSubmit.accept(toRequest(session, c, TpaEndCategory.KICK, false))),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r2.addView(
        UiSupport.makeSecondaryButton(
            context, "Dry Break", v -> onSubmit.accept(toDryBreakRequest(session, c))),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Foul Only",
            v -> onSubmit.accept(toRequest(session, c, TpaEndCategory.NONE, false))),
        UiSupport.weightedParams(context, 0));
    card.addView(r2);
  }

  private static TpaTurnRequest toDryBreakRequest(TpaMatchRecord session, TurnControls c) {
    return new TpaTurnRequest(
        session.activePlayer(),
        parseNonNeg(c.breakInput().getText().toString()),
        parseNonNeg(c.runInput().getText().toString()),
        false,
        TpaEndCategory.NONE,
        TpaFoulCategory.NONE,
        null,
        false,
        false,
        false,
        false,
        c.kickFirst().isChecked(),
        c.kickMid().isChecked());
  }

  private static TpaTurnRequest toRequest(
      TpaMatchRecord session, TurnControls c, TpaEndCategory endCat, boolean rackWon) {
    TpaFoulCategory foul = selectedFoul(c.foulSpinner(), endCat, rackWon);
    Boolean soloSuccess =
        session.soloMode() && endCat == TpaEndCategory.SAFETY ? c.soloSafeOk().isChecked() : null;
    return new TpaTurnRequest(
        session.activePlayer(),
        parseNonNeg(c.breakInput().getText().toString()),
        parseNonNeg(c.runInput().getText().toString()),
        rackWon,
        endCat,
        foul,
        soloSuccess,
        endCat == TpaEndCategory.MISS && c.easierSpot().isChecked(),
        endCat == TpaEndCategory.SAFETY && c.preSafety().isChecked(),
        !session.soloMode() && endCat == TpaEndCategory.SAFETY && c.pushOut().isChecked(),
        endCat == TpaEndCategory.MISS && c.miscue().isChecked(),
        c.kickFirst().isChecked(),
        c.kickMid().isChecked());
  }

  private static TpaFoulCategory selectedFoul(
      Spinner spinner, TpaEndCategory endCat, boolean rackWon) {
    if (rackWon) {
      return TpaFoulCategory.NONE;
    }
    int pos = spinner.getSelectedItemPosition();
    if (pos == 1) {
      return TpaFoulCategory.POCKET_FOUL;
    }
    if (pos == 2) {
      return TpaFoulCategory.NO_HIT_FOUL;
    }
    return endCat == TpaEndCategory.NONE ? TpaFoulCategory.POCKET_FOUL : TpaFoulCategory.NONE;
  }

  private static CheckBox makeCheck(Context context, int resId, boolean checked) {
    CheckBox box = new CheckBox(context);
    box.setText(resId);
    box.setChecked(checked);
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
