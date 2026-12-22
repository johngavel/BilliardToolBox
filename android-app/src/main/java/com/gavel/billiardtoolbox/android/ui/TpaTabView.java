/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaErrorCounts;
import com.gavel.billiardtoolbox.core.model.TpaFoulCategory;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaPlayerSummary;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.service.MatchSummaryFormatter;
import com.gavel.billiardtoolbox.core.service.TpaCalculatorEngine;
import com.gavel.billiardtoolbox.core.service.TpaSessionService;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** TPA & Analytics tab providing standalone Accu-Stats scoring, career TPA trends, and history. */
public final class TpaTabView {

  private final Context context;
  private final BilliardToolBoxApp app;
  private final BiConsumer<String, String> exportHandler;
  private final Runnable statusChangedCallback;
  private final ScrollView root;
  private final LinearLayout content;

  public TpaTabView(
      Context context,
      BilliardToolBoxApp app,
      BiConsumer<String, String> exportHandler,
      Runnable statusChangedCallback) {
    this.context = context;
    this.app = app;
    this.exportHandler = exportHandler;
    this.statusChangedCallback = statusChangedCallback;
    this.root = new ScrollView(context);
    this.content = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    content.setPadding(pad, pad, pad, pad);
    root.addView(content);
    render();
  }

  public View view() {
    return root;
  }

  public void render() {
    content.removeAllViews();
    TpaMatchRecord active = app.tpaService().getActiveSession();
    if (active == null) {
      renderIdleState();
    } else {
      renderActiveSession(active);
    }
  }

  public boolean canUndo() {
    return app.tpaService().canUndo();
  }

  public void performUndo() {
    try {
      app.tpaService().undoLastTurn();
      render();
      statusChangedCallback.run();
      UiSupport.showToast(context, "Undid last TPA turn");
    } catch (Exception ex) {
      UiSupport.showError(context, "TPA Undo Failed", ex);
    }
  }

  public void shareActiveSummary() {
    TpaMatchRecord active = app.tpaService().getActiveSession();
    if (active == null) {
      UiSupport.showToast(context, "Start a TPA session to share a summary");
      return;
    }
    UiSupport.showShareSummaryDialog(
        context, "TPA Session Summary", MatchSummaryFormatter.formatTpaSummary(active));
  }

