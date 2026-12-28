/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.service.TimerController;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.ShotClockAlertLevel;
import com.gavel.billiardtoolbox.core.service.MatchSummaryFormatter;
import com.gavel.billiardtoolbox.core.service.ShotClockStateMachine;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.IOException;
import java.time.LocalDate;
import java.util.function.BiConsumer;

/** Scorekeeper tab hosting APA 8-Ball, APA 9-Ball, Play-the-Ghost, and linked Accu-Stats TPA. */
public final class ScorekeeperTabView implements TimerController.Listener {

  /** Functional interface for Scorekeeper actions that may throw {@link IOException}. */
  @FunctionalInterface
  interface ThrowingRunnable {
    void run() throws IOException;
  }

  private static final long ROUND_UP_MS = 999L;
  private static final int INN_STEP_BTN_DP = 48;

  private final Context context;
  private final BilliardToolBoxApp app;
  private final BiConsumer<String, String> exportHandler;
  private final Runnable statusChangedCallback;
  private final ScrollView root;
  private final LinearLayout content;
  private final ScorekeeperNineBallControls.RackUiState nineBallUiState =
      new ScorekeeperNineBallControls.RackUiState();
  private final TpaUiWidgets.TurnDraft tpaDraft = new TpaUiWidgets.TurnDraft();

  private TextView compactClockLabel;
  private TextView headerMetaView;
  private MatchRecord renderedMatch;
  private String lastRenderedMatchId;
  private int lastDraftRackNumber = -1;
  private int lastDraftTpaCount = -1;
  private LocalDate pendingArchiveDate;

