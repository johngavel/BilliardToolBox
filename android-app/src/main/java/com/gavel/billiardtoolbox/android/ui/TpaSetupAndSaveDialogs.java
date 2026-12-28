/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.service.TpaSessionService;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Standalone Accu-Stats TPA setup and archive/save-early dialogs. */
final class TpaSetupAndSaveDialogs {

  private record SetupForm(
      boolean soloMode,
      EditText discInput,
      Spinner tableSpinner,
      String[] p1ProfileId,
      String[] p2ProfileId,
      EditText p1Name,
      EditText p2Name,
      Spinner starterSpinner,
      EditText raceTargetInput,
      LocalDate[] date,
      EditText notes) {}

  private record ArchiveInput(boolean endedEarly, LocalDate date, String notes) {}

  private TpaSetupAndSaveDialogs() {}

  static void showNewDialog(
      Context context, BilliardToolBoxApp app, boolean soloMode, Runnable onCreated) {
    List<PlayerProfile> profiles = loadProfilesQuietly(app);
    ScrollView scroll = new ScrollView(context);
    LinearLayout form = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    form.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(form);

    SetupForm fields = buildSetupForm(context, app, soloMode, profiles, form);
    DialogLifecycleHelper.showValidated(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle(soloMode ? "New 1P Solo TPA Session" : "New 2P 1v1 TPA Session")
            .setView(scroll)
            .setPositiveButton("Start", null)
            .setNegativeButton("Cancel", null)
            .create(),
        () -> startSession(context, app, fields, onCreated));
  }

  private static SetupForm buildSetupForm(
      Context context,
      BilliardToolBoxApp app,
      boolean soloMode,
      List<PlayerProfile> profiles,
      LinearLayout form) {
    EditText discInput = UiSupport.makeInput(context, "Discipline label", "9-Ball Practice");
    Spinner tableSpinner = UiSupport.makeSpinner(context, List.of(TableSize.values()));
    tableSpinner.setSelection(app.settings().defaultTableSize().ordinal());
    boolean allowGeneric = !soloMode;
    List<String> profNames = buildProfileLabels(profiles, allowGeneric);
    Spinner p1Spinner = UiSupport.makeSpinner(context, profNames);
    Spinner p2Spinner = UiSupport.makeSpinner(context, profNames);
    EditText p1Name = UiSupport.makeInput(context, "Player 1 Name", "Player 1");
    EditText p2Name = UiSupport.makeInput(context, "Player 2 Name", "Player 2");
    String[] p1Id = {null};
    String[] p2Id = {null};
    bindProfileSpinner(p1Spinner, p1Name, profiles, p1Id, allowGeneric);
    bindProfileSpinner(p2Spinner, p2Name, profiles, p2Id, allowGeneric);
    if (!profiles.isEmpty()) {
      p1Spinner.setSelection(allowGeneric ? 2 : 1);
    }
    SetupForm fields =
        new SetupForm(
            soloMode,
            discInput,
            tableSpinner,
            p1Id,
            p2Id,
            p1Name,
            p2Name,
            UiSupport.makeSpinner(context, List.of("Player 1 Breaks 1st", "Player 2 Breaks 1st")),
            UiSupport.makeNumberInput(context, "Optional Race Target (blank = open)", ""),
            new LocalDate[] {LocalDate.now(app.clock())},
            UiSupport.makeInput(context, "Session notes", ""));
    attachSetupFields(context, form, fields, new Spinner[] {p1Spinner, p2Spinner});
    return fields;
  }

