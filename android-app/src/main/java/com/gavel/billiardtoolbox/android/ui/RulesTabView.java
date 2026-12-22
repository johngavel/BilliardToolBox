/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.ApaRaceCharts;
import com.gavel.billiardtoolbox.core.model.RuleEntry;
import com.gavel.billiardtoolbox.core.model.RuleTopic;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;

/**
 * Offline APA & Accu-Stats Rules Quick-Reference tab with topic filters, search, and race chart.
 */
public final class RulesTabView {

  private final Context context;
  private final BilliardToolBoxApp app;
  private final ScrollView root;
  private final LinearLayout resultsContainer;
  private RuleTopic selectedTopic = null;
  private String searchQuery = "";

  public RulesTabView(Context context, BilliardToolBoxApp app) {
    this.context = context;
    this.app = app;
    this.root = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    col.setPadding(pad, pad, pad, pad);
    root.addView(col);

    LinearLayout headerCard = UiSupport.makeCard(context);
    headerCard.addView(UiSupport.makeSectionTitle(context, "Offline APA & TPA Rules Reference"));
    headerCard.addView(
        UiSupport.makeSecondaryButton(
            context, "APA Race & 20-0 Charts", v -> showApaChartDialog(context)));
    headerCard.addView(UiSupport.verticalSpacer(context, 8));

    EditText searchInput =
        UiSupport.makeInput(context, "Search rules, fouls, timeouts, TPA...", "");
    searchInput.addTextChangedListener(
        new TextWatcher() {
          @Override
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          @Override
          public void onTextChanged(CharSequence s, int start, int before, int count) {
            searchQuery = s == null ? "" : s.toString();
            renderResults();
          }

          @Override
          public void afterTextChanged(Editable s) {}
        });
    headerCard.addView(searchInput);
    headerCard.addView(UiSupport.verticalSpacer(context, 8));

    HorizontalScrollView chipScroll = new HorizontalScrollView(context);
    LinearLayout chipRow = UiSupport.makeRow(context);
    chipRow.addView(
        UiSupport.makeSmallButton(
            context,
            "All",
            v -> {
              selectedTopic = null;
              renderResults();
            }),
        UiSupport.weightedParams(context, 4));
    for (RuleTopic topic : RuleTopic.values()) {
      chipRow.addView(
          UiSupport.makeSmallButton(
              context,
              topic.label(),
              v -> {
                selectedTopic = topic;
                renderResults();
              }));
      View sp = new View(context);
      sp.setLayoutParams(new LinearLayout.LayoutParams(UiSupport.dp(context, 4), 1));
      chipRow.addView(sp);
    }
    chipScroll.addView(chipRow);
    headerCard.addView(chipScroll);
    col.addView(headerCard);

    resultsContainer = UiSupport.makeColumn(context);
    col.addView(resultsContainer);
    renderResults();
  }

  public View view() {
    return root;
  }

  public void renderResults() {
    resultsContainer.removeAllViews();
    List<RuleEntry> entries = app.rulesCatalog().search(selectedTopic, searchQuery);
    if (entries.isEmpty()) {
      resultsContainer.addView(UiSupport.makeMutedText(context, "No matching rule cards found."));
      return;
    }
    for (RuleEntry entry : entries) {
      LinearLayout card = UiSupport.makeCard(context);
      card.addView(UiSupport.makePill(context, entry.topic().label(), true));
      card.addView(UiSupport.verticalSpacer(context, 4));
      card.addView(UiSupport.makeSectionTitle(context, entry.title()));
      card.addView(UiSupport.makeBodyText(context, entry.summary()));
      resultsContainer.addView(card);
    }
  }

  public static void showApaChartDialog(Context context) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    col.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    scroll.addView(col);

    col.addView(UiSupport.makeSectionTitle(context, "APA 8-Ball Race Chart (SL 2-7)"));
    col.addView(
        UiSupport.makeMutedText(
            context, "Row = Player 1 SL | Column = Player 2 SL (shows P1-P2 racks to win)"));
    col.addView(UiSupport.verticalSpacer(context, 6));
    col.addView(buildEightBallChart(context));
    col.addView(UiSupport.verticalSpacer(context, 14));

