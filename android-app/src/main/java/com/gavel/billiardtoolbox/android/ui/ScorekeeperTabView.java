/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.service.TimerController;
import com.gavel.billiardtoolbox.core.model.ApaRaceCharts;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.NineBallRackState;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.model.ShotClockAlertLevel;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaFoulCategory;
import com.gavel.billiardtoolbox.core.model.TpaPlayerSummary;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.service.MatchSummaryFormatter;
import com.gavel.billiardtoolbox.core.service.ShotClockStateMachine;
import com.gavel.billiardtoolbox.core.service.TpaCalculatorEngine;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.function.BiConsumer;

/** Scorekeeper tab hosting APA 8-Ball, APA 9-Ball, Play-the-Ghost, and linked Accu-Stats TPA. */
public final class ScorekeeperTabView implements TimerController.Listener {

  private enum NineBallTapMode {
    SHOOTER("Credit Shooter"),
    OPPONENT("Credit Opponent"),
    DEAD("Mark Dead"),
    RESET("Reset Ball");

    final String label;

    NineBallTapMode(String label) {
      this.label = label;
    }
  }

  private enum NineBallRackTag {
    NONE("Standard Rack", ""),
    BREAK_AND_RUN("Next 9 = B&R", "B&R"),
    NINE_ON_SNAP("Next 9 = 9OS", "9OS");

    final String label;
    final String tag;

    NineBallRackTag(String label, String tag) {
      this.label = label;
      this.tag = tag;
    }
  }

  private final Context context;
  private final BilliardToolBoxApp app;
  private final BiConsumer<String, String> exportHandler;
  private final Runnable statusChangedCallback;
  private final ScrollView root;
  private final LinearLayout content;

  private NineBallTapMode nineBallTapMode = NineBallTapMode.SHOOTER;
  private NineBallRackTag nineBallRackTag = NineBallRackTag.NONE;
  private TextView compactClockLabel;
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
    int pad = UiSupport.dp(context, 14);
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

  @Override
  public void onTimerTick(ShotClockStateMachine.Snapshot snapshot) {
    updateCompactClockText(snapshot);
  }

