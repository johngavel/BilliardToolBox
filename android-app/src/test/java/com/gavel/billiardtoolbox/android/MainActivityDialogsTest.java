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
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.ui.GeometryLabDialog;
import com.gavel.billiardtoolbox.android.ui.MatchSetupDialog;
import com.gavel.billiardtoolbox.android.ui.PlayerProfilesDialog;
import com.gavel.billiardtoolbox.android.ui.SettingsDialog;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/** Robolectric UI verification for dialogs, confirmations, Rules chips, TPA controls, and Lab. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MainActivityDialogsTest {

  @Test
  public void rulesTab_allChipUsesWrapContentAndRuleCardsExpandOnTap() {
    MainActivity activity = launch();
    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_rules);
    FrameLayout container = activity.findViewById(R.id.tab_container);

    Button allChip = findButtonByText(container, "All");
    assertNotNull(allChip);
    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) allChip.getLayoutParams();
    assertEquals(0f, lp.weight, 0.001f);

    TextView tapHint = findTextContaining(container, "Tap to expand");
    assertNotNull(tapHint);
    ((View) tapHint.getParent().getParent()).performClick();
    assertNotNull(findTextContaining(container, "Tap to collapse"));
  }

  @Test
  public void matchSetupDialog_showsInlineChartsAndHidesSwapInGhostMode() {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    MatchSetupDialog.show(activity, app, true, () -> {});
    View decor = ShadowDialog.getLatestDialog().getWindow().getDecorView();

    assertNotNull(findButtonByText(decor, "APA Race & 20-0 Charts"));
    Button swap = findButtonByText(decor, "Swap Player 1 <-> Player 2");
    assertNotNull(swap);
    assertEquals(View.GONE, swap.getVisibility());
  }

  @Test
  public void combinedEightBallTpa_rendersFoulSelectorKickInAndMiscueQ() throws Exception {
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
                "Al",
                "Bo",
                4,
                4,
                null,
                null,
                1,
                true,
                LocalDate.of(2026, 12, 22),
                ""));
    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_scorekeeper);
    FrameLayout container = activity.findViewById(R.id.tab_container);

    assertNotNull(findTextContaining(container, "Foul Modifier"));
    Button modsToggle = findButtonByText(container, "Shot Modifiers (0) \u25BE");
    assertNotNull(modsToggle);
    modsToggle.performClick();
    assertNotNull(findTextContaining(container, "Kicked 1st Ball"));
    assertNotNull(findTextContaining(container, "Miscue"));
    assertNull(findTextContaining(container, "Miscue (e)"));
    assertNotNull(findButtonByText(container, "8-Ball Loss (Opp Wins)"));
    assertNotNull(findButtonByText(container, "Stalemate Rack (X)"));
  }

  @Test
  public void playerProfileDelete_promptsConfirmationInsteadOfInstantDelete() throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    app.playerService().createProfile("Chris", 4, 4, false);

    PlayerProfilesDialog.show(activity, app, () -> {});
    View profilesDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    Button delBtn = findButtonByText(profilesDecor, "Delete");
    assertNotNull(delBtn);
    delBtn.performClick();

    assertEquals(1, app.playerService().listProfiles().size());
    View confirmDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    assertNotNull(findTextContaining(confirmDecor, "Delete Player Profile?"));
  }

  @Test
  public void geometryLabAndSettings_showCorrectedHitFractionExtensionAndRestoreDismiss() {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    GeometryLabDialog.show(activity);
    View labDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    assertNotNull(findTextContaining(labDecor, "Hit Fraction 50.0%"));

    boolean[] restoreTriggered = {false};
    SettingsDialog.show(activity, app, (n, p) -> {}, () -> restoreTriggered[0] = true, () -> {});
    Dialog settingsDialog = ShadowDialog.getLatestDialog();
    View setDecor = settingsDialog.getWindow().getDecorView();
    assertNotNull(findTextContaining(setDecor, "Extension Duration (5-180 sec)"));
    findButtonByText(setDecor, "Restore JSON").performClick();
    assertTrue(restoreTriggered[0]);
    assertFalse(settingsDialog.isShowing());
  }

  private static MainActivity launch() {
    return Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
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
}
