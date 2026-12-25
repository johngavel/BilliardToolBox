/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.model;

/** Central application bounds, file names, and default constants for Billiard ToolBox. */
public final class ToolboxConstants {

  public static final int SCHEMA_VERSION = 1;
  public static final String GENERIC_PLAYER_ID = "generic";
  public static final String GENERIC_PLAYER_NAME = "Generic";
  public static final int MAX_PLAYER_NAME_LENGTH = 80;
  public static final int MAX_DRILL_NAME_LENGTH = 120;
  public static final int MAX_NOTE_LENGTH = 500;
  public static final int MAX_UNDO_STACK = 50;

  public static final int EIGHT_BALL_MIN_SL = 2;
  public static final int EIGHT_BALL_MAX_SL = 7;
  public static final int NINE_BALL_MIN_SL = 1;
  public static final int NINE_BALL_MAX_SL = 9;
  public static final int DEFAULT_APA_START_SL = 3;
  public static final int TIMEOUT_THRESHOLD_SL = 3;
  public static final int TIMEOUTS_LOW_SL = 2;
  public static final int TIMEOUTS_HIGH_SL = 1;

  public static final int OBJECT_BALL_MIN = 1;
  public static final int MIN_GHOST_BALLS = 6;
  public static final int MAX_GHOST_BALLS = 10;
  public static final int EIGHT_BALL_MAX_OBJECT = 8;
  public static final int NINE_BALL_NUMBER = 9;
  public static final int TEN_BALL_NUMBER = 10;
  public static final int NINE_BALL_RACK_POINTS = 10;
  public static final int NINE_BALL_TOTAL_MATCH_POINTS = 20;
  public static final int MAX_TAB_INDEX = 4;
  public static final double PERCENT_SCALE = 100.0;

  public static final int MIN_SHOT_SECONDS = 10;
  public static final int MAX_SHOT_SECONDS = 180;
  public static final int DEFAULT_SHOT_SECONDS = 20;
  public static final int DEFAULT_TIMEOUT_SECONDS = 60;
  public static final int DEFAULT_EXTENSION_SECONDS = 25;
  public static final int DEFAULT_WARNING_SECONDS = 10;
  public static final int DEFAULT_CRITICAL_SECONDS = 5;
  public static final int MILLIS_PER_SECOND = 1000;

  public static final double CORNER_FIVE_MAX = 80.0;
  public static final double FULL_DIAMOND_SPAN = 8.0;

  public static final String DATA_DIR_NAME = "billiardtoolbox";
  public static final String ACTIVE_MATCH_FILE = "active-match.json";
  public static final String MATCH_HISTORY_FILE = "match-history.json";
  public static final String TPA_ACTIVE_FILE = "tpa-active.json";
  public static final String TPA_HISTORY_FILE = "tpa-history.json";
  public static final String TIMER_STATE_FILE = "timer-state.json";
  public static final String BREAK_LOGS_FILE = "break-logs.json";
  public static final String DRILLS_FILE = "drills.json";
  public static final String DRILL_SESSIONS_FILE = "drill-sessions.json";
  public static final String PLAYERS_FILE = "players.json";
  public static final String APP_SETTINGS_FILE = "app-settings.json";
  public static final String LOGS_DIR_NAME = "logs";
  public static final String LOG_FILE_NAME = "billiardtoolbox.log";

  private ToolboxConstants() {}
}
