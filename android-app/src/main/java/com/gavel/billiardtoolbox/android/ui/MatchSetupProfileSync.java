/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.Spinner;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import java.util.List;

/** Profile-spinner, skill-level sync, and race-free player-swap helper for MatchSetupDialog. */
final class MatchSetupProfileSync {

  static final int GENERIC_POSITION = 1;
  static final int FIRST_SAVED_POSITION = 2;
  private static final int SL2_EDIT_INDEX = 3;

  static final class SyncState {
    boolean writingText;
    boolean p1AllowsGeneric = true;
    final int[] ignoreNextPos = {-1, -1};
  }

  record ProfileBinding(
      int slotIndex,
      Spinner spinner,
      EditText nameInput,
      EditText slInput,
      Spinner discSpinner,
      List<PlayerProfile> profiles,
      String[] idRef,
      SyncState sync) {}

  record GenericToggle(
      Spinner spinner,
      EditText nameInput,
      List<PlayerProfile> profiles,
      String[] idRef,
      SyncState sync) {}

  private MatchSetupProfileSync() {}

  static void wire(ProfileBinding b) {
    wireSpinnerSelection(b);
    wireManualNameUnlink(b);
  }

  private static void wireSpinnerSelection(ProfileBinding b) {
    b.spinner()
        .setOnItemSelectedListener(
            new AdapterView.OnItemSelectedListener() {
              @Override
              public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                int slot = b.slotIndex();
                if (b.sync().ignoreNextPos[slot] == pos) {
                  b.sync().ignoreNextPos[slot] = -1;
                  return;
                }
                b.sync().ignoreNextPos[slot] = -1;
                applySelectedProfile(b, pos);
              }

              @Override
              public void onNothingSelected(AdapterView<?> parent) {}
            });
  }

  private static void applySelectedProfile(ProfileBinding b, int pos) {
    if (pos <= 0) {
      b.idRef()[0] = null;
      return;
    }
    boolean allowGeneric = b.slotIndex() != 0 || b.sync().p1AllowsGeneric;
    if (allowGeneric && pos == GENERIC_POSITION) {
      b.idRef()[0] = ToolboxConstants.GENERIC_PLAYER_ID;
      b.sync().writingText = true;
      b.nameInput().setText(ToolboxConstants.GENERIC_PLAYER_NAME);
      b.sync().writingText = false;
      return;
    }
    int firstSaved = allowGeneric ? FIRST_SAVED_POSITION : 1;
    PlayerProfile prof = b.profiles().get(pos - firstSaved);
    b.idRef()[0] = prof.id();
    b.sync().writingText = true;
    b.nameInput().setText(prof.name());
    Discipline d = (Discipline) b.discSpinner().getSelectedItem();
    int sl = d == Discipline.APA_NINE_BALL ? prof.nineBallSl() : prof.eightBallSl();
    b.slInput().setText(String.valueOf(sl));
    b.sync().writingText = false;
  }

  static void setPlayerOneGenericAllowed(
      GenericToggle target, boolean allowGeneric, List<String> labels) {
    SyncState sync = target.sync();
    if (sync.p1AllowsGeneric == allowGeneric) {
      return;
    }
    sync.p1AllowsGeneric = allowGeneric;
    if (!allowGeneric && PlayerProfile.isGenericId(target.idRef()[0])) {
      target.idRef()[0] = null;
      sync.writingText = true;
      target.nameInput().setText(R.string.default_player_one_name);
      sync.writingText = false;
    }
    int targetPos = resolveSpinnerPosition(target.profiles(), target.idRef()[0], allowGeneric);
    android.widget.ArrayAdapter<String> adapter =
        new android.widget.ArrayAdapter<>(
            target.spinner().getContext(), android.R.layout.simple_spinner_item, labels);
    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    sync.ignoreNextPos[0] = targetPos;
    target.spinner().setAdapter(adapter);
    target.spinner().setSelection(targetPos);
  }

  private static int resolveSpinnerPosition(
      List<PlayerProfile> profiles, String profileId, boolean allowGeneric) {
    if (profileId == null) {
      return 0;
    }
    if (allowGeneric && PlayerProfile.isGenericId(profileId)) {
      return GENERIC_POSITION;
    }
    int firstSaved = allowGeneric ? FIRST_SAVED_POSITION : 1;
    for (int i = 0; i < profiles.size(); i++) {
      if (profiles.get(i).id().equals(profileId)) {
        return firstSaved + i;
      }
    }
    return 0;
  }

  private static void wireManualNameUnlink(ProfileBinding b) {
    b.nameInput()
        .addTextChangedListener(
            new TextWatcher() {
              @Override
              public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

              @Override
              public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!b.sync().writingText) {
                  b.idRef()[0] = null;
                  selectSilently(b.spinner(), 0, b.sync(), b.slotIndex());
                }
              }

              @Override
              public void afterTextChanged(Editable s) {}
            });
  }

  static void swap(
      Spinner[] spinners, EditText[] edits, String[] p1Id, String[] p2Id, SyncState sync) {
    sync.writingText = true;
    int idx1 = spinners[0].getSelectedItemPosition();
    int idx2 = spinners[1].getSelectedItemPosition();
    String n1 = edits[0].getText().toString();
    String n2 = edits[1].getText().toString();
    String s1 = edits[2].getText().toString();
    String s2 = edits[SL2_EDIT_INDEX].getText().toString();
    String id1 = p1Id[0];
    p1Id[0] = p2Id[0];
    p2Id[0] = id1;
    selectSilently(spinners[0], idx2, sync, 0);
    selectSilently(spinners[1], idx1, sync, 1);
    edits[0].setText(n2);
    edits[1].setText(n1);
    edits[2].setText(s2);
    edits[SL2_EDIT_INDEX].setText(s1);
    sync.writingText = false;
  }

  private static void selectSilently(Spinner spinner, int targetPos, SyncState sync, int slot) {
    if (spinner.getSelectedItemPosition() != targetPos) {
      sync.ignoreNextPos[slot] = targetPos;
      spinner.setSelection(targetPos, false);
    }
  }

  static void syncSkillForProfile(
      Discipline disc, List<PlayerProfile> profiles, String profileId, EditText slInput) {
    if (profileId == null || disc == Discipline.PLAY_THE_GHOST) {
      return;
    }
    for (PlayerProfile p : profiles) {
      if (p.id().equals(profileId)) {
        int sl = disc == Discipline.APA_NINE_BALL ? p.nineBallSl() : p.eightBallSl();
        slInput.setText(String.valueOf(sl));
        return;
      }
    }
  }
}
