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
import java.time.Clock;
import java.util.List;
import java.util.Objects;

/** Rotating file logger writing diagnostic messages up to 1 MB x 3 files. */
public final class DiagnosticLogManager {

  private static final long MAX_BYTES = 1024L * 1024L;
  private static final int MAX_READ_CHARS = 128 * 1024;
  private static final String TRUNCATED_HEADER = "...(earlier log lines truncated)...\n";

  private final Path logFile;
  private final Clock clock;

  public DiagnosticLogManager(Path logFile) {
    this(logFile, Clock.systemUTC());
  }

  public DiagnosticLogManager(Path logFile, Clock clock) {
    this.logFile = Objects.requireNonNull(logFile, "logFile");
    this.clock = Objects.requireNonNull(clock, "clock");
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
      String line = clock.instant() + " [" + level + "] " + message + '\n';
      byte[] bytes = line.getBytes(StandardCharsets.UTF_8);
      Files.write(logFile, bytes, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    } catch (IOException ex) {
      android.util.Log.w("BilliardToolBox", "Unable to write log", ex);
    }
  }

  public synchronized String readAll() {
    List<Path> files =
        List.of(
            logFile.resolveSibling(logFile.getFileName() + ".2"),
            logFile.resolveSibling(logFile.getFileName() + ".1"),
            logFile);
    StringBuilder sb = new StringBuilder();
    try {
      for (Path p : files) {
        if (Files.exists(p)) {
          sb.append(new String(Files.readAllBytes(p), StandardCharsets.UTF_8));
        }
      }
    } catch (IOException ex) {
      return "Unable to read log file: " + ex.getMessage();
    }
    if (sb.length() == 0) {
      return "(No diagnostic log entries recorded yet.)";
    }
    if (sb.length() > MAX_READ_CHARS) {
      return TRUNCATED_HEADER + sb.substring(sb.length() - MAX_READ_CHARS);
    }
    return sb.toString();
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
