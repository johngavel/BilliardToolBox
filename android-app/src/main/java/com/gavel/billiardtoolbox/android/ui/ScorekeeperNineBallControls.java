/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.view.Gravity;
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
    DEAD("Mark Dead");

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

    void restore(String tapModeName, String rackTagName) {
      try {
        tapMode = tapModeName == null ? TapMode.SHOOTER : TapMode.valueOf(tapModeName);
      } catch (IllegalArgumentException ignored) {
        tapMode = TapMode.SHOOTER;
      }
      try {
        rackTag = rackTagName == null ? RackTag.NONE : RackTag.valueOf(rackTagName);
      } catch (IllegalArgumentException ignored) {
        rackTag = RackTag.NONE;
      }
    }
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
    card.addView(buildBottomNavRow(tapCtx));
    return card;
  }

  private static LinearLayout buildBottomNavRow(TapContext tc) {
    LinearLayout navRow = UiSupport.makeRow(tc.context());
    if (!tc.match().tpaEnabled()) {
      navRow.addView(
          UiSupport.makePrimaryButton(
              tc.context(),
              "Next Turn (Switch Shooter)",
              v ->
                  tc.mutate()
                      .run(
                          () -> {
                            tc.app().matchService().advanceTurn();
                            tc.app().timerController().onTurnAdvanced();
                          })),
          UiSupport.weightedParams(tc.context(), UiSupport.GAP_SM));
    }
    navRow.addView(
        UiSupport.makeSmallButton(
            tc.context(), "Stalemate Rack", v -> triggerNineBallStalemate(tc)),
        UiSupport.weightedParams(tc.context(), 0));
    return navRow;
  }

  private static void triggerNineBallStalemate(TapContext tc) {
    if (tc.match().tpaEnabled() && tc.app().matchService().previewCurrentNineBallTurnBalls() > 0) {
      UiSupport.showToast(
          tc.context(),
          "End the active shooter's TPA turn first so their pocketed balls are recorded");
      return;
    }
    ScorekeeperEightBallControls.confirmStalemate(
        tc.context(), tc.app(), tc.match(), () -> tc.uiState().rackTag = RackTag.NONE, tc.mutate());
  }

  private static LinearLayout buildModeRow(
      Context context, RackUiState uiState, ScorekeeperEightBallControls.MutationRunner mutate) {
    LinearLayout row = UiSupport.makeRow(context);
    TapMode[] modes = TapMode.values();
    for (int i = 0; i < modes.length; i++) {
      TapMode m = modes[i];
      Runnable click = () -> mutate.run(() -> uiState.tapMode = m);
      row.addView(
          TpaUiWidgets.makeSelectableSmallButton(context, m.label, m == uiState.tapMode, click),
          UiSupport.weightedParams(context, i < modes.length - 1 ? MODE_GAP_DP : 0));
    }
    return row;
  }

  private static LinearLayout buildTagRow(
      Context context, RackUiState uiState, ScorekeeperEightBallControls.MutationRunner mutate) {
    LinearLayout row = UiSupport.makeRow(context);
    RackTag[] tags = RackTag.values();
    for (int i = 0; i < tags.length; i++) {
      RackTag t = tags[i];
      Runnable click = () -> mutate.run(() -> uiState.rackTag = t);
      row.addView(
          TpaUiWidgets.makeSelectableSmallButton(context, t.label, t == uiState.rackTag, click),
          UiSupport.weightedParams(context, i < tags.length - 1 ? UiSupport.GAP_XS : 0));
    }
    return row;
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
    icon.setContentDescription("Ball " + ballNum + " " + statusContentLabel(status));
    int sz = UiSupport.dp(context, BALL_ICON_DP);
    cell.addView(icon, new LinearLayout.LayoutParams(sz, sz));
    TextView cap = UiSupport.makeMutedText(context, statusShortLabel(status));
    cap.setGravity(Gravity.CENTER);
    cell.addView(cap);
    return cell;
  }

  private static void handleBallTap(TapContext tc, int ballNum) {
    BallStatus current = tc.match().nineBallRackState().statusOf(ballNum);
    if (current != BallStatus.UNPOCKETED) {
      applyStandardBallTap(tc, ballNum, BallStatus.UNPOCKETED);
      return;
    }
    BallStatus target = resolveTargetStatus(tc.match(), tc.uiState().tapMode);
    if (ballNum == ToolboxConstants.NINE_BALL_NUMBER && target == BallStatus.DEAD) {
      UiSupport.showToast(tc.context(), "9-ball spots back on foul (unpocketed)");
    }
    if (shouldPromptTpaWin(tc, ballNum, target)) {
      promptNineBallTpaWin(tc, ballNum, target);
      return;
    }
    applyStandardBallTap(tc, ballNum, target);
  }

  private static boolean shouldPromptTpaWin(TapContext tc, int ballNum, BallStatus target) {
    if (!tc.match().tpaEnabled()) {
      return false;
    }
    boolean scoringTap = target == BallStatus.PLAYER_ONE || target == BallStatus.PLAYER_TWO;
    if (!scoringTap) {
      return false;
    }
    return ballNum == ToolboxConstants.NINE_BALL_NUMBER
        || tc.app().matchService().willCompleteMatchOnNineBallTap(ballNum, target);
  }

  private static void applyStandardBallTap(TapContext tc, int ballNum, BallStatus target) {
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

  private record WinPromptMeta(
      int autoBalls, boolean breakTurn, boolean isNineBall, String defaultBreak) {}

  private static void promptNineBallTpaWin(TapContext tc, int ballNum, BallStatus targetStatus) {
    Context context = tc.context();
    int winner = targetStatus == BallStatus.PLAYER_ONE ? 1 : 2;
    if (hasUnloggedActiveShooterBalls(tc, winner)) {
      UiSupport.showToast(
          context, "End the active shooter's TPA turn first so their pocketed balls are recorded");
      return;
    }
    WinPromptMeta meta = computeWinPromptMeta(tc, ballNum, targetStatus, winner);
    EditText breakBalls =
        UiSupport.makeNumberInput(
            context, "Break balls (0-" + meta.autoBalls() + ")", meta.defaultBreak());
    CheckBox[] kickChecks = {new CheckBox(context), new CheckBox(context)};
    LinearLayout col =
        buildWinPromptView(
            context,
            meta.autoBalls(),
            new boolean[] {meta.breakTurn(), meta.isNineBall()},
            breakBalls,
            kickChecks);
    String title =
        meta.isNineBall() ? "Complete Rack + Log TPA Win" : "Match Target Reached + Log TPA Turn";
    String positive = meta.isNineBall() ? "Complete Rack" : "Complete Match";

    new MaterialAlertDialogBuilder(context)
        .setTitle(title)
        .setView(col)
        .setPositiveButton(
            positive,
            (d, w) ->
                submitNineBallTpaWin(
                    tc,
                    ballNum,
                    targetStatus,
                    meta.breakTurn() ? parseNonNeg(breakBalls.getText().toString()) : 0,
                    kickChecks))
        .setNegativeButton("Cancel", null)
        .show();
  }

  private static boolean hasUnloggedActiveShooterBalls(TapContext tc, int winner) {
    int active = tc.match().activePlayer();
    return winner != active && tc.app().matchService().previewCurrentNineBallTurnBalls(active) > 0;
  }

  private static WinPromptMeta computeWinPromptMeta(
      TapContext tc, int ballNum, BallStatus targetStatus, int winner) {
    boolean alreadyCredited = tc.match().nineBallRackState().statusOf(ballNum) == targetStatus;
    int autoBalls =
        tc.app().matchService().previewCurrentNineBallTurnBalls(winner) + (alreadyCredited ? 0 : 1);
    boolean breakTurn =
        tc.app().matchService().isBreakTurnOfCurrentRack()
            && winner == tc.match().breakerPlayer()
            && winner == tc.match().activePlayer();
    boolean isNineBall = ballNum == ToolboxConstants.NINE_BALL_NUMBER;
    boolean snapBreak = breakTurn && isNineBall && tc.uiState().rackTag == RackTag.NINE_ON_SNAP;
    return new WinPromptMeta(
        autoBalls, breakTurn, isNineBall, snapBreak ? String.valueOf(autoBalls) : "0");
  }

  private static LinearLayout buildWinPromptView(
      Context context, int autoBalls, boolean[] flags, EditText breakBalls, CheckBox[] kickChecks) {
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    col.addView(
        UiSupport.makeBodyText(
            context,
            "Auto-detected "
                + autoBalls
                + " ball(s) made this winning turn"
                + (flags[1] ? " (including 9-ball)." : " (match target reached mid-rack).")));
    if (flags[0]) {
      UiSupport.addLabeledField(
          col, context, "Balls Pocketed on Break (remaining count as Run)", breakBalls);
    }
    kickChecks[0].setText(R.string.tpa_kick_first);
    kickChecks[1].setText(R.string.tpa_kick_mid);
    col.addView(kickChecks[0]);
    col.addView(kickChecks[1]);
    return col;
  }

  private static void submitNineBallTpaWin(
      TapContext tc, int ballNum, BallStatus targetStatus, int breakBalls, CheckBox[] kickChecks) {
    tc.mutate()
        .run(
            () -> {
              MatchScoringService.NineBallRackWinTpa payload =
                  new MatchScoringService.NineBallRackWinTpa(
                      targetStatus,
                      tc.uiState().rackTag.tag,
                      breakBalls,
                      kickChecks[0].isChecked(),
                      kickChecks[1].isChecked());
              if (ballNum == ToolboxConstants.NINE_BALL_NUMBER) {
                tc.app().matchService().completeNineBallRackWithTpa(payload);
              } else {
                tc.app().matchService().completeNineBallMidRackWithTpa(ballNum, payload);
              }
              tc.uiState().rackTag = RackTag.NONE;
              tc.app().timerController().onNewRack();
            });
  }

  private static BallStatus resolveTargetStatus(MatchRecord match, TapMode mode) {
    return switch (mode) {
      case SHOOTER -> match.activePlayer() == 1 ? BallStatus.PLAYER_ONE : BallStatus.PLAYER_TWO;
      case OPPONENT -> match.activePlayer() == 1 ? BallStatus.PLAYER_TWO : BallStatus.PLAYER_ONE;
      case DEAD -> BallStatus.DEAD;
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

  private static String statusContentLabel(BallStatus status) {
    return switch (status) {
      case UNPOCKETED -> "Open";
      case PLAYER_ONE -> "Made by Player 1";
      case PLAYER_TWO -> "Made by Player 2";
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
