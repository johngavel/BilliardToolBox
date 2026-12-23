/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android;

import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.WindowManager;
import android.widget.FrameLayout;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.ui.AboutAndLogsDialog;
import com.gavel.billiardtoolbox.android.ui.DrillsTabView;
import com.gavel.billiardtoolbox.android.ui.RulesTabView;
import com.gavel.billiardtoolbox.android.ui.ScorekeeperTabView;
import com.gavel.billiardtoolbox.android.ui.SettingsDialog;
import com.gavel.billiardtoolbox.android.ui.ShotClockTabView;
import com.gavel.billiardtoolbox.android.ui.TpaTabView;
import com.gavel.billiardtoolbox.android.ui.UiSupport;
import com.gavel.billiardtoolbox.core.model.BackupBundle;
import com.gavel.billiardtoolbox.core.model.BackupRestoreMode;
import com.gavel.billiardtoolbox.core.model.StartupTab;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Single-activity host coordinating the 5 offline tabs, SAF export/backup, and toolbar actions. */
public class MainActivity extends AppCompatActivity {

  private static final String STATE_TAB_INDEX = "tab_index";
  private static final String STATE_EXPORT_PAYLOAD = "export_payload";
  private static final int TAB_SCOREKEEPER = 0;
  private static final int TAB_SHOT_CLOCK = 1;
  private static final int TAB_TPA = 2;
  private static final int TAB_DRILLS = 3;
  private static final int TAB_RULES = 4;
  private static final int IO_BUFFER_SIZE = 8192;
  private static final int[] NAV_IDS = {
    R.id.nav_scorekeeper, R.id.nav_shot_clock, R.id.nav_tpa, R.id.nav_drills, R.id.nav_rules
  };

  private BilliardToolBoxApp app;
  private FrameLayout tabContainer;
  private BottomNavigationView bottomNav;
  private ScorekeeperTabView scorekeeperTab;
  private ShotClockTabView shotClockTab;
  private TpaTabView tpaTab;
  private DrillsTabView drillsTab;
  private RulesTabView rulesTab;

