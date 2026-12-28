/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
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
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Offline APA &amp; Accu-Stats Rules Quick-Reference tab with topic filter chips, search,
 * expandable rule cards, and direct APA Race &amp; 20-0 Charts dialog.
 */
public final class RulesTabView {

  private static final int CHART_CELL_H_PAD = 4;
  private static final int CHART_CELL_V_PAD = 5;

  private final Context context;
  private final BilliardToolBoxApp app;
  private final ScrollView root;
  private final LinearLayout resultsContainer;
  private final Map<RuleTopic, MaterialButton> topicChips = new LinkedHashMap<>();
  private final Set<String> expandedIds = new HashSet<>();
  private MaterialButton allChip;
  private RuleTopic selectedTopic = null;
  private String searchQuery = "";

  public RulesTabView(Context context, BilliardToolBoxApp app) {
    this.context = context;
    this.app = app;
    this.root = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, pad, pad, pad);
    root.addView(col);

    col.addView(buildHeaderCard());
    resultsContainer = UiSupport.makeColumn(context);
    col.addView(resultsContainer);
    updateChipHighlights();
    renderResults();
  }

  private LinearLayout buildHeaderCard() {
    LinearLayout headerCard = UiSupport.makeCard(context);
    headerCard.addView(UiSupport.makeSectionTitle(context, "Offline APA & TPA Rules Reference"));
    headerCard.addView(
        UiSupport.makeSecondaryButton(
            context, "APA Race & 20-0 Charts", v -> showApaChartDialog(context)));
    headerCard.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));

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
    headerCard.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    headerCard.addView(buildChipBar());
    return headerCard;
  }

  private HorizontalScrollView buildChipBar() {
    HorizontalScrollView chipScroll = new HorizontalScrollView(context);
    LinearLayout chipRow = new LinearLayout(context);
    chipRow.setOrientation(LinearLayout.HORIZONTAL);
    chipRow.setLayoutParams(
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    allChip =
        UiSupport.makeSmallButton(
            context,
            "All",
            v -> {
              selectedTopic = null;
              updateChipHighlights();
              renderResults();
            });
    chipRow.addView(allChip);
    chipRow.addView(UiSupport.horizontalSpacer(context, UiSupport.GAP_XS));

    for (RuleTopic topic : RuleTopic.values()) {
      MaterialButton chip =
          UiSupport.makeSmallButton(
              context,
              topic.label(),
              v -> {
                selectedTopic = topic;
                updateChipHighlights();
                renderResults();
              });
      topicChips.put(topic, chip);
      chipRow.addView(chip);
      chipRow.addView(UiSupport.horizontalSpacer(context, UiSupport.GAP_XS));
    }
    chipScroll.addView(chipRow);
    return chipScroll;
  }

  private void updateChipHighlights() {
    styleChip(allChip, selectedTopic == null);
    for (Map.Entry<RuleTopic, MaterialButton> entry : topicChips.entrySet()) {
      styleChip(entry.getValue(), entry.getKey() == selectedTopic);
    }
  }

  private void styleChip(MaterialButton chip, boolean selected) {
    if (selected) {
      chip.setBackgroundTintList(ColorStateList.valueOf(UiSupport.color(context, R.color.accent)));
      chip.setTextColor(UiSupport.color(context, android.R.color.white));
    } else {
      chip.setBackgroundTintList(
          ColorStateList.valueOf(UiSupport.color(context, android.R.color.transparent)));
      chip.setTextColor(UiSupport.color(context, R.color.accent_pill_fg));
    }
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
    boolean forceExpand = !searchQuery.isBlank();
    for (RuleEntry entry : entries) {
      resultsContainer.addView(buildRuleCard(entry, forceExpand));
    }
  }

  private LinearLayout buildRuleCard(RuleEntry entry, boolean forceExpand) {
    LinearLayout card = UiSupport.makeCard(context);
    boolean isExpanded = forceExpand || expandedIds.contains(entry.id());

    LinearLayout topRow = UiSupport.makeRow(context);
    topRow.addView(UiSupport.makePill(context, entry.topic().label(), true));
    topRow.addView(UiSupport.horizontalSpacer(context, UiSupport.GAP_MD));
    TextView toggleHint =
        UiSupport.makeMutedText(context, isExpanded ? "Tap to collapse" : "Tap to expand");
    topRow.addView(toggleHint);
    card.addView(topRow);
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_XS));
    card.addView(UiSupport.makeSectionTitle(context, entry.title()));

    TextView body = UiSupport.makeBodyText(context, entry.summary());
    body.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
    card.addView(body);
    card.setOnClickListener(
        v -> {
          boolean nowVisible = body.getVisibility() != View.VISIBLE;
          body.setVisibility(nowVisible ? View.VISIBLE : View.GONE);
          toggleHint.setText(nowVisible ? "Tap to collapse" : "Tap to expand");
          if (nowVisible) {
            expandedIds.add(entry.id());
          } else {
            expandedIds.remove(entry.id());
          }
        });
    return card;
  }

  public static void showApaChartDialog(Context context) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(col);

    col.addView(UiSupport.makeSectionTitle(context, "APA 8-Ball Race Chart (SL 2-7)"));
    col.addView(
        UiSupport.makeMutedText(
            context, "Row = Player 1 SL | Column = Player 2 SL (shows P1-P2 racks to win)"));
    col.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    col.addView(buildEightBallChart(context));
    col.addView(UiSupport.verticalSpacer(context, UiSupport.PAD_CARD));

    col.addView(UiSupport.makeSectionTitle(context, "APA 9-Ball Targets & 20-0 Chart (SL 1-9)"));
    col.addView(
        UiSupport.makeMutedText(
            context, "Loser's ball points determine the 20-0 match split (winner-loser)"));
    col.addView(UiSupport.makeMutedText(context, "Swipe table horizontally to view all columns"));
    col.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    col.addView(buildNineBallChart(context));

    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("APA Race & 20-0 Charts")
            .setView(scroll)
            .setPositiveButton("Close", null)
            .create());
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
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, UiSupport.SP_SMALL);
    tv.setGravity(Gravity.CENTER);
    int hPad = UiSupport.dp(context, CHART_CELL_H_PAD);
    int vPad = UiSupport.dp(context, CHART_CELL_V_PAD);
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