  private void renderIdleState() {
    LinearLayout hero = UiSupport.makeCard(context);
    hero.addView(UiSupport.makeSectionTitle(context, "Accu-Stats TPA Scorer"));
    hero.addView(
        UiSupport.makeMutedText(
            context,
            "Official Accu-Stats 5-error model (Miss, Break, Kick, Safety, Position): TPA = Balls / (Balls + Errors)."));
    hero.addView(UiSupport.verticalSpacer(context, 10));

    LinearLayout startRow = UiSupport.makeRow(context);
    startRow.addView(
        UiSupport.makePrimaryButton(context, "New 1P Solo TPA", v -> showNewTpaDialog(true)),
        UiSupport.weightedParams(context, 6));
    startRow.addView(
        UiSupport.makePrimaryButton(context, "New 2P 1v1 TPA", v -> showNewTpaDialog(false)),
        UiSupport.weightedParams(context, 0));
    hero.addView(startRow);
    hero.addView(UiSupport.verticalSpacer(context, 8));

    LinearLayout navRow = UiSupport.makeRow(context);
    navRow.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Career TPA & Equalizer Stats",
            v -> TpaDialogsAndAnalytics.showAnalyticsDashboard(context, app, exportHandler)),
        UiSupport.weightedParams(context, 6));
    navRow.addView(
        UiSupport.makeSecondaryButton(
            context,
            "TPA History",
            v ->
                TpaDialogsAndAnalytics.showTpaHistoryDialog(
                    context, app, exportHandler, this::render)),
        UiSupport.weightedParams(context, 0));
    hero.addView(navRow);
    content.addView(hero);

    TpaDialogsAndAnalytics.appendCareerQuickSummaryCard(context, app, content);
  }

  private void renderActiveSession(TpaMatchRecord session) {
    LinearLayout header = UiSupport.makeCard(context);
    LinearLayout pills = UiSupport.makeRow(context);
    pills.addView(
        UiSupport.makePill(context, session.soloMode() ? "1P Solo TPA" : "2P 1v1 TPA", true));
    pills.addView(spaceWidth(6));
    pills.addView(UiSupport.makePill(context, session.disciplineLabel(), false));
    pills.addView(spaceWidth(6));
    pills.addView(UiSupport.makePill(context, "Rack " + session.currentRackNumber(), false));
    header.addView(pills);
    header.addView(UiSupport.verticalSpacer(context, 6));
    header.addView(
        UiSupport.makeMutedText(
            context,
            "Date: "
                + session.sessionDate()
                + "  |  "
                + session.tableSize().label()
                + "  |  Inning "
                + session.currentInningNumber()
                + "  |  Active: "
                + (session.activePlayer() == 1
                    ? session.playerOneName()
                    : session.playerTwoName())));
    content.addView(header);

    List<TpaPlayerSummary> summaries =
        TpaCalculatorEngine.evaluate(
            session.innings(), session.playerOneName(), session.playerTwoName());
    LinearLayout scoreRow = UiSupport.makeRow(context);
    scoreRow.setBaselineAligned(false);
    scoreRow.addView(
        buildPlayerTpaCard(
            session.playerOneName(),
            session.playerOneScore(),
            summaries.get(0),
            session.activePlayer() == 1),
        UiSupport.weightedParams(context, session.soloMode() ? 0 : 8));
    if (!session.soloMode() && summaries.size() > 1) {
      scoreRow.addView(
          buildPlayerTpaCard(
              session.playerTwoName(),
              session.playerTwoScore(),
              summaries.get(1),
              session.activePlayer() == 2),
          UiSupport.weightedParams(context, 0));
    }
    content.addView(scoreRow);
    content.addView(UiSupport.verticalSpacer(context, 8));

    renderTurnEntryCard(session);
    renderScoresheetCard(session);
    renderActionCard(session);
  }

  private LinearLayout buildPlayerTpaCard(
      String name, int racksWon, TpaPlayerSummary summary, boolean active) {
    LinearLayout card = UiSupport.makeCard(context);
    if (active) {
      card.setBackgroundColor(UiSupport.color(context, R.color.accent_pill_bg));
    }
    TextView title = UiSupport.makeBodyText(context, name);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    card.addView(title);
    TextView bigTpa = UiSupport.makeSectionTitle(context, summary.formattedTpa());
    bigTpa.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
    bigTpa.setTextColor(UiSupport.color(context, R.color.accent_dark));
    card.addView(bigTpa);
    TpaErrorCounts err = summary.errorCounts();
    card.addView(
        UiSupport.makeMutedText(
            context,
            "Racks: "
                + racksWon
                + " | Balls: "
                + summary.ballsPocketed()
                + " | Err: "
                + err.totalErrors()));
    card.addView(
        UiSupport.makeMutedText(
            context,
            "M:"
                + err.missErrors()
                + " B:"
                + err.breakErrors()
                + " K:"
                + err.kickErrors()
                + " S:"
                + err.safetyErrors()
                + " P:"
                + err.positionErrors()));
    return card;
  }

  private void renderTurnEntryCard(TpaMatchRecord session) {
    LinearLayout card = UiSupport.makeCard(context);
    String shooter =
        session.activePlayer() == 1 ? session.playerOneName() : session.playerTwoName();
    card.addView(UiSupport.makeSectionTitle(context, "Record Turn - " + shooter));

    LinearLayout countsRow = UiSupport.makeRow(context);
    EditText breakInput = UiSupport.makeNumberInput(context, "Break balls (0)", "0");
    EditText runInput = UiSupport.makeNumberInput(context, "Run balls (0)", "0");
    countsRow.addView(
        UiSupport.makeLabeledField(context, "Break Balls", breakInput),
        UiSupport.weightedParams(context, 6));
    countsRow.addView(
        UiSupport.makeLabeledField(context, "Run Balls", runInput),
        UiSupport.weightedParams(context, 0));
    card.addView(countsRow);

    CheckBox preSafety = new CheckBox(context);
    preSafety.setText(R.string.tpa_preplanned_safety_x);
    CheckBox soloSafeOk = new CheckBox(context);
    soloSafeOk.setText(R.string.tpa_solo_safety_ok);
    soloSafeOk.setChecked(true);
    CheckBox easierSpot = new CheckBox(context);
    easierSpot.setText(R.string.tpa_easier_spot_n);
    CheckBox pushOut = new CheckBox(context);
    pushOut.setText(R.string.tpa_push_out_p);
    CheckBox miscue = new CheckBox(context);
    miscue.setText(R.string.tpa_miscue_q);
    CheckBox kickFirst = new CheckBox(context);
    kickFirst.setText(R.string.tpa_kick_first);
    CheckBox kickMid = new CheckBox(context);
    kickMid.setText(R.string.tpa_kick_mid);

    card.addView(preSafety);
    if (session.soloMode()) {
      card.addView(soloSafeOk);
    }
    card.addView(easierSpot);
    card.addView(pushOut);
    card.addView(miscue);
    card.addView(kickFirst);
    card.addView(kickMid);

    LinearLayout r1 = UiSupport.makeRow(context);
    r1.addView(
        UiSupport.makePrimaryButton(
            context,
            "Won Rack (*)",
            v ->
                submitTurn(
                    session,
                    breakInput,
                    runInput,
                    true,
                    TpaEndCategory.WON_RACK,
                    TpaFoulCategory.NONE,
                    soloSafeOk,
                    easierSpot,
                    preSafety,
                    pushOut,
                    miscue,
                    kickFirst,
                    kickMid)),
        UiSupport.weightedParams(context, 4));
    r1.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Miss (M)",
            v ->
                submitTurn(
                    session,
                    breakInput,
                    runInput,
                    false,
                    TpaEndCategory.MISS,
                    TpaFoulCategory.NONE,
                    soloSafeOk,
                    easierSpot,
                    preSafety,
                    pushOut,
                    miscue,
                    kickFirst,
                    kickMid)),
        UiSupport.weightedParams(context, 4));
    r1.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Safety (S)",
            v ->
                submitTurn(
                    session,
                    breakInput,
                    runInput,
                    false,
                    TpaEndCategory.SAFETY,
                    TpaFoulCategory.NONE,
                    soloSafeOk,
                    easierSpot,
                    preSafety,
                    pushOut,
                    miscue,
                    kickFirst,
                    kickMid)),
        UiSupport.weightedParams(context, 0));
    card.addView(r1);
    card.addView(UiSupport.verticalSpacer(context, 6));

    LinearLayout r2 = UiSupport.makeRow(context);
    r2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Kick (K)",
            v ->
                submitTurn(
                    session,
                    breakInput,
                    runInput,
                    false,
                    TpaEndCategory.KICK,
                    TpaFoulCategory.NONE,
                    soloSafeOk,
                    easierSpot,
                    preSafety,
                    pushOut,
                    miscue,
                    kickFirst,
                    kickMid)),
        UiSupport.weightedParams(context, 4));
    r2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Pocket Foul",
            v ->
                submitTurn(
                    session,
                    breakInput,
                    runInput,
                    false,
                    TpaEndCategory.NONE,
                    TpaFoulCategory.POCKET_FOUL,
                    soloSafeOk,
                    easierSpot,
                    preSafety,
                    pushOut,
                    miscue,
                    kickFirst,
                    kickMid)),
        UiSupport.weightedParams(context, 4));
    r2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "No-Hit Foul",
            v ->
                submitTurn(
                    session,
                    breakInput,
                    runInput,
                    false,
                    TpaEndCategory.NONE,
                    TpaFoulCategory.NO_HIT_FOUL,
                    soloSafeOk,
                    easierSpot,
                    preSafety,
                    pushOut,
                    miscue,
                    kickFirst,
                    kickMid)),
        UiSupport.weightedParams(context, 0));
    card.addView(r2);
    content.addView(card);
  }

  private void submitTurn(
      TpaMatchRecord session,
      EditText breakInput,
      EditText runInput,
      boolean rackWon,
      TpaEndCategory endCat,
      TpaFoulCategory foulCat,
      CheckBox soloSafeOk,
      CheckBox easierSpot,
      CheckBox preSafety,
      CheckBox pushOut,
      CheckBox miscue,
      CheckBox kickFirst,
      CheckBox kickMid) {
    Boolean soloSuccess =
        session.soloMode() && endCat == TpaEndCategory.SAFETY ? soloSafeOk.isChecked() : null;
    TpaTurnRequest req =
        new TpaTurnRequest(
            session.activePlayer(),
            parseNonNeg(breakInput.getText().toString()),
            parseNonNeg(runInput.getText().toString()),
            rackWon,
            endCat,
            foulCat,
            soloSuccess,
            easierSpot.isChecked(),
            preSafety.isChecked(),
            pushOut.isChecked(),
            miscue.isChecked(),
            kickFirst.isChecked(),
            kickMid.isChecked());
    try {
      app.tpaService().recordTurn(req);
      render();
      statusChangedCallback.run();
    } catch (Exception ex) {
      UiSupport.showError(context, "TPA Entry Error", ex);
    }
  }

  private void renderScoresheetCard(TpaMatchRecord session) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(UiSupport.makeSectionTitle(context, "Inning Scoresheet"));
    List<TpaInningEntry> entries = session.innings();
    if (entries.isEmpty()) {
      card.addView(UiSupport.makeMutedText(context, "No turns recorded yet."));
    } else {
      int start = Math.max(0, entries.size() - 12);
      for (int i = entries.size() - 1; i >= start; i--) {
        TpaInningEntry e = entries.get(i);
        String who = e.player() == 1 ? session.playerOneName() : session.playerTwoName();
        card.addView(
            UiSupport.makeBodyText(
                context,
                "Rack "
                    + e.rackNumber()
                    + " Inn "
                    + e.inningNumber()
                    + " ("
                    + who
                    + "): "
                    + e.formatNotation()));
      }
    }
    content.addView(card);
  }

  private void renderActionCard(TpaMatchRecord session) {
    LinearLayout card = UiSupport.makeCard(context);
    LinearLayout r1 = UiSupport.makeRow(context);
    View undoBtn = UiSupport.makeSecondaryButton(context, "Undo Turn", v -> performUndo());
    undoBtn.setEnabled(app.tpaService().canUndo());
    r1.addView(undoBtn, UiSupport.weightedParams(context, 4));
    r1.addView(
        UiSupport.makeSecondaryButton(context, "Share Summary", v -> shareActiveSummary()),
        UiSupport.weightedParams(context, 4));
    r1.addView(
        UiSupport.makePrimaryButton(context, "Save & Archive", v -> showSaveTpaDialog(session)),
        UiSupport.weightedParams(context, 0));
    card.addView(r1);
    card.addView(UiSupport.verticalSpacer(context, 6));
    LinearLayout r2 = UiSupport.makeRow(context);
    r2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Analytics Dashboard",
            v -> TpaDialogsAndAnalytics.showAnalyticsDashboard(context, app, exportHandler)),
        UiSupport.weightedParams(context, 4));
    r2.addView(
        UiSupport.makeSecondaryButton(context, "Discard Session", v -> confirmDiscardTpa()),
        UiSupport.weightedParams(context, 0));
    card.addView(r2);
    content.addView(card);
  }

  private void showNewTpaDialog(boolean soloMode) {
    List<PlayerProfile> profiles = loadProfilesQuietly();
    ScrollView scroll = new ScrollView(context);
    LinearLayout form = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    form.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    scroll.addView(form);

    EditText discInput = UiSupport.makeInput(context, "Discipline label", "9-Ball Practice");
    Spinner tableSpinner = UiSupport.makeSpinner(context, List.of(TableSize.values()));
    tableSpinner.setSelection(app.settings().defaultTableSize().ordinal());

    List<String> profNames = new ArrayList<>();
    profNames.add("(Custom Player)");
    for (PlayerProfile p : profiles) {
      profNames.add(p.name());
    }
    Spinner p1Spinner = UiSupport.makeSpinner(context, profNames);
    Spinner p2Spinner = UiSupport.makeSpinner(context, profNames);
    EditText p1Name = UiSupport.makeInput(context, "Player 1 Name", "Player 1");
    EditText p2Name = UiSupport.makeInput(context, "Player 2 Name", "Player 2");
    if (!profiles.isEmpty()) {
      p1Spinner.setSelection(1);
      p1Name.setText(profiles.get(0).name());
    }
    LocalDate[] date = {LocalDate.now(app.clock())};
    EditText notes = UiSupport.makeInput(context, "Session notes", "");

    UiSupport.addLabeledField(form, context, "Discipline Label", discInput);
    UiSupport.addLabeledField(form, context, "Table Size", tableSpinner);
    UiSupport.addLabeledField(form, context, "Player 1 Profile (Optional)", p1Spinner);
    UiSupport.addLabeledField(form, context, "Player 1 Name", p1Name);
    if (!soloMode) {
      UiSupport.addLabeledField(form, context, "Player 2 Profile (Optional)", p2Spinner);
      UiSupport.addLabeledField(form, context, "Player 2 Name", p2Name);
    }
    form.addView(UiSupport.makeDateButton(context, date[0], d -> date[0] = d));
    UiSupport.addLabeledField(form, context, "Session Notes (Optional)", notes);

    new MaterialAlertDialogBuilder(context)
        .setTitle(soloMode ? "New 1P Solo TPA Session" : "New 2P 1v1 TPA Session")
        .setView(scroll)
        .setPositiveButton(
            "Start",
            (d, w) -> {
              try {
                int p1Idx = p1Spinner.getSelectedItemPosition();
                int p2Idx = p2Spinner.getSelectedItemPosition();
                String p1Id = p1Idx > 0 ? profiles.get(p1Idx - 1).id() : null;
                String p2Id = !soloMode && p2Idx > 0 ? profiles.get(p2Idx - 1).id() : null;
                String finalP1 =
                    p1Idx > 0 ? profiles.get(p1Idx - 1).name() : p1Name.getText().toString();
                String finalP2 =
                    soloMode
                        ? ""
                        : (p2Idx > 0
                            ? profiles.get(p2Idx - 1).name()
                            : p2Name.getText().toString());
                app.tpaService()
                    .startSession(
                        new TpaSessionService.TpaSetupRequest(
                            soloMode,
                            discInput.getText().toString(),
                            (TableSize) tableSpinner.getSelectedItem(),
                            p1Id,
                            p2Id,
                            finalP1,
                            finalP2,
                            1,
                            date[0],
                            notes.getText().toString()));
                render();
                statusChangedCallback.run();
              } catch (Exception ex) {
                UiSupport.showError(context, "Unable to Start TPA Session", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  private void showSaveTpaDialog(TpaMatchRecord session) {
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    col.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    LocalDate[] date = {session.sessionDate()};
    col.addView(UiSupport.makeDateButton(context, date[0], d -> date[0] = d));
    EditText notes = UiSupport.makeInput(context, "Session notes", session.notes());
    UiSupport.addLabeledField(col, context, "Session Notes", notes);

    new MaterialAlertDialogBuilder(context)
        .setTitle("Archive TPA Session")
        .setView(col)
        .setPositiveButton(
            "Save",
            (d, w) -> {
              try {
                app.tpaService().saveAndArchive(false, date[0], notes.getText().toString());
                render();
                statusChangedCallback.run();
                UiSupport.showToast(context, "Saved TPA session to history");
              } catch (Exception ex) {
                UiSupport.showError(context, "Save Failed", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  private void confirmDiscardTpa() {
    new MaterialAlertDialogBuilder(context)
        .setTitle("Discard Active TPA Session?")
        .setMessage("Unarchived turns will be cleared.")
        .setPositiveButton(
            "Discard",
            (d, w) -> {
              try {
                app.tpaService().discardActiveSession();
                render();
                statusChangedCallback.run();
              } catch (Exception ex) {
                UiSupport.showError(context, "Discard Failed", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  private List<PlayerProfile> loadProfilesQuietly() {
    try {
      return app.playerService().listProfiles();
    } catch (IOException ex) {
      return List.of();
    }
  }

  private int parseNonNeg(String raw) {
    try {
      return Math.max(0, Integer.parseInt(raw.trim()));
    } catch (Exception ex) {
      return 0;
    }
  }

  private View spaceWidth(int dpWidth) {
    View v = new View(context);
    v.setLayoutParams(new LinearLayout.LayoutParams(UiSupport.dp(context, dpWidth), 1));
    return v;
  }
}
