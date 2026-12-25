/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import com.gavel.billiardtoolbox.R;
import java.time.Clock;
import java.time.LocalDate;

/** Reusable date-range picker bar with optional 30d / 90d / This Year / All Time presets. */
final class DateFilterBar {

  private static final long DAYS_30 = 30L;
  private static final long DAYS_90 = 90L;

  private DateFilterBar() {}

  static LocalDate[] attach(
      Context context,
      Clock clock,
      LinearLayout parent,
      boolean includePresets,
      Runnable onChanged) {
    LocalDate[] range = {null, null};
    Button fromBtn = UiSupport.makeSmallButton(context, "From: Any", null);
    Button toBtn = UiSupport.makeSmallButton(context, "To: Any", null);
    Runnable syncAndNotify =
        () -> {
          String fromVal = range[0] == null ? "Any" : range[0].toString();
          String toVal = range[1] == null ? "Any" : range[1].toString();
          fromBtn.setText(context.getString(R.string.date_from_format, fromVal));
          toBtn.setText(context.getString(R.string.date_to_format, toVal));
          onChanged.run();
        };
    bindDateButton(context, fromBtn, range, 0, syncAndNotify);
    bindDateButton(context, toBtn, range, 1, syncAndNotify);
    if (includePresets) {
      parent.addView(buildPresetRow(context, clock, range, syncAndNotify));
    }
    parent.addView(
        buildCustomDateRow(
            context, fromBtn, toBtn, includePresets, () -> clearRange(range, syncAndNotify)));
    return range;
  }

  private static LinearLayout buildCustomDateRow(
      Context context, Button fromBtn, Button toBtn, boolean includePresets, Runnable onClear) {
    LinearLayout customRow = UiSupport.makeRow(context);
    customRow.addView(fromBtn, UiSupport.weightedParams(context, UiSupport.GAP_XS));
    customRow.addView(
        toBtn, UiSupport.weightedParams(context, includePresets ? 0 : UiSupport.GAP_XS));
    if (!includePresets) {
      customRow.addView(
          UiSupport.makeSmallButton(context, "Clear Dates", v -> onClear.run()),
          UiSupport.weightedParams(context, 0));
    }
    return customRow;
  }

  private static void clearRange(LocalDate[] range, Runnable syncAndNotify) {
    range[0] = null;
    range[1] = null;
    syncAndNotify.run();
  }

  private static void bindDateButton(
      Context context, Button button, LocalDate[] range, int index, Runnable onPicked) {
    button.setOnClickListener(
        v ->
            UiSupport.pickDate(
                context,
                range[index],
                d -> {
                  range[index] = d;
                  onPicked.run();
                }));
  }

  private static LinearLayout buildPresetRow(
      Context context, Clock clock, LocalDate[] range, Runnable syncAndNotify) {
    LinearLayout row = UiSupport.makeRow(context);
    LocalDate today = LocalDate.now(clock);
    row.addView(
        UiSupport.makeSmallButton(
            context, "All Time", v -> applyRange(range, null, null, syncAndNotify)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    row.addView(
        UiSupport.makeSmallButton(
            context, "30d", v -> applyRange(range, today.minusDays(DAYS_30), today, syncAndNotify)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    row.addView(
        UiSupport.makeSmallButton(
            context, "90d", v -> applyRange(range, today.minusDays(DAYS_90), today, syncAndNotify)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    row.addView(
        UiSupport.makeSmallButton(
            context,
            "This Year",
            v -> applyRange(range, today.withDayOfYear(1), today, syncAndNotify)),
        UiSupport.weightedParams(context, 0));
    return row;
  }

  private static void applyRange(
      LocalDate[] range, LocalDate from, LocalDate to, Runnable syncAndNotify) {
    range[0] = from;
    range[1] = to;
    syncAndNotify.run();
  }

  static void bindSpinnerRefresh(Spinner spinner, Runnable onChanged) {
    int[] lastPos = {spinner.getSelectedItemPosition()};
    spinner.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          @Override
          public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
            if (pos != lastPos[0]) {
              lastPos[0] = pos;
              onChanged.run();
            }
          }

          @Override
          public void onNothingSelected(AdapterView<?> parent) {}
        });
  }
}
