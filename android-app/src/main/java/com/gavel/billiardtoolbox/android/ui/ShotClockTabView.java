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

/**
 * Shot Clock &amp; Elapsed Match Timer tab supporting presets, 60s APA timeouts, and extensions.
 */
public final class ShotClockTabView implements TimerController.Listener {

  private static final int[] SHOT_PRESETS = {20, 30, 45, 60};
  private static final long ROUND_UP_MS = 999L;
  private static final float DISABLED_ALPHA = 0.45f;

  private final Context context;
  private final BilliardToolBoxApp app;
  private final ScrollView root;
  private final LinearLayout clockCard;
  private final TextView modeLabel;
  private final TextView countdownView;
  private final TextView statusLine;
  private final TextView elapsedView;
  private final TextView extView;
  private View extensionBtn;

  public ShotClockTabView(Context context, BilliardToolBoxApp app) {
    this.context = context;
    this.app = app;
    this.root = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, pad, pad, pad);
    root.addView(col);

    clockCard = UiSupport.makeCard(context);
    clockCard.setGravity(Gravity.CENTER_HORIZONTAL);
    modeLabel = UiSupport.makePill(context, "SHOT CLOCK", true);
    countdownView = UiSupport.makeSectionTitle(context, "00:20");
    countdownView.setTextSize(TypedValue.COMPLEX_UNIT_SP, UiSupport.SP_CLOCK);
    countdownView.setGravity(Gravity.CENTER);
    statusLine = UiSupport.makeBodyText(context, "Paused - Ready");
    statusLine.setGravity(Gravity.CENTER);
    elapsedView = UiSupport.makeMutedText(context, "Match Elapsed: 00:00");
    elapsedView.setGravity(Gravity.CENTER);
    extView = UiSupport.makeMutedText(context, "P1 Ext: 0 | P2 Ext: 0");
    extView.setGravity(Gravity.CENTER);

