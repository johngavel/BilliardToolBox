/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.app;

import android.content.Context;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import java.nio.file.Path;

/** Resolves on-device local storage and diagnostic log paths cleanly. */
public final class AndroidPaths {

  private final Path dataDir;
  private final Path logFile;

  public AndroidPaths(Context context) {
    Path root = context.getFilesDir().toPath().resolve(ToolboxConstants.DATA_DIR_NAME);
    this.dataDir = root;
    this.logFile =
        root.resolve(ToolboxConstants.LOGS_DIR_NAME).resolve(ToolboxConstants.LOG_FILE_NAME);
  }

  public Path dataDir() {
    return dataDir;
  }

  public Path logFile() {
    return logFile;
  }
}
