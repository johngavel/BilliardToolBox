/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.ScrollView;
import android.widget.TextView;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.BuildInfo;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Help &amp; About dialog with version, third-party licenses, and diagnostic log viewer. */
public final class AboutAndLogsDialog {

  private static final String NOTICES_ASSET = "third_party_notices.txt";
  private static final int BUFFER_SIZE = 4096;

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
            + "- Shot Clock: 20/30/45/60s timer, 60s timeout, +Extension, 5s countdown ticks.\n"
            + "- TPA & Analytics: Solo/1v1 Accu-Stats scorer, Career TPA & Equalizer trends.\n"
            + "- Drills & Lab: Drills counter, Break Log & interactive Geometry Lab.\n"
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
            .setNeutralButton(
                "Open-Source Licenses", (d, w) -> showOpenSourceLicenses(context, app))
            .setNegativeButton("Diagnostic Logs", (d, w) -> showDiagnosticLogs(context, app))
            .create());
  }

  private static void showOpenSourceLicenses(Context context, BilliardToolBoxApp app) {
    app.runIo(
        () -> {
          String notices = readBundledNotices(context, app);
          app.runOnMain(() -> displayNoticesDialog(context, notices));
        });
  }

  private static void displayNoticesDialog(Context context, String notices) {
    TextView body = UiSupport.makeBodyText(context, notices);
    body.setTypeface(Typeface.MONOSPACE);
    body.setTextSize(TypedValue.COMPLEX_UNIT_SP, UiSupport.SP_SMALL);
    int pad = UiSupport.dp(context, UiSupport.PAD_DIALOG);
    body.setPadding(pad, UiSupport.dp(context, UiSupport.PAD_COMPACT), pad, pad);
    body.setTextIsSelectable(true);
    ScrollView scroll = new ScrollView(context);
    scroll.addView(body);
    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Open-Source Licenses")
            .setView(scroll)
            .setPositiveButton("Close", null)
            .setNeutralButton(
                "Copy", (d, w) -> UiSupport.copyToClipboard(context, "Licenses", notices))
            .create());
  }

  private static String readBundledNotices(Context context, BilliardToolBoxApp app) {
    try (InputStream in = context.getAssets().open(NOTICES_ASSET);
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      byte[] buf = new byte[BUFFER_SIZE];
      int read;
      while ((read = in.read(buf)) != -1) {
        out.write(buf, 0, read);
      }
      return out.toString(StandardCharsets.UTF_8.name());
    } catch (IOException ex) {
      app.logger().log("WARN", "Unable to read bundled notices: " + ex.getMessage());
      return "MIT License (c) 2026 John J. Gavel. Runtime dependencies: Apache License 2.0.";
    }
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