  private void updateCompactClockText(ShotClockStateMachine.Snapshot snap) {
    if (compactClockLabel == null) {
      return;
    }
    String mode = snap.timeoutMode() ? "TO" : "Shot";
    String time = UiSupport.formatDurationMillis(snap.remainingMillis() + 999L);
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
    content.removeAllViews();
    MatchRecord active = app.matchService().getActiveMatch();
    if (active == null) {
      renderEmptyState();
    } else {
      renderActiveMatch(active);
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
    LinearLayout hero = UiSupport.makeCard(context);
    LinearLayout badgeRow = UiSupport.makeRow(context);
    ImageView emblem = new ImageView(context);
    emblem.setImageResource(R.drawable.ic_brand_emblem);
    emblem.setContentDescription(context.getString(R.string.app_name));
    int iconPx = UiSupport.dp(context, 44);
    badgeRow.addView(emblem, new LinearLayout.LayoutParams(iconPx, iconPx));
    LinearLayout textCol = UiSupport.makeColumn(context);
    textCol.setPadding(UiSupport.dp(context, 12), 0, 0, 0);
    textCol.addView(UiSupport.makeSectionTitle(context, "Practice Match Scorekeeper"));
    textCol.addView(
        UiSupport.makeMutedText(
            context,
            "Track individual APA 8-Ball, APA 9-Ball, or Play-the-Ghost practice sessions."));
    badgeRow.addView(textCol);
    hero.addView(badgeRow);
    hero.addView(UiSupport.verticalSpacer(context, 12));

    hero.addView(
        UiSupport.makePrimaryButton(
            context,
            "New Practice Match",
            v ->
                MatchSetupAndHistoryDialogs.showNewMatchDialog(
                    context,
                    app,
                    false,
                    () -> {
                      app.timerController().onNewRack();
                      render();
                      statusChangedCallback.run();
                    })));
    hero.addView(UiSupport.verticalSpacer(context, 8));
    LinearLayout quickRow = UiSupport.makeRow(context);
    View ghostBtn =
        UiSupport.makeSecondaryButton(
            context,
            "Play the Ghost",
            v ->
                MatchSetupAndHistoryDialogs.showNewMatchDialog(
                    context,
                    app,
                    true,
                    () -> {
                      app.timerController().onNewRack();
                      render();
                      statusChangedCallback.run();
                    }));
    quickRow.addView(ghostBtn, UiSupport.weightedParams(context, 8));
    View historyBtn =
        UiSupport.makeSecondaryButton(
            context,
            "Match History",
            v ->
                MatchSetupAndHistoryDialogs.showMatchHistoryDialog(
                    context, app, exportHandler, this::render));
    quickRow.addView(historyBtn, UiSupport.weightedParams(context, 0));
    hero.addView(quickRow);
    content.addView(hero);

    LinearLayout lookupCard = UiSupport.makeCard(context);
    lookupCard.addView(UiSupport.makeSectionTitle(context, "APA Charts & Quick Reference"));
    lookupCard.addView(
        UiSupport.makeMutedText(
            context,
            "Verify APA 8-Ball race charts (SL 2-7), APA 9-Ball target points (SL 1-9), and 20-0 point splits anytime."));
    lookupCard.addView(UiSupport.verticalSpacer(context, 8));
    lookupCard.addView(
        UiSupport.makeSecondaryButton(
            context, "APA Race & 20-0 Charts", v -> RulesTabView.showApaChartDialog(context)));
    content.addView(lookupCard);
  }

  private void renderActiveMatch(MatchRecord match) {
    renderHeaderCard(match);
    renderPlayersRow(match);
    if (match.lagPending() && !match.completed()) {
      renderLagCard(match);
      renderMatchActionCard(match);
      return;
    }
    if (match.completed() && match.discipline() == Discipline.APA_NINE_BALL) {
      renderNineBallWinnerStepUpCard(match);
    }
    if (match.discipline() == Discipline.APA_NINE_BALL && match.nineBallRackState() != null) {
      renderNineBallRackCard(match);
    } else if (match.discipline() == Discipline.APA_EIGHT_BALL) {
      renderEightBallRackControls(match);
    } else {
      renderGhostControls(match);
    }
    if (match.tpaEnabled()) {
      renderCombinedTpaCard(match);
    }
    renderMatchActionCard(match);
  }

  private void renderHeaderCard(MatchRecord match) {
    LinearLayout card = UiSupport.makeCard(context);
    LinearLayout pills = UiSupport.makeRow(context);
    pills.addView(UiSupport.makePill(context, match.discipline().label(), true));
    pills.addView(spaceWidth(6));
    pills.addView(UiSupport.makePill(context, match.tableSize().label(), false));
    pills.addView(spaceWidth(6));
    pills.addView(UiSupport.makePill(context, "Rack " + match.currentRackNumber(), false));
    card.addView(pills);
    card.addView(UiSupport.verticalSpacer(context, 8));

    LinearLayout metaRow = UiSupport.makeRow(context);
    String breakerName =
        match.lagPending()
            ? "Pending Lag"
            : (match.breakerPlayer() == 1 ? match.playerOneName() : match.playerTwoName());
    TextView meta =
        UiSupport.makeMutedText(
            context,
            "Date: "
                + match.sessionDate()
                + "  |  Breaker: "
                + breakerName
                + "  |  Time: "
                + UiSupport.formatDurationMillis(
                    Math.max(
                        match.elapsedMillis(),
                        app.timerController().snapshot().matchElapsedMillis())));
    metaRow.addView(meta, UiSupport.weightedParams(context, 8));
    metaRow.addView(
        UiSupport.makeSmallButton(
            context,
            "-1 Inn",
            v ->
                mutate(
                    () -> {
                      app.matchService().adjustInnings(-1);
                    })));
    TextView innText = UiSupport.makeBodyText(context, " " + match.inningCount() + " Inn ");
    innText.setTypeface(Typeface.DEFAULT_BOLD);
    metaRow.addView(innText);
    metaRow.addView(
        UiSupport.makeSmallButton(
            context,
            "+1 Inn",
            v ->
                mutate(
                    () -> {
                      app.matchService().adjustInnings(1);
                    })));
    card.addView(metaRow);
    card.addView(UiSupport.verticalSpacer(context, 8));

    LinearLayout clockStrip = UiSupport.makeRow(context);
    compactClockLabel = UiSupport.makePill(context, "Shot: 00:30", true);
    updateCompactClockText(app.timerController().snapshot());
    clockStrip.addView(compactClockLabel, UiSupport.weightedParams(context, 6));
    clockStrip.addView(
        UiSupport.makeSmallButton(
            context, "Start/Pause", v -> app.timerController().toggleStartPause()),
        UiSupport.weightedParams(context, 4));
    clockStrip.addView(
        UiSupport.makeSmallButton(context, "Reset", v -> app.timerController().resetShot()),
        UiSupport.weightedParams(context, 0));
    card.addView(clockStrip);
    content.addView(card);
  }

  private void renderLagCard(MatchRecord match) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(UiSupport.makeSectionTitle(context, "Lag for First Break"));
    card.addView(
        UiSupport.makeMutedText(
            context,
            "Lag toward the head rail. Whoever gets closest to the rail wins and goes first."));
    card.addView(UiSupport.verticalSpacer(context, 10));
    LinearLayout row = UiSupport.makeRow(context);
    row.addView(
        UiSupport.makePrimaryButton(
            context,
            match.playerOneName() + " Won Lag (Breaks 1st)",
            v -> mutate(() -> app.matchService().resolveLagWinner(1))),
        UiSupport.weightedParams(context, 6));
    row.addView(
        UiSupport.makePrimaryButton(
            context,
            match.playerTwoName() + " Won Lag (Breaks 1st)",
            v -> mutate(() -> app.matchService().resolveLagWinner(2))),
        UiSupport.weightedParams(context, 0));
    card.addView(row);
    content.addView(card);
  }

