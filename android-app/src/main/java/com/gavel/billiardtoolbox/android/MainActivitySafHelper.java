/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.android.ui.DialogLifecycleHelper;
import com.gavel.billiardtoolbox.android.ui.UiSupport;
import com.gavel.billiardtoolbox.core.model.BackupBundle;
import com.gavel.billiardtoolbox.core.model.BackupRestoreMode;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Package-private SAF export staging and URI stream I/O helper for {@link MainActivity}. */
final class MainActivitySafHelper {

  static final String EXPORT_CACHE_NAME = "pending-export.tmp";
  private static final int IO_BUFFER_SIZE = 8192;

  private MainActivitySafHelper() {}

  static void stageExportPayload(Context context, BilliardToolBoxApp app, String payload) {
    String safePayload = payload == null ? "" : payload;
    long token = app.setPendingExportPayload(safePayload);
    app.runIo(
        () -> {
          if (app.currentExportToken() != token) {
            return;
          }
          try {
            Files.write(
                new File(context.getCacheDir(), EXPORT_CACHE_NAME).toPath(),
                safePayload.getBytes(StandardCharsets.UTF_8));
          } catch (IOException ex) {
            app.logger().log("WARN", "Unable to stage export cache file: " + ex.getMessage());
          }
        });
  }

  static void restoreStagedPayload(Context context, BilliardToolBoxApp app, String fileName) {
    if (fileName == null || fileName.isEmpty() || !app.pendingExportPayload().isEmpty()) {
      return;
    }
    File staged = new File(context.getCacheDir(), fileName);
    if (staged.exists()) {
      try {
        app.setPendingExportPayload(
            new String(Files.readAllBytes(staged.toPath()), StandardCharsets.UTF_8));
      } catch (IOException ex) {
        app.logger().log("WARN", "Unable to restore staged export: " + ex.getMessage());
      }
    }
  }

  static void clearStagedPayload(Context context, BilliardToolBoxApp app) {
    long clearToken = app.setPendingExportPayload("");
    app.runIo(
        () -> {
          if (app.currentExportToken() != clearToken) {
            return;
          }
          try {
            Files.deleteIfExists(new File(context.getCacheDir(), EXPORT_CACHE_NAME).toPath());
          } catch (IOException ex) {
            app.logger()
                .log("WARN", "Unable to delete staged export cache file: " + ex.getMessage());
          }
        });
  }

  static OutputStream openTruncatedOutputStream(Context context, Uri uri) throws IOException {
    try {
      return context.getContentResolver().openOutputStream(uri, "wt");
    } catch (IllegalArgumentException | UnsupportedOperationException fallback) {
      return context.getContentResolver().openOutputStream(uri);
    }
  }

  static String readUriText(Context context, Uri uri) throws IOException {
    try (InputStream in = context.getContentResolver().openInputStream(uri)) {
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
    }
  }

  static void writePendingExportAsync(Activity activity, BilliardToolBoxApp app, Uri uri) {
    if (uri == null) {
      clearStagedPayload(activity, app);
      return;
    }
    BilliardToolBoxApp.PendingExport snap = app.pendingExport();
    long token = snap.token();
    String payload = snap.payload();
    app.runIo(
        () -> {
          try (OutputStream out = openTruncatedOutputStream(activity, uri)) {
            if (out == null) {
              throw new IOException("Document provider returned a null output stream");
            }
            out.write(payload.getBytes(StandardCharsets.UTF_8));
            clearIfTokenMatches(activity, app, token);
            postExportSuccess(activity, app);
          } catch (Exception ex) {
            clearIfTokenMatches(activity, app, token);
            postError(activity, app, "Export Write Error", ex);
          }
        });
  }

  private static void clearIfTokenMatches(Activity activity, BilliardToolBoxApp app, long token) {
    if (app.clearPendingExportPayloadIfTokenMatches(token)) {
      try {
        Files.deleteIfExists(new File(activity.getCacheDir(), EXPORT_CACHE_NAME).toPath());
      } catch (IOException ex) {
        app.logger().log("WARN", "Unable to delete staged export cache file: " + ex.getMessage());
      }
    }
  }

