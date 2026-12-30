/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.app.DiagnosticLogManager;
import com.gavel.billiardtoolbox.android.service.TimerController;
import com.gavel.billiardtoolbox.android.ui.MatchHistoryDialog;
import com.gavel.billiardtoolbox.android.ui.SettingsDialog;
import com.gavel.billiardtoolbox.android.ui.UiSupport;
import com.gavel.billiardtoolbox.core.model.AppSettings;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.ShotClockAlertLevel;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.service.ApaEightBallEngine;
import com.gavel.billiardtoolbox.core.service.TpaSessionService;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.io.File;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

/**
 * Regression tests for BUG-121, BUG-127, BUG-128, BUG-129, BUG-131, BUG-135, and BUG-137 in {@code
 * :android-app}.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ReviewRound3UiTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 30);

  @Test
  public void pendingExportTokenPreventsOverlappingExportWipe() {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    long t1 = app.setPendingExportPayload("first");
    long t2 = app.setPendingExportPayload("second");
    assertFalse(app.clearPendingExportPayloadIfTokenMatches(t1));
    assertEquals("second", app.pendingExportPayload());
    assertTrue(app.clearPendingExportPayloadIfTokenMatches(t2));
    assertEquals("", app.pendingExportPayload());
  }

  @Test
  public void scorekeeperUndoCancelsTimeoutAndSyncsActivePlayerOnTimer() throws Exception {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    startApaMatch(app, Discipline.APA_EIGHT_BALL, false);
    FrameLayout sk = selectTab(activity, R.id.nav_scorekeeper);

    findButtonByText(sk, "TO").performClick();
    assertTrue(app.timerController().snapshot().timeoutMode());

    findButtonByText(sk, "Undo").performClick();
    assertFalse(app.timerController().snapshot().timeoutMode());
    assertEquals(0, app.matchService().getActiveMatch().playerOne().timeoutsUsedThisRack());

    findButtonByText(sk, "Next Turn (Jordan)").performClick();
    assertEquals(2, app.matchService().getActiveMatch().activePlayer());
    assertEquals(2, app.timerController().snapshot().activePlayer());

    findButtonByText(sk, "Undo").performClick();
    assertEquals(1, app.matchService().getActiveMatch().activePlayer());
    assertEquals(1, app.timerController().snapshot().activePlayer());
    assertFalse(app.timerController().snapshot().running());
  }

  @Test
  public void dryBreakDisabledWhenBallsCounted_andStandaloneLockedAfterBreakTurn()
      throws Exception {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    startApaMatch(app, Discipline.APA_EIGHT_BALL, true);
    FrameLayout sk = selectTab(activity, R.id.nav_scorekeeper);

    Button dryBtn = findButtonByText(sk, "Dry Break (0 Err)");
    assertTrue(dryBtn.isEnabled());
    findByContentDesc(sk, "Increase Break Balls").performClick();
    assertFalse(dryBtn.isEnabled());
    assertEquals(UiSupport.DISABLED_ALPHA, dryBtn.getAlpha(), 0.01f);

    app.tpaService()
        .startSession(
            new TpaSessionService.TpaSetupRequest(
                false,
                "8-Ball",
                TableSize.SEVEN_FOOT,
                null,
                null,
                "Alex",
                "Jordan",
                1,
                5,
                TODAY,
                ""));
    FrameLayout tpa = selectTab(activity, R.id.nav_tpa);
    assertFalse(findButtonByText(tpa, "Undo Turn").isEnabled());
    assertEquals(UiSupport.DISABLED_ALPHA, findButtonByText(tpa, "Undo Turn").getAlpha(), 0.01f);
    assertFalse(findByContentDesc(tpa, "Decrease Break Balls").isEnabled());
    Button standaloneDry = findButtonByText(tpa, "Dry Break");
    assertTrue(standaloneDry.isEnabled());
    findByContentDesc(tpa, "Increase Run Balls").performClick();
    assertFalse(standaloneDry.isEnabled());

    findButtonByText(tpa, "Miss (M)").performClick();
    assertNull(findButtonByText(tpa, "Dry Break"));
    assertFalse(findByContentDesc(tpa, "Increase Break (Not Break)").isEnabled());
  }

  @Test
  public void matchHistoryAttributesGenericVsEricToPlayerTwo() throws Exception {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    MatchRecord m =
        ApaEightBallEngine.createMatch(
            new MatchSetupRequest(
                Discipline.APA_EIGHT_BALL,
                null,
                TableSize.SEVEN_FOOT,
                ToolboxConstants.GENERIC_PLAYER_ID,
                "p-eric",
                "Generic",
                "Eric",
                2,
                2,
                null,
                null,
                1,
                false,
                false,
                TODAY,
                ""),
            Instant.parse("2026-12-30T12:00:00Z"));
    m = ApaEightBallEngine.recordRackWin(m, 2, false, "", Instant.parse("2026-12-30T12:05:00Z"));
    m = ApaEightBallEngine.recordRackWin(m, 2, false, "", Instant.parse("2026-12-30T12:10:00Z"));
    app.repository().saveMatchHistory(List.of(m));

    MatchHistoryDialog.show(activity, app, (n, p) -> {}, () -> {});
    ShadowLooper.idleMainLooper();
    androidx.appcompat.app.AlertDialog dialog =
        (androidx.appcompat.app.AlertDialog) ShadowDialog.getLatestDialog();
    EditText search = findFirstEditText(dialog.getWindow().getDecorView());
    search.setText("er");
    ShadowLooper.idleMainLooper();
    assertNotNull(findTextViewContaining(dialog.getWindow().getDecorView(), "Win 100%"));
  }

  @Test
  public void timerControllerResumeDoesNotSkipUnfiredFiveSecondTick() {
    long[] nowMs = {1_000_000L};
    Clock mutableClock =
        new Clock() {
          @Override
          public ZoneOffset getZone() {
            return ZoneOffset.UTC;
          }

          @Override
          public Clock withZone(java.time.ZoneId zone) {
            return this;
          }

          @Override
          public Instant instant() {
            return Instant.ofEpochMilli(nowMs[0]);
          }
        };
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    TimerController tc =
        new TimerController(
            activity,
            mutableClock,
            new ShotClockConfig(20, 60, 25, false, true, 10, 5, false, false),
            new DiagnosticLogManager(new File(activity.getCacheDir(), "r3.log").toPath()));
    List<Integer> critSecs = new ArrayList<>();
    tc.setCueObserverForTest(
        (level, sec) -> {
          if (level == ShotClockAlertLevel.CRITICAL) {
            critSecs.add(sec);
          }
        });
    tc.start();
    nowMs[0] += 15_050L;
    tc.pause();
    tc.start();
    tc.evaluateCueForTest();
    assertTrue(critSecs.contains(5));
    tc.release();
  }

  @Test
  public void shotClockCueAlertsReflectsHapticAndSettingsShowsCountdownLabel() throws Exception {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    AppSettings cur = app.settings();
    app.updateSettings(
        new AppSettings(
            cur.themePreference(),
            cur.defaultStartupTab(),
            cur.lastActiveTabIndex(),
            cur.defaultTableSize(),
            cur.keepScreenOn(),
            new ShotClockConfig(20, 60, 25, false, true, 10, 5, false, true),
            cur.updatedAt()));
    FrameLayout clock = selectTab(activity, R.id.nav_shot_clock);
    assertNotNull(findTextViewContaining(clock, "Cue Alerts: Vibrate"));

    SettingsDialog.show(activity, app, (n, p) -> {}, () -> {}, () -> {});
    ShadowLooper.idleMainLooper();
    androidx.appcompat.app.AlertDialog dialog =
        (androidx.appcompat.app.AlertDialog) ShadowDialog.getLatestDialog();
    assertNotNull(
        findTextViewContaining(
            dialog.getWindow().getDecorView(), "Countdown / warning / expire sound cues"));
  }

  @Test
  public void nineBallTpaWinPromptRejectsBlankOrOverflowBreakBalls() throws Exception {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    startApaMatch(app, Discipline.APA_NINE_BALL, true);
    FrameLayout sk = selectTab(activity, R.id.nav_scorekeeper);

    ((View) findByContentDesc(sk, "Ball 9 Open").getParent()).performClick();
    ShadowLooper.idleMainLooper();
    androidx.appcompat.app.AlertDialog dialog =
        (androidx.appcompat.app.AlertDialog) ShadowDialog.getLatestDialog();
    EditText input = findFirstEditText(dialog.getWindow().getDecorView());
    input.setText("");
    dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();
    assertTrue(dialog.isShowing());

    input.setText("99999999999");
    dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();
    assertTrue(dialog.isShowing());
  }

  private static FrameLayout selectTab(MainActivity activity, int menuId) {
    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(menuId);
    ShadowLooper.idleMainLooper();
    return activity.findViewById(R.id.tab_container);
  }

  private static void startApaMatch(BilliardToolBoxApp app, Discipline disc, boolean tpa)
      throws Exception {
    app.matchService()
        .startApaMatch(
            new MatchSetupRequest(
                disc,
                null,
                TableSize.SEVEN_FOOT,
                null,
                null,
                "Alex",
                "Jordan",
                3,
                4,
                null,
                null,
                1,
                tpa,
                false,
                TODAY,
                ""));
  }

  private static Button findButtonByText(View root, String text) {
    if (root instanceof Button b && text.contentEquals(b.getText())) {
      return b;
    }
    if (root instanceof ViewGroup vg) {
      for (int i = 0; i < vg.getChildCount(); i++) {
        Button found = findButtonByText(vg.getChildAt(i), text);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static View findByContentDesc(View root, String desc) {
    if (root.getContentDescription() != null && desc.contentEquals(root.getContentDescription())) {
      return root;
    }
    if (root instanceof ViewGroup vg) {
      for (int i = 0; i < vg.getChildCount(); i++) {
        View found = findByContentDesc(vg.getChildAt(i), desc);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static TextView findTextViewContaining(View root, String sub) {
    if (root instanceof TextView tv
        && tv.getText() != null
        && tv.getText().toString().contains(sub)) {
      return tv;
    }
    if (root instanceof ViewGroup vg) {
      for (int i = 0; i < vg.getChildCount(); i++) {
        TextView found = findTextViewContaining(vg.getChildAt(i), sub);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static EditText findFirstEditText(View root) {
    if (root instanceof EditText et) {
      return et;
    }
    if (root instanceof ViewGroup vg) {
      for (int i = 0; i < vg.getChildCount(); i++) {
        EditText found = findFirstEditText(vg.getChildAt(i));
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }
}