  public ScorekeeperTabView(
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

  public void onAttached() {
    app.timerController().addListener(this);
  }

  public void onDetached() {
    app.timerController().removeListener(this);
  }

  public String nineBallTapModeName() {
    return nineBallUiState.tapMode.name();
  }

  public String nineBallRackTagName() {
    return nineBallUiState.rackTag.name();
  }

  public void restoreNineBallUiState(String tapModeName, String rackTagName) {
    nineBallUiState.restore(tapModeName, rackTagName);
    render();
  }

  @Override
  public void onTimerTick(ShotClockStateMachine.Snapshot snapshot) {
    updateCompactClockText(snapshot);
    if (headerMetaView != null && renderedMatch != null) {
      headerMetaView.setText(formatHeaderMeta(renderedMatch, snapshot.matchElapsedMillis()));
    }
  }

  private void updateCompactClockText(ShotClockStateMachine.Snapshot snap) {
    if (compactClockLabel == null) {
      return;
    }
    String mode = snap.timeoutMode() ? "TO" : "Shot";
    String time = UiSupport.formatDurationMillis(snap.remainingMillis() + ROUND_UP_MS);
    String suffix = snap.running() ? " (Run)" : "";
    compactClockLabel.setText(context.getString(R.string.compact_shot_format, mode, time, suffix));
    int fg = UiSupport.color(context, R.color.accent_pill_fg);
    if (snap.alertLevel() == ShotClockAlertLevel.WARNING) {
      fg = UiSupport.color(context, R.color.clock_warn_fg);
    } else if (snap.alertLevel() == ShotClockAlertLevel.CRITICAL
        || snap.alertLevel() == ShotClockAlertLevel.EXPIRED) {
      fg = UiSupport.color(context, R.color.danger_fg);
    }
    compactClockLabel.setTextColor(fg);
  }

  public void render() {
    compactClockLabel = null;
    headerMetaView = null;
    renderedMatch = app.matchService().getActiveMatch();
    String currentId = renderedMatch == null ? null : renderedMatch.id();
    int rackNum = renderedMatch == null ? -1 : renderedMatch.currentRackNumber();
    int tpaCount = renderedMatch == null ? -1 : renderedMatch.tpaInnings().size();
    if (currentId == null || !currentId.equals(lastRenderedMatchId)) {
      nineBallUiState.tapMode = ScorekeeperNineBallControls.TapMode.SHOOTER;
      nineBallUiState.rackTag = ScorekeeperNineBallControls.RackTag.NONE;
      tpaDraft.reset();
      lastRenderedMatchId = currentId;
      lastDraftRackNumber = rackNum;
      lastDraftTpaCount = tpaCount;
    } else if (rackNum != lastDraftRackNumber || tpaCount != lastDraftTpaCount) {
      tpaDraft.reset();
      lastDraftRackNumber = rackNum;
      lastDraftTpaCount = tpaCount;
    }
    content.removeAllViews();
    if (renderedMatch == null) {
      renderEmptyState();
    } else {
      renderActiveMatch(renderedMatch);
    }
  }

  public boolean canUndo() {
    return app.matchService().canUndo();
  }

  public void performUndo() {
    try {
      app.matchService().undoLastAction();
      render();
      statusChangedCallback.run();
      UiSupport.showToast(context, "Undid last match action");
    } catch (Exception ex) {
      UiSupport.showError(context, "Undo Failed", ex);
    }
  }

  public void shareActiveSummary() {
    MatchRecord active = app.matchService().getActiveMatch();
    if (active == null) {
      UiSupport.showToast(context, "Start a practice match to share a summary");
      return;
    }
    UiSupport.showShareSummaryDialog(
        context, "Match Summary", MatchSummaryFormatter.formatMatchSummary(active));
  }

  private void renderEmptyState() {
    Runnable onMatchCreated =
        () -> {
          render();
          statusChangedCallback.run();
        };
    ScorekeeperCardsHelper.appendEmptyStateCards(
        context,
        content,
        () -> MatchSetupDialog.show(context, app, false, onMatchCreated),
        () -> MatchSetupDialog.show(context, app, true, onMatchCreated),
        () -> MatchHistoryDialog.show(context, app, exportHandler, this::render));
  }

  private void renderActiveMatch(MatchRecord match) {
    renderHeaderCard(match);
    content.addView(ScorekeeperCardsHelper.buildPlayersRow(context, app, match, this::mutate));
    content.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    if (match.lagPending() && !match.completed()) {
      content.addView(ScorekeeperCardsHelper.buildLagCard(context, app, match, this::mutate));
      renderMatchActionCard(match);
      return;
    }
    if (match.completed()) {
      content.addView(
          ScorekeeperCardsHelper.buildCompletionCard(
              context, app, match, this::mutate, () -> showSaveArchiveDialog(match, false)));
      renderMatchActionCard(match);
      return;
    }
    appendScoringControls(match);
    if (match.tpaEnabled()) {
      content.addView(
          ScorekeeperCombinedTpaCard.build(context, app, match, tpaDraft, this::mutate));
    }
    renderMatchActionCard(match);
  }

  private void appendScoringControls(MatchRecord match) {
    if (match.discipline() == Discipline.APA_NINE_BALL && match.nineBallRackState() != null) {
      content.addView(
          ScorekeeperNineBallControls.build(context, app, match, nineBallUiState, this::mutate));
    } else if (match.discipline() == Discipline.APA_EIGHT_BALL) {
      if (!match.tpaEnabled()) {
        content.addView(ScorekeeperEightBallControls.build(context, app, match, this::mutate));
      }
    } else {
      content.addView(ScorekeeperGhostControls.build(context, app, match, this::mutate));
    }
  }

  private void renderHeaderCard(MatchRecord match) {
    LinearLayout card = UiSupport.makeCard(context);
    LinearLayout pills = UiSupport.makeRow(context);
    pills.addView(UiSupport.makePill(context, match.discipline().label(), true));
    pills.addView(UiSupport.horizontalSpacer(context, UiSupport.GAP_SM));
    pills.addView(UiSupport.makePill(context, UiSupport.tableLabel(match.tableSize()), false));
    pills.addView(UiSupport.horizontalSpacer(context, UiSupport.GAP_SM));
    pills.addView(UiSupport.makePill(context, "Rack " + match.currentRackNumber(), false));
    card.addView(pills);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));

