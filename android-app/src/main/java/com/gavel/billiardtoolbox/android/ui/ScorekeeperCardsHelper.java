/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.ApaRaceCharts;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.GhostMatchState;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.service.ApaNineBallEngine;
import com.gavel.billiardtoolbox.core.service.GhostMatchEngine;
import java.util.Locale;

/** Reusable cards for Scorekeeper empty state, Lag prompt, Player panels, and Completion banner. */
final class ScorekeeperCardsHelper {

  private static final int EMBLEM_DP = 44;
  private static final int BADGE_DP = 24;
  private static final int SHOOT_PILL_H_DP = 7;
  private static final int SHOOT_PILL_V_DP = 2;
  private static final int SHOOT_PILL_SP = 10;
  private static final int SHOOT_PILL_RADIUS_DP = 10;
  private static final float DISABLED_ALPHA = 0.45f;

  private record CardDeps(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      ScorekeeperEightBallControls.MutationRunner mutate) {}

  private ScorekeeperCardsHelper() {}

  static void appendEmptyStateCards(
      Context context,
      LinearLayout content,
      Runnable onNewApa,
      Runnable onNewGhost,
      Runnable onOpenHistory) {
    LinearLayout hero = UiSupport.makeCard(context);
    hero.addView(buildBrandHeader(context));
    hero.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_LG));
    hero.addView(UiSupport.makePrimaryButton(context, "New Practice Match", v -> onNewApa.run()));
    hero.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));

    LinearLayout quickRow = UiSupport.makeRow(context);
    quickRow.addView(
        UiSupport.makeSecondaryButton(context, "Play the Ghost", v -> onNewGhost.run()),
        UiSupport.weightedParams(context, UiSupport.GAP_MD));
    quickRow.addView(
        UiSupport.makeSecondaryButton(context, "Match History", v -> onOpenHistory.run()),
        UiSupport.weightedParams(context, 0));
    hero.addView(quickRow);
    content.addView(hero);

    LinearLayout lookupCard = UiSupport.makeCard(context);
    lookupCard.addView(UiSupport.makeSectionTitle(context, "APA Charts & Quick Reference"));
    lookupCard.addView(
        UiSupport.makeMutedText(
            context,
            "Verify APA 8-Ball race charts (SL 2-7), APA 9-Ball target points (SL 1-9), and 20-0 point splits anytime."));
    lookupCard.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    lookupCard.addView(
        UiSupport.makeSecondaryButton(
            context, "APA Race & 20-0 Charts", v -> RulesTabView.showApaChartDialog(context)));
    content.addView(lookupCard);
  }

  private static LinearLayout buildBrandHeader(Context context) {
    LinearLayout badgeRow = UiSupport.makeRow(context);
    ImageView emblem = new ImageView(context);
    emblem.setImageResource(R.drawable.ic_brand_emblem);
    emblem.setContentDescription(context.getString(R.string.app_name));
    int iconPx = UiSupport.dp(context, EMBLEM_DP);
    badgeRow.addView(emblem, new LinearLayout.LayoutParams(iconPx, iconPx));
    LinearLayout textCol = UiSupport.makeColumn(context);
    textCol.setPadding(UiSupport.dp(context, UiSupport.GAP_LG), 0, 0, 0);
    textCol.addView(UiSupport.makeSectionTitle(context, "Practice Match Scorekeeper"));
    textCol.addView(
        UiSupport.makeMutedText(
            context,
            "Track individual APA 8-Ball, APA 9-Ball, or Play-the-Ghost practice sessions."));
    badgeRow.addView(textCol);
    return badgeRow;
  }

  static LinearLayout buildLagCard(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      ScorekeeperEightBallControls.MutationRunner mutate) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(UiSupport.makeSectionTitle(context, "Lag for First Break"));
    card.addView(
        UiSupport.makeMutedText(
            context,
            "Lag toward the head rail. Whoever gets closest to the rail wins and goes first."));
    card.addView(UiSupport.verticalSpacer(context, UiSupport.PAD_COMPACT));
    LinearLayout row = UiSupport.makeRow(context);
    row.addView(
        UiSupport.makePrimaryButton(
            context,
            match.playerOneName() + " Won Lag (Breaks 1st)",
            v -> mutate.run(() -> app.matchService().resolveLagWinner(1))),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    row.addView(
        UiSupport.makePrimaryButton(
            context,
            match.playerTwoName() + " Won Lag (Breaks 1st)",
            v -> mutate.run(() -> app.matchService().resolveLagWinner(2))),
        UiSupport.weightedParams(context, 0));
    card.addView(row);
    return card;
  }

  static LinearLayout buildPlayersRow(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      ScorekeeperEightBallControls.MutationRunner mutate) {
    LinearLayout row = UiSupport.makeRow(context);
    row.setBaselineAligned(false);
    row.addView(
        buildPlayerCard(context, app, match, 1, mutate),
        UiSupport.weightedParams(context, UiSupport.GAP_MD));
    row.addView(
        buildPlayerCard(context, app, match, 2, mutate), UiSupport.weightedParams(context, 0));
    return row;
  }

  private static LinearLayout buildPlayerCard(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      int playerIndex,
      ScorekeeperEightBallControls.MutationRunner mutate) {
    PlayerSlot slot = playerIndex == 1 ? match.playerOne() : match.playerTwo();
    boolean activeTurn =
        match.activePlayer() == playerIndex && !match.completed() && !match.lagPending();
    LinearLayout card = UiSupport.makeCard(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_COMPACT);
    card.setPadding(pad, pad, pad, pad);
    if (activeTurn) {
      UiSupport.applyTintedCard(context, card, R.color.accent_pill_bg);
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
    card.addView(buildStatusRow(context, slLabel, activeTurn));

    TextView score = UiSupport.makeSectionTitle(context, slot.score() + " / " + slot.target());
    score.setTextSize(TypedValue.COMPLEX_UNIT_SP, UiSupport.SP_SCORE);
    score.setTextColor(
        activeTurn
            ? UiSupport.color(context, R.color.accent_pill_fg)
            : UiSupport.color(context, R.color.text_primary));
    card.addView(score);

    ProgressBar bar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
    bar.setMax(Math.max(1, slot.target()));
    bar.setProgress(Math.min(slot.score(), slot.target()));
    card.addView(bar);

    if (match.discipline() != Discipline.PLAY_THE_GHOST) {
      appendApaSlotControls(new CardDeps(context, app, match, mutate), card, playerIndex);
    }
    return card;
  }

  private static void appendApaSlotControls(CardDeps deps, LinearLayout card, int playerIndex) {
    Context context = deps.context();
    MatchRecord match = deps.match();
    PlayerSlot slot = playerIndex == 1 ? match.playerOne() : match.playerTwo();
    int allowed = ApaRaceCharts.timeoutsForSkillLevel(slot.skillLevel());
    int rem = Math.max(0, allowed - slot.timeoutsUsedThisRack());
    card.addView(
        UiSupport.makeMutedText(
            context, "TO left: " + rem + "/" + allowed + "  |  Def: " + slot.defenses()));
    LinearLayout btns = UiSupport.makeRow(context);
    View safeBtn =
        UiSupport.makeSmallButton(
            context,
            "+Safe",
            v -> deps.mutate().run(() -> deps.app().matchService().recordDefense(playerIndex)));
    View toBtn =
        UiSupport.makeSmallButton(
            context,
            "TO",
            v ->
                deps.mutate()
                    .run(
                        () -> {
                          deps.app().matchService().useTimeout(playerIndex);
                          deps.app().timerController().startCoachingTimeout();
                        }));
    boolean enabled =
        match.activePlayer() == playerIndex && !match.completed() && !match.lagPending();
    boolean canTimeout = enabled && rem > 0;
    safeBtn.setEnabled(enabled);
    toBtn.setEnabled(canTimeout);
    safeBtn.setAlpha(enabled ? 1.0f : DISABLED_ALPHA);
    toBtn.setAlpha(canTimeout ? 1.0f : DISABLED_ALPHA);
    safeBtn.setContentDescription("Record safety for " + slot.name());
    toBtn.setContentDescription(
        "Use coaching timeout for " + slot.name() + ", " + rem + " remaining");
    btns.addView(safeBtn, UiSupport.weightedParams(context, UiSupport.GAP_XS));
    btns.addView(toBtn, UiSupport.weightedParams(context, 0));
    card.addView(btns);
  }

  private static LinearLayout buildStatusRow(Context context, String slLabel, boolean activeTurn) {
    LinearLayout statusRow = UiSupport.makeRow(context);
    statusRow.addView(UiSupport.makeMutedText(context, slLabel));
    if (activeTurn) {
      statusRow.addView(UiSupport.horizontalSpacer(context, UiSupport.GAP_SM));
      statusRow.addView(makeShootingBadge(context));
    }
    return statusRow;
  }

  static TextView makeShootingBadge(Context context) {
    TextView badge = new TextView(context);
    badge.setText(R.string.badge_shooting);
    badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, SHOOT_PILL_SP);
    badge.setTypeface(Typeface.DEFAULT_BOLD);
    badge.setTextColor(UiSupport.color(context, android.R.color.white));
    android.graphics.drawable.GradientDrawable bg =
        new android.graphics.drawable.GradientDrawable();
    bg.setColor(UiSupport.color(context, R.color.accent));
    bg.setCornerRadius(UiSupport.dp(context, SHOOT_PILL_RADIUS_DP));
    badge.setBackground(bg);
    int hPad = UiSupport.dp(context, SHOOT_PILL_H_DP);
    int vPad = UiSupport.dp(context, SHOOT_PILL_V_DP);
    badge.setPadding(hPad, vPad, hPad, vPad);
    return badge;
  }

  static LinearLayout buildCompletionCard(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      ScorekeeperEightBallControls.MutationRunner mutate,
      Runnable onArchive) {
    LinearLayout card = UiSupport.makeCard(context);
    UiSupport.applyTintedCard(context, card, R.color.success_bg);
    int winSide = match.winnerPlayer();
    String winnerName = winSide == 1 ? match.playerOneName() : match.playerTwoName();

    LinearLayout header = UiSupport.makeRow(context);
    ImageView icon = new ImageView(context);
    icon.setImageResource(
        match.discipline() == Discipline.APA_EIGHT_BALL
            ? R.drawable.ic_ball_8
            : R.drawable.ic_ball_9);
    icon.setContentDescription("Match Race Complete");
    int badgePx = UiSupport.dp(context, BADGE_DP);
    header.addView(icon, new LinearLayout.LayoutParams(badgePx, badgePx));
    TextView title =
        UiSupport.makeSectionTitle(context, "  Race Complete: " + winnerName + " Wins!");
    title.setTextColor(UiSupport.color(context, R.color.success_fg));
    header.addView(title);
    card.addView(header);
    card.addView(UiSupport.makeBodyText(context, buildCompletionDetail(match, winnerName)));
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));

    LinearLayout row = UiSupport.makeRow(context);
    int nextSl = ApaNineBallEngine.nextEligibleStepUpSkillLevel(match, winSide);
    if (nextSl > 0) {
      row.addView(
          UiSupport.makePrimaryButton(
              context,
              "Step Up SL -> " + nextSl + " & Continue",
              v -> mutate.run(() -> app.matchService().promoteNineBallWinnerAndContinue(winSide))),
          UiSupport.weightedParams(context, UiSupport.GAP_MD));
    }
    row.addView(
        UiSupport.makeSecondaryButton(context, "Archive Match", v -> onArchive.run()),
        UiSupport.weightedParams(context, 0));
    card.addView(row);
    return card;
  }

  private static String buildCompletionDetail(MatchRecord match, String winnerName) {
    if (match.discipline() == Discipline.PLAY_THE_GHOST) {
      GhostMatchState ghost = GhostMatchEngine.summarize(match);
      return String.format(
          Locale.US,
          "Final Score: %d-%d | Run-Out: %.1f%% | B&R: %d | Snaps: %d | Break Scratches: %d."
              + " Archive or Undo.",
          match.playerOneScore(),
          match.playerTwoScore(),
          ghost.runOutPercent(),
          ghost.breakAndRuns(),
          ghost.snapWins(),
          ghost.breakScratches());
    }
    if (match.discipline() == Discipline.APA_NINE_BALL) {
      return "20-0 Match Points: "
          + match.playerOneMatchPoints()
          + "-"
          + match.playerTwoMatchPoints()
          + ". Step up "
          + winnerName
          + "'s Skill Level to continue or archive this match.";
    }
    String innLabel = match.inningCount() == 1 ? "1 inning" : match.inningCount() + " innings";
    return "Final Rack Score: "
        + match.playerOneScore()
        + "-"
        + match.playerTwoScore()
        + " ("
        + innLabel
        + "). Scoring is locked until you Archive or Undo.";
  }

  static void showSaveArchiveDialog(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord match,
      boolean endedEarly,
      Runnable onSaved) {
    android.widget.ScrollView scroll = new android.widget.ScrollView(context);
    LinearLayout form = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_DIALOG);
    form.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(form);
    java.time.LocalDate[] pickedDate = {match.sessionDate()};
    form.addView(UiSupport.makeDateButton(context, pickedDate[0], p -> pickedDate[0] = p));
    android.widget.EditText notesInput =
        UiSupport.makeInput(context, "Session notes", match.notes());
    UiSupport.addLabeledField(form, context, "Session Notes", notesInput);
    String title = endedEarly ? "Save Early Match to History" : "Archive Completed Match";
    DialogLifecycleHelper.showValidated(
        context,
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setView(scroll)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create(),
        () -> {
          try {
            long ms =
                Math.max(
                    match.elapsedMillis(), app.timerController().snapshot().matchElapsedMillis());
            app.matchService().updateElapsedMillis(ms);
            app.matchService()
                .archiveActiveMatch(endedEarly, pickedDate[0], notesInput.getText().toString());
            app.timerController().resetMatchTimer();
            app.timerController().onNewRack();
            UiSupport.showToast(context, "Saved match to local history");
            onSaved.run();
            return true;
          } catch (Exception ex) {
            UiSupport.showError(context, "Save Match Error", ex);
            return false;
          }
        });
  }
}
