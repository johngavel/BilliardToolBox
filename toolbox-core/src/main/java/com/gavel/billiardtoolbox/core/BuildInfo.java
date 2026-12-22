/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Exposes application version metadata embedded during the build. */
public final class BuildInfo {

  private static final String RESOURCE_PATH = "/billiardtoolbox-version.properties";
  private static final String UNKNOWN_VERSION = "0.0.0+0";

  private BuildInfo() {}

  /**
   * Returns the formatted application version string ({@code <appVersion>+<buildNumber>}).
   *
   * @return embedded version string, or {@code 0.0.0+0} if unavailable
   */
  public static String version() {
    Properties props = new Properties();
    try (InputStream in = BuildInfo.class.getResourceAsStream(RESOURCE_PATH)) {
      if (in == null) {
        return UNKNOWN_VERSION;
      }
      props.load(in);
      String value = props.getProperty("version", UNKNOWN_VERSION).trim();
      return value.isEmpty() ? UNKNOWN_VERSION : value;
    } catch (IOException ex) {
      return UNKNOWN_VERSION;
    }
  }
}
