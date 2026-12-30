/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.widget.LinearLayout;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * APA 8-Ball rack scoring controls scoped to the active shooter, separating End Turn from End Rack.
 */
final class ScorekeeperEightBallControls {

  private static final float NEXT_TURN_WEIGHT = 7f;
  private static final float UNDO_WEIGHT = 3f;
  private static final String[] BREAK_LOSS_REASONS = {
    "Early 8", "Scratch on 8", "Wrong Pocket 8", "Scratch on 8OB"
  };
  private static final String[] REGULAR_LOSS_REASONS = {
    "Early 8", "Scratch on 8", "Wrong Pocket 8"
  };

  /** Callback running a throwing scoring mutation and refreshing the Scorekeeper tab. */
  @FunctionalInterface
  interface MutationRunner {
    void run(ScorekeeperTabView.ThrowingRunnable action);
  }

  private record ControlCtx(
      Context context, BilliardToolBoxApp app, MatchRecord match, MutationRunner mutate) {
    int shooter() {
      return match.activePlayer();
    }

    int opponent() {
      return match.activePlayer() == 1 ? 2 : 1;
    }

    String shooterName() {
      return shooter() == 1 ? match.playerOneName() : match.playerTwoName();
    }

    String opponentName() {
      return opponent() == 1 ? match.playerOneName() : match.playerTwoName();
    }
  }

  private ScorekeeperEightBallControls() {}

  static LinearLayout build(
      Context context, BilliardToolBoxApp app, MatchRecord match, MutationRunner mutate) {
    ControlCtx ctx = new ControlCtx(context, app, match, mutate);
    boolean isBreakTurn = app.matchService().isBreakTurnOfCurrentRack();
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(
        UiSupport.makeSectionTitle(context, "APA 8-Ball Rack " + match.currentRackNumber()));

    TpaUiWidgets.addSubSectionHeader(context, card, "End Turn", false);
    card.addView(buildEndTurnRow(context, app, ctx.opponentName(), mutate));

    TpaUiWidgets.addSubSectionHeader(context, card, "End Rack (" + ctx.shooterName() + ")", true);
    addShooterWinRow(ctx, card, isBreakTurn);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    addLossAndStalemateRow(ctx, card, isBreakTurn);
    return card;
  }

  static LinearLayout buildEndTurnRow(
      Context context, BilliardToolBoxApp app, String oppName, MutationRunner mutate) {
    LinearLayout row = UiSupport.makeRow(context);
    android.widget.Button nextBtn =
        UiSupport.makePrimaryButton(
            context,
            "Next Turn (" + oppName + ")",
            v ->
                mutate.run(
                    () -> {
                      app.matchService().advanceTurn();
                      app.timerController().onTurnAdvanced();
                    }));
    android.widget.Button undoBtn =
        UiSupport.makeSecondaryButton(
            context, "Undo", v -> mutate.run(() -> app.matchService().undoLastAction()));
    boolean canUndo = app.matchService().canUndo();
    undoBtn.setEnabled(canUndo);
    undoBtn.setAlpha(canUndo ? 1.0f : UiSupport.DISABLED_ALPHA);

    LinearLayout.LayoutParams nextParams =
        new LinearLayout.LayoutParams(
            0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, NEXT_TURN_WEIGHT);
    nextParams.setMarginEnd(UiSupport.dp(context, UiSupport.GAP_SM));
    LinearLayout.LayoutParams undoParams =
        new LinearLayout.LayoutParams(
            0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, UNDO_WEIGHT);
    row.addView(nextBtn, nextParams);
    row.addView(undoBtn, undoParams);
    return row;
  }

  private static void addShooterWinRow(ControlCtx ctx, LinearLayout card, boolean isBreakTurn) {
    LinearLayout row = UiSupport.makeRow(ctx.context());
    row.addView(
        UiSupport.makePrimaryButton(
            ctx.context(), ctx.shooterName() + " Won Rack", v -> recordShooterWin(ctx, false, "")),
        UiSupport.weightedParams(ctx.context(), isBreakTurn ? UiSupport.GAP_XS : 0));
    if (isBreakTurn) {
      row.addView(
          UiSupport.makeSecondaryButton(
              ctx.context(), "Break & Run (B&R)", v -> recordShooterWin(ctx, true, "B&R")),
          UiSupport.weightedParams(ctx.context(), UiSupport.GAP_XS));
      row.addView(
          UiSupport.makeSecondaryButton(
              ctx.context(), "8-on-Break (8OB)", v -> recordShooterWin(ctx, false, "8OB")),
          UiSupport.weightedParams(ctx.context(), 0));
    }
    card.addView(row);
  }

