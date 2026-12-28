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
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.BreakControl;
import com.gavel.billiardtoolbox.core.model.BreakLogEntry;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.PlayerSlot;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.service.BreakLogService;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Form dialogs for logging new Break shots (with Profile &amp; Match linking) and editing dates.
 */
final class BreakLogFormDialog {

  private record BreakForm(
      String linkedMatchId,
      String[] profileId,
      EditText playerInput,
      Spinner discSpinner,
      Spinner tableSpinner,
      EditText ballsInput,
      Spinner controlSpinner,
      CheckBox moneyCheck,
      LocalDate[] date,
      EditText notes) {}

  private BreakLogFormDialog() {}

  static void showLogDialog(
      Context context, BilliardToolBoxApp app, MatchRecord activeMatch, Runnable onSaved) {
    List<PlayerProfile> profiles = loadProfilesQuietly(app);
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(col);

    BreakForm form = buildForm(context, app, activeMatch, profiles, col);
    DialogLifecycleHelper.showValidated(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Log Break Shot")
            .setView(scroll)
            .setPositiveButton("Save Break", null)
            .setNegativeButton("Cancel", null)
            .create(),
        () -> saveBreak(context, app, form, onSaved));
  }

  private static BreakForm buildForm(
      Context context,
      BilliardToolBoxApp app,
      MatchRecord activeMatch,
      List<PlayerProfile> profiles,
      LinearLayout col) {
    String[] linkedProfileId = {resolveBreakerProfileId(activeMatch, profiles)};
    Spinner profileSpinner = buildProfileSpinner(context, profiles);
    EditText playerInput =
        UiSupport.makeInput(context, "Player Name", resolveBreakerName(activeMatch, profiles));
    wireProfileBinding(profileSpinner, playerInput, profiles, linkedProfileId);

    Spinner discSpinner = UiSupport.makeSpinner(context, List.of(Discipline.values()));
    discSpinner.setSelection(
        (activeMatch != null ? activeMatch.discipline() : Discipline.APA_NINE_BALL).ordinal());
    Spinner tableSpinner = UiSupport.makeSpinner(context, List.of(TableSize.values()));
    TableSize defaultTable =
        activeMatch != null && activeMatch.tableSize() != null
            ? activeMatch.tableSize()
            : app.settings().defaultTableSize();
    tableSpinner.setSelection(defaultTable.ordinal());

    CheckBox moneyCheck = new CheckBox(context);
    moneyCheck.setText(R.string.break_instant_win);
    BreakForm form =
        new BreakForm(
            activeMatch == null ? null : activeMatch.id(),
            linkedProfileId,
            playerInput,
            discSpinner,
            tableSpinner,
            UiSupport.makeNumberInput(context, "Balls pocketed on break", "1"),
            UiSupport.makeSpinner(context, List.of(BreakControl.values())),
            moneyCheck,
            new LocalDate[] {
              activeMatch != null ? activeMatch.sessionDate() : LocalDate.now(app.clock())
            },
            UiSupport.makeInput(context, "Notes", ""));
    attachFormFields(context, col, profileSpinner, form);
    return form;
  }

  private static void attachFormFields(
      Context context, LinearLayout col, Spinner profileSpinner, BreakForm f) {
    UiSupport.addLabeledField(col, context, "Saved Player Profile (Optional)", profileSpinner);
    UiSupport.addLabeledField(col, context, "Player Name", f.playerInput());
    UiSupport.addLabeledField(col, context, "Discipline", f.discSpinner());
    UiSupport.addLabeledField(col, context, "Table Size", f.tableSpinner());
    UiSupport.addLabeledField(col, context, "Balls Pocketed on Break", f.ballsInput());
    UiSupport.addLabeledField(col, context, "Cue Ball Control", f.controlSpinner());
    col.addView(f.moneyCheck());
    col.addView(UiSupport.makeDateButton(context, f.date()[0], d -> f.date()[0] = d));
    UiSupport.addLabeledField(col, context, "Notes (Optional)", f.notes());
  }

  private static boolean saveBreak(
      Context context, BilliardToolBoxApp app, BreakForm f, Runnable onSaved) {
    try {
      int made = Integer.parseInt(f.ballsInput().getText().toString().trim());
      app.breakLogService()
          .logBreak(
              new BreakLogService.BreakLogRequest(
                  f.linkedMatchId(),
                  f.profileId()[0],
                  f.playerInput().getText().toString(),
                  (Discipline) f.discSpinner().getSelectedItem(),
                  (TableSize) f.tableSpinner().getSelectedItem(),
                  made,
                  f.moneyCheck().isChecked(),
                  (BreakControl) f.controlSpinner().getSelectedItem(),
                  f.notes().getText().toString(),
                  f.date()[0]));
      UiSupport.showToast(context, "Break shot logged");
      if (onSaved != null) {
        onSaved.run();
      }
      return true;
    } catch (Exception ex) {
      UiSupport.showError(context, "Invalid Break Entry", ex);
      return false;
    }
  }

