/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.view.View;
import android.widget.Spinner;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.core.model.TpaEndCategory;
import com.gavel.billiardtoolbox.core.model.TpaFoulCategory;
import com.gavel.billiardtoolbox.core.model.TpaInningEntry;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;

/** Shared helpers for Combined and Standalone Accu-Stats TPA turn-entry cards. */
final class TpaCardSupport {

  static final List<String> FOUL_LABELS =
      List.of("No Foul", "Pocket / Scratch Foul (P)", "No-Hit Foul (N)");

  private TpaCardSupport() {}

  static TpaFoulCategory selectedFoul(Spinner spinner, TpaEndCategory endCat, boolean rackWon) {
    if (rackWon) {
      return TpaFoulCategory.NONE;
    }
    int pos = spinner.getSelectedItemPosition();
    if (pos == 1) {
      return TpaFoulCategory.POCKET_FOUL;
    }
    if (pos == 2) {
      return TpaFoulCategory.NO_HIT_FOUL;
    }
    return endCat == TpaEndCategory.NONE ? TpaFoulCategory.POCKET_FOUL : TpaFoulCategory.NONE;
  }

  static void setEnabledDimmed(View view, boolean enabled) {
    view.setEnabled(enabled);
    view.setAlpha(enabled ? 1.0f : UiSupport.DISABLED_ALPHA);
  }

  static boolean isStandaloneBreakTurn(TpaMatchRecord session) {
    List<TpaInningEntry> innings = session.innings();
    return innings.isEmpty()
        || innings.get(innings.size() - 1).rackNumber() != session.currentRackNumber();
  }

  static void showModifiersHelp(Context context) {
    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle(R.string.tpa_modifiers_help_title)
            .setMessage(R.string.tpa_modifiers_help_body)
            .setPositiveButton("Got It", null)
            .create());
  }
}
