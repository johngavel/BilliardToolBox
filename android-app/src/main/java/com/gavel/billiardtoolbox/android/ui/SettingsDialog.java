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
import android.widget.Spinner;
import androidx.appcompat.app.AlertDialog;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.AppSettings;
import com.gavel.billiardtoolbox.core.model.ShotClockConfig;
import com.gavel.billiardtoolbox.core.model.StartupTab;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ThemePreference;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;
import java.util.function.BiConsumer;

/** Settings, local JSON backup/restore triggers, player profiles link, and clear-data dialog. */
public final class SettingsDialog {

  private record SettingsFields(
      Spinner themeSpinner,
      Spinner startupSpinner,
      Spinner tableSpinner,
      CheckBox keepAwake,
      EditText defaultShot,
      EditText extensionSec,
      CheckBox autoReset,
      CheckBox unlimitedExt,
      CheckBox soundCheck,
      CheckBox hapticCheck) {}

  private record SettingsCallbacks(
      BiConsumer<String, String> exportHandler,
      Runnable triggerRestorePicker,
      Runnable onSettingsChanged,
      Runnable dismissParent) {}

  private SettingsDialog() {}

  public static void show(
      Context context,
      BilliardToolBoxApp app,
      BiConsumer<String, String> exportHandler,
      Runnable triggerRestorePicker,
      Runnable onSettingsChanged) {
    AppSettings current = app.settings();
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(col);

    SettingsFields fields = buildFields(context, current, col);
    AlertDialog[] dialogRef = new AlertDialog[1];
    Runnable dismissParent =
        () -> {
          if (dialogRef[0] != null) {
            dialogRef[0].dismiss();
          }
        };
    Runnable restoreAction =
        () -> {
          dismissParent.run();
          triggerRestorePicker.run();
        };
    addManagementButtons(
        context,
        app,
        col,
        new SettingsCallbacks(exportHandler, restoreAction, onSettingsChanged, dismissParent));

    dialogRef[0] =
        DialogLifecycleHelper.showValidated(
            context,
            new MaterialAlertDialogBuilder(context)
                .setTitle("Settings & Local Backup")
                .setView(scroll)
                .setPositiveButton("Save Settings", null)
                .setNegativeButton("Cancel", null)
                .create(),
            () -> saveSettings(context, app, current, fields, onSettingsChanged));
  }

  private static SettingsFields buildFields(
      Context context, AppSettings current, LinearLayout col) {
    ShotClockConfig cfg = current.shotClockConfig();
    Spinner theme = UiSupport.makeSpinner(context, List.of(ThemePreference.values()));
    theme.setSelection(current.themePreference().ordinal());
    Spinner startup = UiSupport.makeSpinner(context, List.of(StartupTab.values()));
    startup.setSelection(current.defaultStartupTab().ordinal());
    Spinner table = UiSupport.makeSpinner(context, List.of(TableSize.values()));
    table.setSelection(current.defaultTableSize().ordinal());

    CheckBox keepAwake = makeCheck(context, R.string.pref_keep_screen_on, current.keepScreenOn());
    EditText defaultShot =
        UiSupport.makeNumberInput(
            context, "Default shot seconds (10-180)", String.valueOf(cfg.defaultShotSeconds()));
    EditText extSec =
        UiSupport.makeNumberInput(
            context, "Extension seconds (5-180)", String.valueOf(cfg.extensionSeconds()));
    CheckBox autoReset =
        makeCheck(context, R.string.pref_auto_reset_clock, cfg.autoResetOnTurnChange());
    CheckBox unlimited =
        makeCheck(context, R.string.pref_unlimited_ext, cfg.unlimitedPracticeExtensions());
    CheckBox sound = makeCheck(context, R.string.pref_sound_cues, cfg.soundEnabled());
    CheckBox haptic = makeCheck(context, R.string.pref_haptic_cues, cfg.hapticEnabled());

    UiSupport.addLabeledField(col, context, "Theme", theme);
    UiSupport.addLabeledField(col, context, "Startup Tab", startup);
    UiSupport.addLabeledField(col, context, "Default Table Size", table);
    col.addView(keepAwake);
    UiSupport.addLabeledField(col, context, "Default Shot Clock (10-180 sec)", defaultShot);
    UiSupport.addLabeledField(col, context, "Extension Duration (5-180 sec)", extSec);
    col.addView(autoReset);
    col.addView(unlimited);
    col.addView(sound);
    col.addView(haptic);
    col.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    return new SettingsFields(
        theme, startup, table, keepAwake, defaultShot, extSec, autoReset, unlimited, sound, haptic);
  }

