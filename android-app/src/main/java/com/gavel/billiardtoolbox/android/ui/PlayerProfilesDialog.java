/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;

/** Saved Player Profiles CRUD dialog with confirmation-guarded deletion and live refresh. */
public final class PlayerProfilesDialog {

  private record ProfileForm(EditText name, EditText sl8, EditText sl9, CheckBox primary) {}

  private PlayerProfilesDialog() {}

  public static void show(Context context, BilliardToolBoxApp app, Runnable onChanged) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout root = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    root.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(root);

    LinearLayout list = UiSupport.makeColumn(context);
    Runnable[] reloadRef = new Runnable[1];
    Runnable notify =
        () -> {
          reloadRef[0].run();
          if (onChanged != null) {
            onChanged.run();
          }
        };
    reloadRef[0] = () -> populateList(context, app, list, notify);

    root.addView(
        UiSupport.makePrimaryButton(
            context, "+ Add Player Profile", v -> showEditDialog(context, app, null, notify)));
    root.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    root.addView(list);
    reloadRef[0].run();

    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Saved Player Profiles")
            .setView(scroll)
            .setPositiveButton("Close", null)
            .create());
  }

  private static void populateList(
      Context context, BilliardToolBoxApp app, LinearLayout list, Runnable onChanged) {
    list.removeAllViews();
    try {
      List<PlayerProfile> profiles = app.playerService().listProfiles();
      if (profiles.isEmpty()) {
        list.addView(UiSupport.makeMutedText(context, "No saved player profiles yet."));
        return;
      }
      for (PlayerProfile profile : profiles) {
        list.addView(buildProfileCard(context, app, profile, onChanged));
      }
    } catch (Exception ex) {
      list.addView(UiSupport.makeMutedText(context, "Error: " + ex.getMessage()));
    }
  }

  private static LinearLayout buildProfileCard(
      Context context, BilliardToolBoxApp app, PlayerProfile p, Runnable onChanged) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(
        UiSupport.makeBodyText(
            context,
            p.name()
                + (p.primaryUser() ? " (Primary User)" : "")
                + "  |  8-Ball SL "
                + p.eightBallSl()
                + "  |  9-Ball SL "
                + p.nineBallSl()));
    LinearLayout row = UiSupport.makeRow(context);
    row.addView(
        UiSupport.makeSmallButton(context, "Edit", v -> showEditDialog(context, app, p, onChanged)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    row.addView(
        TpaUiWidgets.makeDangerSmallButton(
            context,
            "Delete",
            v ->
                UiSupport.confirmDelete(
                    context,
                    "Delete Player Profile?",
                    "Delete \"" + p.name() + "\"? Historical matches will retain the saved name.",
                    () -> deleteProfile(context, app, p.id(), onChanged))),
        UiSupport.weightedParams(context, 0));
    card.addView(row);
    return card;
  }

  private static void deleteProfile(
      Context context, BilliardToolBoxApp app, String id, Runnable onChanged) {
    try {
      app.playerService().deleteProfile(id);
      onChanged.run();
      UiSupport.showToast(context, "Deleted profile");
    } catch (Exception ex) {
      UiSupport.showError(context, "Delete Failed", ex);
    }
  }

  private static void showEditDialog(
      Context context, BilliardToolBoxApp app, PlayerProfile existing, Runnable onDone) {
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);

    EditText name =
        UiSupport.makeInput(context, "Player Name", existing == null ? "" : existing.name());
    String defaultSl = String.valueOf(ToolboxConstants.DEFAULT_APA_START_SL);
    EditText sl8 =
        UiSupport.makeNumberInput(
            context,
            "APA 8-Ball SL (2-7)",
            existing == null ? defaultSl : String.valueOf(existing.eightBallSl()));
    EditText sl9 =
        UiSupport.makeNumberInput(
            context,
            "APA 9-Ball SL (1-9)",
            existing == null ? defaultSl : String.valueOf(existing.nineBallSl()));
    CheckBox primary = new CheckBox(context);
    primary.setText(R.string.pref_primary_user);
    primary.setChecked(existing != null && existing.primaryUser());

    UiSupport.addLabeledField(col, context, "Player Name", name);
    UiSupport.addLabeledField(col, context, "APA 8-Ball SL (2-7)", sl8);
    UiSupport.addLabeledField(col, context, "APA 9-Ball SL (1-9)", sl9);
    col.addView(primary);

    ProfileForm form = new ProfileForm(name, sl8, sl9, primary);
    ScrollView scroll = new ScrollView(context);
    scroll.addView(col);
    DialogLifecycleHelper.showValidated(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle(existing == null ? "Add Player Profile" : "Edit Player Profile")
            .setView(scroll)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create(),
        () -> saveProfile(context, app, existing, form, onDone));
  }

  private static boolean saveProfile(
      Context context,
      BilliardToolBoxApp app,
      PlayerProfile existing,
      ProfileForm form,
      Runnable onDone) {
    try {
      int s8 = Integer.parseInt(form.sl8().getText().toString().trim());
      int s9 = Integer.parseInt(form.sl9().getText().toString().trim());
      String name = form.name().getText().toString();
      if (existing == null) {
        app.playerService().createProfile(name, s8, s9, form.primary().isChecked());
      } else {
        app.playerService().updateProfile(existing.id(), name, s8, s9, form.primary().isChecked());
      }
      onDone.run();
      UiSupport.showToast(context, "Saved player profile");
      return true;
    } catch (Exception ex) {
      UiSupport.showError(context, "Invalid Profile", ex);
      return false;
    }
  }
}
