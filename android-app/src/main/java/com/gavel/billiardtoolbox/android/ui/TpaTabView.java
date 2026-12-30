/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.TpaErrorCounts;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaPlayerSummary;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.service.MatchSummaryFormatter;
import com.gavel.billiardtoolbox.core.service.TpaCalculatorEngine;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * TPA &amp; Analytics tab providing standalone Accu-Stats scoring, career TPA trends, and history.
 */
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
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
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
    hero.addView(UiSupport.verticalSpacer(context, UiSupport.PAD_COMPACT));

    LinearLayout startRow = UiSupport.makeRow(context);
    startRow.addView(
        UiSupport.makePrimaryButton(
            context,
            "New 1P Solo TPA",
            v -> TpaSetupAndSaveDialogs.showNewDialog(context, app, true, this::onSessionChanged)),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    startRow.addView(
        UiSupport.makePrimaryButton(
            context,
            "New 2P 1v1 TPA",
            v -> TpaSetupAndSaveDialogs.showNewDialog(context, app, false, this::onSessionChanged)),
        UiSupport.weightedParams(context, 0));
    hero.addView(startRow);
    hero.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));

    LinearLayout navRow = UiSupport.makeRow(context);
    navRow.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Career TPA & Equalizer Stats",
            v -> AnalyticsDashboardDialog.show(context, app, exportHandler)),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    navRow.addView(
        UiSupport.makeSecondaryButton(
            context,
            "TPA History",
            v -> TpaHistoryDialog.show(context, app, exportHandler, this::render)),
        UiSupport.weightedParams(context, 0));
    hero.addView(navRow);
    content.addView(hero);

    AnalyticsDashboardDialog.appendCareerQuickSummaryCard(context, app, content);
  }

  private void renderActiveSession(TpaMatchRecord session) {
    renderHeaderCard(session);
    renderScoreRow(session);
    if (session.completed()) {
      renderCompletionBanner(session);
    } else {
      content.addView(TpaTurnEntryCard.build(context, session, this::submitTurn));
    }
    renderScoresheetCard(session);
    renderActionCard(session);
  }

  private void renderHeaderCard(TpaMatchRecord session) {
    LinearLayout header = UiSupport.makeCard(context);
    LinearLayout pills = UiSupport.makeRow(context);
    pills.addView(
        UiSupport.makePill(context, session.soloMode() ? "1P Solo TPA" : "2P 1v1 TPA", true));
    pills.addView(UiSupport.horizontalSpacer(context, UiSupport.GAP_SM));
    pills.addView(UiSupport.makePill(context, session.disciplineLabel(), false));
    pills.addView(UiSupport.horizontalSpacer(context, UiSupport.GAP_SM));
    String rackLabel =
        session.raceTarget() == null
            ? "Rack " + session.currentRackNumber()
            : "Rack " + session.currentRackNumber() + " (Race " + session.raceTarget() + ")";
    pills.addView(UiSupport.makePill(context, rackLabel, false));
    header.addView(pills);
    header.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    header.addView(
        UiSupport.makeMutedText(
            context,
            "Date: "
                + session.sessionDate()
                + "  |  "
                + UiSupport.tableLabel(session.tableSize())
                + "  |  Inning "
                + session.currentInningNumber()
                + "  |  Active: "
                + (session.activePlayer() == 1
                    ? session.playerOneName()
                    : session.playerTwoName())));
    content.addView(header);
  }

  private void renderScoreRow(TpaMatchRecord session) {
    List<TpaPlayerSummary> summaries =
        TpaCalculatorEngine.evaluate(
            session.innings(), session.playerOneName(), session.playerTwoName());
    LinearLayout scoreRow = UiSupport.makeRow(context);
    scoreRow.setBaselineAligned(false);
    boolean p1Active = session.activePlayer() == 1 && !session.completed();
    scoreRow.addView(
        buildPlayerTpaCard(
            session.playerOneName(), session.playerOneScore(), summaries.get(0), p1Active),
        UiSupport.weightedParams(context, session.soloMode() ? 0 : UiSupport.GAP_MD));
    if (!session.soloMode() && summaries.size() > 1) {
      boolean p2Active = session.activePlayer() == 2 && !session.completed();
      scoreRow.addView(
          buildPlayerTpaCard(
              session.playerTwoName(), session.playerTwoScore(), summaries.get(1), p2Active),
          UiSupport.weightedParams(context, 0));
    }
    content.addView(scoreRow);
    content.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
  }

  private LinearLayout buildPlayerTpaCard(
      String name, int racksWon, TpaPlayerSummary summary, boolean active) {
    LinearLayout card = UiSupport.makeCard(context);
    if (active) {
      UiSupport.applyTintedCard(context, card, R.color.accent_pill_bg);
    }
    LinearLayout titleRow = UiSupport.makeRow(context);
    TextView title = UiSupport.makeBodyText(context, name);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    title.setMaxLines(1);
    title.setEllipsize(android.text.TextUtils.TruncateAt.END);
    titleRow.addView(title, UiSupport.weightedParams(context, active ? UiSupport.GAP_SM : 0));
    if (active) {
      titleRow.addView(ScorekeeperCardsHelper.makeShootingBadge(context));
    }
    card.addView(titleRow);
    TextView bigTpa = UiSupport.makeSectionTitle(context, summary.formattedTpa());
    bigTpa.setTextSize(TypedValue.COMPLEX_UNIT_SP, UiSupport.SP_TPA);
    bigTpa.setTextColor(UiSupport.color(context, R.color.accent_pill_fg));
    card.addView(bigTpa);
    TpaErrorCounts err = summary.errorCounts();
    card.addView(
        UiSupport.makeMutedText(
            context,
            "Racks: " + racksWon + " | B:" + summary.ballsPocketed() + " E:" + err.totalErrors()));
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

  private void renderCompletionBanner(TpaMatchRecord session) {
    LinearLayout card = UiSupport.makeCard(context);
    UiSupport.applyTintedCard(context, card, R.color.success_bg);
    TextView title = UiSupport.makeSectionTitle(context, "TPA Race Target Reached!");
    title.setTextColor(UiSupport.color(context, R.color.success_fg));
    card.addView(title);
    card.addView(
        UiSupport.makeBodyText(
            context,
            "Save & archive this completed TPA session, or tap Undo Turn to continue editing."));
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    card.addView(
        UiSupport.makePrimaryButton(
            context,
            "Save & Archive Session",
            v ->
                TpaSetupAndSaveDialogs.showSaveDialog(
                    context, app, session, this::onSessionChanged)));
    content.addView(card);
  }

  private void submitTurn(TpaTurnRequest req) {
    try {
      app.tpaService().recordTurn(req);
      onSessionChanged();
    } catch (Exception ex) {
      UiSupport.showError(context, "TPA Entry Error", ex);
    }
  }

  private void renderScoresheetCard(TpaMatchRecord session) {
    LinearLayout card = UiSupport.makeCard(context);
    List<TpaInningEntry> entries = session.innings();
    String turnLabel = entries.size() == 1 ? "1 Turn" : entries.size() + " Turns";
    card.addView(UiSupport.makeSectionTitle(context, "Inning Scoresheet (" + turnLabel + ")"));
    if (entries.isEmpty()) {
      card.addView(UiSupport.makeMutedText(context, "No turns recorded yet."));
    } else {
      for (int i = entries.size() - 1; i >= 0; i--) {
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
    TpaCardSupport.setEnabledDimmed(undoBtn, app.tpaService().canUndo());
    r1.addView(undoBtn, UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r1.addView(
        UiSupport.makeSecondaryButton(context, "Share Summary", v -> shareActiveSummary()),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r1.addView(
        UiSupport.makePrimaryButton(
            context,
            "Save & Archive",
            v ->
                TpaSetupAndSaveDialogs.showSaveDialog(
                    context, app, session, this::onSessionChanged)),
        UiSupport.weightedParams(context, 0));
    card.addView(r1);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    LinearLayout r2 = UiSupport.makeRow(context);
    r2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Analytics Dashboard",
            v -> AnalyticsDashboardDialog.show(context, app, exportHandler)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r2.addView(
        TpaUiWidgets.makeDangerSecondaryButton(
            context, "Discard Session", v -> confirmDiscardTpa()),
        UiSupport.weightedParams(context, 0));
    card.addView(r2);
    content.addView(card);
  }

  private void confirmDiscardTpa() {
    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Discard Active TPA Session?")
            .setMessage("Unarchived turns will be cleared.")
            .setPositiveButton(
                "Discard",
                (d, w) -> {
                  try {
                    app.tpaService().discardActiveSession();
                    onSessionChanged();
                  } catch (Exception ex) {
                    UiSupport.showError(context, "Discard Failed", ex);
                  }
                })
            .setNegativeButton("Cancel", null)
            .create());
  }

  private void onSessionChanged() {
    render();
    statusChangedCallback.run();
  }
}
