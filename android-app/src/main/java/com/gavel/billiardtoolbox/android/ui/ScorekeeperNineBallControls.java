/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.NineBallRackState;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.service.MatchScoringService;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** APA 9-Ball interactive 1–9 ball rack grid, tap modes, tags, and atomic 9-ball TPA rack win. */
final class ScorekeeperNineBallControls {

  private static final int BALL_ROW_SPLIT = 5;
  private static final int BALL_ICON_DP = 46;
  private static final int MODE_GAP_DP = 3;

  enum TapMode {
    SHOOTER("Credit Shooter"),
    OPPONENT("Credit Opponent"),
    DEAD("Mark Dead"),
    RESET("Reset Ball");

    final String label;

    TapMode(String label) {
      this.label = label;
    }
  }

  enum RackTag {
    NONE("Standard Rack", ""),
    BREAK_AND_RUN("Next 9 = B&R", "B&R"),
    NINE_ON_SNAP("Next 9 = 9OS", "9OS");

    final String label;
    final String tag;

    RackTag(String label, String tag) {
      this.label = label;
      this.tag = tag;
    }
  }

  static final class RackUiState {
    TapMode tapMode = TapMode.SHOOTER;
    RackTag rackTag = RackTag.NONE;
  }

  private record TapContext(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      RackUiState uiState,
      ScorekeeperEightBallControls.MutationRunner mutate) {}

  private ScorekeeperNineBallControls() {}