  private void renderPlayersRow(MatchRecord match) {
    LinearLayout row = UiSupport.makeRow(context);
    row.setBaselineAligned(false);
    row.addView(buildPlayerCard(match, 1), UiSupport.weightedParams(context, 8));
    row.addView(buildPlayerCard(match, 2), UiSupport.weightedParams(context, 0));
    content.addView(row);
    content.addView(UiSupport.verticalSpacer(context, 8));
  }

  private LinearLayout buildPlayerCard(MatchRecord match, int playerIndex) {
    PlayerSlot slot = playerIndex == 1 ? match.playerOne() : match.playerTwo();
    boolean activeTurn = match.activePlayer() == playerIndex && !match.completed();
    LinearLayout card = UiSupport.makeCard(context);
    card.setPadding(
        UiSupport.dp(context, 10),
        UiSupport.dp(context, 10),
        UiSupport.dp(context, 10),
        UiSupport.dp(context, 10));
    if (activeTurn) {
      card.setBackgroundColor(UiSupport.color(context, R.color.accent_pill_bg));
    }

    TextView name = UiSupport.makeBodyText(context, slot.name());
    name.setTypeface(Typeface.DEFAULT_BOLD);
    name.setMaxLines(1);
    name.setEllipsize(TextUtils.TruncateAt.END);
    card.addView(name);

    String slLabel =
        match.discipline() == Discipline.PLAY_THE_GHOST
            ? (playerIndex == 1 ? "Challenger" : "Ghost")
            : "SL " + slot.skillLevel();
    card.addView(UiSupport.makeMutedText(context, slLabel + (activeTurn ? "  * SHOOTING" : "")));

    TextView score = UiSupport.makeSectionTitle(context, slot.score() + " / " + slot.target());
    score.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
    score.setTextColor(
        activeTurn
            ? UiSupport.color(context, R.color.accent_dark)
            : UiSupport.color(context, R.color.text_primary));
    card.addView(score);

    ProgressBar bar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
    bar.setMax(Math.max(1, slot.target()));
    bar.setProgress(Math.min(slot.score(), slot.target()));
    card.addView(bar);

    if (match.discipline() != Discipline.PLAY_THE_GHOST) {
      int allowedTimeouts = ApaRaceCharts.timeoutsForSkillLevel(slot.skillLevel());
      int remTimeouts = Math.max(0, allowedTimeouts - slot.timeoutsUsedThisRack());
      card.addView(
          UiSupport.makeMutedText(
              context,
              "TO left: " + remTimeouts + "/" + allowedTimeouts + "  |  Def: " + slot.defenses()));
      LinearLayout btns = UiSupport.makeRow(context);
      btns.addView(
          UiSupport.makeSmallButton(
              context, "+Safe", v -> mutate(() -> app.matchService().recordDefense(playerIndex))),
          UiSupport.weightedParams(context, 4));
      btns.addView(
          UiSupport.makeSmallButton(
              context,
              "TO",
              v -> {
                mutate(
                    () -> {
                      app.matchService().useTimeout(playerIndex);
                      app.timerController().startCoachingTimeout();
                    });
              }),
          UiSupport.weightedParams(context, 0));
      card.addView(btns);
    }
    return card;
  }