  static void showEditDateDialog(
      Context context, BilliardToolBoxApp app, BreakLogEntry entry, Runnable refreshAll) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(col);
    LocalDate[] date = {entry.sessionDate()};
    col.addView(UiSupport.makeDateButton(context, date[0], d -> date[0] = d));
    EditText notes = UiSupport.makeInput(context, "Break notes", entry.notes());
    UiSupport.addLabeledField(col, context, "Notes", notes);
    DialogLifecycleHelper.showValidated(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Edit Break Date & Notes")
            .setView(scroll)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create(),
        () -> {
          try {
            app.breakLogService().updateMetadata(entry.id(), date[0], notes.getText().toString());
            refreshAll.run();
            UiSupport.showToast(context, "Updated break entry");
            return true;
          } catch (Exception ex) {
            UiSupport.showError(context, "Update Failed", ex);
            return false;
          }
        });
  }

  private static Spinner buildProfileSpinner(Context context, List<PlayerProfile> profiles) {
    List<String> labels = new ArrayList<>();
    labels.add("(Custom Player)");
    for (PlayerProfile p : profiles) {
      labels.add(p.name());
    }
    return UiSupport.makeSpinner(context, labels);
  }

  private static void wireProfileBinding(
      Spinner spinner, EditText input, List<PlayerProfile> profiles, String[] linkedId) {
    boolean[] writingText = {false};
    int[] ignoreNextPos = {-1};
    int initialPos = findProfilePosition(profiles, linkedId[0]);
    if (initialPos > 0) {
      ignoreNextPos[0] = initialPos;
      spinner.setSelection(initialPos, false);
    }
    spinner.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          @Override
          public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
            if (ignoreNextPos[0] == pos) {
              ignoreNextPos[0] = -1;
              return;
            }
            ignoreNextPos[0] = -1;
            applyProfileSelection(pos, profiles, input, linkedId, writingText);
          }

          @Override
          public void onNothingSelected(AdapterView<?> parent) {}
        });
    attachManualNameReset(spinner, input, linkedId, writingText, ignoreNextPos);
  }

  private static void applyProfileSelection(
      int pos,
      List<PlayerProfile> profiles,
      EditText input,
      String[] linkedId,
      boolean[] writingText) {
    if (pos <= 0) {
      linkedId[0] = null;
      return;
    }
    PlayerProfile prof = profiles.get(pos - 1);
    linkedId[0] = prof.id();
    writingText[0] = true;
    input.setText(prof.name());
    writingText[0] = false;
  }

  private static void attachManualNameReset(
      Spinner spinner,
      EditText input,
      String[] linkedId,
      boolean[] writingText,
      int[] ignoreNextPos) {
    input.addTextChangedListener(
        new TextWatcher() {
          @Override
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          @Override
          public void onTextChanged(CharSequence s, int start, int before, int count) {
            if (!writingText[0]) {
              linkedId[0] = null;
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

  private static int findProfilePosition(List<PlayerProfile> profiles, String id) {
    if (id == null) {
      return 0;
    }
    for (int i = 0; i < profiles.size(); i++) {
      if (profiles.get(i).id().equals(id)) {
        return i + 1;
      }
    }
    return 0;
  }

  private static String resolveBreakerProfileId(MatchRecord m, List<PlayerProfile> profiles) {
    PlayerSlot slot = resolveNonGenericSlot(m);
    if (slot != null) {
      return slot.profileId();
    }
    return profiles.isEmpty() ? null : profiles.get(0).id();
  }

  private static String resolveBreakerName(MatchRecord m, List<PlayerProfile> profiles) {
    PlayerSlot slot = resolveNonGenericSlot(m);
    if (slot != null) {
      return slot.name();
    }
    return profiles.isEmpty() ? "Player 1" : profiles.get(0).name();
  }

  private static PlayerSlot resolveNonGenericSlot(MatchRecord m) {
    if (m == null) {
      return null;
    }
    boolean p2Breaker = m.breakerPlayer() == 2 && m.discipline() != Discipline.PLAY_THE_GHOST;
    PlayerSlot primary = p2Breaker ? m.playerTwo() : m.playerOne();
    if (!PlayerProfile.isGenericId(primary.profileId())) {
      return primary;
    }
    if (m.discipline() != Discipline.PLAY_THE_GHOST) {
      PlayerSlot other = p2Breaker ? m.playerOne() : m.playerTwo();
      if (!PlayerProfile.isGenericId(other.profileId())) {
        return other;
      }
    }
    return null;
  }

  private static List<PlayerProfile> loadProfilesQuietly(BilliardToolBoxApp app) {
    try {
      return app.playerService().listProfiles();
    } catch (IOException ex) {
      return List.of();
    }
  }
}