    col.addView(UiSupport.makeSectionTitle(context, "APA 9-Ball Targets & 20-0 Chart (SL 1-9)"));
    col.addView(
        UiSupport.makeMutedText(
            context, "Loser's ball points determine the 20-0 match split (winner-loser)"));
    col.addView(UiSupport.verticalSpacer(context, 6));
    col.addView(buildNineBallChart(context));

    new MaterialAlertDialogBuilder(context)
        .setTitle("APA Race & 20-0 Charts")
        .setView(scroll)
        .setPositiveButton("Close", null)
        .show();
  }

  private static View buildEightBallChart(Context context) {
    HorizontalScrollView hScroll = new HorizontalScrollView(context);
    TableLayout table = new TableLayout(context);
    TableRow header = new TableRow(context);
    header.addView(makeChartCell(context, "P1\\P2", true));
    for (int s2 = ToolboxConstants.EIGHT_BALL_MIN_SL;
        s2 <= ToolboxConstants.EIGHT_BALL_MAX_SL;
        s2++) {
      header.addView(makeChartCell(context, "SL " + s2, true));
    }
    table.addView(header);

    for (int s1 = ToolboxConstants.EIGHT_BALL_MIN_SL;
        s1 <= ToolboxConstants.EIGHT_BALL_MAX_SL;
        s1++) {
      TableRow row = new TableRow(context);
      row.addView(makeChartCell(context, "SL " + s1, true));
      for (int s2 = ToolboxConstants.EIGHT_BALL_MIN_SL;
          s2 <= ToolboxConstants.EIGHT_BALL_MAX_SL;
          s2++) {
        int[] race = ApaRaceCharts.eightBallRace(s1, s2);
        row.addView(makeChartCell(context, race[0] + "-" + race[1], false));
      }
      table.addView(row);
    }
    hScroll.addView(table);
    return hScroll;
  }

  private static View buildNineBallChart(Context context) {
    HorizontalScrollView hScroll = new HorizontalScrollView(context);
    TableLayout table = new TableLayout(context);
    String[] headers = {
      "SL", "Win", "20-0", "19-1", "18-2", "17-3", "16-4", "15-5", "14-6", "13-7", "12-8"
    };
    TableRow header = new TableRow(context);
    for (String h : headers) {
      header.addView(makeChartCell(context, h, true));
    }
    table.addView(header);

    for (int sl = ToolboxConstants.NINE_BALL_MIN_SL;
        sl <= ToolboxConstants.NINE_BALL_MAX_SL;
        sl++) {
      int target = ApaRaceCharts.nineBallTargetPoints(sl);
      int[] cutoffs = ApaRaceCharts.nineBallThresholdRow(sl);
      TableRow row = new TableRow(context);
      row.addView(makeChartCell(context, "SL " + sl, true));
      row.addView(makeChartCell(context, String.valueOf(target), true));
      row.addView(makeChartCell(context, formatRange(0, cutoffs[0] - 1), false));
      for (int i = 0; i < cutoffs.length; i++) {
        int hi = i + 1 < cutoffs.length ? cutoffs[i + 1] - 1 : target - 1;
        row.addView(makeChartCell(context, formatRange(cutoffs[i], hi), false));
      }
      table.addView(row);
    }
    hScroll.addView(table);
    return hScroll;
  }

  private static TextView makeChartCell(Context context, String text, boolean header) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
    tv.setGravity(Gravity.CENTER);
    int hPad = UiSupport.dp(context, 7);
    int vPad = UiSupport.dp(context, 5);
    tv.setPadding(hPad, vPad, hPad, vPad);
    if (header) {
      tv.setTypeface(Typeface.DEFAULT_BOLD);
      tv.setTextColor(UiSupport.color(context, R.color.accent_pill_fg));
      tv.setBackgroundColor(UiSupport.color(context, R.color.accent_pill_bg));
    } else {
      tv.setTextColor(UiSupport.color(context, R.color.text_primary));
    }
    return tv;
  }

  private static String formatRange(int lo, int hi) {
    return lo >= hi ? String.valueOf(lo) : lo + "-" + hi;
  }
}
