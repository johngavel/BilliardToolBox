/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.ui.BreakLogDialogs;
import com.gavel.billiardtoolbox.android.ui.MatchSetupDialog;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/** Robolectric UI tests for the built-in {@code generic} untracked opponent option. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class GenericPlayerUiTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);

  @Test
  public void matchSetup_selectsGenericOpponent_preservesAcrossSwap_andStartsMatch()
      throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    PlayerProfile john = app.playerService().createProfile("John", 4, 4, true);

    MatchSetupDialog.show(activity, app, false, () -> {});
    idle();
    View decor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    List<Spinner> spinners = collectSpinners(decor);
    Spinner p2Profile = spinners.get(3);
    p2Profile.setSelection(1);
    idle();

    EditText p2Name = findEditTextWithHint(decor, "Player 2 Name");
    assertNotNull(p2Name);
    assertEquals(ToolboxConstants.GENERIC_PLAYER_NAME, p2Name.getText().toString());

    findButtonByText(decor, "Swap Player 1 <-> Player 2").performClick();
    idle();
    findButtonByText(decor, "Start Match").performClick();
    idle();

    MatchRecord active = app.matchService().getActiveMatch();
    assertNotNull(active);
    assertEquals(ToolboxConstants.GENERIC_PLAYER_ID, active.playerOneProfileId());
    assertEquals(ToolboxConstants.GENERIC_PLAYER_NAME, active.playerOneName());
    assertEquals(john.id(), active.playerTwoProfileId());
  }

  @Test
  public void breakLog_skipsGenericBreaker_andTpaSetupOffersGenericOnlyIn2pMode() throws Exception {
    MainActivity activity = launch();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    PlayerProfile john = app.playerService().createProfile("John", 4, 4, true);
    MatchRecord match = startGenericBreakerMatch(app, john);

    BreakLogDialogs.showLogBreakDialog(activity, app, match, null);
    idle();
    View breakDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    findButtonByText(breakDecor, "Save Break").performClick();
    idle();
    assertEquals(john.id(), app.breakLogService().listLogs().get(0).playerProfileId());

    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_tpa);
    View tab = activity.findViewById(R.id.tab_container);
    findButtonByText(tab, "New 1P Solo TPA").performClick();
    idle();
    View soloDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    assertFalse(spinnerContains(collectSpinners(soloDecor).get(1), "Generic"));
    findButtonByText(soloDecor, "Cancel").performClick();
    idle();

    findButtonByText(tab, "New 2P 1v1 TPA").performClick();
    idle();
    View twoPDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    assertTrue(spinnerContains(collectSpinners(twoPDecor).get(2), "Generic"));
  }

  private static MatchRecord startGenericBreakerMatch(BilliardToolBoxApp app, PlayerProfile john)
      throws Exception {
    return app.matchService()
        .startApaMatch(
            new MatchSetupRequest(
                Discipline.APA_NINE_BALL,
                null,
                TableSize.SEVEN_FOOT,
                "generic",
                john.id(),
                "Generic",
                john.name(),
                3,
                4,
                null,
                null,
                1,
                false,
                TODAY,
                ""));
  }

  private static MainActivity launch() {
    return Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
  }

  private static void idle() {
    Shadows.shadowOf(Looper.getMainLooper()).idle();
  }

  private static boolean spinnerContains(Spinner spinner, String needle) {
    for (int i = 0; i < spinner.getCount(); i++) {
      if (String.valueOf(spinner.getItemAtPosition(i)).contains(needle)) {
        return true;
      }
    }
    return false;
  }

  private static List<Spinner> collectSpinners(View root) {
    List<Spinner> out = new ArrayList<>();
    collectSpinnersInto(root, out);
    return out;
  }

  private static void collectSpinnersInto(View view, List<Spinner> out) {
    if (view instanceof Spinner sp) {
      out.add(sp);
    } else if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        collectSpinnersInto(group.getChildAt(i), out);
      }
    }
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
