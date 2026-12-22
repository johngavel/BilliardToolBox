/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.service.TimerController;
import com.gavel.billiardtoolbox.core.model.ShotClockAlertLevel;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.service.ShotClockStateMachine;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Shot Clock & Elapsed Match Timer tab supporting presets, 60s APA timeouts, and extensions. */
public final class ShotClockTabView implements TimerController.Listener {

  private final Context context;
  private final BilliardToolBoxApp app;
  private final ScrollView root;
  private final LinearLayout clockCard;
  private final TextView modeLabel;
  private final TextView countdownView;
  private final TextView statusLine;
  private final TextView elapsedView;
  private final TextView extView;

  public ShotClockTabView(Context context, BilliardToolBoxApp app) {
    this.context = context;
    this.app = app;
    this.root = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    col.setPadding(pad, pad, pad, pad);
    root.addView(col);

    clockCard = UiSupport.makeCard(context);
    clockCard.setGravity(Gravity.CENTER_HORIZONTAL);
    modeLabel = UiSupport.makePill(context, "SHOT CLOCK", true);
    countdownView = UiSupport.makeSectionTitle(context, "00:30");
    countdownView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 64);
    countdownView.setGravity(Gravity.CENTER);
    statusLine = UiSupport.makeBodyText(context, "Paused - Ready");
    statusLine.setGravity(Gravity.CENTER);
    elapsedView = UiSupport.makeMutedText(context, "Match Elapsed: 00:00");
    elapsedView.setGravity(Gravity.CENTER);
    extView = UiSupport.makeMutedText(context, "P1 Ext: 0 | P2 Ext: 0");
    extView.setGravity(Gravity.CENTER);

    clockCard.addView(modeLabel);
    clockCard.addView(UiSupport.verticalSpacer(context, 8));
    clockCard.addView(countdownView);
    clockCard.addView(statusLine);
    clockCard.addView(UiSupport.verticalSpacer(context, 6));
    clockCard.addView(elapsedView);
    clockCard.addView(extView);
    col.addView(clockCard);

    LinearLayout controlCard = UiSupport.makeCard(context);
    controlCard.addView(UiSupport.makeSectionTitle(context, "Clock Controls"));
    LinearLayout mainRow = UiSupport.makeRow(context);
    mainRow.addView(
        UiSupport.makePrimaryButton(
            context, "Start / Pause", v -> app.timerController().toggleStartPause()),
        UiSupport.weightedParams(context, 6));
    mainRow.addView(
        UiSupport.makeSecondaryButton(
            context, "Reset Shot", v -> app.timerController().resetShot()),
        UiSupport.weightedParams(context, 0));
    controlCard.addView(mainRow);
    controlCard.addView(UiSupport.verticalSpacer(context, 8));

    LinearLayout auxRow = UiSupport.makeRow(context);
    auxRow.addView(
        UiSupport.makeSecondaryButton(
            context, "60s Timeout", v -> app.timerController().startCoachingTimeout()),
        UiSupport.weightedParams(context, 4));
    auxRow.addView(
        UiSupport.makeSecondaryButton(
            context,
            "+Extension",
            v -> {
              try {
                app.timerController().grantExtension();
              } catch (Exception ex) {
                UiSupport.showError(context, "Extension Unavailable", ex);
              }
            }),
        UiSupport.weightedParams(context, 4));
    auxRow.addView(
        UiSupport.makeSecondaryButton(
            context, "Next Turn", v -> app.timerController().onTurnAdvanced()),
        UiSupport.weightedParams(context, 0));
    controlCard.addView(auxRow);
    controlCard.addView(UiSupport.verticalSpacer(context, 6));
    controlCard.addView(
        UiSupport.makeSecondaryButton(
            context, "New Rack (Reset Extensions)", v -> app.timerController().onNewRack()));
    col.addView(controlCard);

    LinearLayout presetCard = UiSupport.makeCard(context);
    presetCard.addView(UiSupport.makeSectionTitle(context, "Shot Duration Presets"));
    LinearLayout presetRow = UiSupport.makeRow(context);
    int[] presets = {20, 30, 45, 60};
    for (int i = 0; i < presets.length; i++) {
      final int sec = presets[i];
      presetRow.addView(
          UiSupport.makeSmallButton(
              context, sec + "s", v -> app.timerController().setShotDurationSeconds(sec)),
          UiSupport.weightedParams(context, i < presets.length - 1 ? 4 : 0));
    }
    presetCard.addView(presetRow);
    presetCard.addView(UiSupport.verticalSpacer(context, 6));
    presetCard.addView(
        UiSupport.makeSmallButton(
            context, "Custom Duration (10-180s)", v -> showCustomDurationDialog()));
    col.addView(presetCard);

    renderSnapshot(app.timerController().snapshot());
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
    renderSnapshot(snapshot);
  }

  public void renderSnapshot(ShotClockStateMachine.Snapshot snap) {
    ShotClockConfig cfg = app.timerController().config();
    modeLabel.setText(
        snap.timeoutMode() ? "60s COACHING TIMEOUT" : "SHOT CLOCK - PLAYER " + snap.activePlayer());
    countdownView.setText(UiSupport.formatDurationMillis(snap.remainingMillis() + 999L));

    int bgColor = UiSupport.color(context, R.color.card_bg);
    int fgColor = UiSupport.color(context, R.color.clock_normal_fg);
    if (snap.alertLevel() == ShotClockAlertLevel.WARNING) {
      bgColor = UiSupport.color(context, R.color.clock_warn_bg);
      fgColor = UiSupport.color(context, R.color.clock_warn_fg);
    } else if (snap.alertLevel() == ShotClockAlertLevel.CRITICAL) {
      bgColor = UiSupport.color(context, R.color.clock_crit_bg);
      fgColor = UiSupport.color(context, R.color.clock_crit_fg);
    } else if (snap.alertLevel() == ShotClockAlertLevel.EXPIRED) {
      bgColor = UiSupport.color(context, R.color.clock_expired_bg);
      fgColor = UiSupport.color(context, R.color.clock_expired_fg);
    }
    clockCard.setBackgroundColor(bgColor);
    countdownView.setTextColor(fgColor);
    countdownView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);

    String runState =
        snap.alertLevel() == ShotClockAlertLevel.EXPIRED
            ? "TIME EXPIRED"
            : (snap.running() ? "Running" : "Paused");
    statusLine.setText(
        context.getString(
            R.string.clock_status_format, runState, cfg.soundEnabled() ? "On" : "Off"));
    elapsedView.setText(
        context.getString(
            R.string.clock_elapsed_format,
            UiSupport.formatDurationMillis(snap.matchElapsedMillis())));
    String extLimit = cfg.unlimitedPracticeExtensions() ? "Unlimited" : "1/rack";
    extView.setText(
        context.getString(
            R.string.clock_ext_format,
            extLimit,
            snap.p1ExtensionsUsedThisRack(),
            snap.p2ExtensionsUsedThisRack()));
  }

  private void showCustomDurationDialog() {
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 16);
    col.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    EditText input = UiSupport.makeNumberInput(context, "Seconds (10-180)", "35");
    UiSupport.addLabeledField(col, context, "Shot Clock Seconds (10-180)", input);
    new MaterialAlertDialogBuilder(context)
        .setTitle("Custom Shot Duration")
        .setView(col)
        .setPositiveButton(
            "Apply",
            (d, w) -> {
              try {
                int sec = Integer.parseInt(input.getText().toString().trim());
                app.timerController().setShotDurationSeconds(sec);
              } catch (Exception ex) {
                UiSupport.showError(context, "Invalid Duration", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }
}