  private static void addLossAndStalemateRow(
      ControlCtx ctx, LinearLayout card, boolean isBreakTurn) {
    LinearLayout row = UiSupport.makeRow(ctx.context());
    row.addView(
        TpaUiWidgets.makeDangerSecondaryButton(
            ctx.context(),
            "8-Ball Loss (" + ctx.opponentName() + " Wins)",
            v -> showLossReasonPicker(ctx, isBreakTurn)),
        UiSupport.weightedParams(ctx.context(), UiSupport.GAP_SM));
    row.addView(
        UiSupport.makeSecondaryButton(
            ctx.context(),
            "Stalemate (X)",
            v -> confirmStalemate(ctx.context(), ctx.app(), ctx.match(), null, ctx.mutate())),
        UiSupport.weightedParams(ctx.context(), 0));
    card.addView(row);
  }

  private static void showLossReasonPicker(ControlCtx ctx, boolean isBreakTurn) {
    String[] reasons = isBreakTurn ? BREAK_LOSS_REASONS : REGULAR_LOSS_REASONS;
    DialogLifecycleHelper.showTracked(
        ctx.context(),
        new MaterialAlertDialogBuilder(ctx.context())
            .setTitle("8-Ball Loss by " + ctx.shooterName() + " (" + ctx.opponentName() + " Wins)")
            .setItems(reasons, (d, idx) -> confirmShooterLoss(ctx, reasons[idx]))
            .setNegativeButton("Cancel", null)
            .create());
  }

  private static void recordShooterWin(ControlCtx ctx, boolean breakAndRun, String tag) {
    ctx.mutate()
        .run(
            () -> {
              ctx.app().matchService().recordRackOutcome(ctx.shooter(), breakAndRun, tag);
              ctx.app().timerController().onNewRack();
            });
  }

  private static void confirmShooterLoss(ControlCtx ctx, String lossTag) {
    DialogLifecycleHelper.showTracked(
        ctx.context(),
        new MaterialAlertDialogBuilder(ctx.context())
            .setTitle("Confirm 8-Ball Loss (" + lossTag + ")")
            .setMessage(
                ctx.shooterName()
                    + " committed "
                    + lossTag
                    + ". Award Rack "
                    + ctx.match().currentRackNumber()
                    + " win to "
                    + ctx.opponentName()
                    + "?")
            .setPositiveButton(
                "Award to " + ctx.opponentName(),
                (d, w) ->
                    ctx.mutate()
                        .run(
                            () -> {
                              ctx.app()
                                  .matchService()
                                  .recordRackOutcome(ctx.opponent(), false, lossTag);
                              ctx.app().timerController().onNewRack();
                            }))
            .setNegativeButton("Cancel", null)
            .create());
  }

  static void confirmStalemate(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      Runnable afterMutate,
      MutationRunner mutate) {
    String breaker = match.breakerPlayer() == 1 ? match.playerOneName() : match.playerTwoName();
    boolean isEightBall = match.discipline() == Discipline.APA_EIGHT_BALL;
    String title = isEightBall ? "Declare 8-Ball Stalemate (X)?" : "Declare 9-Ball Stalemate?";
    String msg =
        isEightBall
            ? "No rack win is awarded, innings and defensive shots from this rack are excluded, and "
                + breaker
                + " re-breaks."
            : "Earned points, innings, and defensive shots stand, remaining unpocketed balls become Dead Balls, and "
                + breaker
                + " breaks the next rack.";
    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(msg)
            .setPositiveButton(
                "Confirm Stalemate",
                (d, w) ->
                    mutate.run(
                        () -> {
                          app.matchService().recordStalemateRack();
                          if (afterMutate != null) {
                            afterMutate.run();
                          }
                          app.timerController().onNewRack();
                        }))
            .setNegativeButton("Cancel", null)
            .create());
  }
}