  private int currentTabIndex = TAB_SCOREKEEPER;
  private ActivityResultLauncher<String> exportLauncher;
  private ActivityResultLauncher<String[]> restoreLauncher;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_main);
    app = BilliardToolBoxApp.from(this);
    restorePendingExportState(savedInstanceState);

    MaterialToolbar toolbar = findViewById(R.id.toolbar);
    setSupportActionBar(toolbar);
    tabContainer = findViewById(R.id.tab_container);
    bottomNav = findViewById(R.id.bottom_navigation);

    registerSafLaunchers();
    initTabViews();
    applyKeepScreenOn();

    int initialIndex = resolveInitialTabIndex(savedInstanceState);
    bottomNav.setOnItemSelectedListener(
        item -> {
          selectTabByMenuId(item.getItemId());
          return true;
        });
    bottomNav.setSelectedItemId(
        NAV_IDS[Math.max(TAB_SCOREKEEPER, Math.min(TAB_RULES, initialIndex))]);
  }

  private void restorePendingExportState(Bundle savedInstanceState) {
    if (savedInstanceState != null && savedInstanceState.containsKey(STATE_EXPORT_PAYLOAD)) {
      String staged = savedInstanceState.getString(STATE_EXPORT_PAYLOAD, "");
      if (!staged.isEmpty() && app.pendingExportPayload().isEmpty()) {
        app.setPendingExportPayload(staged);
      }
    }
  }

  private int resolveInitialTabIndex(Bundle savedInstanceState) {
    if (savedInstanceState != null && savedInstanceState.containsKey(STATE_TAB_INDEX)) {
      return savedInstanceState.getInt(STATE_TAB_INDEX, TAB_SCOREKEEPER);
    }
    return resolveStartupTabIndex(app.settings().defaultStartupTab());
  }

  private void registerSafLaunchers() {
    exportLauncher =
        registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/octet-stream"),
            this::writePendingExportToUri);
    restoreLauncher =
        registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::promptRestoreFromUri);
  }

  private void initTabViews() {
    scorekeeperTab =
        new ScorekeeperTabView(this, app, this::launchExport, this::invalidateOptionsMenu);
    shotClockTab = new ShotClockTabView(this, app);
    tpaTab = new TpaTabView(this, app, this::launchExport, this::invalidateOptionsMenu);
    drillsTab = new DrillsTabView(this, app, this::launchExport);
    rulesTab = new RulesTabView(this, app);
  }

  @Override
  protected void onStart() {
    super.onStart();
    if (currentTabIndex == TAB_SCOREKEEPER && scorekeeperTab != null) {
      scorekeeperTab.onAttached();
    } else if (currentTabIndex == TAB_SHOT_CLOCK && shotClockTab != null) {
      shotClockTab.onAttached();
    }
  }

  @Override
  protected void onStop() {
    super.onStop();
    if (scorekeeperTab != null) {
      scorekeeperTab.onDetached();
    }
    if (shotClockTab != null) {
      shotClockTab.onDetached();
    }
  }

  @Override
  protected void onSaveInstanceState(Bundle outState) {
    super.onSaveInstanceState(outState);
    outState.putInt(STATE_TAB_INDEX, currentTabIndex);
    outState.putString(STATE_EXPORT_PAYLOAD, app.pendingExportPayload());
  }

  @Override
  public boolean onCreateOptionsMenu(Menu menu) {
    getMenuInflater().inflate(R.menu.main_menu, menu);
    return true;
  }

  @Override
  public boolean onPrepareOptionsMenu(Menu menu) {
    MenuItem undo = menu.findItem(R.id.menu_undo);
    if (undo != null) {
      boolean enabled =
          (currentTabIndex == TAB_SCOREKEEPER && scorekeeperTab.canUndo())
              || (currentTabIndex == TAB_TPA && tpaTab.canUndo());
      undo.setEnabled(enabled);
      undo.setVisible(currentTabIndex == TAB_SCOREKEEPER || currentTabIndex == TAB_TPA);
    }
    MenuItem share = menu.findItem(R.id.menu_share);
    if (share != null) {
      share.setVisible(currentTabIndex == TAB_SCOREKEEPER || currentTabIndex == TAB_TPA);
    }
    return super.onPrepareOptionsMenu(menu);
  }

  @Override
  public boolean onOptionsItemSelected(MenuItem item) {
    int id = item.getItemId();
    if (id == R.id.menu_undo) {
      handleToolbarUndo();
      return true;
    }
    if (id == R.id.menu_share) {
      handleToolbarShare();
      return true;
    }
    if (id == R.id.menu_settings) {
      SettingsDialog.show(
          this,
          app,
          this::launchExport,
          () ->
              restoreLauncher.launch(
                  new String[] {"application/json", "application/octet-stream", "*/*"}),
          this::onGlobalDataOrSettingsChanged);
      return true;
    }
    if (id == R.id.menu_about) {
      AboutAndLogsDialog.show(this, app);
      return true;
    }
    return super.onOptionsItemSelected(item);
  }

  private void handleToolbarUndo() {
    if (currentTabIndex == TAB_SCOREKEEPER) {
      scorekeeperTab.performUndo();
    } else if (currentTabIndex == TAB_TPA) {
      tpaTab.performUndo();
    }
  }

  private void handleToolbarShare() {
    if (currentTabIndex == TAB_TPA) {
      tpaTab.shareActiveSummary();
    } else {
      scorekeeperTab.shareActiveSummary();
    }
  }

  private void selectTabByMenuId(int menuId) {
    int index = findNavIndex(menuId);
    currentTabIndex = index;
    app.recordLastTabIndex(index);
    syncTimerListeners(index);
    mountTabView(index);
    invalidateOptionsMenu();
  }

  private int findNavIndex(int menuId) {
    for (int i = 0; i < NAV_IDS.length; i++) {
      if (NAV_IDS[i] == menuId) {
        return i;
      }
    }
    return TAB_SCOREKEEPER;
  }

  private void syncTimerListeners(int index) {
    if (index == TAB_SCOREKEEPER) {
      scorekeeperTab.onAttached();
      shotClockTab.onDetached();
    } else if (index == TAB_SHOT_CLOCK) {
      scorekeeperTab.onDetached();
      shotClockTab.onAttached();
    } else {
      scorekeeperTab.onDetached();
      shotClockTab.onDetached();
    }
  }

  private void mountTabView(int index) {
    tabContainer.removeAllViews();
    switch (index) {
      case TAB_SHOT_CLOCK -> {
        shotClockTab.renderSnapshot(app.timerController().snapshot());
        tabContainer.addView(shotClockTab.view());
      }
      case TAB_TPA -> {
        tpaTab.render();
        tabContainer.addView(tpaTab.view());
      }
      case TAB_DRILLS -> {
        drillsTab.render();
        tabContainer.addView(drillsTab.view());
      }
      case TAB_RULES -> {
        rulesTab.renderResults();
        tabContainer.addView(rulesTab.view());
      }
      default -> {
        scorekeeperTab.render();
        tabContainer.addView(scorekeeperTab.view());
      }
    }
  }

  private int resolveStartupTabIndex(StartupTab pref) {
    return switch (pref) {
      case REMEMBER_LAST -> app.settings().lastActiveTabIndex();
      case SCOREKEEPER -> TAB_SCOREKEEPER;
      case SHOT_CLOCK -> TAB_SHOT_CLOCK;
      case TPA -> TAB_TPA;
      case DRILLS -> TAB_DRILLS;
      case RULES -> TAB_RULES;
    };
  }

  private void applyKeepScreenOn() {
    if (app.settings().keepScreenOn()) {
      getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    } else {
      getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
  }

  private void onGlobalDataOrSettingsChanged() {
    applyKeepScreenOn();
    scorekeeperTab.render();
    shotClockTab.renderSnapshot(app.timerController().snapshot());
    tpaTab.render();
    drillsTab.render();
    rulesTab.renderResults();
    invalidateOptionsMenu();
  }

  private void launchExport(String suggestedFileName, String payload) {
    app.setPendingExportPayload(payload);
    exportLauncher.launch(suggestedFileName);
  }

  private void writePendingExportToUri(Uri uri) {
    if (uri == null) {
      return;
    }
    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
      if (out != null) {
        out.write(app.pendingExportPayload().getBytes(StandardCharsets.UTF_8));
        app.setPendingExportPayload("");
        UiSupport.showToast(this, "Export saved");
      }
    } catch (Exception ex) {
      UiSupport.showError(this, "Export Write Error", ex);
    }
  }

  private void promptRestoreFromUri(Uri uri) {
    if (uri == null) {
      return;
    }
    String json = readUriText(uri);
    if (json == null) {
      return;
    }
    new MaterialAlertDialogBuilder(this)
        .setTitle("Restore Backup Mode")
        .setMessage("Choose Merge by ID (keep newer records cleanly) or Replace All local history.")
        .setPositiveButton(
            "Merge by ID", (d, w) -> executeRestore(json, BackupRestoreMode.MERGE_BY_ID))
        .setNeutralButton("Replace All", (d, w) -> executeRestore(json, BackupRestoreMode.REPLACE))
        .setNegativeButton("Cancel", null)
        .show();
  }

  private String readUriText(Uri uri) {
    try (InputStream in = getContentResolver().openInputStream(uri)) {
      if (in == null) {
        return null;
      }
      ByteArrayOutputStream buffer = new ByteArrayOutputStream();
      byte[] chunk = new byte[IO_BUFFER_SIZE];
      int bytesRead;
      while ((bytesRead = in.read(chunk)) != -1) {
        buffer.write(chunk, 0, bytesRead);
      }
      return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    } catch (Exception ex) {
      UiSupport.showError(this, "Unable to Read Backup File", ex);
      return null;
    }
  }

  private void executeRestore(String json, BackupRestoreMode mode) {
    try {
      BackupBundle.BackupRestoreResult result = app.backupService().restoreBackupJson(json, mode);
      app.reloadAfterRestore();
      onGlobalDataOrSettingsChanged();
      UiSupport.showToast(
          this,
          "Restored "
              + result.matchesRestored()
              + " matches & "
              + result.tpaSessionsRestored()
              + " TPA sessions");
    } catch (Exception ex) {
      UiSupport.showError(this, "Restore Failed", ex);
    }
  }
}
