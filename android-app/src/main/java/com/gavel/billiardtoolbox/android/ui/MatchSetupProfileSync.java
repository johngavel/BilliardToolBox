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
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import java.util.List;

/** Profile-spinner, skill-level sync, and player-swap helper for {@link MatchSetupDialog}. */
final class MatchSetupProfileSync {

  private static final int SL2_EDIT_INDEX = 3;

  record ProfileBinding(
      Spinner spinner,
      EditText nameInput,
      EditText slInput,
      Spinner discSpinner,
      List<PlayerProfile> profiles,
      String[] idRef,
      boolean[] suppress) {}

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
                if (b.suppress()[0]) {
                  return;
                }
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
    PlayerProfile prof = b.profiles().get(pos - 1);
    b.idRef()[0] = prof.id();
    b.suppress()[0] = true;
    b.nameInput().setText(prof.name());
    Discipline d = (Discipline) b.discSpinner().getSelectedItem();
    int sl = d == Discipline.APA_NINE_BALL ? prof.nineBallSl() : prof.eightBallSl();
    b.slInput().setText(String.valueOf(sl));
    b.suppress()[0] = false;
  }

  private static void wireManualNameUnlink(ProfileBinding b) {
    b.nameInput()
        .addTextChangedListener(
            new TextWatcher() {
              @Override
              public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

              @Override
              public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!b.suppress()[0]) {
                  b.idRef()[0] = null;
                }
              }

              @Override
              public void afterTextChanged(Editable s) {}
            });
  }

  static void swap(
      Spinner[] spinners, EditText[] edits, String[] p1Id, String[] p2Id, boolean[] suppress) {
    suppress[0] = true;
    int idx1 = spinners[0].getSelectedItemPosition();
    int idx2 = spinners[1].getSelectedItemPosition();
    String n1 = edits[0].getText().toString();
    String n2 = edits[1].getText().toString();
    String s1 = edits[2].getText().toString();
    String s2 = edits[SL2_EDIT_INDEX].getText().toString();
    String id1 = p1Id[0];
    p1Id[0] = p2Id[0];
    p2Id[0] = id1;
    spinners[0].setSelection(idx2, false);
    spinners[1].setSelection(idx1, false);
    edits[0].setText(n2);
    edits[1].setText(n1);
    edits[2].setText(s2);
    edits[SL2_EDIT_INDEX].setText(s1);
    spinners[0].post(() -> suppress[0] = false);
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