    buildDisplayCard(col);
    buildControlsCard(col);
    buildPresetsCard(col);
    renderSnapshot(app.timerController().snapshot());
  }

  private void buildDisplayCard(LinearLayout col) {
    clockCard.addView(modeLabel);
    clockCard.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    clockCard.addView(countdownView);
    clockCard.addView(statusLine);
    clockCard.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    clockCard.addView(elapsedView);
    clockCard.addView(extView);
    col.addView(clockCard);
  }

  private void buildControlsCard(LinearLayout col) {
    LinearLayout controlCard = UiSupport.makeCard(context);
    controlCard.addView(UiSupport.makeSectionTitle(context, "Clock Controls"));
    LinearLayout mainRow = UiSupport.makeRow(context);
    mainRow.addView(
        UiSupport.makePrimaryButton(
            context, "Start / Pause", v -> app.timerController().toggleStartPause()),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    mainRow.addView(
        UiSupport.makeSecondaryButton(
            context, "Reset Shot", v -> app.timerController().resetShot()),
        UiSupport.weightedParams(context, 0));
    controlCard.addView(mainRow);
    controlCard.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    controlCard.addView(buildAuxClockRow());
    controlCard.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    controlCard.addView(buildResetRow());
    col.addView(controlCard);
  }

  private LinearLayout buildAuxClockRow() {
    LinearLayout auxRow = UiSupport.makeRow(context);
    auxRow.addView(
        UiSupport.makeSecondaryButton(
            context, "60s Timeout", v -> app.timerController().startCoachingTimeout()),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    extensionBtn =
        UiSupport.makeSecondaryButton(context, "+Extension", v -> handleExtensionClick());
    auxRow.addView(extensionBtn, UiSupport.weightedParams(context, UiSupport.GAP_XS));
    auxRow.addView(
        UiSupport.makeSecondaryButton(
            context, "Next Turn", v -> app.timerController().onTurnAdvanced()),
        UiSupport.weightedParams(context, 0));
    return auxRow;
  }

  private LinearLayout buildResetRow() {
    LinearLayout resetRow = UiSupport.makeRow(context);
    resetRow.addView(
        UiSupport.makeSecondaryButton(
            context, "New Rack (Reset Ext)", v -> app.timerController().onNewRack()),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    resetRow.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Reset Match Timer",
            v -> {
              app.timerController().resetMatchTimer();
              UiSupport.showToast(context, "Reset elapsed match timer");
            }),
        UiSupport.weightedParams(context, 0));
    return resetRow;
  }

  private void buildPresetsCard(LinearLayout col) {
    LinearLayout presetCard = UiSupport.makeCard(context);
    presetCard.addView(UiSupport.makeSectionTitle(context, "Shot Duration Presets"));
    LinearLayout presetRow = UiSupport.makeRow(context);
    for (int i = 0; i < SHOT_PRESETS.length; i++) {
      final int sec = SHOT_PRESETS[i];
      int gap = i < SHOT_PRESETS.length - 1 ? UiSupport.GAP_XS : 0;
      presetRow.addView(
          UiSupport.makeSmallButton(
              context, sec + "s", v -> app.timerController().setShotDurationSeconds(sec)),
          UiSupport.weightedParams(context, gap));
    }
    presetCard.addView(presetRow);
    presetCard.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    presetCard.addView(
        UiSupport.makeSmallButton(
            context, "Custom Duration (10-180s)", v -> showCustomDurationDialog()));
    col.addView(presetCard);
  }

  private void handleExtensionClick() {
    ShotClockStateMachine.Snapshot before = app.timerController().snapshot();
    boolean granted = app.timerController().grantExtension();
    if (!granted) {
      String reason =
          before.timeoutMode()
              ? "Extensions are unavailable during a 60s coaching timeout"
              : "Extension already used this rack (enable Unlimited in Settings)";
      UiSupport.showToast(context, reason);
    }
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
    countdownView.setText(UiSupport.formatDurationMillis(snap.remainingMillis() + ROUND_UP_MS));
    applyAlertColors(snap.alertLevel());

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
    if (extensionBtn != null) {
      updateExtensionButton(snap, cfg);
    }
  }

  private void updateExtensionButton(ShotClockStateMachine.Snapshot snap, ShotClockConfig cfg) {
    int used =
        snap.activePlayer() == 1
            ? snap.p1ExtensionsUsedThisRack()
            : snap.p2ExtensionsUsedThisRack();
    boolean canExtend = !snap.timeoutMode() && (cfg.unlimitedPracticeExtensions() || used == 0);
    extensionBtn.setEnabled(canExtend);
    extensionBtn.setAlpha(canExtend ? 1.0f : DISABLED_ALPHA);
  }

  private void applyAlertColors(ShotClockAlertLevel level) {
    int bgRes = R.color.card_bg;
    int fgRes = R.color.clock_normal_fg;
    if (level == ShotClockAlertLevel.WARNING) {
      bgRes = R.color.clock_warn_bg;
      fgRes = R.color.clock_warn_fg;
    } else if (level == ShotClockAlertLevel.CRITICAL) {
      bgRes = R.color.clock_crit_bg;
      fgRes = R.color.clock_crit_fg;
    } else if (level == ShotClockAlertLevel.EXPIRED) {
      bgRes = R.color.clock_expired_bg;
      fgRes = R.color.clock_expired_fg;
    }
    UiSupport.applyTintedCard(context, clockCard, bgRes);
    int fgColor = UiSupport.color(context, fgRes);
    countdownView.setTextColor(fgColor);
    countdownView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
    boolean isAlert = level != ShotClockAlertLevel.NORMAL;
    statusLine.setTextColor(isAlert ? fgColor : UiSupport.color(context, R.color.text_primary));
    int metaColor = isAlert ? fgColor : UiSupport.color(context, R.color.text_muted);
    elapsedView.setTextColor(metaColor);
    extView.setTextColor(metaColor);
  }

  private void showCustomDurationDialog() {
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_DIALOG);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(col);
    EditText input = UiSupport.makeNumberInput(context, "Seconds (10-180)", "35");
    UiSupport.addLabeledField(col, context, "Shot Clock Seconds (10-180)", input);
    DialogLifecycleHelper.showValidated(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Custom Shot Duration")
            .setView(scroll)
            .setPositiveButton("Apply", null)
            .setNegativeButton("Cancel", null)
            .create(),
        () -> {
          try {
            int sec = Integer.parseInt(input.getText().toString().trim());
            app.timerController().setShotDurationSeconds(sec);
            return true;
          } catch (Exception ex) {
            UiSupport.showError(context, "Invalid Duration", ex);
            return false;
          }
        });
  }
}