  private static void addManagementButtons(
      Context context, BilliardToolBoxApp app, LinearLayout col, SettingsCallbacks callbacks) {
    col.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Manage Saved Player Profiles",
            v -> PlayerProfilesDialog.show(context, app, callbacks.onSettingsChanged())));
    col.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));

    LinearLayout backupRow = UiSupport.makeRow(context);
    backupRow.addView(
        UiSupport.makeSmallButton(
            context, "Backup JSON", v -> exportBackup(context, app, callbacks.exportHandler())),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    backupRow.addView(
        UiSupport.makeSmallButton(
            context, "Restore JSON", v -> callbacks.triggerRestorePicker().run()),
        UiSupport.weightedParams(context, 0));
    col.addView(backupRow);
    col.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    col.addView(
        TpaUiWidgets.makeDangerSecondaryButton(
            context,
            "Clear All Local Data",
            v ->
                confirmClearAll(
                    context, app, callbacks.onSettingsChanged(), callbacks.dismissParent())));
  }

  private static void exportBackup(
      Context context, BilliardToolBoxApp app, BiConsumer<String, String> exportHandler) {
    String fileName = UiSupport.timestampedBackupName(app.clock());
    app.runIo(
        () -> {
          try {
            String json = app.backupService().exportBackupJson();
            app.runOnMain(() -> exportHandler.accept(fileName, json));
          } catch (Exception ex) {
            app.runOnMain(() -> UiSupport.showError(context, "Backup Export Failed", ex));
          }
        });
  }

  private static boolean saveSettings(
      Context context,
      BilliardToolBoxApp app,
      AppSettings current,
      SettingsFields f,
      Runnable onSettingsChanged) {
    try {
      ShotClockConfig oldCfg = current.shotClockConfig();
      int shotSec = Integer.parseInt(f.defaultShot().getText().toString().trim());
      int extSec = Integer.parseInt(f.extensionSec().getText().toString().trim());
      ShotClockConfig nextClock =
          new ShotClockConfig(
              shotSec,
              oldCfg.timeoutSeconds(),
              extSec,
              f.unlimitedExt().isChecked(),
              f.autoReset().isChecked(),
              oldCfg.warningSeconds(),
              oldCfg.criticalSeconds(),
              f.soundCheck().isChecked(),
              f.hapticCheck().isChecked());
      AppSettings updated =
          new AppSettings(
              (ThemePreference) f.themeSpinner().getSelectedItem(),
              (StartupTab) f.startupSpinner().getSelectedItem(),
              current.lastActiveTabIndex(),
              (TableSize) f.tableSpinner().getSelectedItem(),
              f.keepAwake().isChecked(),
              nextClock,
              app.clock().instant());
      app.updateSettings(updated);
      onSettingsChanged.run();
      UiSupport.showToast(context, "Saved settings");
      return true;
    } catch (Exception ex) {
      UiSupport.showError(context, "Invalid Settings", ex);
      return false;
    }
  }

  private static void confirmClearAll(
      Context context, BilliardToolBoxApp app, Runnable onCleared, Runnable dismissParent) {
    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Clear All Local Data?")
            .setMessage(
                "This permanently deletes local matches, TPA sessions, break logs, custom drills,"
                    + " and profiles.")
            .setPositiveButton(
                "Clear All",
                (d, w) -> {
                  try {
                    app.clearAllData();
                    dismissParent.run();
                    onCleared.run();
                    UiSupport.showToast(context, "Cleared local data");
                  } catch (Exception ex) {
                    UiSupport.showError(context, "Clear Failed", ex);
                  }
                })
            .setNegativeButton("Cancel", null)
            .create());
  }

  private static CheckBox makeCheck(Context context, int labelRes, boolean checked) {
    CheckBox box = new CheckBox(context);
    box.setText(labelRes);
    box.setChecked(checked);
    return box;
  }
}
