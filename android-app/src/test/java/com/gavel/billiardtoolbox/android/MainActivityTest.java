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
import android.widget.FrameLayout;
import android.widget.Spinner;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.ui.PlayerProfilesDialog;
import com.gavel.billiardtoolbox.core.BuildInfo;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.BreakControl;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaTurnRequest;
import com.gavel.billiardtoolbox.core.service.BreakLogService;
import com.gavel.billiardtoolbox.core.service.TpaSessionService;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/** Robolectric UI & integration tests exercising MainActivity and all 5 offline tabs. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MainActivityTest {

  @Test
  public void launchesAndCyclesAllFiveTabsCleanly() {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    assertNotNull(activity);
    assertEquals("Billiard ToolBox", activity.getString(R.string.app_name));
    assertTrue(BuildInfo.version().contains("+"));

    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    FrameLayout container = activity.findViewById(R.id.tab_container);
    assertNotNull(nav);
    assertNotNull(container);
    assertEquals(5, nav.getMenu().size());

    nav.setSelectedItemId(R.id.nav_shot_clock);
    assertTrue(container.getChildCount() > 0);
    nav.setSelectedItemId(R.id.nav_tpa);
    assertTrue(container.getChildCount() > 0);
    nav.setSelectedItemId(R.id.nav_drills);
    assertTrue(container.getChildCount() > 0);
    nav.setSelectedItemId(R.id.nav_rules);
    assertTrue(container.getChildCount() > 0);
    nav.setSelectedItemId(R.id.nav_scorekeeper);
    assertTrue(container.getChildCount() > 0);
  }

  @Test
  public void activeMatchTpaAndBreakWorkflowRenderAndPersistCleanly() throws Exception {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    MatchRecord match = startNineBallTpaMatch(app);
    app.matchService().setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
    app.matchService().setNineBallStatus(2, BallStatus.PLAYER_ONE, "");
    assertEquals(2, app.matchService().previewCurrentNineBallTurnBalls());
    assertTrue(app.matchService().canUndo());

    seedSoloTpaAndBreak(app, match.id());
    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_tpa);
    nav.setSelectedItemId(R.id.nav_drills);
    nav.setSelectedItemId(R.id.nav_scorekeeper);

    assertEquals(1, app.breakLogService().listLogs().size());
    assertFalse(app.drillService().listDrills().isEmpty());
  }

  private static MatchRecord startNineBallTpaMatch(BilliardToolBoxApp app) throws Exception {
    MatchRecord match =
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
                    4,
                    null,
                    null,
                    1,
                    true,
                    LocalDate.of(2026, 12, 22),
                    "Practice Night"));
    assertNotNull(match);
    return match;
  }

  private static void seedSoloTpaAndBreak(BilliardToolBoxApp app, String matchId) throws Exception {
    app.tpaService()
        .startSession(
            new TpaSessionService.TpaSetupRequest(
                true,
                "9-Ball Solo",
                TableSize.NINE_FOOT,
                null,
                null,
                "Alex",
                "",
                1,
                LocalDate.of(2026, 12, 22),
                ""));
    app.tpaService().recordTurn(TpaTurnRequest.basic(1, 1, 5, true, TpaEndCategory.WON_RACK));
    app.breakLogService()
        .logBreak(
            new BreakLogService.BreakLogRequest(
                matchId,
                null,
                "Alex",
                Discipline.APA_NINE_BALL,
                TableSize.SEVEN_FOOT,
                2,
                false,
                BreakControl.CENTER_PARK,
                "Controlled",
                LocalDate.of(2026, 12, 22)));
  }

  @Test
  public void scorekeeperUiControls_updateInningsClockAndUndoCleanly() throws Exception {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    app.matchService()
        .startApaMatch(
            new MatchSetupRequest(
                Discipline.APA_EIGHT_BALL,
                null,
                TableSize.EIGHT_FOOT,
                null,
                null,
                "Taylor",
                "Sam",
                4,
                4,
                null,
                null,
                1,
                false,
                true,
                LocalDate.of(2026, 12, 22),
                ""));
    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_scorekeeper);
    FrameLayout container = activity.findViewById(R.id.tab_container);

    findButtonByText(container, "+").performClick();
    assertEquals(1, app.matchService().getActiveMatch().inningCount());
    assertNull(findButtonByText(container, "Undo"));
    activity.onOptionsItemSelected(new org.robolectric.fakes.RoboMenuItem(R.id.menu_undo));
    assertEquals(0, app.matchService().getActiveMatch().inningCount());

    assertNotNull(findTextContaining(container, "Shot: "));
    Button startPause = findButtonByText(container, "Start/Pause");
    startPause.performClick();
    assertTrue(app.timerController().snapshot().running());
    startPause.performClick();
    assertFalse(app.timerController().snapshot().running());
  }

  @Test
  public void addPlayerProfileDialog_displaysPersistentLabelsForAllFields() {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);

    PlayerProfilesDialog.show(activity, app, null);
    View profilesDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    Button addBtn = findButtonByText(profilesDecor, "+ Add Player Profile");
    assertNotNull(addBtn);
    addBtn.performClick();

    View editDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    assertNotNull(findTextContaining(editDecor, "Player Name"));
    assertNotNull(findTextContaining(editDecor, "APA 8-Ball SL (2-7)"));
    assertNotNull(findTextContaining(editDecor, "APA 9-Ball SL (1-9)"));
  }

  @Test
  public void pendingLagMatch_showsLagWinnerPromptAndStartsFirstRackOnSelection() throws Exception {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    app.matchService()
        .startApaMatch(
            new MatchSetupRequest(
                Discipline.APA_NINE_BALL,
                null,
                TableSize.SEVEN_FOOT,
                null,
                null,
                "Taylor",
                "Sam",
                4,
                4,
                null,
                null,
                0,
                false,
                LocalDate.of(2026, 12, 22),
                ""));

    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_scorekeeper);
    FrameLayout container = activity.findViewById(R.id.tab_container);

    assertNotNull(findTextContaining(container, "Lag for First Break"));
    Button samLagBtn = findButtonByText(container, "Sam Won Lag (Breaks 1st)");
    assertNotNull(samLagBtn);
    samLagBtn.performClick();

    MatchRecord active = app.matchService().getActiveMatch();
    assertFalse(active.lagPending());
    assertEquals(2, active.lagWinnerPlayer());
    assertEquals(2, active.breakerPlayer());
    assertEquals(2, active.activePlayer());
    assertNotNull(findTextContaining(container, "Rack 1 Balls"));
    assertNotNull(findTextContaining(container, "Breaker: Sam"));
  }

  @Test
  public void apaRaceChartsDialog_showsDirectChartsWithoutSpinnersOrLookupButtons() {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_rules);
    FrameLayout container = activity.findViewById(R.id.tab_container);

    Button chartsBtn = findButtonByText(container, "APA Race & 20-0 Charts");
    assertNotNull(chartsBtn);
    chartsBtn.performClick();

    View dialogDecor = ShadowDialog.getLatestDialog().getWindow().getDecorView();
    assertNotNull(findTextContaining(dialogDecor, "APA 8-Ball Race Chart"));
    assertNotNull(findTextContaining(dialogDecor, "7-2"));
    assertNotNull(findTextContaining(dialogDecor, "APA 9-Ball Targets & 20-0 Chart"));
    assertNotNull(findTextContaining(dialogDecor, "75"));
    assertFalse(containsViewOfType(dialogDecor, Spinner.class));
    assertEquals(null, findButtonByText(dialogDecor, "Lookup 8-Ball Race"));
    assertEquals(null, findButtonByText(dialogDecor, "Lookup 9-Ball Split"));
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
}
