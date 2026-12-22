/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.content.Intent;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.BuildInfo;
import com.gavel.billiardtoolbox.core.model.AppSettings;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.model.StartupTab;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ThemePreference;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;
import java.util.function.BiConsumer;

/** Settings, Saved Player Profiles CRUD, Backup/Restore triggers, Clear Data, and About dialogs. */
public final class SettingsAndAboutDialogs {

  private SettingsAndAboutDialogs() {}

  public static void showSettingsDialog(
      Context context,
      BilliardToolBoxApp app,
      BiConsumer<String, String> exportHandler,
      Runnable triggerRestorePicker,
      Runnable onSettingsChanged) {
    AppSettings current = app.settings();
    ShotClockConfig clockCfg = current.shotClockConfig();
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    col.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    scroll.addView(col);

    Spinner themeSpinner = UiSupport.makeSpinner(context, List.of(ThemePreference.values()));
    themeSpinner.setSelection(current.themePreference().ordinal());
    Spinner startupSpinner = UiSupport.makeSpinner(context, List.of(StartupTab.values()));
    startupSpinner.setSelection(current.defaultStartupTab().ordinal());
    Spinner tableSpinner = UiSupport.makeSpinner(context, List.of(TableSize.values()));
    tableSpinner.setSelection(current.defaultTableSize().ordinal());

    CheckBox keepAwake = new CheckBox(context);
    keepAwake.setText(R.string.pref_keep_screen_on);
    keepAwake.setChecked(current.keepScreenOn());

    EditText defaultShot =
        UiSupport.makeNumberInput(
            context, "Default shot seconds", String.valueOf(clockCfg.defaultShotSeconds()));
    CheckBox autoReset = new CheckBox(context);
    autoReset.setText(R.string.pref_auto_reset_clock);
    autoReset.setChecked(clockCfg.autoResetOnTurnChange());
    CheckBox unlimitedExt = new CheckBox(context);
    unlimitedExt.setText(R.string.pref_unlimited_ext);
    unlimitedExt.setChecked(clockCfg.unlimitedPracticeExtensions());
    CheckBox soundCheck = new CheckBox(context);
    soundCheck.setText(R.string.pref_sound_cues);
    soundCheck.setChecked(clockCfg.soundEnabled());
    CheckBox hapticCheck = new CheckBox(context);
    hapticCheck.setText(R.string.pref_haptic_cues);
    hapticCheck.setChecked(clockCfg.hapticEnabled());

    col.addView(UiSupport.makeMutedText(context, "Theme"));
    col.addView(themeSpinner);
    col.addView(UiSupport.makeMutedText(context, "Startup Tab"));
    col.addView(startupSpinner);
    col.addView(UiSupport.makeMutedText(context, "Default Table Size"));
    col.addView(tableSpinner);
    col.addView(keepAwake);
    col.addView(UiSupport.makeMutedText(context, "Default Shot Clock (sec)"));
    col.addView(defaultShot);
    col.addView(autoReset);
    col.addView(unlimitedExt);
    col.addView(soundCheck);
    col.addView(hapticCheck);
    col.addView(UiSupport.verticalSpacer(context, 8));

    col.addView(
        UiSupport.makeSecondaryButton(
            context, "Manage Saved Player Profiles", v -> showPlayerProfilesDialog(context, app)));
    col.addView(UiSupport.verticalSpacer(context, 6));
    LinearLayout backupRow = UiSupport.makeRow(context);
    backupRow.addView(
        UiSupport.makeSmallButton(
            context,
            "Backup JSON",
            v -> {
              try {
                exportHandler.accept(
                    "billiardtoolbox-backup.json", app.backupService().exportBackupJson());
              } catch (Exception ex) {
                UiSupport.showError(context, "Backup Export Failed", ex);
              }
            }),
        UiSupport.weightedParams(context, 4));
    backupRow.addView(
        UiSupport.makeSmallButton(context, "Restore JSON", v -> triggerRestorePicker.run()),
        UiSupport.weightedParams(context, 0));
    col.addView(backupRow);
    col.addView(UiSupport.verticalSpacer(context, 6));
    col.addView(
        UiSupport.makeSmallButton(
            context,
            "Clear All Local Data",
            v -> confirmClearAll(context, app, onSettingsChanged)));

    new MaterialAlertDialogBuilder(context)
        .setTitle("Settings & Local Backup")
        .setView(scroll)
        .setPositiveButton(
            "Save Settings",
            (d, w) -> {
              try {
                int shotSec = Integer.parseInt(defaultShot.getText().toString().trim());
                ShotClockConfig nextClock =
                    new ShotClockConfig(
                        shotSec,
                        clockCfg.timeoutSeconds(),
                        clockCfg.extensionSeconds(),
                        unlimitedExt.isChecked(),
                        autoReset.isChecked(),
                        clockCfg.warningSeconds(),
                        clockCfg.criticalSeconds(),
                        soundCheck.isChecked(),
                        hapticCheck.isChecked());
                AppSettings updated =
                    new AppSettings(
                        (ThemePreference) themeSpinner.getSelectedItem(),
                        (StartupTab) startupSpinner.getSelectedItem(),
                        current.lastActiveTabIndex(),
                        (TableSize) tableSpinner.getSelectedItem(),
                        keepAwake.isChecked(),
                        nextClock,
                        app.clock().instant());
                app.updateSettings(updated);
                onSettingsChanged.run();
                UiSupport.showToast(context, "Saved settings");
              } catch (Exception ex) {
                UiSupport.showError(context, "Invalid Settings", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  public static void showPlayerProfilesDialog(Context context, BilliardToolBoxApp app) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout root = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    root.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    scroll.addView(root);

    LinearLayout list = UiSupport.makeColumn(context);
    Runnable[] reloadRef = new Runnable[1];
    reloadRef[0] =
        () -> {
          list.removeAllViews();
          try {
            List<PlayerProfile> profiles = app.playerService().listProfiles();
            if (profiles.isEmpty()) {
              list.addView(UiSupport.makeMutedText(context, "No saved player profiles yet."));
              return;
            }
            for (PlayerProfile p : profiles) {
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
                  UiSupport.makeSmallButton(
                      context, "Edit", v -> showEditProfileDialog(context, app, p, reloadRef[0])),
                  UiSupport.weightedParams(context, 4));
              row.addView(
                  UiSupport.makeSmallButton(
                      context,
                      "Delete",
                      v -> {
                        try {
                          app.playerService().deleteProfile(p.id());
                          reloadRef[0].run();
                          UiSupport.showToast(context, "Deleted profile");
                        } catch (Exception ex) {
                          UiSupport.showError(context, "Delete Failed", ex);
                        }
                      }),
                  UiSupport.weightedParams(context, 0));
              card.addView(row);
              list.addView(card);
            }
          } catch (Exception ex) {
            list.addView(UiSupport.makeMutedText(context, "Error: " + ex.getMessage()));
          }
        };

    root.addView(
        UiSupport.makePrimaryButton(
            context,
            "+ Add Player Profile",
            v -> showEditProfileDialog(context, app, null, reloadRef[0])));
    root.addView(UiSupport.verticalSpacer(context, 8));
    root.addView(list);
    reloadRef[0].run();

    new MaterialAlertDialogBuilder(context)
        .setTitle("Saved Player Profiles")
        .setView(scroll)
        .setPositiveButton("Close", null)
        .show();
  }

  private static void showEditProfileDialog(
      Context context, BilliardToolBoxApp app, PlayerProfile existing, Runnable onDone) {
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    col.setPadding(pad, UiSupport.dp(context, 8), pad, 0);

    EditText name =
        UiSupport.makeInput(context, "Player Name", existing == null ? "" : existing.name());
    EditText sl8 =
        UiSupport.makeNumberInput(
            context,
            "APA 8-Ball SL (2-7)",
            existing == null ? "4" : String.valueOf(existing.eightBallSl()));
    EditText sl9 =
        UiSupport.makeNumberInput(
            context,
            "APA 9-Ball SL (1-9)",
            existing == null ? "4" : String.valueOf(existing.nineBallSl()));
    CheckBox primary = new CheckBox(context);
    primary.setText(R.string.pref_primary_user);
    primary.setChecked(existing != null && existing.primaryUser());

    UiSupport.addLabeledField(col, context, "Player Name", name);
    UiSupport.addLabeledField(col, context, "APA 8-Ball SL (2-7)", sl8);
    UiSupport.addLabeledField(col, context, "APA 9-Ball SL (1-9)", sl9);
    col.addView(primary);

    new MaterialAlertDialogBuilder(context)
        .setTitle(existing == null ? "Add Player Profile" : "Edit Player Profile")
        .setView(col)
        .setPositiveButton(
            "Save",
            (d, w) -> {
              try {
                int s8 = Integer.parseInt(sl8.getText().toString().trim());
                int s9 = Integer.parseInt(sl9.getText().toString().trim());
                if (existing == null) {
                  app.playerService()
                      .createProfile(name.getText().toString(), s8, s9, primary.isChecked());
                } else {
                  app.playerService()
                      .updateProfile(
                          existing.id(), name.getText().toString(), s8, s9, primary.isChecked());
                }
                if (onDone != null) {
                  onDone.run();
                }
                UiSupport.showToast(context, "Saved player profile");
              } catch (Exception ex) {
                UiSupport.showError(context, "Invalid Profile", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  private static void confirmClearAll(Context context, BilliardToolBoxApp app, Runnable onCleared) {
    new MaterialAlertDialogBuilder(context)
        .setTitle("Clear All Local Data?")
        .setMessage(
            "This permanently deletes local matches, TPA sessions, break logs, custom drills, and profiles.")
        .setPositiveButton(
            "Clear All",
            (d, w) -> {
              try {
                app.clearAllData();
                onCleared.run();
                UiSupport.showToast(context, "Cleared local data");
              } catch (Exception ex) {
                UiSupport.showError(context, "Clear Failed", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  public static void showAboutDialog(Context context, BilliardToolBoxApp app) {
    String message =
        "Billiard ToolBox v"
            + BuildInfo.version()
            + "\n100% Offline Practice Match & Skills Utility"
            + "\n\nRepository: https://github.com/johngavel/BilliardToolBox"
            + "\nCopyright (c) 2026 John J. Gavel (SPDX-License-Identifier: MIT)"
            + "\n\nQuick Help:\n"
            + "- Scorekeeper: APA 8-Ball/9-Ball races, 9-ball rack taps (9 always spots), Play-the-Ghost, Winner SL step-up, Undo & Share Summary.\n"
            + "- Shot Clock: 20/30/45/60s timer, 60s timeout, +Extension.\n"
            + "- TPA & Analytics: Solo/1v1 Accu-Stats scorer & Career TPA trends.\n"
            + "- Drills & Lab: Drills counter, Break Log & Geometry diamond calculator.\n"
            + "\nOpen-Source Notices: AndroidX AppCompat, Material Components, Gson, JUnit 5, ArchUnit, Robolectric."
            + "\nReference Notice: Unofficial practice companion modeled after APA Equalizer rules and Accu-Stats TPA formulas."
            + "\n\nLocal Data Directory:\n"
            + app.repository().getDataDir();

    new MaterialAlertDialogBuilder(context)
        .setTitle("About Billiard ToolBox")
        .setMessage(message)
        .setPositiveButton("Close", null)
        .setNeutralButton(
            "Diagnostic Logs",
            (d, w) -> {
              String logs = app.logger().readAll();
              new MaterialAlertDialogBuilder(context)
                  .setTitle("Diagnostic Logs")
                  .setMessage(logs)
                  .setPositiveButton("Close", null)
                  .setNeutralButton(
                      "Share Log",
                      (d2, w2) -> {
                        Intent intent = new Intent(Intent.ACTION_SEND);
                        intent.setType("text/plain");
                        intent.putExtra(Intent.EXTRA_SUBJECT, "Billiard ToolBox Logs");
                        intent.putExtra(Intent.EXTRA_TEXT, logs);
                        context.startActivity(
                            Intent.createChooser(intent, "Share Diagnostic Logs"));
                      })
                  .show();
            })
        .show();
  }
}