  private static void attachSetupFields(
      Context context, LinearLayout form, SetupForm f, Spinner[] profileSpinners) {
    UiSupport.addLabeledField(form, context, "Discipline Label", f.discInput());
    UiSupport.addLabeledField(form, context, "Table Size", f.tableSpinner());
    UiSupport.addLabeledField(form, context, "Player 1 Profile (Optional)", profileSpinners[0]);
    UiSupport.addLabeledField(form, context, "Player 1 Name", f.p1Name());
    if (!f.soloMode()) {
      UiSupport.addLabeledField(form, context, "Player 2 Profile (Optional)", profileSpinners[1]);
      UiSupport.addLabeledField(form, context, "Player 2 Name", f.p2Name());
      UiSupport.addLabeledField(form, context, "Starting Breaker", f.starterSpinner());
    }
    UiSupport.addLabeledField(
        form, context, "Race-to Target Racks (Optional)", f.raceTargetInput());
    form.addView(UiSupport.makeDateButton(context, f.date()[0], d -> f.date()[0] = d));
    UiSupport.addLabeledField(form, context, "Session Notes (Optional)", f.notes());
  }

  private static boolean startSession(
      Context context, BilliardToolBoxApp app, SetupForm f, Runnable onCreated) {
    try {
      int starter = f.soloMode() ? 1 : f.starterSpinner().getSelectedItemPosition() + 1;
      Integer raceTarget = parseOptionalPositive(f.raceTargetInput().getText().toString());
      app.tpaService()
          .startSession(
              new TpaSessionService.TpaSetupRequest(
                  f.soloMode(),
                  f.discInput().getText().toString(),
                  (TableSize) f.tableSpinner().getSelectedItem(),
                  f.p1ProfileId()[0],
                  f.soloMode() ? null : f.p2ProfileId()[0],
                  f.p1Name().getText().toString(),
                  f.soloMode() ? "" : f.p2Name().getText().toString(),
                  starter,
                  raceTarget,
                  f.date()[0],
                  f.notes().getText().toString()));
      onCreated.run();
      return true;
    } catch (Exception ex) {
      UiSupport.showError(context, "Unable to Start TPA Session", ex);
      return false;
    }
  }

  static void showSaveDialog(
      Context context, BilliardToolBoxApp app, TpaMatchRecord session, Runnable onSaved) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(col);
    LocalDate[] date = {session.sessionDate()};
    col.addView(UiSupport.makeDateButton(context, date[0], d -> date[0] = d));
    EditText notes = UiSupport.makeInput(context, "Session notes", session.notes());
    UiSupport.addLabeledField(col, context, "Session Notes", notes);

