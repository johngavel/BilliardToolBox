/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.service.GhostMatchEngine;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** New Practice Match setup dialog supporting APA 8-Ball, APA 9-Ball, Ghost, and inline charts. */
public final class MatchSetupDialog {

  private static final List<Integer> GHOST_BALL_OPTIONS =
      List.of(
          ToolboxConstants.MIN_GHOST_BALLS,
          ToolboxConstants.EIGHT_BALL_MAX_OBJECT,
          ToolboxConstants.NINE_BALL_NUMBER,
          ToolboxConstants.TEN_BALL_NUMBER);
  private static final int DEFAULT_SL = ToolboxConstants.DEFAULT_APA_START_SL;
  private static final int GHOST_NINE_INDEX = 2;

  private record SetupFields(
      Spinner discSpinner,
      Spinner tableSpinner,
      Spinner p1Spinner,
      Spinner p2Spinner,
      EditText p1Name,
      EditText p2Name,
      EditText sl1,
      EditText sl2,
      Spinner ghostBalls,
      EditText ghostRace,
      Spinner breakerSpinner,
      CheckBox tpaCheck,
      CheckBox shotClockCheck,
      LocalDate[] selectedDate,
      EditText notesInput,
      String[] p1ProfileId,
      String[] p2ProfileId) {}

  private MatchSetupDialog() {}

  public static void show(
      Context context, BilliardToolBoxApp app, boolean startWithGhost, Runnable onCreated) {
    List<PlayerProfile> profiles = loadProfilesQuietly(app);
    ScrollView scroll = new ScrollView(context);
    LinearLayout form = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_DIALOG);
    form.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(form);

