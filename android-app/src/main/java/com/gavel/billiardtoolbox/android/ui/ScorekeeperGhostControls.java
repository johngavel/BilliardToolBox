/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.widget.LinearLayout;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.GhostMatchState;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.service.GhostMatchEngine;
import java.util.Locale;

/**
 * Play-the-Ghost controls supporting Run-Out, {@code B&R}, Snap money-ball win, Ghost Won, and
 * Scratch.
 */
final class ScorekeeperGhostControls {

  private ScorekeeperGhostControls() {}

  static LinearLayout build(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      ScorekeeperEightBallControls.MutationRunner mutate) {
    LinearLayout card = UiSupport.makeCard(context);
    int balls =
        match.ghostBallCount() == null ? ToolboxConstants.NINE_BALL_NUMBER : match.ghostBallCount();
    GhostMatchState summary = GhostMatchEngine.summarize(match);
    card.addView(
        UiSupport.makeSectionTitle(
            context, "Play the Ghost (" + balls + "-Ball) - Rack " + match.currentRackNumber()));
    card.addView(
        UiSupport.makePill(
            context,
            String.format(
                Locale.US,
                "Run-Out: %.1f%%  |  B&R: %d  |  Snaps: %d  |  Break Scratches: %d",
                summary.runOutPercent(),
                summary.breakAndRuns(),
                summary.snapWins(),
                summary.breakScratches()),
            true));
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    card.addView(buildPlayerWinRow(context, app, balls, mutate));
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    card.addView(buildGhostWinRow(context, app, mutate));
    return card;
  }

  private static LinearLayout buildPlayerWinRow(
      Context context,
      BilliardToolBoxApp app,
      int balls,
      ScorekeeperEightBallControls.MutationRunner mutate) {
    LinearLayout r1 = UiSupport.makeRow(context);
    r1.addView(
        UiSupport.makePrimaryButton(
            context, "Player Run-Out", v -> recordOutcome(app, 1, "Run-Out", mutate)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    r1.addView(
        UiSupport.makePrimaryButton(
            context, "Player B&R", v -> recordOutcome(app, 1, "B&R", mutate)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    String snapLabel =
        balls == ToolboxConstants.NINE_BALL_NUMBER ? "Snap (9OS)" : "Snap (" + balls + "OB)";
    r1.addView(
        UiSupport.makeSecondaryButton(
            context, snapLabel, v -> recordOutcome(app, 1, "Snap", mutate)),
        UiSupport.weightedParams(context, 0));
    return r1;
  }

  private static LinearLayout buildGhostWinRow(
      Context context, BilliardToolBoxApp app, ScorekeeperEightBallControls.MutationRunner mutate) {
    LinearLayout r2 = UiSupport.makeRow(context);
    r2.addView(
        TpaUiWidgets.makeDangerSecondaryButton(
            context, "Ghost Won", v -> recordOutcome(app, 2, "", mutate)),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    r2.addView(
        TpaUiWidgets.makeDangerSecondaryButton(
            context,
            "Break Scratch (Ghost Win)",
            v -> recordOutcome(app, 2, "Break Scratch", mutate)),
        UiSupport.weightedParams(context, 0));
    return r2;
  }

  private static void recordOutcome(
      BilliardToolBoxApp app,
      int winner,
      String tag,
      ScorekeeperEightBallControls.MutationRunner mutate) {
    mutate.run(
        () -> {
          app.matchService().recordRackOutcome(winner, "B&R".equals(tag), tag);
          app.timerController().onNewRack();
        });
  }
}