    boolean openEnded = session.raceTarget() == null;
    MaterialAlertDialogBuilder builder =
        new MaterialAlertDialogBuilder(context)
            .setTitle("Archive TPA Session")
            .setView(scroll)
            .setNegativeButton("Cancel", null);
    if (openEnded || session.completed()) {
      builder.setPositiveButton("Save Completed", null);
    }
    if (openEnded || !session.completed()) {
      builder.setNeutralButton("Save Early", null);
    }
    androidx.appcompat.app.AlertDialog dialog =
        DialogLifecycleHelper.showTracked(context, builder.create());
    wireSaveButtons(dialog, context, app, new Object[] {date, notes}, onSaved);
  }

  private static void wireSaveButtons(
      androidx.appcompat.app.AlertDialog dialog,
      Context context,
      BilliardToolBoxApp app,
      Object[] inputs,
      Runnable onSaved) {
    LocalDate[] date = (LocalDate[]) inputs[0];
    EditText notes = (EditText) inputs[1];
    bindButton(
        dialog,
        android.content.DialogInterface.BUTTON_POSITIVE,
        () ->
            archiveAndClose(
                dialog,
                context,
                app,
                new ArchiveInput(false, date[0], notes.getText().toString()),
                onSaved));
    bindButton(
        dialog,
        android.content.DialogInterface.BUTTON_NEUTRAL,
        () ->
            archiveAndClose(
                dialog,
                context,
                app,
                new ArchiveInput(true, date[0], notes.getText().toString()),
                onSaved));
  }

  private static void bindButton(
      androidx.appcompat.app.AlertDialog dialog, int which, Runnable onClick) {
    android.widget.Button btn = dialog.getButton(which);
    if (btn != null) {
      btn.setOnClickListener(v -> onClick.run());
    }
  }

  private static void archiveAndClose(
      androidx.appcompat.app.AlertDialog dialog,
      Context context,
      BilliardToolBoxApp app,
      ArchiveInput in,
      Runnable onSaved) {
    if (archiveSession(context, app, in, onSaved)) {
      dialog.dismiss();
    }
  }

  private static boolean archiveSession(
      Context context, BilliardToolBoxApp app, ArchiveInput in, Runnable onSaved) {
    try {
      app.tpaService().saveAndArchive(in.endedEarly(), in.date(), in.notes());
      onSaved.run();
      UiSupport.showToast(
          context, in.endedEarly() ? "Saved early TPA session" : "Saved TPA session to history");
      return true;
    } catch (Exception ex) {
      UiSupport.showError(context, "Save Failed", ex);
      return false;
    }
  }

  private static List<String> buildProfileLabels(
      List<PlayerProfile> profiles, boolean includeGeneric) {
    List<String> profNames = new ArrayList<>();
    profNames.add("(Custom Player)");
    if (includeGeneric) {
      profNames.add("Generic (Untracked Opponent)");
    }
    for (PlayerProfile p : profiles) {
      profNames.add(p.name());
    }
    return profNames;
  }

  private static void bindProfileSpinner(
      Spinner spinner,
      EditText nameInput,
      List<PlayerProfile> profiles,
      String[] idRef,
      boolean includeGeneric) {
    boolean[] flags = {false, includeGeneric};
    int[] ignoreNextPos = {-1};
    spinner.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          @Override
          public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
            if (ignoreNextPos[0] == pos) {
              ignoreNextPos[0] = -1;
              return;
            }
            ignoreNextPos[0] = -1;
            applyProfileSelection(pos, profiles, nameInput, idRef, flags);
          }

          @Override
          public void onNothingSelected(AdapterView<?> parent) {}
        });
    attachManualNameReset(spinner, nameInput, idRef, flags, ignoreNextPos);
  }

  private static void applyProfileSelection(
      int pos, List<PlayerProfile> profiles, EditText nameInput, String[] idRef, boolean[] flags) {
    boolean includeGeneric = flags[1];
    if (pos <= 0) {
      idRef[0] = null;
      return;
    }
    flags[0] = true;
    if (includeGeneric && pos == 1) {
      idRef[0] = ToolboxConstants.GENERIC_PLAYER_ID;
      nameInput.setText(ToolboxConstants.GENERIC_PLAYER_NAME);
    } else {
      PlayerProfile p = profiles.get(pos - (includeGeneric ? 2 : 1));
      idRef[0] = p.id();
      nameInput.setText(p.name());
    }
    flags[0] = false;
  }

  private static void attachManualNameReset(
      Spinner spinner,
      EditText nameInput,
      String[] idRef,
      boolean[] writingText,
      int[] ignoreNextPos) {
    nameInput.addTextChangedListener(
        new TextWatcher() {
          @Override
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          @Override
          public void onTextChanged(CharSequence s, int start, int before, int count) {
            if (!writingText[0]) {
              idRef[0] = null;
              if (spinner.getSelectedItemPosition() != 0) {
                ignoreNextPos[0] = 0;
                spinner.setSelection(0, false);
              }
            }
          }

          @Override
          public void afterTextChanged(Editable s) {}
        });
  }

  private static Integer parseOptionalPositive(String raw) {
    String trimmed = raw == null ? "" : raw.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    int parsed = Integer.parseInt(trimmed);
    if (parsed < 1) {
      throw new IllegalArgumentException("Race target must be at least 1");
    }
    return parsed;
  }

  private static List<PlayerProfile> loadProfilesQuietly(BilliardToolBoxApp app) {
    try {
      return app.playerService().listProfiles();
    } catch (IOException ex) {
      return List.of();
    }
  }
}
