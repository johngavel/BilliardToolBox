/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox;

import static org.junit.Assert.assertNotNull;

import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import androidx.core.content.ContextCompat;
import com.gavel.billiardtoolbox.android.MainActivity;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.ui.AnalyticsDashboardDialog;
import com.gavel.billiardtoolbox.android.ui.GeometryLabDialog;
import com.gavel.billiardtoolbox.android.ui.RulesTabView;
import com.gavel.billiardtoolbox.android.ui.SettingsDialog;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.ShotClockPersistedState;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

/**
 * Extended headless 1080x2400 PNG mockup suite covering Dark Mode, post-break turns, completion
 * banners, expanded TPA modifiers, key dialogs, and Shot Clock warning/critical/timeout states.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w360dp-h800dp-xxhdpi")
public class UiExtendedMockupTest {

  private static final LocalDate PREVIEW_DATE = LocalDate.of(2026, 12, 28);
  private static final int SL_FOUR = 4;
  private static final int SL_FIVE = 5;
  private static final int NINE_BALL_SL1 = 1;
  private static final int SHOT_WARN_MS = 8_000;
  private static final int SHOT_CRIT_MS = 4_000;
  private static final long MATCH_ELAPSED_MS = 425_000L;

  @Test
  @Config(qualifiers = "w360dp-h800dp-night-xxhdpi")
  public void renderDarkModeMockups() throws Exception {
    captureDarkScorekeeper(Discipline.APA_EIGHT_BALL, "dark_scorekeeper_8ball.png");
    captureDarkScorekeeper(Discipline.APA_NINE_BALL, "dark_scorekeeper_9ball.png");
    captureShotClockAlert(SHOT_WARN_MS, false, "dark_shot_clock_warning.png");
  }

  @Test
  public void renderPostBreakTurnMockups() throws Exception {
    capturePostBreakTurn(Discipline.APA_EIGHT_BALL, "scorekeeper_8ball_turn2.png");
    capturePostBreakTurn(Discipline.APA_NINE_BALL, "scorekeeper_9ball_turn2.png");
  }

  @Test
  public void renderNineBallCompletedStepUpMockup() throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
      app.matchService()
          .startApaMatch(
              new MatchSetupRequest(
                  Discipline.APA_NINE_BALL,
                  null,
                  TableSize.SEVEN_FOOT,
                  null,
                  null,
                  "Alex",
                  "Jordan",
                  NINE_BALL_SL1,
                  SL_FOUR,
                  null,
                  null,
                  1,
                  false,
                  false,
                  PREVIEW_DATE,
                  "Step-Up Preview"));
      scoreFourteenPointsForP1(app);
      captureScorekeeper(activity, "scorekeeper_9ball_completed_stepup.png");
    } finally {
      controller.pause().stop().destroy();
    }
  }

  @Test
  public void renderExpandedTpaModifiersMockup() throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
      startStandardMatch(app, Discipline.APA_EIGHT_BALL, true);
      BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
      nav.setSelectedItemId(R.id.nav_scorekeeper);
      ShadowLooper.idleMainLooper();

      View content = activity.findViewById(android.R.id.content);
      findButtonContaining(content, "Shot Modifiers").performClick();
      findButtonByText(content, "Easy Miss").performClick();
      findButtonByText(content, "Kicked 1st Ball").performClick();
      ShadowLooper.idleMainLooper();

      int bg = ContextCompat.getColor(activity, R.color.canvas_bg);
      MockupRenderer.captureScrolledTab(
          content, bg, 0.72f, "scorekeeper_8ball_tpa_modifiers_open.png");
    } finally {
      controller.pause().stop().destroy();
    }
  }

  @Test
  public void renderSecondaryDialogsMockups() throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
      seedArchivedMatchForAnalytics(app);

      captureDialog(activity, () -> GeometryLabDialog.show(activity), "dialog_geometry_lab.png");
      captureDialog(
          activity, () -> RulesTabView.showApaChartDialog(activity), "dialog_apa_race_charts.png");
      captureDialog(
          activity,
          () -> AnalyticsDashboardDialog.show(activity, app, (n, c) -> {}),
          "dialog_analytics_dashboard.png");
      captureDialog(
          activity,
          () -> SettingsDialog.show(activity, app, (n, c) -> {}, () -> {}, () -> {}),
          "dialog_settings.png");
    } finally {
      controller.pause().stop().destroy();
    }
  }

  @Test
  public void renderShotClockAlertAndTimeoutMockups() throws Exception {
    captureShotClockAlert(
        ToolboxConstants.DEFAULT_TIMEOUT_SECONDS * ToolboxConstants.MILLIS_PER_SECOND,
        true,
        "shot_clock_timeout_60s.png");
    captureShotClockAlert(SHOT_WARN_MS, false, "shot_clock_warning.png");
    captureShotClockAlert(SHOT_CRIT_MS, false, "shot_clock_critical.png");
  }

  private static void captureDarkScorekeeper(Discipline discipline, String fileName)
      throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
      startStandardMatch(app, discipline, false);
      if (discipline == Discipline.APA_NINE_BALL) {
        app.matchService().setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
        app.matchService().setNineBallStatus(2, BallStatus.DEAD, "");
      }
      captureScorekeeper(activity, fileName);
    } finally {
      controller.pause().stop().destroy();
    }
  }

  private static void capturePostBreakTurn(Discipline discipline, String fileName)
      throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
      startStandardMatch(app, discipline, false);
      if (discipline == Discipline.APA_NINE_BALL) {
        app.matchService().setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
      }
      app.matchService().advanceTurn();
      captureScorekeeper(activity, fileName);
    } finally {
      controller.pause().stop().destroy();
    }
  }

  private static void captureShotClockAlert(int remainingMs, boolean timeoutMode, String fileName)
      throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
      Instant now = app.clock().instant();
      app.repository()
          .saveTimerState(
              new ShotClockPersistedState(
                  ToolboxConstants.DEFAULT_SHOT_SECONDS,
                  remainingMs,
                  false,
                  timeoutMode,
                  now,
                  1,
                  0,
                  0,
                  MATCH_ELAPSED_MS,
                  true,
                  now));
      app.timerController().reloadFromStorage(app.settings().shotClockConfig());

      BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
      View content = activity.findViewById(android.R.id.content);
      int bg = ContextCompat.getColor(activity, R.color.canvas_bg);
      MockupRenderer.captureTab(nav, R.id.nav_shot_clock, content, bg, fileName);
    } finally {
      controller.pause().stop().destroy();
    }
  }

  private static void captureScorekeeper(MainActivity activity, String fileName)
      throws IOException {
    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    View content = activity.findViewById(android.R.id.content);
    int bg = ContextCompat.getColor(activity, R.color.canvas_bg);
    MockupRenderer.captureTab(nav, R.id.nav_scorekeeper, content, bg, fileName);
  }

  private static void captureDialog(MainActivity activity, Runnable openDialog, String fileName)
      throws IOException {
    View backdrop = activity.findViewById(android.R.id.content);
    int bg = ContextCompat.getColor(activity, R.color.canvas_bg);
    openDialog.run();
    ShadowLooper.idleMainLooper();
    Dialog dialog = ShadowDialog.getLatestDialog();
    assertNotNull("Expected dialog to be shown for " + fileName, dialog);
    try {
      View decor = dialog.getWindow().getDecorView();
      MockupRenderer.assertValidPng(
          MockupRenderer.renderDialogOverlayToPng(backdrop, decor, bg, fileName));
    } finally {
      dialog.dismiss();
      ShadowLooper.idleMainLooper();
    }
  }

  private static void startStandardMatch(
      BilliardToolBoxApp app, Discipline discipline, boolean tpaEnabled) throws Exception {
    app.matchService()
        .startApaMatch(
            new MatchSetupRequest(
                discipline,
                null,
                TableSize.SEVEN_FOOT,
                null,
                null,
                "Alex",
                "Jordan",
                SL_FOUR,
                SL_FIVE,
                null,
                null,
                1,
                tpaEnabled,
                false,
                PREVIEW_DATE,
                "Preview"));
  }

  private static void scoreFourteenPointsForP1(BilliardToolBoxApp app) throws Exception {
    for (int ball = 1; ball <= ToolboxConstants.NINE_BALL_NUMBER; ball++) {
      app.matchService().setNineBallStatus(ball, BallStatus.PLAYER_ONE, "");
    }
    for (int ball = 1; ball <= SL_FOUR; ball++) {
      app.matchService().setNineBallStatus(ball, BallStatus.PLAYER_ONE, "");
    }
  }

  private static void seedArchivedMatchForAnalytics(BilliardToolBoxApp app) throws Exception {
    startStandardMatch(app, Discipline.APA_EIGHT_BALL, true);
    app.matchService()
        .recordCombinedTpaTurn(
            TpaTurnRequest.basic(1, 1, SL_FOUR, true, TpaEndCategory.WON_RACK), true, "B&R");
    app.matchService().archiveActiveMatch(true, PREVIEW_DATE, "Practice preview");
  }

  private static Button findButtonByText(View root, String text) {
    Button found = findButtonMatching(root, text, true);
    assertNotNull("Missing button: " + text, found);
    return found;
  }

  private static Button findButtonContaining(View root, String fragment) {
    Button found = findButtonMatching(root, fragment, false);
    assertNotNull("Missing button containing: " + fragment, found);
    return found;
  }

  private static Button findButtonMatching(View view, String query, boolean exact) {
    if (view instanceof Button btn) {
      String label = btn.getText().toString();
      if (exact ? query.equals(label) : label.contains(query)) {
        return btn;
      }
    }
    if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        Button found = findButtonMatching(group.getChildAt(i), query, exact);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }
}
