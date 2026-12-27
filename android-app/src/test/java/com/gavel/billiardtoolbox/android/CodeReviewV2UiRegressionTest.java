/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.ui.MatchHistoryDialog;
import com.gavel.billiardtoolbox.android.ui.MatchSetupDialog;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class CodeReviewV2UiRegressionTest {

  private static final int SL_FIVE = 5;

  @Test
  public void matchSetup_omitsGenericInGhostMode_andStartsElapsedMatchTimerWithoutShotClock() {
    MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);

    MatchSetupDialog.show(activity, app, true, () -> {});
    AlertDialog dialog = (AlertDialog) ShadowAlertDialog.getLatestDialog();
    assertNotNull(dialog);
    List<Spinner> spinners = findViews(dialog.getWindow().getDecorView(), Spinner.class);
    Spinner p1Spinner = spinners.get(2);
    for (int i = 0; i < p1Spinner.getCount(); i++) {
      assertFalse(String.valueOf(p1Spinner.getItemAtPosition(i)).contains("Generic"));
    }

    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    assertFalse(dialog.isShowing());
    assertTrue(app.timerController().snapshot().matchTimerRunning());
    assertFalse(app.timerController().snapshot().running());
  }

  @Test
  public void combinedNineBallTpa_preservesDraftBreakAndModifiersAcrossBallTaps() throws Exception {
    MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    startNineBallMatch(app, true);
    activity.findViewById(R.id.nav_scorekeeper).performClick();

    View root = activity.findViewById(android.R.id.content);
    findViewByContentDescPrefix(root, "Ball 1").performClick();
    findButtonByContentDesc(root, "Increase Break Balls").performClick();
    findButtonContaining(root, "Shot Modifiers (0)").performClick();
    findButtonByText(root, "Kicked 1st Ball").performClick();
    assertNotNull(findButtonContaining(root, "Shot Modifiers (1:"));

    findViewByContentDescPrefix(root, "Ball 2").performClick();
    assertNotNull(findButtonContaining(root, "Shot Modifiers (1:"));
    assertTrue(findButtonByText(root, "Kicked 1st Ball").isSelected());
  }

  @Test
  public void mainActivity_restoresNineBallModeAcrossRotation_andKeepsInvalidFormOpen()
      throws Exception {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).setup();
    MainActivity activity = controller.get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    startNineBallMatch(app, false);
    activity.findViewById(R.id.nav_scorekeeper).performClick();

    View root = activity.findViewById(android.R.id.content);
    findButtonByText(root, "Mark Dead").performClick();
    findButtonByText(root, "Next 9 = 9OS").performClick();

    Bundle saved = new Bundle();
    controller.saveInstanceState(saved);
    controller.destroy();

    MainActivity recreated =
        Robolectric.buildActivity(MainActivity.class).create(saved).start().resume().get();
    View newRoot = recreated.findViewById(android.R.id.content);
    assertTrue(findButtonByText(newRoot, "Mark Dead").isSelected());
    assertTrue(findButtonByText(newRoot, "Next 9 = 9OS").isSelected());

    MatchSetupDialog.show(recreated, app, false, () -> {});
    AlertDialog setupDialog = (AlertDialog) ShadowAlertDialog.getLatestDialog();
    List<EditText> edits = findViews(setupDialog.getWindow().getDecorView(), EditText.class);
    edits.get(0).setText("");
    setupDialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    assertTrue(setupDialog.isShowing());
  }

  private static void startNineBallMatch(BilliardToolBoxApp app, boolean tpaEnabled)
      throws Exception {
    app.matchService()
        .startApaMatch(
            new MatchSetupRequest(
                Discipline.APA_NINE_BALL,
                null,
                TableSize.SEVEN_FOOT,
                null,
                null,
                "Alice",
                "Bob",
                SL_FIVE,
                SL_FIVE,
                null,
                null,
                1,
                tpaEnabled,
                false,
                LocalDate.of(2026, 12, 27),
                ""));
  }

  @Test
  public void matchHistorySummary_usesNeutralWinLabelForSwappedGenericMatch() throws Exception {
    MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
    BilliardToolBoxApp app = BilliardToolBoxApp.from(activity);
    app.matchService()
        .startApaMatch(
            new MatchSetupRequest(
                Discipline.APA_EIGHT_BALL,
                null,
                TableSize.SEVEN_FOOT,
                ToolboxConstants.GENERIC_PLAYER_ID,
                null,
                ToolboxConstants.GENERIC_PLAYER_NAME,
                "John",
                SL_FIVE,
                SL_FIVE,
                1,
                1,
                1,
                false,
                false,
                LocalDate.of(2026, 12, 27),
                ""));
    app.matchService().recordRackOutcome(2, false, "");
    app.matchService().archiveActiveMatch(false, LocalDate.of(2026, 12, 27), "");

    MatchHistoryDialog.show(activity, app, (n, c) -> {}, () -> {});
    AlertDialog dialog = (AlertDialog) ShadowAlertDialog.getLatestDialog();
    List<TextView> texts = findViews(dialog.getWindow().getDecorView(), TextView.class);
    String summary =
        texts.stream()
            .map(tv -> tv.getText().toString())
            .filter(s -> s.contains("Matches: 1"))
            .findFirst()
            .orElse("");
    assertTrue(summary.contains("(Win 100%)"));
    assertFalse(summary.contains("P1 Win"));
    assertEquals(1, app.repository().loadMatchHistory().size());
  }

  private static <T extends View> List<T> findViews(View root, Class<T> type) {
    List<T> out = new ArrayList<>();
    if (type.isInstance(root)) {
      out.add(type.cast(root));
    }
    if (root instanceof ViewGroup vg) {
      for (int i = 0; i < vg.getChildCount(); i++) {
        out.addAll(findViews(vg.getChildAt(i), type));
      }
    }
    return out;
  }

  private static View findViewByContentDescPrefix(View root, String prefix) {
    return findViews(root, View.class).stream()
        .filter(
            v ->
                v.getContentDescription() != null
                    && v.getContentDescription().toString().startsWith(prefix))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing view with cd prefix: " + prefix));
  }

  private static Button findButtonByText(View root, String text) {
    return findViews(root, Button.class).stream()
        .filter(b -> text.equals(b.getText().toString()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing button: " + text));
  }

  private static Button findButtonContaining(View root, String fragment) {
    return findViews(root, Button.class).stream()
        .filter(b -> b.getText().toString().contains(fragment))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing button containing: " + fragment));
  }

  private static Button findButtonByContentDesc(View root, String desc) {
    return findViews(root, Button.class).stream()
        .filter(
            b ->
                b.getContentDescription() != null
                    && desc.equals(b.getContentDescription().toString()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing button with cd: " + desc));
  }
}
