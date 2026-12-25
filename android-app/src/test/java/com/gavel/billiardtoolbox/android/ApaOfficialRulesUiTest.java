/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.ui.PlayerProfilesDialog;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/**
 * Robolectric UI tests for official 2026 APA features: 8-Ball &amp; 9-Ball Stalemate confirmation
 * flows, 20s/45s APA shot clock defaults, and SL 3 new-profile defaults.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ApaOfficialRulesUiTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);

  @Test
  public void eightBallStalemateButton_confirmsAndRollsBackRackInningsAndDefenses()
      throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    app.matchService().startApaMatch(setup(Discipline.APA_EIGHT_BALL, 1));
    app.matchService().adjustInnings(2);
    app.matchService().recordDefense(1);

    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_scorekeeper);
    FrameLayout container = activity.findViewById(R.id.tab_container);

    Button staleBtn = findButtonByText(container, "Stalemate (X)");
    assertNotNull(staleBtn);
    staleBtn.performClick();
    idle();

    View dialogDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    assertNotNull(findTextContaining(dialogDecor, "Declare 8-Ball Stalemate (X)?"));
    findButtonByText(dialogDecor, "Confirm Stalemate").performClick();
    idle();

    MatchRecord updated = app.matchService().getActiveMatch();
    assertEquals(0, updated.inningCount());
    assertEquals(0, updated.playerOneDefenses());
    assertEquals(1, updated.breakerPlayer());
    assertEquals(2, updated.currentRackNumber());
  }

  @Test
  public void nineBallStalemateButton_confirmsAndPreservesPointsAndMarksRemainingDead()
      throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    app.matchService().startApaMatch(setup(Discipline.APA_NINE_BALL, 2));
    app.matchService().setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
    app.matchService().setNineBallStatus(2, BallStatus.PLAYER_TWO, "");

    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_scorekeeper);
    FrameLayout container = activity.findViewById(R.id.tab_container);

    Button staleBtn = findButtonByText(container, "Stalemate Rack");
    assertNotNull(staleBtn);
    staleBtn.performClick();
    idle();

    View dialogDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    assertNotNull(findTextContaining(dialogDecor, "Declare 9-Ball Stalemate?"));
    findButtonByText(dialogDecor, "Confirm Stalemate").performClick();
    idle();

    MatchRecord updated = app.matchService().getActiveMatch();
    assertEquals(1, updated.playerOneScore());
    assertEquals(1, updated.playerTwoScore());
    assertEquals(8, updated.rackHistory().get(0).deadPoints());
    assertEquals(2, updated.breakerPlayer());
    assertEquals(2, updated.currentRackNumber());
  }

  private static MatchSetupRequest setup(Discipline disc, int lagWinner) {
    return new MatchSetupRequest(
        disc,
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
        lagWinner,
        false,
        TODAY,
        "");
  }

  @Test
  public void shotClockDefaultsToApa20sWith45sExtension_andNewProfileDefaultsToSl3() {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_shot_clock);
    FrameLayout container = activity.findViewById(R.id.tab_container);

    assertNotNull(findTextContaining(container, "00:20"));
    findButtonByText(container, "+Extension").performClick();
    assertEquals(45, app.timerController().snapshot().remainingSeconds());

    PlayerProfilesDialog.show(activity, app, null);
    idle();
    View listDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    findButtonByText(listDecor, "+ Add Player Profile").performClick();
    idle();
    View editDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    EditText sl8 = findEditTextWithHint(editDecor, "APA 8-Ball SL (2-7)");
    EditText sl9 = findEditTextWithHint(editDecor, "APA 9-Ball SL (1-9)");
    assertNotNull(sl8);
    assertNotNull(sl9);
    assertEquals("3", sl8.getText().toString());
    assertEquals("3", sl9.getText().toString());
  }

  private static MainActivity launch() {
    return Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
  }

  private static void idle() {
    Shadows.shadowOf(Looper.getMainLooper()).idle();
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
}
