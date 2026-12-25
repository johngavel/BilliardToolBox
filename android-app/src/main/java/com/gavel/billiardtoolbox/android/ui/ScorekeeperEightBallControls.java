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
 * APA 8-Ball rack scoring controls including 8OB, Early 8, Wrong Pocket 8, and Scratch on 8/8OB.
 */
final class ScorekeeperEightBallControls {

  /** Callback running a throwing scoring mutation and refreshing the Scorekeeper tab. */
  @FunctionalInterface
  interface MutationRunner {
    void run(ScorekeeperTabView.ThrowingRunnable action);
  }

  private ScorekeeperEightBallControls() {}

  static LinearLayout build(
      Context context, BilliardToolBoxApp app, MatchRecord match, MutationRunner mutate) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(
        UiSupport.makeSectionTitle(context, "APA 8-Ball Rack " + match.currentRackNumber()));
    if (match.tpaEnabled()) {
      card.addView(
          UiSupport.makeMutedText(
              context,
              "Combined TPA is enabled: record turns, rack wins, or 8-ball losses below to auto-update scores and innings."));
      card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
      card.addView(
          UiSupport.makeSmallButton(
              context,
              "Stalemate Rack (X)",
              v -> confirmStalemate(context, app, match, null, mutate)));
      return card;
    }

    addStandardWinRow(context, app, match, card, mutate);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    addBnrAndTurnRow(context, app, card, mutate);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    addSpecialOutcomeRowOne(context, app, match, card, mutate);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    addSpecialOutcomeRowTwo(context, app, match, card, mutate);
    return card;
  }

  private static void addStandardWinRow(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      LinearLayout card,
      MutationRunner mutate) {
    LinearLayout r1 = UiSupport.makeRow(context);
    r1.addView(
        UiSupport.makePrimaryButton(
            context,
            match.playerOneName() + " Won Rack",
            v ->
                mutate.run(
                    () -> {
                      app.matchService().recordRackOutcome(1, false, "");
                      app.timerController().onNewRack();
                    })),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    r1.addView(
        UiSupport.makePrimaryButton(
            context,
            match.playerTwoName() + " Won Rack",
            v ->
                mutate.run(
                    () -> {
                      app.matchService().recordRackOutcome(2, false, "");
                      app.timerController().onNewRack();
                    })),
        UiSupport.weightedParams(context, 0));
    card.addView(r1);
  }

  private static void addBnrAndTurnRow(
      Context context, BilliardToolBoxApp app, LinearLayout card, MutationRunner mutate) {
    LinearLayout r2 = UiSupport.makeRow(context);
    r2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "P1 B&R",
            v ->
                mutate.run(
                    () -> {
                      app.matchService().recordRackOutcome(1, true, "B&R");
                      app.timerController().onNewRack();
                    })),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "P2 B&R",
            v ->
                mutate.run(
                    () -> {
                      app.matchService().recordRackOutcome(2, true, "B&R");
                      app.timerController().onNewRack();
                    })),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r2.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Next Turn",
            v ->
                mutate.run(
                    () -> {
                      app.matchService().advanceTurn();
                      app.timerController().onTurnAdvanced();
                    })),
        UiSupport.weightedParams(context, 0));
    card.addView(r2);
  }

  private static void addSpecialOutcomeRowOne(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      LinearLayout card,
      MutationRunner mutate) {
    LinearLayout r3 = UiSupport.makeRow(context);
    r3.addView(
        UiSupport.makeSmallButton(
            context,
            "8-on-Break (8OB)",
            v ->
                promptWinner(
                    context, app, match, new String[] {"8OB", "Who made the 8-on-Break?"}, mutate)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r3.addView(
        UiSupport.makeSmallButton(
            context,
            "Early 8",
            v ->
                promptWinner(
                    context,
                    app,
                    match,
                    new String[] {"Early 8", "Award rack win (opponent made Early 8):"},
                    mutate)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r3.addView(
        UiSupport.makeSmallButton(
            context,
            "Scratch on 8",
            v ->
                promptWinner(
                    context,
                    app,
                    match,
                    new String[] {"Scratch on 8", "Award rack win (opponent scratched on 8):"},
                    mutate)),
        UiSupport.weightedParams(context, 0));
    card.addView(r3);
  }

  private static void addSpecialOutcomeRowTwo(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      LinearLayout card,
      MutationRunner mutate) {
    LinearLayout r4 = UiSupport.makeRow(context);
    r4.addView(
        UiSupport.makeSmallButton(
            context,
            "Wrong Pocket 8",
            v ->
                promptWinner(
                    context,
                    app,
                    match,
                    new String[] {"Wrong Pocket 8", "Award rack win (opponent wrong-pocketed 8):"},
                    mutate)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r4.addView(
        UiSupport.makeSmallButton(
            context,
            "Scratch on 8OB",
            v ->
                promptWinner(
                    context,
                    app,
                    match,
                    new String[] {
                      "Scratch on 8OB", "Award rack win (opponent scratched on 8-on-Break):"
                    },
                    mutate)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r4.addView(
        UiSupport.makeSmallButton(
            context, "Stalemate (X)", v -> confirmStalemate(context, app, match, null, mutate)),
        UiSupport.weightedParams(context, 0));
    card.addView(r4);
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
        .show();
  }

  private static void promptWinner(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      String[] tagAndTitle,
      MutationRunner mutate) {
    new MaterialAlertDialogBuilder(context)
        .setTitle(tagAndTitle[1])
        .setPositiveButton(
            match.playerOneName(),
            (d, w) ->
                mutate.run(
                    () -> {
                      app.matchService().recordRackOutcome(1, false, tagAndTitle[0]);
                      app.timerController().onNewRack();
                    }))
        .setNegativeButton(
            match.playerTwoName(),
            (d, w) ->
                mutate.run(
                    () -> {
                      app.matchService().recordRackOutcome(2, false, tagAndTitle[0]);
                      app.timerController().onNewRack();
                    }))
        .setNeutralButton("Cancel", null)
        .show();
  }
}
