/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.app;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Objects;

/** Rotating file logger writing diagnostic messages up to 1 MB x 3 files. */
public final class DiagnosticLogManager {

  private static final long MAX_BYTES = 1024L * 1024L;
  private final Path logFile;

  public DiagnosticLogManager(Path logFile) {
    this.logFile = Objects.requireNonNull(logFile, "logFile");
  }

  public synchronized void log(String level, String message) {
    try {
      Path parent = logFile.getParent();
      if (parent != null) {
        Files.createDirectories(parent);
      }
      if (Files.exists(logFile) && Files.size(logFile) >= MAX_BYTES) {
        rotate();
      }
      String line = Instant.now() + " [" + level + "] " + message + '\n';
      byte[] bytes = line.getBytes(StandardCharsets.UTF_8);
      Files.write(logFile, bytes, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    } catch (IOException ex) {
      android.util.Log.w("BilliardToolBox", "Unable to write log", ex);
    }
  }

  public synchronized String readAll() {
    if (!Files.exists(logFile)) {
      return "(No diagnostic log entries recorded yet.)";
    }
    try {
      return new String(Files.readAllBytes(logFile), StandardCharsets.UTF_8);
    } catch (IOException ex) {
      return "Unable to read log file: " + ex.getMessage();
    }
  }

  private void rotate() throws IOException {
    Path two = logFile.resolveSibling(logFile.getFileName() + ".2");
    Path one = logFile.resolveSibling(logFile.getFileName() + ".1");
    if (Files.exists(one)) {
      Files.move(one, two, StandardCopyOption.REPLACE_EXISTING);
    }
    Files.move(logFile, one, StandardCopyOption.REPLACE_EXISTING);
  }
}