    form.addView(
        UiSupport.makeSmallButton(
            context, "APA Race & 20-0 Charts", v -> RulesTabView.showApaChartDialog(context)));
    form.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));

    SetupFields fields = createFields(context, app, startWithGhost, profiles);
    attachFormLayout(context, form, fields, profiles);
    DialogLifecycleHelper.showValidated(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("New Practice Match")
            .setView(scroll)
            .setPositiveButton("Start Match", null)
            .setNegativeButton("Cancel", null)
            .create(),
        () -> startMatch(context, app, fields, onCreated));
  }

  private static SetupFields createFields(
      Context context,
      BilliardToolBoxApp app,
      boolean startWithGhost,
      List<PlayerProfile> profiles) {
    Spinner discSpinner = UiSupport.makeSpinner(context, List.of(Discipline.values()));
    discSpinner.setSelection(startWithGhost ? 2 : 0);
    Spinner tableSpinner = UiSupport.makeSpinner(context, List.of(TableSize.values()));
    tableSpinner.setSelection(app.settings().defaultTableSize().ordinal());
    List<String> profileLabels = buildProfileLabels(profiles, true);
    Spinner ghostBalls = UiSupport.makeSpinner(context, GHOST_BALL_OPTIONS);
    ghostBalls.setSelection(GHOST_NINE_INDEX);
    CheckBox tpaCheck = new CheckBox(context);
    tpaCheck.setText(R.string.setup_include_tpa);
    CheckBox shotClockCheck = new CheckBox(context);
    shotClockCheck.setText(R.string.setup_use_shot_clock);
    shotClockCheck.setChecked(false);
    String defaultSl = String.valueOf(DEFAULT_SL);
    return new SetupFields(
        discSpinner,
        tableSpinner,
        UiSupport.makeSpinner(context, profileLabels),
        UiSupport.makeSpinner(context, profileLabels),
        UiSupport.makeInput(context, "Player 1 Name", "Player 1"),
        UiSupport.makeInput(context, "Player 2 Name", "Player 2"),
        UiSupport.makeNumberInput(context, "P1 Skill Level", defaultSl),
        UiSupport.makeNumberInput(context, "P2 Skill Level", defaultSl),
        ghostBalls,
        UiSupport.makeNumberInput(context, "Ghost Race Target", "5"),
        buildBreakerSpinner(context),
        tpaCheck,
        shotClockCheck,
        new LocalDate[] {LocalDate.now(app.clock())},
        UiSupport.makeInput(context, "Optional session notes", ""),
        new String[] {null},
        new String[] {null});
  }

  private static Spinner buildBreakerSpinner(Context context) {
    return UiSupport.makeSpinner(
        context,
        List.of(
            "Lag at Table (Closest to Rail Wins)",
            "Player 1 Won Lag (Breaks 1st)",
            "Player 2 Won Lag (Breaks 1st)"));
  }

  private static void attachFormLayout(
      Context context, LinearLayout form, SetupFields f, List<PlayerProfile> profiles) {
    MatchSetupProfileSync.SyncState sync = new MatchSetupProfileSync.SyncState();
    wireBothProfiles(f, profiles, sync);

    Button swapBtn =
        UiSupport.makeSmallButton(
            context,
            "Swap Player 1 <-> Player 2",
            v ->
                MatchSetupProfileSync.swap(
                    new Spinner[] {f.p1Spinner(), f.p2Spinner()},
                    new EditText[] {f.p1Name(), f.p2Name(), f.sl1(), f.sl2()},
                    f.p1ProfileId(),
                    f.p2ProfileId(),
                    sync));
    View[] apaOnly = addAllFormRows(context, form, f, swapBtn);
    LinearLayout ghostBallsField =
        UiSupport.makeLabeledField(context, "Ghost Balls (6, 8, 9, or 10)", f.ghostBalls());
    LinearLayout ghostRaceField =
        UiSupport.makeLabeledField(context, "Ghost Race Target", f.ghostRace());
    form.addView(ghostBallsField);
    form.addView(ghostRaceField);
    form.addView(f.shotClockCheck());
    form.addView(
        UiSupport.makeDateButton(context, f.selectedDate()[0], d -> f.selectedDate()[0] = d));
    UiSupport.addLabeledField(form, context, "Session Notes (Optional)", f.notesInput());
    bindDisciplineToggle(f, profiles, apaOnly, new View[] {ghostBallsField, ghostRaceField}, sync);
  }

  private static void wireBothProfiles(
      SetupFields f, List<PlayerProfile> profiles, MatchSetupProfileSync.SyncState sync) {
    MatchSetupProfileSync.wire(
        new MatchSetupProfileSync.ProfileBinding(
            0,
            f.p1Spinner(),
            f.p1Name(),
            f.sl1(),
            f.discSpinner(),
            profiles,
            f.p1ProfileId(),
            sync));
    MatchSetupProfileSync.wire(
        new MatchSetupProfileSync.ProfileBinding(
            1,
            f.p2Spinner(),
            f.p2Name(),
            f.sl2(),
            f.discSpinner(),
            profiles,
            f.p2ProfileId(),
            sync));
    if (!profiles.isEmpty()) {
      PlayerProfile first = profiles.get(0);
      f.p1ProfileId()[0] = first.id();
      sync.writingText = true;
      f.p1Name().setText(first.name());
      Discipline d = (Discipline) f.discSpinner().getSelectedItem();
      int sl = d == Discipline.APA_NINE_BALL ? first.nineBallSl() : first.eightBallSl();
      f.sl1().setText(String.valueOf(sl));
      sync.writingText = false;
      f.p1Spinner().setSelection(MatchSetupProfileSync.FIRST_SAVED_POSITION);
    }
  }

  private static View[] addAllFormRows(
      Context context, LinearLayout form, SetupFields f, Button swapBtn) {
    LinearLayout sl1Field =
        UiSupport.makeLabeledField(context, "P1 Skill Level (8-Ball: 2-7, 9-Ball: 1-9)", f.sl1());
    LinearLayout p2ProfField =
        UiSupport.makeLabeledField(context, "Player 2 Profile (Optional)", f.p2Spinner());
    LinearLayout p2NameField = UiSupport.makeLabeledField(context, "Player 2 Name", f.p2Name());
    LinearLayout sl2Field =
        UiSupport.makeLabeledField(context, "P2 Skill Level (8-Ball: 2-7, 9-Ball: 1-9)", f.sl2());
    LinearLayout breakerField =
        UiSupport.makeLabeledField(context, "Opening Lag & First Break", f.breakerSpinner());

    UiSupport.addLabeledField(form, context, "Discipline", f.discSpinner());
    UiSupport.addLabeledField(form, context, "Table Size", f.tableSpinner());
    UiSupport.addLabeledField(form, context, "Player 1 Profile (Optional)", f.p1Spinner());
    UiSupport.addLabeledField(form, context, "Player 1 Name", f.p1Name());
    form.addView(sl1Field);
    form.addView(swapBtn);
    form.addView(p2ProfField);
    form.addView(p2NameField);
    form.addView(sl2Field);
    form.addView(breakerField);
    form.addView(f.tpaCheck());
    return new View[] {
      p2ProfField, p2NameField, sl1Field, sl2Field, swapBtn, breakerField, f.tpaCheck()
    };
  }

  private static void bindDisciplineToggle(
      SetupFields f,
      List<PlayerProfile> profiles,
      View[] apaOnly,
      View[] ghostOnly,
      MatchSetupProfileSync.SyncState sync) {
    Runnable refresh =
        () -> {
          Discipline d = (Discipline) f.discSpinner().getSelectedItem();
          boolean ghost = d == Discipline.PLAY_THE_GHOST;
          setVisibilityAll(apaOnly, ghost ? View.GONE : View.VISIBLE);
          setVisibilityAll(ghostOnly, ghost ? View.VISIBLE : View.GONE);
          MatchSetupProfileSync.setPlayerOneGenericAllowed(
              new MatchSetupProfileSync.GenericToggle(
                  f.p1Spinner(), f.p1Name(), profiles, f.p1ProfileId(), sync),
              !ghost,
              buildProfileLabels(profiles, !ghost));
          MatchSetupProfileSync.syncSkillForProfile(d, profiles, f.p1ProfileId()[0], f.sl1());
          MatchSetupProfileSync.syncSkillForProfile(d, profiles, f.p2ProfileId()[0], f.sl2());
        };
    f.discSpinner()
        .setOnItemSelectedListener(
            new AdapterView.OnItemSelectedListener() {
              @Override
              public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                refresh.run();
              }

              @Override
              public void onNothingSelected(AdapterView<?> parent) {}
            });
    refresh.run();
  }

  private static boolean startMatch(
      Context context, BilliardToolBoxApp app, SetupFields f, Runnable onCreated) {
    try {
      Discipline d = (Discipline) f.discSpinner().getSelectedItem();
      TableSize tableSize = (TableSize) f.tableSpinner().getSelectedItem();
      if (d == Discipline.PLAY_THE_GHOST) {
        startGhost(app, f, tableSize);
      } else {
        startApa(app, f, d, tableSize);
      }
      app.timerController().resetMatchTimer();
      app.timerController().onNewRack();
      app.timerController().startMatchTimer();
      onCreated.run();
      return true;
    } catch (Exception ex) {
      UiSupport.showError(context, "Unable to Start Match", ex);
      return false;
    }
  }

  private static void startGhost(BilliardToolBoxApp app, SetupFields f, TableSize tableSize)
      throws IOException {
    int balls = (Integer) f.ghostBalls().getSelectedItem();
    int race = parseRequiredInt(f.ghostRace().getText().toString(), "Ghost Race Target");
    app.matchService()
        .startGhostMatch(
            new GhostMatchEngine.GhostSetupRequest(
                balls,
                race,
                tableSize,
                f.p1ProfileId()[0],
                f.p1Name().getText().toString(),
                f.shotClockCheck().isChecked(),
                f.selectedDate()[0],
                f.notesInput().getText().toString()));
  }

  private static void startApa(
      BilliardToolBoxApp app, SetupFields f, Discipline d, TableSize tableSize) throws IOException {
    app.matchService()
        .startApaMatch(
            new MatchSetupRequest(
                d,
                null,
                tableSize,
                f.p1ProfileId()[0],
                f.p2ProfileId()[0],
                f.p1Name().getText().toString(),
                f.p2Name().getText().toString(),
                parseRequiredInt(f.sl1().getText().toString(), "Player 1 Skill Level"),
                parseRequiredInt(f.sl2().getText().toString(), "Player 2 Skill Level"),
                null,
                null,
                f.breakerSpinner().getSelectedItemPosition(),
                f.tpaCheck().isChecked(),
                f.shotClockCheck().isChecked(),
                f.selectedDate()[0],
                f.notesInput().getText().toString()));
  }

  private static void setVisibilityAll(View[] views, int visibility) {
    for (View v : views) {
      v.setVisibility(visibility);
    }
  }

  private static List<String> buildProfileLabels(
      List<PlayerProfile> profiles, boolean allowGeneric) {
    List<String> labels = new ArrayList<>();
    labels.add("(Custom Player)");
    if (allowGeneric) {
      labels.add("Generic (Untracked Opponent)");
    }
    for (PlayerProfile p : profiles) {
      labels.add(p.name() + " (8B SL" + p.eightBallSl() + " / 9B SL" + p.nineBallSl() + ")");
    }
    return labels;
  }

  private static List<PlayerProfile> loadProfilesQuietly(BilliardToolBoxApp app) {
    try {
      return app.playerService().listProfiles();
    } catch (IOException ex) {
      return List.of();
    }
  }

  private static int parseRequiredInt(String raw, String fieldLabel) {
    try {
      return Integer.parseInt(raw.trim());
    } catch (Exception ex) {
      throw new IllegalArgumentException(fieldLabel + " must be a valid whole number", ex);
    }
  }
}