    ShotClockStateMachine.Snapshot snap = app.timerController().snapshot();
    headerMetaView =
        UiSupport.makeMutedText(context, formatHeaderMeta(match, snap.matchElapsedMillis()));
    headerMetaView.setMaxLines(1);
    headerMetaView.setEllipsize(android.text.TextUtils.TruncateAt.END);
    card.addView(headerMetaView);
    if (match.discipline() != Discipline.PLAY_THE_GHOST) {
      card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_XS));
      LinearLayout innRow = UiSupport.makeRow(context);
      appendInningControls(innRow, match);
      card.addView(innRow);
    }
    if (match.shotClockEnabled()) {
      card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
      LinearLayout clockStrip = UiSupport.makeRow(context);
      compactClockLabel = UiSupport.makePill(context, "Shot: 00:20", true);
      updateCompactClockText(snap);
      clockStrip.addView(compactClockLabel, UiSupport.weightedParams(context, UiSupport.GAP_SM));
      clockStrip.addView(
          UiSupport.makeSmallButton(
              context, "Start/Pause", v -> app.timerController().toggleStartPause()),
          UiSupport.weightedParams(context, UiSupport.GAP_XS));
      clockStrip.addView(
          UiSupport.makeSmallButton(context, "Reset", v -> app.timerController().resetShot()),
          UiSupport.weightedParams(context, 0));
      card.addView(clockStrip);
    }
    content.addView(card);
  }

  private void appendInningControls(LinearLayout innRow, MatchRecord match) {
    boolean canAdjustInn = !match.lagPending() && !match.completed();
    TextView innText = UiSupport.makeBodyText(context, "Innings: " + match.inningCount());
    innText.setTypeface(Typeface.DEFAULT_BOLD);
    innRow.addView(innText, UiSupport.weightedParams(context, UiSupport.GAP_SM));
    addInningStepButton(innRow, "-", -1, "Decrease Innings", canAdjustInn);
    innRow.addView(UiSupport.horizontalSpacer(context, UiSupport.GAP_XS));
    addInningStepButton(innRow, "+", 1, "Increase Innings", canAdjustInn);
  }

  private void addInningStepButton(
      LinearLayout row, String symbol, int delta, String desc, boolean enabled) {
    View btn =
        TpaUiWidgets.makeCompactStepButton(
            context, symbol, v -> mutate(() -> app.matchService().adjustInnings(delta)), desc);
    btn.setEnabled(enabled);
    btn.setAlpha(enabled ? 1.0f : UiSupport.DISABLED_ALPHA);
    int w = UiSupport.dp(context, INN_STEP_BTN_DP);
    row.addView(
        btn, new LinearLayout.LayoutParams(w, android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
  }

  private String formatHeaderMeta(MatchRecord match, long liveTimerMs) {
    String breakerName =
        match.lagPending()
            ? "Pending Lag"
            : (match.breakerPlayer() == 1 ? match.playerOneName() : match.playerTwoName());
    long elapsed = Math.max(match.elapsedMillis(), liveTimerMs);
    return "Breaker: " + breakerName + "  |  Time: " + UiSupport.formatDurationMillis(elapsed);
  }

  private void renderMatchActionCard(MatchRecord match) {
    LinearLayout card = UiSupport.makeCard(context);
    LinearLayout row1 = UiSupport.makeRow(context);
    row1.addView(
        UiSupport.makeSecondaryButton(context, "Share Summary", v -> shareActiveSummary()),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    row1.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Log Break",
            v -> BreakLogDialogs.showLogBreakDialog(context, app, match, null)),
        UiSupport.weightedParams(context, 0));
    card.addView(row1);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));

    LinearLayout row2 = UiSupport.makeRow(context);
    if (!match.completed()) {
      row2.addView(
          UiSupport.makePrimaryButton(
              context, "Finish / Save Early", v -> showSaveArchiveDialog(match, true)),
          UiSupport.weightedParams(context, UiSupport.GAP_SM));
    }
    row2.addView(
        TpaUiWidgets.makeDangerSecondaryButton(context, "Discard", v -> confirmDiscardMatch()),
        UiSupport.weightedParams(context, 0));
    card.addView(row2);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    card.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Match History",
            v -> MatchHistoryDialog.show(context, app, exportHandler, this::render)));
    content.addView(card);
  }

  private void showSaveArchiveDialog(MatchRecord match, boolean endedEarly) {
    LinearLayout form = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_DIALOG);
    form.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    pendingArchiveDate = match.sessionDate();
    form.addView(
        UiSupport.makeDateButton(
            context, pendingArchiveDate, picked -> pendingArchiveDate = picked));
    EditText notesInput = UiSupport.makeInput(context, "Session notes", match.notes());
    UiSupport.addLabeledField(form, context, "Session Notes", notesInput);

    new MaterialAlertDialogBuilder(context)
        .setTitle(endedEarly ? "Save Early Match to History" : "Archive Completed Match")
        .setView(form)
        .setPositiveButton(
            "Save",
            (d, w) ->
                mutate(
                    () -> {
                      long elapsed =
                          Math.max(
                              match.elapsedMillis(),
                              app.timerController().snapshot().matchElapsedMillis());
                      app.matchService().updateElapsedMillis(elapsed);
                      app.matchService()
                          .archiveActiveMatch(
                              endedEarly, pendingArchiveDate, notesInput.getText().toString());
                      app.timerController().resetMatchTimer();
                      app.timerController().onNewRack();
                      UiSupport.showToast(context, "Saved match to local history");
                    }))
        .setNegativeButton("Cancel", null)
        .show();
  }

  private void confirmDiscardMatch() {
    new MaterialAlertDialogBuilder(context)
        .setTitle("Discard Active Match?")
        .setMessage("Unarchived progress for this match will be cleared.")
        .setPositiveButton(
            "Discard",
            (d, w) ->
                mutate(
                    () -> {
                      app.matchService().discardActiveMatch();
                      app.timerController().resetMatchTimer();
                      app.timerController().onNewRack();
                    }))
        .setNegativeButton("Cancel", null)
        .show();
  }

  private void mutate(ThrowingRunnable action) {
    try {
      action.run();
      render();
      statusChangedCallback.run();
    } catch (Exception ex) {
      UiSupport.showError(context, "Scorekeeper Action Error", ex);
    }
  }
}