  private void renderNineBallWinnerStepUpCard(MatchRecord match) {
    LinearLayout card = UiSupport.makeCard(context);
    card.setBackgroundColor(UiSupport.color(context, R.color.success_bg));
    int winSide = match.winnerPlayer();
    String winnerName = winSide == 1 ? match.playerOneName() : match.playerTwoName();
    int curSl = winSide == 1 ? match.playerOneSkillLevel() : match.playerTwoSkillLevel();
    LinearLayout winHeader = UiSupport.makeRow(context);
    ImageView nineIcon = new ImageView(context);
    nineIcon.setImageResource(R.drawable.ic_ball_9);
    nineIcon.setContentDescription("9-Ball Race Complete");
    int badgePx = UiSupport.dp(context, 24);
    winHeader.addView(nineIcon, new LinearLayout.LayoutParams(badgePx, badgePx));
    TextView winTitle =
        UiSupport.makeSectionTitle(context, "  Race Complete: " + winnerName + " Wins!");
    winTitle.setTextColor(UiSupport.color(context, R.color.success_fg));
    winHeader.addView(winTitle);
    card.addView(winHeader);
    card.addView(
        UiSupport.makeBodyText(
            context,
            "APA 9-Ball splits 20-0 points. You can step up "
                + winnerName
                + "'s Skill Level (SL "
                + curSl
                + ") and continue playing, or archive this match."));
    card.addView(UiSupport.verticalSpacer(context, 8));
    LinearLayout row = UiSupport.makeRow(context);
    if (curSl < ToolboxConstants.NINE_BALL_MAX_SL) {
      row.addView(
          UiSupport.makePrimaryButton(
              context,
              "Step Up SL -> " + (curSl + 1) + " & Continue",
              v -> mutate(() -> app.matchService().promoteNineBallWinnerAndContinue(winSide))),
          UiSupport.weightedParams(context, 8));
    }
    row.addView(
        UiSupport.makeSecondaryButton(
            context, "Archive Match", v -> showSaveArchiveDialog(match, false)),
        UiSupport.weightedParams(context, 0));
    card.addView(row);
    content.addView(card);
  }

  private void renderNineBallRackCard(MatchRecord match) {
    LinearLayout card = UiSupport.makeCard(context);
    NineBallRackState rack = match.nineBallRackState();
    card.addView(
        UiSupport.makeSectionTitle(
            context,
            "Rack "
                + match.currentRackNumber()
                + " Balls  (P1: "
                + rack.playerOnePoints()
                + " | P2: "
                + rack.playerTwoPoints()
                + " | Dead: "
                + rack.deadPoints()
                + ")"));

    LinearLayout modeRow = UiSupport.makeRow(context);
    for (NineBallTapMode mode : NineBallTapMode.values()) {
      View pill =
          UiSupport.makeSmallButton(
              context,
              (mode == nineBallTapMode ? "* " : "") + mode.label,
              v -> {
                nineBallTapMode = mode;
                render();
              });
      modeRow.addView(pill, UiSupport.weightedParams(context, 3));
    }
    card.addView(modeRow);
    card.addView(UiSupport.verticalSpacer(context, 6));

    LinearLayout tagRow = UiSupport.makeRow(context);
    for (int i = 0; i < NineBallRackTag.values().length; i++) {
      NineBallRackTag tag = NineBallRackTag.values()[i];
      tagRow.addView(
          UiSupport.makeSmallButton(
              context,
              (tag == nineBallRackTag ? "* " : "") + tag.label,
              v -> {
                nineBallRackTag = tag;
                render();
              }),
          UiSupport.weightedParams(context, i < NineBallRackTag.values().length - 1 ? 4 : 0));
    }
    card.addView(tagRow);
    card.addView(UiSupport.verticalSpacer(context, 10));

    LinearLayout grid = UiSupport.makeColumn(context);
    LinearLayout row1 = UiSupport.makeRow(context);
    LinearLayout row2 = UiSupport.makeRow(context);
    for (int ball = 1; ball <= ToolboxConstants.NINE_BALL_NUMBER; ball++) {
      final int ballNum = ball;
      BallStatus status = rack.statusOf(ballNum);
      LinearLayout cell = UiSupport.makeColumn(context);
      cell.setGravity(Gravity.CENTER_HORIZONTAL);
      ImageView icon = new ImageView(context);
      icon.setImageDrawable(new BilliardBallDrawable(context, ballNum, status));
      icon.setContentDescription("Ball " + ballNum + " " + status.name());
      int sz = UiSupport.dp(context, 46);
      cell.addView(icon, new LinearLayout.LayoutParams(sz, sz));
      TextView cap = UiSupport.makeMutedText(context, statusShortLabel(status));
      cap.setGravity(Gravity.CENTER);
      cell.addView(cap);
      cell.setOnClickListener(v -> handleBallTap(match, ballNum));
      if (ball <= 5) {
        row1.addView(cell, UiSupport.weightedParams(context, 4));
      } else {
        row2.addView(cell, UiSupport.weightedParams(context, 4));
      }
    }
    grid.addView(row1);
    grid.addView(UiSupport.verticalSpacer(context, 8));
    grid.addView(row2);
    card.addView(grid);
    card.addView(UiSupport.verticalSpacer(context, 8));

    if (!match.tpaEnabled()) {
      LinearLayout navRow = UiSupport.makeRow(context);
      navRow.addView(
          UiSupport.makePrimaryButton(
              context,
              "Next Turn (Switch Shooter)",
              v ->
                  mutate(
                      () -> {
                        app.matchService().advanceTurn();
                        app.timerController().onTurnAdvanced();
                      })),
          UiSupport.weightedParams(context, 0));
      card.addView(navRow);
    }
    content.addView(card);
  }

