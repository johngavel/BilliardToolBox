/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.ApaRaceCharts;
import com.gavel.billiardtoolbox.core.model.RuleEntry;
import com.gavel.billiardtoolbox.core.model.RuleTopic;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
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
            context, "Interactive APA Race & 20-0 Lookup", v -> showApaChartDialog(context)));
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

    List<Integer> sl8 = new ArrayList<>();
    for (int i = ToolboxConstants.EIGHT_BALL_MIN_SL; i <= ToolboxConstants.EIGHT_BALL_MAX_SL; i++) {
      sl8.add(i);
    }
    Spinner p1Sl8 = UiSupport.makeSpinner(context, sl8);
    Spinner p2Sl8 = UiSupport.makeSpinner(context, sl8);
    p1Sl8.setSelection(2);
    p2Sl8.setSelection(3);
    TextView raceOut8 = UiSupport.makeBodyText(context, "Race: 3 vs 4");

    col.addView(UiSupport.makeSectionTitle(context, "APA 8-Ball Race Calculator"));
    col.addView(p1Sl8);
    col.addView(p2Sl8);
    col.addView(raceOut8);
    col.addView(
        UiSupport.makePrimaryButton(
            context,
            "Lookup 8-Ball Race",
            v -> {
              int s1 = (Integer) p1Sl8.getSelectedItem();
              int s2 = (Integer) p2Sl8.getSelectedItem();
              int[] race = ApaRaceCharts.eightBallRace(s1, s2);
              String p1Text =
                  context
                      .getResources()
                      .getQuantityString(R.plurals.rules_sl_race, race[0], s1, race[0]);
              String p2Text =
                  context
                      .getResources()
                      .getQuantityString(R.plurals.rules_sl_race, race[1], s2, race[1]);
              raceOut8.setText(context.getString(R.string.pair_separator, p1Text, p2Text));
            }));
    col.addView(UiSupport.verticalSpacer(context, 12));

    List<Integer> sl9 = new ArrayList<>();
    for (int i = ToolboxConstants.NINE_BALL_MIN_SL; i <= ToolboxConstants.NINE_BALL_MAX_SL; i++) {
      sl9.add(i);
    }
    Spinner loserSl9 = UiSupport.makeSpinner(context, sl9);
    loserSl9.setSelection(3);
    EditText loserPtsInput = UiSupport.makeNumberInput(context, "Loser ball points scored", "20");
    TextView result9 =
        UiSupport.makeBodyText(context, "SL 4 Target: 31 pts | 20 pts -> Split 14-6");

    col.addView(UiSupport.makeSectionTitle(context, "APA 9-Ball Target & 20-0 Lookup"));
    UiSupport.addLabeledField(col, context, "Loser Skill Level (1-9)", loserSl9);
    UiSupport.addLabeledField(col, context, "Loser Ball Points Scored", loserPtsInput);
    col.addView(result9);
    col.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Lookup 9-Ball Split",
            v -> {
              int sl = (Integer) loserSl9.getSelectedItem();
              int target = ApaRaceCharts.nineBallTargetPoints(sl);
              int pts = 0;
              try {
                pts = Math.max(0, Integer.parseInt(loserPtsInput.getText().toString().trim()));
              } catch (Exception ignored) {
              }
              int[] split = ApaRaceCharts.nineBallMatchPoints(sl, pts);
              result9.setText(
                  context.getString(
                      R.string.rules_nine_ball_format,
                      String.valueOf(sl),
                      target,
                      pts,
                      split[0],
                      split[1]));
            }));

    new MaterialAlertDialogBuilder(context)
        .setTitle("APA Race & 20-0 Lookup")
        .setView(scroll)
        .setPositiveButton("Close", null)
        .show();
  }
}