  static LinearLayout build(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      RackUiState uiState,
      ScorekeeperEightBallControls.MutationRunner mutate) {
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

    TapContext tapCtx = new TapContext(context, app, match, uiState, mutate);
    card.addView(buildModeRow(context, uiState, mutate));
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    card.addView(buildTagRow(context, uiState, mutate));
    card.addView(UiSupport.verticalSpacer(context, UiSupport.PAD_COMPACT));
    card.addView(buildBallGrid(tapCtx));
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));

    if (!match.tpaEnabled()) {
      LinearLayout navRow = UiSupport.makeRow(context);
      navRow.addView(
          UiSupport.makePrimaryButton(
              context,
              "Next Turn (Switch Shooter)",
              v ->
                  mutate.run(
                      () -> {
                        app.matchService().advanceTurn();
                        app.timerController().onTurnAdvanced();
                      })),
          UiSupport.weightedParams(context, 0));
      card.addView(navRow);
    }
    return card;
  }

  private static LinearLayout buildModeRow(
      Context context, RackUiState uiState, ScorekeeperEightBallControls.MutationRunner mutate) {
    LinearLayout modeRow = UiSupport.makeRow(context);
    for (TapMode mode : TapMode.values()) {
      View pill =
          UiSupport.makeSmallButton(
              context,
              (mode == uiState.tapMode ? "* " : "") + mode.label,
              v -> {
                uiState.tapMode = mode;
                mutate.run(() -> {});
              });
      modeRow.addView(pill, UiSupport.weightedParams(context, MODE_GAP_DP));
    }
    return modeRow;
  }

  private static LinearLayout buildTagRow(
      Context context, RackUiState uiState, ScorekeeperEightBallControls.MutationRunner mutate) {
    LinearLayout tagRow = UiSupport.makeRow(context);
    RackTag[] tags = RackTag.values();
    for (int i = 0; i < tags.length; i++) {
      RackTag tag = tags[i];
      tagRow.addView(
          UiSupport.makeSmallButton(
              context,
              (tag == uiState.rackTag ? "* " : "") + tag.label,
              v -> {
                uiState.rackTag = tag;
                mutate.run(() -> {});
              }),
          UiSupport.weightedParams(context, i < tags.length - 1 ? UiSupport.GAP_XS : 0));
    }
    return tagRow;
  }

  private static LinearLayout buildBallGrid(TapContext tc) {
    NineBallRackState rack = tc.match().nineBallRackState();
    LinearLayout grid = UiSupport.makeColumn(tc.context());
    LinearLayout row1 = UiSupport.makeRow(tc.context());
    LinearLayout row2 = UiSupport.makeRow(tc.context());
    for (int ball = 1; ball <= ToolboxConstants.NINE_BALL_NUMBER; ball++) {
      final int ballNum = ball;
      BallStatus status = rack.statusOf(ballNum);
      LinearLayout cell = buildBallCell(tc.context(), ballNum, status);
      cell.setOnClickListener(v -> handleBallTap(tc, ballNum));
      if (ball <= BALL_ROW_SPLIT) {
        row1.addView(cell, UiSupport.weightedParams(tc.context(), UiSupport.GAP_XS));
      } else {
        row2.addView(cell, UiSupport.weightedParams(tc.context(), UiSupport.GAP_XS));
      }
    }
    grid.addView(row1);
    grid.addView(UiSupport.verticalSpacer(tc.context(), UiSupport.GAP_MD));
    grid.addView(row2);
    return grid;
  }

  private static LinearLayout buildBallCell(Context context, int ballNum, BallStatus status) {
    LinearLayout cell = UiSupport.makeColumn(context);
    cell.setGravity(Gravity.CENTER_HORIZONTAL);
    ImageView icon = new ImageView(context);
    icon.setImageDrawable(new BilliardBallDrawable(context, ballNum, status));
    icon.setContentDescription("Ball " + ballNum + " " + status.name());
    int sz = UiSupport.dp(context, BALL_ICON_DP);
    cell.addView(icon, new LinearLayout.LayoutParams(sz, sz));
    TextView cap = UiSupport.makeMutedText(context, statusShortLabel(status));
    cap.setGravity(Gravity.CENTER);
    cell.addView(cap);
    return cell;
  }

  private static void handleBallTap(TapContext tc, int ballNum) {
    BallStatus target = resolveTargetStatus(tc.match(), tc.uiState().tapMode);
    if (ballNum == ToolboxConstants.NINE_BALL_NUMBER && target == BallStatus.DEAD) {
      UiSupport.showToast(tc.context(), "9-ball spots back on foul (unpocketed)");
    }
    boolean nineBallWinWithTpa =
        tc.match().tpaEnabled()
            && ballNum == ToolboxConstants.NINE_BALL_NUMBER
            && (target == BallStatus.PLAYER_ONE || target == BallStatus.PLAYER_TWO);
    if (nineBallWinWithTpa) {
      promptNineBallTpaRackWin(tc, target);
      return;
    }
    tc.mutate()
        .run(
            () -> {
              int prevRack = tc.match().currentRackNumber();
              MatchRecord updated =
                  tc.app()
                      .matchService()
                      .setNineBallStatus(ballNum, target, tc.uiState().rackTag.tag);
              if (updated.currentRackNumber() != prevRack || updated.completed()) {
                tc.uiState().rackTag = RackTag.NONE;
                tc.app().timerController().onNewRack();
              }
            });
  }

  private static void promptNineBallTpaRackWin(TapContext tc, BallStatus nineStatus) {
    Context context = tc.context();
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);

    int autoBalls = tc.app().matchService().previewCurrentNineBallTurnBalls() + 1;
    boolean breakTurn = tc.app().matchService().isBreakTurnOfCurrentRack();
    col.addView(
        UiSupport.makeBodyText(
            context,
            "Auto-detected " + autoBalls + " ball(s) made this winning turn (including 9-ball)."));
    EditText breakBalls =
        UiSupport.makeNumberInput(context, "Break balls (0-" + autoBalls + ")", "0");
    if (breakTurn) {
      UiSupport.addLabeledField(
          col, context, "Balls Pocketed on Break (remaining count as Run)", breakBalls);
    }
    CheckBox kickFirst = new CheckBox(context);
    kickFirst.setText(R.string.tpa_kick_first);
    CheckBox kickMid = new CheckBox(context);
    kickMid.setText(R.string.tpa_kick_mid);
    col.addView(kickFirst);
    col.addView(kickMid);

    new MaterialAlertDialogBuilder(context)
        .setTitle("Complete Rack + Log TPA Win")
        .setView(col)
        .setPositiveButton(
            "Complete Rack",
            (d, w) ->
                submitNineBallTpaWin(
                    tc, nineStatus, breakTurn, breakBalls, new CheckBox[] {kickFirst, kickMid}))
        .setNegativeButton("Cancel", null)
        .show();
  }

  private static void submitNineBallTpaWin(
      TapContext tc,
      BallStatus nineStatus,
      boolean breakTurn,
      EditText breakBalls,
      CheckBox[] kickChecks) {
    tc.mutate()
        .run(
            () -> {
              int brk = breakTurn ? parseNonNeg(breakBalls.getText().toString()) : 0;
              tc.app()
                  .matchService()
                  .completeNineBallRackWithTpa(
                      new MatchScoringService.NineBallRackWinTpa(
                          nineStatus,
                          tc.uiState().rackTag.tag,
                          brk,
                          kickChecks[0].isChecked(),
                          kickChecks[1].isChecked()));
              tc.uiState().rackTag = RackTag.NONE;
              tc.app().timerController().onNewRack();
            });
  }

  private static BallStatus resolveTargetStatus(MatchRecord match, TapMode mode) {
    return switch (mode) {
      case SHOOTER -> match.activePlayer() == 1 ? BallStatus.PLAYER_ONE : BallStatus.PLAYER_TWO;
      case OPPONENT -> match.activePlayer() == 1 ? BallStatus.PLAYER_TWO : BallStatus.PLAYER_ONE;
      case DEAD -> BallStatus.DEAD;
      case RESET -> BallStatus.UNPOCKETED;
    };
  }

  private static String statusShortLabel(BallStatus status) {
    return switch (status) {
      case UNPOCKETED -> "Open";
      case PLAYER_ONE -> "P1";
      case PLAYER_TWO -> "P2";
      case DEAD -> "Dead";
    };
  }

  private static int parseNonNeg(String raw) {
    try {
      return Math.max(0, Integer.parseInt(raw.trim()));
    } catch (Exception ex) {
      return 0;
    }
  }
}