  private void handleBallTap(MatchRecord match, int ballNum) {
    BallStatus target =
        switch (nineBallTapMode) {
          case SHOOTER -> match.activePlayer() == 1 ? BallStatus.PLAYER_ONE : BallStatus.PLAYER_TWO;
          case OPPONENT ->
              match.activePlayer() == 1 ? BallStatus.PLAYER_TWO : BallStatus.PLAYER_ONE;
          case DEAD -> BallStatus.DEAD;
          case RESET -> BallStatus.UNPOCKETED;
        };
    if (ballNum == ToolboxConstants.NINE_BALL_NUMBER && target == BallStatus.DEAD) {
      UiSupport.showToast(context, "9-ball spots back on foul (unpocketed)");
    }
    mutate(
        () -> {
          int prevRack = match.currentRackNumber();
          String tag = nineBallRackTag.tag;
          MatchRecord updated = app.matchService().setNineBallStatus(ballNum, target, tag);
          if (updated.currentRackNumber() != prevRack || updated.completed()) {
            nineBallRackTag = NineBallRackTag.NONE;
            app.timerController().onNewRack();
          }
        });
  }

  private String statusShortLabel(BallStatus status) {
    return switch (status) {
      case UNPOCKETED -> "Open";
      case PLAYER_ONE -> "P1";
      case PLAYER_TWO -> "P2";
      case DEAD -> "Dead";
    };
  }