  static void promptRestoreAsync(
      Activity activity, BilliardToolBoxApp app, Uri uri, Runnable onRestored) {
    if (uri == null) {
      return;
    }
    app.runIo(
        () -> {
          try {
            String json = readUriText(activity, uri);
            if (json == null) {
              throw new IOException("Document provider returned a null input stream");
            }
            app.runOnMain(
                () -> {
                  if (!activity.isFinishing() && !activity.isDestroyed()) {
                    showRestoreModeDialog(activity, app, json, onRestored);
                  }
                });
          } catch (Exception ex) {
            postError(activity, app, "Unable to Read Backup File", ex);
          }
        });
  }

  private static void showRestoreModeDialog(
      Activity activity, BilliardToolBoxApp app, String json, Runnable onRestored) {
    DialogLifecycleHelper.showTracked(
        activity,
        new MaterialAlertDialogBuilder(activity)
            .setTitle("Restore Backup Mode")
            .setMessage(
                "Choose Merge by ID (keep newer records cleanly) or Replace All (overwrites local"
                    + " history and clears active match, TPA session, and timers).")
            .setPositiveButton(
                "Merge by ID",
                (d, w) ->
                    executeRestoreAsync(
                        activity, app, json, BackupRestoreMode.MERGE_BY_ID, onRestored))
            .setNeutralButton(
                "Replace All", (d, w) -> confirmReplaceAll(activity, app, json, onRestored))
            .setNegativeButton("Cancel", null)
            .create());
  }

  private static void confirmReplaceAll(
      Activity activity, BilliardToolBoxApp app, String json, Runnable onRestored) {
    DialogLifecycleHelper.showTracked(
        activity,
        new MaterialAlertDialogBuilder(activity)
            .setTitle("Confirm Replace All")
            .setMessage(
                "Replace All will overwrite all local histories and clear any active in-progress"
                    + " match, TPA session, and shot clock timer. Continue?")
            .setPositiveButton(
                "Replace All",
                (d, w) ->
                    executeRestoreAsync(activity, app, json, BackupRestoreMode.REPLACE, onRestored))
            .setNegativeButton("Cancel", null)
            .create());
  }

  private static void executeRestoreAsync(
      Activity activity,
      BilliardToolBoxApp app,
      String json,
      BackupRestoreMode mode,
      Runnable onRestored) {
    androidx.appcompat.app.AlertDialog progress =
        DialogLifecycleHelper.showTracked(
            activity,
            new MaterialAlertDialogBuilder(activity)
                .setTitle("Restoring Backup")
                .setMessage("Please wait while local data is restored...")
                .setCancelable(false)
                .create());
    app.runIo(
        () -> {
          try {
            BackupBundle.BackupRestoreResult result =
                app.backupService().restoreBackupJson(json, mode);
            app.runOnMain(
                () -> {
                  dismissSafely(progress);
                  app.reloadAfterRestore();
                  if (!activity.isFinishing() && !activity.isDestroyed()) {
                    onRestored.run();
                    UiSupport.showToast(
                        activity,
                        "Restored "
                            + result.matchesRestored()
                            + " matches & "
                            + result.tpaSessionsRestored()
                            + " TPA sessions");
                  }
                });
          } catch (Exception ex) {
            app.runOnMain(() -> dismissSafely(progress));
            postError(activity, app, "Restore Failed", ex);
          }
        });
  }

  private static void dismissSafely(androidx.appcompat.app.AlertDialog dialog) {
    if (dialog != null && dialog.isShowing()) {
      dialog.dismiss();
    }
  }

  private static void postExportSuccess(Activity activity, BilliardToolBoxApp app) {
    app.runOnMain(
        () -> {
          if (!activity.isFinishing() && !activity.isDestroyed()) {
            UiSupport.showToast(activity, "Export saved");
          }
        });
  }

  private static void postError(
      Activity activity, BilliardToolBoxApp app, String title, Exception ex) {
    app.runOnMain(
        () -> {
          if (!activity.isFinishing() && !activity.isDestroyed()) {
            UiSupport.showError(activity, title, ex);
          }
        });
  }
}
