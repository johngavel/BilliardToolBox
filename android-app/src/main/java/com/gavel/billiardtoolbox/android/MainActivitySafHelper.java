/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android;

import android.content.Context;
import android.net.Uri;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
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
    app.setPendingExportPayload(payload);
    try {
      Files.write(
          new File(context.getCacheDir(), EXPORT_CACHE_NAME).toPath(),
          (payload == null ? "" : payload).getBytes(StandardCharsets.UTF_8));
    } catch (IOException ex) {
      app.logger().log("WARN", "Unable to stage export cache file: " + ex.getMessage());
    }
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
    app.setPendingExportPayload("");
    try {
      Files.deleteIfExists(new File(context.getCacheDir(), EXPORT_CACHE_NAME).toPath());
    } catch (IOException ex) {
      app.logger().log("WARN", "Unable to delete staged export cache file: " + ex.getMessage());
    }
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
}