  private void renderEightBallRackControls(MatchRecord match) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(
        UiSupport.makeSectionTitle(context, "APA 8-Ball Rack " + match.currentRackNumber()));
    if (!match.tpaEnabled()) {
      LinearLayout r1 = UiSupport.makeRow(context);
      r1.addView(
          UiSupport.makePrimaryButton(
              context,
              match.playerOneName() + " Won Rack",
              v ->
                  mutate(
                      () -> {
                        app.matchService().recordRackOutcome(1, false, "");
                        app.timerController().onNewRack();
                      })),
          UiSupport.weightedParams(context, 6));
      r1.addView(
          UiSupport.makePrimaryButton(
              context,
              match.playerTwoName() + " Won Rack",
              v ->
                  mutate(
                      () -> {
                        app.matchService().recordRackOutcome(2, false, "");
                        app.timerController().onNewRack();
                      })),
          UiSupport.weightedParams(context, 0));
      card.addView(r1);
      card.addView(UiSupport.verticalSpacer(context, 6));

      LinearLayout r2 = UiSupport.makeRow(context);
      r2.addView(
          UiSupport.makeSecondaryButton(
              context,
              "P1 B&R",
              v ->
                  mutate(
                      () -> {
                        app.matchService().recordRackOutcome(1, true, "B&R");
                        app.timerController().onNewRack();
                      })),
          UiSupport.weightedParams(context, 4));
      r2.addView(
          UiSupport.makeSecondaryButton(
              context,
              "P2 B&R",
              v ->
                  mutate(
                      () -> {
                        app.matchService().recordRackOutcome(2, true, "B&R");
                        app.timerController().onNewRack();
                      })),
          UiSupport.weightedParams(context, 4));
      r2.addView(
          UiSupport.makeSecondaryButton(
              context,
              "Next Turn",
              v ->
                  mutate(
                      () -> {
                        app.matchService().advanceTurn();
                        app.timerController().onTurnAdvanced();
                      })),
          UiSupport.weightedParams(context, 0));
      card.addView(r2);
      card.addView(UiSupport.verticalSpacer(context, 6));

      LinearLayout r3 = UiSupport.makeRow(context);
      r3.addView(
          UiSupport.makeSmallButton(
              context,
              "8-on-Break (8OB)",
              v -> promptEightBallSpecialOutcome(match, "8OB", "Who made the 8-on-Break?")),
          UiSupport.weightedParams(context, 4));
      r3.addView(
          UiSupport.makeSmallButton(
              context,
              "Early 8",
              v ->
                  promptEightBallSpecialOutcome(
                      match, "Early 8", "Award rack win (opponent made Early 8):")),
          UiSupport.weightedParams(context, 4));
      r3.addView(
          UiSupport.makeSmallButton(
              context,
              "Scratch on 8",
              v ->
                  promptEightBallSpecialOutcome(
                      match, "Scratch on 8", "Award rack win (opponent scratched on 8):")),
          UiSupport.weightedParams(context, 0));
      card.addView(r3);
    } else {
      card.addView(
          UiSupport.makeMutedText(
              context,
              "Combined TPA is enabled: record end-of-turn or rack wins below to auto-update innings and scores."));
    }
    content.addView(card);
  }

  private void renderGhostControls(MatchRecord match) {
    LinearLayout card = UiSupport.makeCard(context);
    int balls = match.ghostBallCount() == null ? 9 : match.ghostBallCount();
    card.addView(
        UiSupport.makeSectionTitle(
            context, "Play the Ghost (" + balls + "-Ball) - Rack " + match.currentRackNumber()));
    LinearLayout r1 = UiSupport.makeRow(context);
    r1.addView(
        UiSupport.makePrimaryButton(
            context,
            "Player Run-Out",
            v ->
                mutate(
                    () -> {
                      app.matchService().recordRackOutcome(1, true, "Run-Out");
                      app.timerController().onNewRack();
                    })),
        UiSupport.weightedParams(context, 6));
    r1.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Ghost Won",
            v ->
                mutate(
                    () -> {
                      app.matchService().recordRackOutcome(2, false, "");
                      app.timerController().onNewRack();
                    })),
        UiSupport.weightedParams(context, 0));
    card.addView(r1);
    card.addView(UiSupport.verticalSpacer(context, 6));
    card.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Break Scratch (Ghost Point)",
            v ->
                mutate(
                    () -> {
                      app.matchService().recordRackOutcome(2, false, "Break Scratch");
                      app.timerController().onNewRack();
                    })));
    content.addView(card);
  }

  private void renderCombinedTpaCard(MatchRecord match) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(UiSupport.makeSectionTitle(context, "Linked Accu-Stats TPA Turn"));
    List<TpaPlayerSummary> live =
        TpaCalculatorEngine.evaluate(
            match.tpaInnings(), match.playerOneName(), match.playerTwoName());
    if (live.size() >= 2) {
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
      card.addView(UiSupport.verticalSpacer(context, 8));
    }

    boolean isNineBall = match.discipline() == Discipline.APA_NINE_BALL;
    int prefillRun = isNineBall ? app.matchService().previewCurrentNineBallTurnBalls() : 0;

    LinearLayout ballsRow = UiSupport.makeRow(context);
    EditText breakInput = UiSupport.makeNumberInput(context, "Break balls (0)", "0");
    EditText runInput =
        UiSupport.makeNumberInput(context, "Run balls (0)", String.valueOf(prefillRun));
    if (isNineBall) {
      runInput.setEnabled(false);
    }
    ballsRow.addView(
        UiSupport.makeLabeledField(context, "Break Balls", breakInput),
        UiSupport.weightedParams(context, 6));
    ballsRow.addView(
        UiSupport.makeLabeledField(
            context, isNineBall ? "Run Balls (Auto)" : "Run Balls", runInput),
        UiSupport.weightedParams(context, 0));
    card.addView(ballsRow);

    CheckBox brCheck = new CheckBox(context);
    brCheck.setText(R.string.tpa_break_and_run);
    Spinner eightBallTagSpinner =
        UiSupport.makeSpinner(
            context, List.of("Standard Rack Win", "8OB", "Early 8", "Scratch on 8"));
    CheckBox preSafetyCheck = new CheckBox(context);
    preSafetyCheck.setText(R.string.tpa_preplanned_safety);
    CheckBox easierSpotCheck = new CheckBox(context);
    easierSpotCheck.setText(R.string.tpa_easier_spot);
    CheckBox miscueCheck = new CheckBox(context);
    miscueCheck.setText(R.string.tpa_miscue_e);
    if (match.discipline() == Discipline.APA_EIGHT_BALL) {
      card.addView(brCheck);
      card.addView(UiSupport.makeMutedText(context, "8-Ball Rack Outcome Tag (when Rack Won)"));
      card.addView(eightBallTagSpinner);
    }
    card.addView(preSafetyCheck);
    card.addView(easierSpotCheck);
    card.addView(miscueCheck);

    LinearLayout endRow1 = UiSupport.makeRow(context);
    endRow1.addView(
        UiSupport.makePrimaryButton(
            context,
            "Miss (M)",
            v ->
                submitCombinedTpaTurn(
                    match,
                    breakInput,
                    runInput,
                    TpaEndCategory.MISS,
                    TpaFoulCategory.NONE,
                    false,
                    brCheck,
                    eightBallTagSpinner,
                    preSafetyCheck,
                    easierSpotCheck,
                    miscueCheck)),
        UiSupport.weightedParams(context, 4));
    endRow1.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Safety (S)",
            v ->
                submitCombinedTpaTurn(
                    match,
                    breakInput,
                    runInput,
                    TpaEndCategory.SAFETY,
                    TpaFoulCategory.NONE,
                    false,
                    brCheck,
                    eightBallTagSpinner,
                    preSafetyCheck,
                    easierSpotCheck,
                    miscueCheck)),
        UiSupport.weightedParams(context, 4));
    endRow1.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Kick (K)",
            v ->
                submitCombinedTpaTurn(
                    match,
                    breakInput,
                    runInput,
                    TpaEndCategory.KICK,
                    TpaFoulCategory.NONE,
                    false,
                    brCheck,
                    eightBallTagSpinner,
                    preSafetyCheck,
                    easierSpotCheck,
                    miscueCheck)),
        UiSupport.weightedParams(context, 0));
    card.addView(endRow1);
    card.addView(UiSupport.verticalSpacer(context, 6));

    LinearLayout endRow2 = UiSupport.makeRow(context);
    endRow2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Pocket Foul",
            v ->
                submitCombinedTpaTurn(
                    match,
                    breakInput,
                    runInput,
                    TpaEndCategory.NONE,
                    TpaFoulCategory.POCKET_FOUL,
                    false,
                    brCheck,
                    eightBallTagSpinner,
                    preSafetyCheck,
                    easierSpotCheck,
                    miscueCheck)),
        UiSupport.weightedParams(context, 4));
    endRow2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "No-Hit Foul",
            v ->
                submitCombinedTpaTurn(
                    match,
                    breakInput,
                    runInput,
                    TpaEndCategory.NONE,
                    TpaFoulCategory.NO_HIT_FOUL,
                    false,
                    brCheck,
                    eightBallTagSpinner,
                    preSafetyCheck,
                    easierSpotCheck,
                    miscueCheck)),
        UiSupport.weightedParams(context, 4));
    if (match.discipline() == Discipline.APA_EIGHT_BALL) {
      endRow2.addView(
          UiSupport.makePrimaryButton(
              context,
              "Won Rack",
              v ->
                  submitCombinedTpaTurn(
                      match,
                      breakInput,
                      runInput,
                      TpaEndCategory.WON_RACK,
                      TpaFoulCategory.NONE,
                      true,
                      brCheck,
                      eightBallTagSpinner,
                      preSafetyCheck,
                      easierSpotCheck,
                      miscueCheck)),
          UiSupport.weightedParams(context, 0));
    }
    card.addView(endRow2);
    content.addView(card);
  }

  private void submitCombinedTpaTurn(
      MatchRecord match,
      EditText breakInput,
      EditText runInput,
      TpaEndCategory endCat,
      TpaFoulCategory foulCat,
      boolean rackWon,
      CheckBox brCheck,
      Spinner eightBallTagSpinner,
      CheckBox preSafety,
      CheckBox easierSpot,
      CheckBox miscue) {
    int breakBalls = parseNonNeg(breakInput.getText().toString());
    int runBalls =
        match.discipline() == Discipline.APA_NINE_BALL
            ? app.matchService().previewCurrentNineBallTurnBalls()
            : parseNonNeg(runInput.getText().toString());
    boolean bnr = brCheck.isChecked();
    String selectedTag =
        eightBallTagSpinner.getSelectedItemPosition() > 0
            ? (String) eightBallTagSpinner.getSelectedItem()
            : "";
    String tag = rackWon && !selectedTag.isEmpty() ? selectedTag : (bnr ? "B&R" : "");
    TpaTurnRequest req =
        new TpaTurnRequest(
            match.activePlayer(),
            breakBalls,
            runBalls,
            rackWon,
            endCat,
            foulCat,
            null,
            easierSpot.isChecked(),
            preSafety.isChecked(),
            false,
            miscue.isChecked(),
            false,
            false);
    mutate(
        () -> {
          int prevRack = match.currentRackNumber();
          MatchRecord next = app.matchService().recordCombinedTpaTurn(req, bnr, tag);
          if (next.currentRackNumber() != prevRack) {
            app.timerController().onNewRack();
          } else {
            app.timerController().onTurnAdvanced();
          }
        });
  }

  private void promptEightBallSpecialOutcome(MatchRecord match, String tag, String promptTitle) {
    new MaterialAlertDialogBuilder(context)
        .setTitle(promptTitle)
        .setPositiveButton(
            match.playerOneName(),
            (d, w) ->
                mutate(
                    () -> {
                      app.matchService().recordRackOutcome(1, false, tag);
                      app.timerController().onNewRack();
                    }))
        .setNegativeButton(
            match.playerTwoName(),
            (d, w) ->
                mutate(
                    () -> {
                      app.matchService().recordRackOutcome(2, false, tag);
                      app.timerController().onNewRack();
                    }))
        .setNeutralButton("Cancel", null)
        .show();
  }

  private void renderMatchActionCard(MatchRecord match) {
    LinearLayout card = UiSupport.makeCard(context);
    LinearLayout row1 = UiSupport.makeRow(context);
    View undoBtn = UiSupport.makeSecondaryButton(context, "Undo", v -> performUndo());
    undoBtn.setEnabled(app.matchService().canUndo());
    row1.addView(undoBtn, UiSupport.weightedParams(context, 4));
    row1.addView(
        UiSupport.makeSecondaryButton(context, "Share Summary", v -> shareActiveSummary()),
        UiSupport.weightedParams(context, 4));
    row1.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Log Break",
            v ->
                GeometryAndBreakDialogs.showLogBreakDialog(
                    context,
                    app,
                    match.discipline().label(),
                    match.tableSize(),
                    match.sessionDate(),
                    null)),
        UiSupport.weightedParams(context, 0));
    card.addView(row1);
    card.addView(UiSupport.verticalSpacer(context, 8));

    LinearLayout row2 = UiSupport.makeRow(context);
    row2.addView(
        UiSupport.makePrimaryButton(
            context,
            match.completed() ? "Save & Archive" : "Finish / Save Early",
            v -> showSaveArchiveDialog(match, !match.completed())),
        UiSupport.weightedParams(context, 6));
    row2.addView(
        UiSupport.makeSecondaryButton(context, "Discard", v -> confirmDiscardMatch()),
        UiSupport.weightedParams(context, 0));
    card.addView(row2);
    card.addView(UiSupport.verticalSpacer(context, 6));
    card.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Match History",
            v ->
                MatchSetupAndHistoryDialogs.showMatchHistoryDialog(
                    context, app, exportHandler, this::render)));
    content.addView(card);
  }

  private void showSaveArchiveDialog(MatchRecord match, boolean endedEarly) {
    LinearLayout form = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 16);
    form.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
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
            (d, w) -> {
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
                    app.timerController().onNewRack();
                    UiSupport.showToast(context, "Saved match to local history");
                  });
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  private void confirmDiscardMatch() {
    new MaterialAlertDialogBuilder(context)
        .setTitle("Discard Active Match?")
        .setMessage("Unarchived progress for this match will be cleared.")
        .setPositiveButton(
            "Discard",
            (d, w) -> {
              mutate(
                  () -> {
                    app.matchService().discardActiveMatch();
                    app.timerController().onNewRack();
                  });
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  private View spaceWidth(int dpWidth) {
    View v = new View(context);
    v.setLayoutParams(
        new LinearLayout.LayoutParams(
            UiSupport.dp(context, dpWidth), ViewGroup.LayoutParams.WRAP_CONTENT));
    return v;
  }

  private int parseNonNeg(String raw) {
    try {
      return Math.max(0, Integer.parseInt(raw.trim()));
    } catch (Exception ex) {
      return 0;
    }
  }

  @FunctionalInterface
  private interface ThrowingRunnable {
    void run() throws IOException;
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
