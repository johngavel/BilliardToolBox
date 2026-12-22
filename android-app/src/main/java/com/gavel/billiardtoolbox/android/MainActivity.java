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
import com.gavel.billiardtoolbox.android.ui.DrillsTabView;
import com.gavel.billiardtoolbox.android.ui.RulesTabView;
import com.gavel.billiardtoolbox.android.ui.ScorekeeperTabView;
import com.gavel.billiardtoolbox.android.ui.SettingsAndAboutDialogs;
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

  private int currentTabIndex = 0;
  private String pendingExportPayload = "";
  private ActivityResultLauncher<String> exportLauncher;
  private ActivityResultLauncher<String[]> restoreLauncher;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_main);
    app = BilliardToolBoxApp.from(this);

    MaterialToolbar toolbar = findViewById(R.id.toolbar);
    setSupportActionBar(toolbar);
    tabContainer = findViewById(R.id.tab_container);
    bottomNav = findViewById(R.id.bottom_navigation);

    registerSafLaunchers();
    initTabViews();
    applyKeepScreenOn();

    int initialIndex =
        savedInstanceState != null && savedInstanceState.containsKey(STATE_TAB_INDEX)
            ? savedInstanceState.getInt(STATE_TAB_INDEX, 0)
            : resolveStartupTabIndex(app.settings().defaultStartupTab());

    bottomNav.setOnItemSelectedListener(
        item -> {
          selectTabByMenuId(item.getItemId());
          return true;
        });
    bottomNav.setSelectedItemId(NAV_IDS[Math.max(0, Math.min(4, initialIndex))]);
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
    if (currentTabIndex == 0 && scorekeeperTab != null) {
      scorekeeperTab.onAttached();
    } else if (currentTabIndex == 1 && shotClockTab != null) {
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
          (currentTabIndex == 0 && scorekeeperTab.canUndo())
              || (currentTabIndex == 2 && tpaTab.canUndo());
      undo.setEnabled(enabled);
      undo.setVisible(currentTabIndex == 0 || currentTabIndex == 2);
    }
    MenuItem share = menu.findItem(R.id.menu_share);
    if (share != null) {
      share.setVisible(currentTabIndex == 0 || currentTabIndex == 2);
    }
    return super.onPrepareOptionsMenu(menu);
  }

  @Override
  public boolean onOptionsItemSelected(MenuItem item) {
    int id = item.getItemId();
    if (id == R.id.menu_undo) {
      if (currentTabIndex == 0) {
        scorekeeperTab.performUndo();
      } else if (currentTabIndex == 2) {
        tpaTab.performUndo();
      }
      return true;
    }
    if (id == R.id.menu_share) {
      if (currentTabIndex == 2) {
        tpaTab.shareActiveSummary();
      } else {
        scorekeeperTab.shareActiveSummary();
      }
      return true;
    }
    if (id == R.id.menu_settings) {
      SettingsAndAboutDialogs.showSettingsDialog(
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
      SettingsAndAboutDialogs.showAboutDialog(this, app);
      return true;
    }
    return super.onOptionsItemSelected(item);
  }

  private void selectTabByMenuId(int menuId) {
    int index = 0;
    for (int i = 0; i < NAV_IDS.length; i++) {
      if (NAV_IDS[i] == menuId) {
        index = i;
        break;
      }
    }
    currentTabIndex = index;
    app.recordLastTabIndex(index);

    if (index == 0) {
      scorekeeperTab.onAttached();
      shotClockTab.onDetached();
    } else if (index == 1) {
      scorekeeperTab.onDetached();
      shotClockTab.onAttached();
    } else {
      scorekeeperTab.onDetached();
      shotClockTab.onDetached();
    }

    tabContainer.removeAllViews();
    switch (index) {
      case 0 -> {
        scorekeeperTab.render();
        tabContainer.addView(scorekeeperTab.view());
      }
      case 1 -> {
        shotClockTab.renderSnapshot(app.timerController().snapshot());
        tabContainer.addView(shotClockTab.view());
      }
      case 2 -> {
        tpaTab.render();
        tabContainer.addView(tpaTab.view());
      }
      case 3 -> {
        drillsTab.render();
        tabContainer.addView(drillsTab.view());
      }
      case 4 -> {
        rulesTab.renderResults();
        tabContainer.addView(rulesTab.view());
      }
      default -> tabContainer.addView(scorekeeperTab.view());
    }
    invalidateOptionsMenu();
  }

  private int resolveStartupTabIndex(StartupTab pref) {
    return switch (pref) {
      case REMEMBER_LAST -> app.settings().lastActiveTabIndex();
      case SCOREKEEPER -> 0;
      case SHOT_CLOCK -> 1;
      case TPA -> 2;
      case DRILLS -> 3;
      case RULES -> 4;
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
    this.pendingExportPayload = payload == null ? "" : payload;
    exportLauncher.launch(suggestedFileName);
  }

  private void writePendingExportToUri(Uri uri) {
    if (uri == null) {
      return;
    }
    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
      if (out != null) {
        out.write(pendingExportPayload.getBytes(StandardCharsets.UTF_8));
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
    final String json;
    try (InputStream in = getContentResolver().openInputStream(uri)) {
      if (in == null) {
        return;
      }
      ByteArrayOutputStream buffer = new ByteArrayOutputStream();
      byte[] chunk = new byte[8192];
      int bytesRead;
      while ((bytesRead = in.read(chunk)) != -1) {
        buffer.write(chunk, 0, bytesRead);
      }
      json = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    } catch (Exception ex) {
      UiSupport.showError(this, "Unable to Read Backup File", ex);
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
