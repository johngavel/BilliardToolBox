/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.ui.DialogLifecycleHelper;
import com.gavel.billiardtoolbox.android.ui.MatchSetupDialog;
import com.gavel.billiardtoolbox.android.ui.UiSupport;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalDate;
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
