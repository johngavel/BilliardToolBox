/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.widget.FrameLayout;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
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

    app.matchService().setNineBallStatus(1, BallStatus.PLAYER_ONE, "");
    app.matchService().setNineBallStatus(2, BallStatus.PLAYER_ONE, "");
    assertEquals(2, app.matchService().previewCurrentNineBallTurnBalls());
    assertTrue(app.matchService().canUndo());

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
                match.id(),
                null,
                "Alex",
                Discipline.APA_NINE_BALL,
                TableSize.SEVEN_FOOT,
                2,
                false,
                BreakControl.CENTER_PARK,
                "Controlled",
                LocalDate.of(2026, 12, 22)));

    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    nav.setSelectedItemId(R.id.nav_tpa);
    nav.setSelectedItemId(R.id.nav_drills);
    nav.setSelectedItemId(R.id.nav_scorekeeper);

    assertEquals(1, app.breakLogService().listLogs().size());
    assertFalse(app.drillService().listDrills().isEmpty());
  }
}
