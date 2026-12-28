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
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.ui.AnalyticsDashboardDialog;
import com.gavel.billiardtoolbox.android.ui.MatchSetupDialog;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.service.GhostMatchEngine;
import com.gavel.billiardtoolbox.core.service.TpaSessionService;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

/**
 * Robolectric regression tests for BUG-063 through BUG-069 (optional shot clock, 9-Ball highlighted
 * modes & any-tap reset, -/+ ball steppers, 8-Ball stalemate placement, collapsible TPA modifiers).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ScorekeeperAndTpaUxRegressionTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 27);

  @Test
  public void shotClockOption_defaultsOffInSetupAndHidesStripWhenDisabled() throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);

    MatchSetupDialog.show(activity, app, false, () -> {});
    View dialogDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    CheckBox clockCheck = findCheckBoxByText(dialogDecor, "Use Shot Clock during match");
    assertNotNull(clockCheck);
    assertFalse(clockCheck.isChecked());
    ShadowDialog.getLatestDialog().dismiss();

    app.matchService()
        .startGhostMatch(
            new GhostMatchEngine.GhostSetupRequest(
                9, 5, TableSize.SEVEN_FOOT, null, "Al", TODAY, ""));
    FrameLayout container = selectTab(activity, R.id.nav_scorekeeper);
    assertNull(findTextContaining(container, "Shot: "));

    app.matchService()
        .startGhostMatch(
            new GhostMatchEngine.GhostSetupRequest(
                9, 5, TableSize.SEVEN_FOOT, null, "Al", true, TODAY, ""));
    container = selectTab(activity, R.id.nav_scorekeeper);
    assertNotNull(findTextContaining(container, "Shot: "));
  }

  @Test
  public void nineBallModes_highlightSelectionWithoutAsteriskAndAnySecondTapResetsBall()
      throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    startApaMatch(app, Discipline.APA_NINE_BALL, true, false);
    FrameLayout container = selectTab(activity, R.id.nav_scorekeeper);

    assertNull(findButtonByText(container, "Reset Ball"));
    assertNull(findButtonByText(container, "* Credit Shooter"));
    assertNull(findButtonByText(container, "* Standard Rack"));

    assertTrue(findButtonByText(container, "Credit Shooter").isSelected());
    assertFalse(findButtonByText(container, "Mark Dead").isSelected());
    assertTrue(findButtonByText(container, "Standard Rack").isSelected());

    ((View) findViewByContentDescriptionPrefix(container, "Ball 1 ").getParent()).performClick();
    assertEquals(
        BallStatus.PLAYER_ONE, app.matchService().getActiveMatch().nineBallRackState().statusOf(1));

    findButtonByText(container, "Mark Dead").performClick();
    assertTrue(findButtonByText(container, "Mark Dead").isSelected());
    ((View) findViewByContentDescriptionPrefix(container, "Ball 1 ").getParent()).performClick();
    assertEquals(
        BallStatus.UNPOCKETED, app.matchService().getActiveMatch().nineBallRackState().statusOf(1));
  }

  @Test
  public void combinedEightBallTpa_usesSteppersMovesStalemateAndCollapsesModifiersWithHelp()
      throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    startApaMatch(app, Discipline.APA_EIGHT_BALL, true, false);
    FrameLayout container = selectTab(activity, R.id.nav_scorekeeper);

    assertNull(findTextContaining(container, "APA 8-Ball Rack 1"));
    assertNotNull(findButtonByText(container, "Stalemate Rack (X)"));

    View incRun = findViewByContentDescription(container, "Increase Run Balls");
    incRun.performClick();
    incRun.performClick();

    Button modsToggle = findButtonByText(container, "Shot Modifiers (0) \u25BE");
    View chipsGrid = (View) findButtonByText(container, "Easy Miss").getParent().getParent();
    assertEquals(View.GONE, chipsGrid.getVisibility());
    modsToggle.performClick();
    assertEquals(View.VISIBLE, chipsGrid.getVisibility());
    findButtonByText(container, "Easy Miss").performClick();
    assertNotNull(findButtonByText(container, "Shot Modifiers (1: Easy Miss) \u25B4"));

    findButtonByText(container, "?").performClick();
    assertNotNull(
        findTextContaining(
            ShadowDialog.getLatestDialog().getWindow().getDecorView(), "TPA Shot Modifiers Guide"));
    ShadowDialog.getLatestDialog().dismiss();

    findButtonByText(container, "Miss (M)").performClick();
    assertEquals(1, app.matchService().getActiveMatch().tpaInnings().size());
    assertEquals(2, app.matchService().getActiveMatch().tpaInnings().get(0).runBallsCredited());
    assertTrue(app.matchService().getActiveMatch().tpaInnings().get(0).easierThanSpotShot());
  }

  @Test
  public void nineBallAutoStepperDisabledAndStandaloneTpaUsesSteppersAndModifiers()
      throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    startApaMatch(app, Discipline.APA_NINE_BALL, true, false);
    FrameLayout scoreContainer = selectTab(activity, R.id.nav_scorekeeper);
    View autoPlus = findViewByContentDescription(scoreContainer, "Increase Turn Balls (Auto)");
    assertNotNull(autoPlus);
    assertFalse(autoPlus.isEnabled());

    app.tpaService()
        .startSession(
            new TpaSessionService.TpaSetupRequest(
                false, "9-Ball", TableSize.NINE_FOOT, null, null, "Alex", "Jordan", 1, TODAY, ""));
    FrameLayout tpaContainer = selectTab(activity, R.id.nav_tpa);
    View incRun = findViewByContentDescription(tpaContainer, "Increase Run Balls");
    incRun.performClick();
    incRun.performClick();
    incRun.performClick();
    findButtonByText(tpaContainer, "Miss (M)").performClick();
    assertEquals(3, app.tpaService().getActiveSession().innings().get(0).runBallsCredited());
  }

  @Test
  public void shooterOnlyControls_andEndTurnVsEndRackSeparation_applyAcross8BallAnd9Ball()
      throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    startApaMatch(app, Discipline.APA_EIGHT_BALL, false, false);
    FrameLayout container = selectTab(activity, R.id.nav_scorekeeper);

    assertNotNull(findTextContaining(container, "End Turn"));
    assertNotNull(findTextContaining(container, "End Rack (Alex)"));
    assertNotNull(findTextContaining(container, "SHOOTING"));
    assertNull(findButtonByText(container, "Undo"));
    assertNotNull(findButtonByText(container, "Alex Won Rack"));
    assertNull(findButtonByText(container, "Jordan Won Rack"));
    assertNotNull(findButtonByText(container, "8-on-Break (8OB)"));
    assertNotNull(findButtonByText(container, "8-Ball Loss (Jordan Wins)"));
    assertNull(findButtonByText(container, "Early 8"));

    findButtonByText(container, "Next Turn (Switch to Jordan)").performClick();
    assertNotNull(findTextContaining(container, "End Rack (Jordan)"));
    assertNotNull(findButtonByText(container, "Jordan Won Rack"));
    assertNull(findButtonByText(container, "Alex Won Rack"));
    assertNull(findButtonByText(container, "8-on-Break (8OB)"));
    assertNotNull(findButtonByText(container, "8-Ball Loss (Alex Wins)"));

    startApaMatch(app, Discipline.APA_NINE_BALL, false, false);
    FrameLayout nineContainer = selectTab(activity, R.id.nav_scorekeeper);
    assertNull(findButtonByText(nineContainer, "Credit Opponent"));
    assertNotNull(findButtonByText(nineContainer, "Credit Shooter"));
    assertNotNull(findButtonByText(nineContainer, "Mark Dead"));
    assertNotNull(findButtonByText(nineContainer, "Next 9 = B&R"));
    assertNotNull(findTextContaining(nineContainer, "End Turn"));
    assertNotNull(findTextContaining(nineContainer, "End Rack"));

    findButtonByText(nineContainer, "Next Turn (Switch to Jordan)").performClick();
    assertNull(findButtonByText(nineContainer, "Next 9 = B&R"));
  }

  @Test
  public void standaloneTpaSections_shotClockExtDisabled_andGhost9osLabel() throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    app.tpaService()
        .startSession(
            new TpaSessionService.TpaSetupRequest(
                false, "9-Ball", TableSize.SEVEN_FOOT, null, null, "Alex", "Jordan", 1, TODAY, ""));
    FrameLayout tpa = selectTab(activity, R.id.nav_tpa);
    assertNotNull(findTextContaining(tpa, "End Turn"));
    assertNotNull(findTextContaining(tpa, "End Rack (Alex)"));
    assertNotNull(findTextContaining(tpa, "SHOOTING"));

    FrameLayout clock = selectTab(activity, R.id.nav_shot_clock);
    Button extBtn = findButtonByText(clock, "+Extension");
    assertNotNull(extBtn);
    assertTrue(extBtn.isEnabled());
    findButtonByText(clock, "60s Timeout").performClick();
    assertFalse(extBtn.isEnabled());
    findButtonByText(clock, "Reset Shot").performClick();
    assertTrue(extBtn.isEnabled());
    extBtn.performClick();
    assertFalse(extBtn.isEnabled());

    app.matchService()
        .startGhostMatch(
            new GhostMatchEngine.GhostSetupRequest(
                9, 5, TableSize.SEVEN_FOOT, null, "Alex", TODAY, ""));
    FrameLayout ghost = selectTab(activity, R.id.nav_scorekeeper);
    assertNotNull(findButtonByText(ghost, "Snap (9OS)"));
    assertNull(findButtonByText(ghost, "Snap (9OB)"));
  }

  @Test
  public void completedMatchHidesDuplicateArchive_andAnalyticsUsesSingularSession()
      throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    startApaMatch(app, Discipline.APA_EIGHT_BALL, false, false);
    app.matchService().recordRackOutcome(1, false, "");
    app.matchService().recordRackOutcome(1, false, "");
    app.matchService().recordRackOutcome(1, false, "");
    FrameLayout sk = selectTab(activity, R.id.nav_scorekeeper);
    assertNotNull(findButtonByText(sk, "Archive Match"));
    assertNull(findButtonByText(sk, "Save & Archive"));

    AnalyticsDashboardDialog.show(activity, app, (f, c) -> {});
    ShadowLooper.idleMainLooper();
    View decor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    assertNotNull(findTextContaining(decor, "Player Filter"));
    assertNotNull(findTextContaining(decor, "Discipline"));
    assertNotNull(findTextContaining(decor, "Table Size"));
    assertNotNull(findTextContaining(decor, "0 sessions"));
  }

  private static void startApaMatch(
      BilliardToolBoxApp app, Discipline discipline, boolean tpa, boolean shotClock)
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
                tpa,
                shotClock,
                TODAY,
                ""));
  }

  private static MainActivity launch() {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    ShadowLooper.idleMainLooper();
    return activity;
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

  private static CheckBox findCheckBoxByText(View view, String label) {
    if (view instanceof CheckBox cb && label.equals(cb.getText().toString())) {
      return cb;
    }
    if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        CheckBox found = findCheckBoxByText(group.getChildAt(i), label);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static View findViewByContentDescription(View view, String exact) {
    CharSequence cd = view.getContentDescription();
    if (cd != null && exact.equals(cd.toString())) {
      return view;
    }
    if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        View found = findViewByContentDescription(group.getChildAt(i), exact);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static View findViewByContentDescriptionPrefix(View view, String prefix) {
    CharSequence cd = view.getContentDescription();
    if (cd != null && cd.toString().startsWith(prefix)) {
      return view;
    }
    if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        View found = findViewByContentDescriptionPrefix(group.getChildAt(i), prefix);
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
}
