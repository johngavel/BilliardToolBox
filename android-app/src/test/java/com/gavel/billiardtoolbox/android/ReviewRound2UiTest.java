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

import android.graphics.Bitmap;
import android.graphics.Canvas;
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
import com.gavel.billiardtoolbox.android.ui.AboutAndLogsDialog;
import com.gavel.billiardtoolbox.android.ui.BilliardBallDrawable;
import com.gavel.billiardtoolbox.android.ui.DialogLifecycleHelper;
import com.gavel.billiardtoolbox.android.ui.MatchSetupDialog;
import com.gavel.billiardtoolbox.android.ui.UiSupport;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.File;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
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

/** Regression tests for BUG-097, BUG-100, BUG-101, BUG-102, BUG-105, BUG-108, and BUG-112. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ReviewRound2UiTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);

  @Test
  public void formatTpaRoundsNearOneCleanly_andDialogLifecycleSkipsFinishingActivity() {
    assertEquals("1.000", UiSupport.formatTpa(1999.0 / 2000.0));
    assertEquals(".999", UiSupport.formatTpa(0.9994));

    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    activity.finish();
    androidx.appcompat.app.AlertDialog dialog =
        DialogLifecycleHelper.showTracked(
            activity,
            new MaterialAlertDialogBuilder(activity).setTitle("Should Not Show").create());
    assertFalse(dialog.isShowing());
  }

  @Test
  public void combinedEightBallTpaDisablesBreakBallsAfterOpeningBreak_andToDisabledAtZero()
      throws Exception {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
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
                false,
                TODAY,
                ""));
    FrameLayout container = selectTab(activity, R.id.nav_scorekeeper);
    View incBreak = findByContentDesc(container, "Increase Break Balls");
    assertNotNull(incBreak);
    assertTrue(incBreak.isEnabled());

    Button toBtn = findButtonByText(container, "TO");
    assertNotNull(toBtn);
    assertTrue(toBtn.isEnabled());
    toBtn.performClick();
    Button toAfter = findButtonByText(container, "TO");
    assertNotNull(toAfter);
    assertFalse(toAfter.isEnabled());

    findButtonByText(container, "Miss (M)").performClick();
    View incBreakTurn2 = findByContentDesc(container, "Increase Break (Not Break)");
    assertNotNull(incBreakTurn2);
    assertFalse(incBreakTurn2.isEnabled());
  }

  @Test
  public void matchSetupGhostPreservesPrimaryProfile_andRejectsBlankSkillLevel() throws Exception {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    app.playerService().createProfile("Alex", 4, 5, true);

    MatchSetupDialog.show(activity, app, true, () -> {});
    ShadowLooper.idleMainLooper();
    View ghostDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    EditText p1Name = findEditTextWithText(ghostDecor, "Alex");
    assertNotNull(p1Name);
    ShadowDialog.getLatestDialog().dismiss();

    MatchSetupDialog.show(activity, app, false, () -> {});
    ShadowLooper.idleMainLooper();
    androidx.appcompat.app.AlertDialog apaDialog =
        (androidx.appcompat.app.AlertDialog) ShadowDialog.getLatestDialog();
    View apaDecor = apaDialog.getWindow().getDecorView();
    EditText sl1 = findEditTextWithText(apaDecor, "4");
    assertNotNull(sl1);
    sl1.setText("");
    apaDialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();
    assertTrue(apaDialog.isShowing());
  }

  @Test
  public void aboutDialogOpensBundledThirdPartyNotices_andShotClockOmitsMatchElapsed()
      throws Exception {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);

    AboutAndLogsDialog.show(activity, app);
    ShadowLooper.idleMainLooper();
    androidx.appcompat.app.AlertDialog about =
        (androidx.appcompat.app.AlertDialog) ShadowDialog.getLatestDialog();
    Button ossBtn = about.getButton(android.content.DialogInterface.BUTTON_NEUTRAL);
    assertNotNull(ossBtn);
    assertEquals("Open-Source Licenses", ossBtn.getText().toString());
    ossBtn.performClick();
    for (int i = 0; i < 40; i++) {
      ShadowLooper.idleMainLooper();
      View candidate = ShadowDialog.getLatestDialog().getWindow().getDecorView();
      if (findTextContaining(candidate, "Apache License") != null) {
        break;
      }
      Thread.sleep(50);
    }
    View ossDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    assertNotNull(findTextContaining(ossDecor, "Apache License"));
    assertNotNull(findTextContaining(ossDecor, "com.google.code.gson:gson"));
    assertNull(findTextContaining(ossDecor, "robolectric"));
    ShadowDialog.getLatestDialog().dismiss();

    FrameLayout clock = selectTab(activity, R.id.nav_shot_clock);
    assertNull(findTextContaining(clock, "Match Elapsed"));
    assertNull(findButtonByText(clock, "Reset Match Timer"));
    assertNotNull(findButtonByText(clock, "New Rack (Reset Ext)"));
  }

  @Test
  public void timerControllerEmitsPerSecondTicksAtFiveAndUnder_forShotClockAndTimeout() {
    MutableClock clock = new MutableClock(Instant.parse("2026-12-30T12:00:00Z"));
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    TimerController tc =
        new TimerController(
            activity,
            clock,
            ShotClockConfig.defaults(),
            new DiagnosticLogManager(new File(activity.getCacheDir(), "test.log").toPath()));
    List<String> cues = new ArrayList<>();
    tc.setCueObserverForTest((lvl, sec) -> cues.add(lvl.name() + ":" + sec));

    tc.start();
    advanceAndEval(tc, clock, 10);
    advanceAndEval(tc, clock, 10);
    assertEquals(
        List.of(
            "WARNING:10",
            "CRITICAL:5",
            "CRITICAL:4",
            "CRITICAL:3",
            "CRITICAL:2",
            "CRITICAL:1",
            "EXPIRED:0"),
        cues);

    cues.clear();
    tc.startCoachingTimeout();
    advanceAndEval(tc, clock, 60);
    assertEquals(
        List.of(
            "WARNING:10",
            "CRITICAL:5",
            "CRITICAL:4",
            "CRITICAL:3",
            "CRITICAL:2",
            "CRITICAL:1",
            "EXPIRED:0"),
        cues);
    tc.release();
  }

  @Test
  public void nineBallPocketedBallDimmedWithLabel_andInlineUndoWorksIn8And9Ball() throws Exception {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    BilliardBallDrawable p1Ball = new BilliardBallDrawable(activity, 1, BallStatus.PLAYER_ONE);
    Bitmap bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
    p1Ball.setBounds(0, 0, 64, 64);
    p1Ball.draw(new Canvas(bmp));
    assertTrue((bmp.getPixel(32, 14) >>> 24) < 150);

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
                false,
                false,
                TODAY,
                ""));
    FrameLayout sk = selectTab(activity, R.id.nav_scorekeeper);
    Button inlineUndo = findButtonByText(sk, "Undo");
    assertNotNull(inlineUndo);
    assertFalse(inlineUndo.isEnabled());
    ((View) findByContentDesc(sk, "Ball 1 Open").getParent()).performClick();
    assertNotNull(findTextContaining(sk, "Ball 1"));
    Button undoAfter = findButtonByText(sk, "Undo");
    assertNotNull(undoAfter);
    assertTrue(undoAfter.isEnabled());
    undoAfter.performClick();
    assertNull(findTextContaining(sk, "Ball 1"));
  }

  private static void advanceAndEval(TimerController tc, MutableClock clock, int seconds) {
    for (int i = 0; i < seconds; i++) {
      clock.advanceMillis(1000L);
      tc.evaluateCueForTest();
      tc.evaluateCueForTest();
    }
  }

  private static TextView findTextContaining(View view, String needle) {
    if (view instanceof TextView tv && tv.getText().toString().contains(needle)) {
      return tv;
    }
    if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        TextView found = findTextContaining(group.getChildAt(i), needle);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static final class MutableClock extends Clock {
    private Instant now;

    MutableClock(Instant initial) {
      this.now = initial;
    }

    void advanceMillis(long ms) {
      now = now.plusMillis(ms);
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return now;
    }
  }

  private static FrameLayout selectTab(MainActivity activity, int menuId) {
    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(menuId);
    ShadowLooper.idleMainLooper();
    return activity.findViewById(R.id.tab_container);
  }

  private static Button findButtonByText(View view, String label) {
    if (view instanceof Button btn && label.equals(btn.getText().toString())) {
      return btn;
    }
    if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        Button found = findButtonByText(group.getChildAt(i), label);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static View findByContentDesc(View view, String desc) {
    if (view.getContentDescription() != null
        && desc.equals(view.getContentDescription().toString())) {
      return view;
    }
    if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        View found = findByContentDesc(group.getChildAt(i), desc);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static EditText findEditTextWithText(View view, String text) {
    if (view instanceof EditText et && text.equals(et.getText().toString())) {
      return et;
    }
    if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        EditText found = findEditTextWithText(group.getChildAt(i), text);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }
}
