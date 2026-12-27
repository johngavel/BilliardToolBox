/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.content.Intent;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.BuildInfo;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Help &amp; About dialog with version/license notices and Copy/Share diagnostic log viewer. */
public final class AboutAndLogsDialog {

  private AboutAndLogsDialog() {}

  public static void show(Context context, BilliardToolBoxApp app) {
    String message =
        "Billiard ToolBox v"
            + BuildInfo.version()
            + "\n100% Offline Practice Match & Skills Utility"
            + "\n\nRepository: https://github.com/johngavel/BilliardToolBox"
            + "\nCopyright (c) 2026 John J. Gavel (SPDX-License-Identifier: MIT)"
            + "\n\nQuick Help:\n"
            + "- Scorekeeper: APA 8-Ball/9-Ball races, 9-ball rack taps (9 always spots),"
            + " Play-the-Ghost, Winner SL step-up, Combined TPA, Undo & Share Summary.\n"
            + "- Shot Clock: 20/30/45/60s timer, 60s timeout, +Extension, Reset Match Timer.\n"
            + "- TPA & Analytics: Solo/1v1 Accu-Stats scorer, Career TPA & Equalizer trends.\n"
            + "- Drills & Lab: Drills counter, Break Log & interactive Geometry Lab.\n"
            + "\nOpen-Source Notices: AndroidX AppCompat, Material Components, Gson, JUnit 6,"
            + " ArchUnit, Robolectric."
            + "\nReference Notice: Unofficial practice companion modeled after APA Equalizer rules"
            + " and Accu-Stats TPA formulas."
            + "\n\nLocal Data Directory:\n"
            + app.repository().getDataDir();

    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("About Billiard ToolBox")
            .setMessage(message)
            .setPositiveButton("Close", null)
            .setNeutralButton("Diagnostic Logs", (d, w) -> showDiagnosticLogs(context, app))
            .create());
  }

  private static void showDiagnosticLogs(Context context, BilliardToolBoxApp app) {
    app.runIo(
        () -> {
          String logs = app.logger().readAll();
          app.runOnMain(
              () ->
                  DialogLifecycleHelper.showTracked(
                      context,
                      new MaterialAlertDialogBuilder(context)
                          .setTitle("Diagnostic Logs")
                          .setMessage(logs)
                          .setPositiveButton(
                              "Share Log",
                              (d, w) -> {
                                Intent intent = new Intent(Intent.ACTION_SEND);
                                intent.setType("text/plain");
                                intent.putExtra(Intent.EXTRA_SUBJECT, "Billiard ToolBox Logs");
                                intent.putExtra(Intent.EXTRA_TEXT, logs);
                                context.startActivity(
                                    Intent.createChooser(intent, "Share Diagnostic Logs"));
                              })
                          .setNeutralButton(
                              "Copy Log",
                              (d, w) -> UiSupport.copyToClipboard(context, "Logs", logs))
                          .setNegativeButton("Close", null)
                          .create()));
        });
  }
}
