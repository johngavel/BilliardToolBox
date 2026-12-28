/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox;

import static org.junit.Assert.assertNotNull;

import android.app.Dialog;
import android.content.Context;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import androidx.core.content.ContextCompat;
import com.gavel.billiardtoolbox.android.MainActivity;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.ui.MatchSetupDialog;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.service.GhostMatchEngine;
import com.gavel.billiardtoolbox.core.service.TpaSessionService;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.io.IOException;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

/**
 * Headless XML-to-PNG layout mockup generator using Robolectric Native Graphics (Skia).
 *
 * <p>Renders the main XML layout shell, populated {@link MainActivity} tabs, and Practice Match
 * Scorekeeper startup/active screens at 1080x2400 (xxhdpi phone) into {@code
 * android-app/build/mockups/} for quick visual preview in VS Code without KVM or an Android
 * emulator.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w360dp-h800dp-xxhdpi")
public class UiMockupTest {

  private static final LocalDate PREVIEW_DATE = LocalDate.of(2026, 12, 27);

  @Test
  public void renderMainXmlLayoutMockup() throws IOException {
    Context themedContext =
        new ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.Theme_BilliardToolBox);
    View root = LayoutInflater.from(themedContext).inflate(R.layout.activity_main, null, false);
    int bg = ContextCompat.getColor(themedContext, R.color.canvas_bg);
    MockupRenderer.renderViewToPng(root, bg, "activity_main.png");
  }

  @Test
  public void renderAllMainActivityTabsMockups() throws IOException {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      View content = activity.findViewById(android.R.id.content);
      BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
      int bg = ContextCompat.getColor(activity, R.color.canvas_bg);

      MockupRenderer.captureTab(nav, R.id.nav_scorekeeper, content, bg, "tab_scorekeeper.png");
      MockupRenderer.captureTab(nav, R.id.nav_shot_clock, content, bg, "tab_shot_clock.png");
      MockupRenderer.captureTab(nav, R.id.nav_tpa, content, bg, "tab_tpa.png");
      MockupRenderer.captureTab(nav, R.id.nav_drills, content, bg, "tab_drills.png");
      MockupRenderer.captureTab(nav, R.id.nav_rules, content, bg, "tab_rules.png");
    } finally {
      controller.pause().stop().destroy();
    }
  }

  @Test
  public void renderScorekeeperStartupDialogsMockups() throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
      app.playerService().createProfile("Alex", 4, 5, true);

      captureSetupDialog(activity, app, false, "scorekeeper_setup_apa.png");
      captureSetupDialog(activity, app, true, "scorekeeper_setup_ghost.png");
    } finally {
      controller.pause().stop().destroy();
    }
  }

  @Test
  public void renderScorekeeperStartupStatesMockups() throws Exception {
    captureApaStartupState(
        Discipline.APA_EIGHT_BALL, TableSize.SEVEN_FOOT, 0, "scorekeeper_lag_prompt.png", null);
    captureApaStartupState(
        Discipline.APA_EIGHT_BALL,
        TableSize.EIGHT_FOOT,
        1,
        "scorekeeper_start_8ball.png",
        "scorekeeper_start_8ball_bottom.png");
    captureGhostStartupState();
  }

  @Test
  public void renderActiveEightBallTpaScorekeeperMockup() throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      seedActiveEightBallTpaMatch(BilliardToolBoxApp.from(activity));
      BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
      View content = activity.findViewById(android.R.id.content);
      int bg = ContextCompat.getColor(activity, R.color.canvas_bg);

      MockupRenderer.captureTab(
          nav, R.id.nav_scorekeeper, content, bg, "tab_scorekeeper_active_8ball_tpa.png");
      MockupRenderer.captureScrolledTab(
          content, bg, 0.5f, "tab_scorekeeper_active_8ball_tpa_mid.png");
      MockupRenderer.captureScrolledTab(
          content, bg, 1.0f, "tab_scorekeeper_active_8ball_tpa_bottom.png");
    } finally {
      controller.pause().stop().destroy();
    }
  }

  @Test
  public void renderActiveNineBallScorekeeperMockup() throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      seedActiveNineBallMatch(BilliardToolBoxApp.from(activity));
      BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
      View content = activity.findViewById(android.R.id.content);
      int bg = ContextCompat.getColor(activity, R.color.canvas_bg);

      MockupRenderer.captureTab(
          nav, R.id.nav_scorekeeper, content, bg, "tab_scorekeeper_active_9ball.png");
      MockupRenderer.captureScrolledTab(content, bg, 0.5f, "tab_scorekeeper_active_9ball_mid.png");
      MockupRenderer.captureScrolledTab(
          content, bg, 1.0f, "tab_scorekeeper_active_9ball_bottom.png");

      BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
      app.tpaService()
          .startSession(
              new TpaSessionService.TpaSetupRequest(
                  false,
                  "9-Ball",
                  TableSize.NINE_FOOT,
                  null,
                  null,
                  "Alex",
                  "Jordan",
                  1,
                  PREVIEW_DATE,
                  ""));
      MockupRenderer.captureTab(nav, R.id.nav_tpa, content, bg, "tab_tpa_active.png");
    } finally {
      controller.pause().stop().destroy();
    }
  }

  @Test
  public void renderBasicNoTpaNoClockScorekeeperMockups() throws Exception {
    captureBasicMatchMockup(
        Discipline.APA_EIGHT_BALL,
        "tab_scorekeeper_8ball_basic.png",
        "tab_scorekeeper_8ball_basic_bottom.png");
    captureBasicMatchMockup(
        Discipline.APA_NINE_BALL,
        "tab_scorekeeper_9ball_basic.png",
        "tab_scorekeeper_9ball_basic_bottom.png");
  }

  private static void captureBasicMatchMockup(
      Discipline discipline, String topFile, String bottomFile) throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      seedBasicMatch(BilliardToolBoxApp.from(activity), discipline);
      captureScorekeeperScreen(activity, topFile);
      View content = activity.findViewById(android.R.id.content);
      int bg = ContextCompat.getColor(activity, R.color.canvas_bg);
      MockupRenderer.captureScrolledTab(content, bg, 1.0f, bottomFile);
    } finally {
      controller.pause().stop().destroy();
    }
  }

  private static void seedBasicMatch(BilliardToolBoxApp app, Discipline discipline)
      throws Exception {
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
                4,
                5,
                null,
                null,
                1,
                false,
                false,
                PREVIEW_DATE,
                "Standard Practice"));
    if (discipline == Discipline.APA_EIGHT_BALL) {
      app.matchService().recordDefense(2);
      app.matchService().advanceTurn();
      app.matchService().advanceTurn();
      app.matchService().recordRackOutcome(1, false, "");
    } else {
      app.matchService().setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
      app.matchService().setNineBallStatus(2, BallStatus.PLAYER_ONE, "");
      app.matchService().setNineBallStatus(3, BallStatus.DEAD, "");
    }
  }

  private static void captureApaStartupState(
      Discipline discipline,
      TableSize tableSize,
      int lagWinner,
      String fileName,
      String bottomFileName)
      throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
      app.matchService()
          .startApaMatch(
              new MatchSetupRequest(
                  discipline,
                  null,
                  tableSize,
                  null,
                  null,
                  "Alex",
                  "Jordan",
                  4,
                  5,
                  null,
                  null,
                  lagWinner,
                  false,
                  PREVIEW_DATE,
                  ""));
      captureScorekeeperScreen(activity, fileName);
      if (bottomFileName != null) {
        View content = activity.findViewById(android.R.id.content);
        int bg = ContextCompat.getColor(activity, R.color.canvas_bg);
        MockupRenderer.captureScrolledTab(content, bg, 1.0f, bottomFileName);
      }
    } finally {
      controller.pause().stop().destroy();
    }
  }

  private static void captureGhostStartupState() throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
      app.matchService()
          .startGhostMatch(
              new GhostMatchEngine.GhostSetupRequest(
                  9, 5, TableSize.NINE_FOOT, null, "Alex", PREVIEW_DATE, ""));
      captureScorekeeperScreen(activity, "scorekeeper_start_ghost.png");
    } finally {
      controller.pause().stop().destroy();
    }
  }

  private static void captureScorekeeperScreen(MainActivity activity, String fileName)
      throws IOException {
    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    View content = activity.findViewById(android.R.id.content);
    int bg = ContextCompat.getColor(activity, R.color.canvas_bg);
    MockupRenderer.captureTab(nav, R.id.nav_scorekeeper, content, bg, fileName);
  }

  private static void captureSetupDialog(
      MainActivity activity, BilliardToolBoxApp app, boolean startWithGhost, String fileName)
      throws IOException {
    View backdrop = activity.findViewById(android.R.id.content);
    int bg = ContextCompat.getColor(activity, R.color.canvas_bg);
    MatchSetupDialog.show(activity, app, startWithGhost, () -> {});
    ShadowLooper.idleMainLooper();
    Dialog dialog = ShadowDialog.getLatestDialog();
    assertNotNull("Expected MatchSetupDialog to be shown", dialog);
    try {
      View dialogDecor = dialog.getWindow().getDecorView();
      MockupRenderer.assertValidPng(
          MockupRenderer.renderDialogOverlayToPng(backdrop, dialogDecor, bg, fileName));
    } finally {
      dialog.dismiss();
      ShadowLooper.idleMainLooper();
    }
  }

  private static void seedActiveEightBallTpaMatch(BilliardToolBoxApp app) throws Exception {
    app.matchService()
        .startApaMatch(
            new MatchSetupRequest(
                Discipline.APA_EIGHT_BALL,
                null,
                TableSize.SEVEN_FOOT,
                null,
                null,
                "Alex",
                "Jordan",
                4,
                5,
                null,
                null,
                1,
                true,
                PREVIEW_DATE,
                "8-Ball TPA Preview"));
    app.matchService()
        .recordCombinedTpaTurn(
            TpaTurnRequest.basic(1, 1, 3, false, TpaEndCategory.MISS), false, "");
    app.matchService()
        .recordCombinedTpaTurn(
            TpaTurnRequest.basic(2, 0, 2, false, TpaEndCategory.SAFETY), false, "");
    app.matchService()
        .recordCombinedTpaTurn(
            TpaTurnRequest.basic(1, 0, 4, true, TpaEndCategory.WON_RACK), false, "");
  }

  private static void seedActiveNineBallMatch(BilliardToolBoxApp app) throws Exception {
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
                4,
                5,
                null,
                null,
                1,
                true,
                true,
                PREVIEW_DATE,
                "Preview Mockup"));
    app.matchService().setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
    app.matchService().setNineBallStatus(2, BallStatus.PLAYER_ONE, "");
    app.matchService().setNineBallStatus(3, BallStatus.DEAD, "");
  }
}
