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

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.app.DiagnosticLogManager;
import com.gavel.billiardtoolbox.android.service.TimerController;
import com.gavel.billiardtoolbox.android.ui.BilliardBallDrawable;
import com.gavel.billiardtoolbox.android.ui.BreakLogDialogs;
import com.gavel.billiardtoolbox.android.ui.MatchSetupDialog;
import com.gavel.billiardtoolbox.android.ui.SettingsDialog;
import com.gavel.billiardtoolbox.android.ui.ShotClockTabView;
import com.gavel.billiardtoolbox.android.ui.UiSupport;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.ShotClockAlertLevel;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.service.GhostMatchEngine;
import com.gavel.billiardtoolbox.core.service.ShotClockStateMachine;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/** Robolectric regression tests for comprehensive code-review fixes (BUG-045 through BUG-060). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class CodeReviewUiRegressionTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);

  @Test
  public void touchTargetsScrollableShareDeadBallAlphaAndGhostInningsHide() throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    Button small = UiSupport.makeSmallButton(activity, "Test", v -> {});
    assertTrue(small.getMinimumHeight() >= UiSupport.dp(activity, 48));

    UiSupport.showShareSummaryDialog(activity, "Recap", "Line 1\nLine 2");
    View shareDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    assertTrue(containsViewOfType(shareDecor, ScrollView.class));

    Bitmap bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
    BilliardBallDrawable dead = new BilliardBallDrawable(activity, 1, BallStatus.DEAD);
    dead.setBounds(0, 0, 64, 64);
    dead.draw(new Canvas(bmp));
    assertTrue((bmp.getPixel(32, 16) >>> 24) < 150);

    app.matchService()
        .startGhostMatch(
            new GhostMatchEngine.GhostSetupRequest(
                9, 5, TableSize.SEVEN_FOOT, null, "Al", TODAY, ""));
    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_scorekeeper);
    FrameLayout container = activity.findViewById(R.id.tab_container);
    assertNull(findButtonByText(container, "+1 Inn"));
    assertNull(findButtonByText(container, "-1 Inn"));
  }

  @Test
  public void combinedEightBallDryBreakAndConfirmedScratchOn8ob() throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    app.matchService()
        .startApaMatch(
            new MatchSetupRequest(
                Discipline.APA_EIGHT_BALL,
                null,
                TableSize.SEVEN_FOOT,
                null,
                null,
                "Alice",
                "Bob",
                4,
                4,
                null,
                null,
                1,
                true,
                TODAY,
                ""));
    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_scorekeeper);
    FrameLayout container = activity.findViewById(R.id.tab_container);

    assertNotNull(findButtonByText(container, "Dry Break (0 Err)"));
    findButtonByText(container, "8-Ball Loss (Opp Wins)").performClick();
    assertEquals(0, app.matchService().getActiveMatch().playerTwoScore());
    View confirmDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    assertNotNull(findTextContaining(confirmDecor, "Confirm 8-Ball Loss"));
  }

  @Test
  public void settingsClearAllDismissesDialog_andShotClockExpiredSetsHighContrastLabels() {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    SettingsDialog.show(activity, app, (n, p) -> {}, () -> {}, () -> {});
    Dialog settingsDialog = ShadowDialog.getLatestDialog();
    View decor = settingsDialog.getWindow().getDecorView();
    findButtonByText(decor, "Clear All Local Data").performClick();
    View confirmDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    findButtonByText(confirmDecor, "Clear All").performClick();
    idleMainLooper();
    assertFalse(settingsDialog.isShowing());

    ShotClockTabView clockView = new ShotClockTabView(activity, app);
    clockView.renderSnapshot(
        new ShotClockStateMachine.Snapshot(
            0L, 0, false, false, ShotClockAlertLevel.EXPIRED, 1, 0, 0, 12_000L, true));
    TextView expiredStatus = findTextContaining(clockView.view(), "TIME EXPIRED");
    assertNotNull(expiredStatus);
    assertEquals(
        ContextCompat.getColor(activity, R.color.clock_expired_fg),
        expiredStatus.getCurrentTextColor());
  }

  @Test
  public void standaloneBreakFormLinksPrimaryProfile_andMatchSetupSwapPreservesCustomName()
      throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    PlayerProfile alice = app.playerService().createProfile("Alice", 5, 5, true);

    BreakLogDialogs.showLogBreakDialog(activity, app, null, null);
    idleMainLooper();
    View breakDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    findButtonByText(breakDecor, "Save Break").performClick();
    idleMainLooper();
    assertEquals(alice.id(), app.breakLogService().listLogs().get(0).playerProfileId());

    MatchSetupDialog.show(activity, app, false, () -> {});
    idleMainLooper();
    View setupDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    EditText p1Name = findEditTextWithHint(setupDecor, "Player 1 Name");
    assertNotNull(p1Name);
    p1Name.setText("Guest Custom");
    idleMainLooper();
    Spinner p1Spinner = findFirstSpinnerWithSelection(setupDecor, 0);
    assertNotNull(p1Spinner);
    findButtonByText(setupDecor, "Swap Player 1 <-> Player 2").performClick();
    idleMainLooper();
    EditText p2Name = findEditTextWithHint(setupDecor, "Player 2 Name");
    assertNotNull(p2Name);
    assertEquals("Guest Custom", p2Name.getText().toString());
  }

  @Test
  public void diagnosticLogReadsRotatedFiles_andTimerReloadResetsCleanly() throws Exception {
    Path dir = Files.createTempDirectory("btb-log-timer");
    Path log = dir.resolve("billiardtoolbox.log");
    Files.write(dir.resolve("billiardtoolbox.log.2"), "oldest\n".getBytes(StandardCharsets.UTF_8));
    Files.write(dir.resolve("billiardtoolbox.log.1"), "middle\n".getBytes(StandardCharsets.UTF_8));
    Files.write(log, "newest\n".getBytes(StandardCharsets.UTF_8));
    DiagnosticLogManager mgr = new DiagnosticLogManager(log);
    String all = mgr.readAll();
    assertTrue(all.indexOf("oldest") < all.indexOf("middle"));
    assertTrue(all.indexOf("middle") < all.indexOf("newest"));

    Context ctx = RuntimeEnvironment.getApplication();
    LocalRepository repo = new LocalRepository(dir.resolve("repo"));
    Clock fixed = Clock.fixed(Instant.parse("2026-12-25T15:00:00Z"), ZoneOffset.UTC);
    TimerController tc = new TimerController(ctx, fixed, ShotClockConfig.defaults(), repo, mgr);
    tc.setShotDurationSeconds(45);
    tc.start();
    repo.saveTimerState(null);
    tc.reloadFromStorage(ShotClockConfig.defaults());
    assertEquals(20, tc.snapshot().remainingSeconds());
    assertFalse(tc.snapshot().running());
    tc.release();
  }

  private static MainActivity launch() {
    return Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
  }

  private static void idleMainLooper() {
    Shadows.shadowOf(Looper.getMainLooper()).idle();
  }

  private static boolean containsViewOfType(View view, Class<?> type) {
    if (type.isInstance(view)) {
      return true;
    }
    if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        if (containsViewOfType(group.getChildAt(i), type)) {
          return true;
        }
      }
    }
    return false;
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

  private static EditText findEditTextWithHint(View view, String hint) {
    if (view instanceof EditText et
        && et.getHint() != null
        && hint.equals(et.getHint().toString())) {
      return et;
    }
    if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        EditText found = findEditTextWithHint(group.getChildAt(i), hint);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static Spinner findFirstSpinnerWithSelection(View view, int pos) {
    if (view instanceof Spinner sp && sp.getSelectedItemPosition() == pos) {
      return sp;
    }
    if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        Spinner found = findFirstSpinnerWithSelection(group.getChildAt(i), pos);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }
}
