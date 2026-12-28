/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.AnalyticsDisciplineFilter;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.TpaErrorCounts;
import com.gavel.billiardtoolbox.core.service.PracticeAnalyticsService;
import com.gavel.billiardtoolbox.core.service.StatsExporter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/** Equalizer Practice Analytics &amp; Career TPA Trends dashboard dialog. */
public final class AnalyticsDashboardDialog {

  private record DashFilters(
      EditText playerFilter,
      Spinner disciplineSpinner,
      Spinner sizeSpinner,
      LocalDate[] dateRange) {}

  private AnalyticsDashboardDialog() {}

  public static void appendCareerQuickSummaryCard(
      Context context, BilliardToolBoxApp app, LinearLayout parent) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(UiSupport.makeSectionTitle(context, "Lifetime Practice Snapshot"));
    try {
      PracticeAnalyticsService.EqualizerDashboard dash =
          app.analyticsService().computeDashboard(null, null, null, null);
      PracticeAnalyticsService.CareerTpaSummary career = dash.careerTpa();
      card.addView(
          UiSupport.makeBodyText(
              context,
              String.format(
                  Locale.US,
                  "Career TPA: %s across %s (%s pocketed)",
                  UiSupport.formatTpa(career.careerTpa()),
                  plural(career.sessionCount(), "session"),
                  plural(career.totalBallsPocketed(), "ball"))));
      card.addView(
          UiSupport.makeMutedText(
              context,
              String.format(
                  Locale.US,
                  "8-Ball: %s (%.0f%% win)  |  9-Ball: %s (%.2f PPI)  |  Ghost: %d (%.0f%%)",
                  plural(dash.eightBall().matches(), "match", "matches"),
                  dash.eightBall().winPercent(),
                  plural(dash.nineBall().matches(), "match", "matches"),
                  dash.nineBall().pointsPerInning(),
                  dash.ghostMatches(),
                  dash.ghostRunOutPercent())));
    } catch (Exception ex) {
      card.addView(UiSupport.makeMutedText(context, "Analytics unavailable: " + ex.getMessage()));
    }
    parent.addView(card);
  }

  public static void show(
      Context context, BilliardToolBoxApp app, BiConsumer<String, String> exportHandler) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout root = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    root.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(root);

    LinearLayout report = UiSupport.makeColumn(context);
    Runnable[] renderRef = new Runnable[1];
    DashFilters filters = buildFilters(context, app, root, () -> renderRef[0].run());
    renderRef[0] = () -> renderReport(context, app, filters, report);

    LinearLayout actionRow = UiSupport.makeRow(context);
    actionRow.addView(
        UiSupport.makeSmallButton(context, "Refresh Stats", v -> renderRef[0].run()),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    actionRow.addView(
        UiSupport.makeSmallButton(
            context,
            "Export All TPA CSV",
            v -> {
              try {
                exportHandler.accept(
                    "billiardtoolbox-tpa.csv",
                    StatsExporter.exportTpaCsv(app.tpaService().listHistory(null)));
              } catch (Exception ex) {
                UiSupport.showError(context, "Export Failed", ex);
              }
            }),
        UiSupport.weightedParams(context, 0));
    root.addView(actionRow);
    root.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    root.addView(report);
    renderRef[0].run();

    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Practice Analytics & Equalizer Trends")
            .setView(scroll)
            .setPositiveButton("Close", null)
            .create());
  }

  private static DashFilters buildFilters(
      Context context, BilliardToolBoxApp app, LinearLayout root, Runnable onApply) {
    EditText playerFilter = UiSupport.makeInput(context, "Blank = Primary User", "");
    Spinner disciplineSpinner =
        UiSupport.makeSpinner(context, List.of(AnalyticsDisciplineFilter.values()));
    List<String> sizeChoices = new ArrayList<>();
    sizeChoices.add("All Tables");
    for (TableSize ts : TableSize.values()) {
      sizeChoices.add(ts.label());
    }
    Spinner sizeSpinner = UiSupport.makeSpinner(context, sizeChoices);
    DateFilterBar.bindSpinnerRefresh(disciplineSpinner, onApply);
    DateFilterBar.bindSpinnerRefresh(sizeSpinner, onApply);
    UiSupport.addLabeledField(root, context, "Player Filter", playerFilter);
    UiSupport.addLabeledField(root, context, "Discipline", disciplineSpinner);
    UiSupport.addLabeledField(root, context, "Table Size", sizeSpinner);
    LocalDate[] dateRange = DateFilterBar.attach(context, app.clock(), root, true, onApply);
    return new DashFilters(playerFilter, disciplineSpinner, sizeSpinner, dateRange);
  }

  private static void renderReport(
      Context context, BilliardToolBoxApp app, DashFilters f, LinearLayout report) {
    report.removeAllViews();
    TableSize ts =
        f.sizeSpinner().getSelectedItemPosition() == 0
            ? null
            : TableSize.values()[f.sizeSpinner().getSelectedItemPosition() - 1];
    AnalyticsDisciplineFilter disc =
        (AnalyticsDisciplineFilter) f.disciplineSpinner().getSelectedItem();
    try {
      PracticeAnalyticsService.EqualizerDashboard d =
          app.analyticsService()
              .computeDashboard(
                  f.playerFilter().getText().toString(),
                  disc,
                  ts,
                  f.dateRange()[0],
                  f.dateRange()[1]);
      report.addView(buildCareerTpaCard(context, d.careerTpa()));
      report.addView(buildEqualizerCard(context, d));
    } catch (Exception ex) {
      report.addView(UiSupport.makeMutedText(context, "Error: " + ex.getMessage()));
    }
  }

  private static LinearLayout buildCareerTpaCard(
      Context context, PracticeAnalyticsService.CareerTpaSummary c) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(UiSupport.makeSectionTitle(context, "Career Accu-Stats TPA"));
    TpaErrorCounts ec = c.errorCounts();
    card.addView(
        UiSupport.makeBodyText(
            context,
            String.format(
                Locale.US,
                "Cumulative TPA: %s (%s, %s, %s)",
                UiSupport.formatTpa(c.careerTpa()),
                plural(c.sessionCount(), "session"),
                plural(c.totalBallsPocketed(), "ball"),
                plural(ec.totalErrors(), "error"))));
    card.addView(
        UiSupport.makeMutedText(
            context,
            String.format(
                Locale.US,
                "Error Shares - Miss %.1f%% | Break %.1f%% | Kick %.1f%% | Safety %.1f%% | Position %.1f%%",
                c.missErrorSharePercent(),
                c.breakErrorSharePercent(),
                c.kickErrorSharePercent(),
                c.safetyErrorSharePercent(),
                c.positionErrorSharePercent())));
    for (PracticeAnalyticsService.TpaProgressionPoint pt : c.progression()) {
      card.addView(
          UiSupport.makeMutedText(
              context,
              String.format(
                  Locale.US,
                  "  %s (%s): Match %s -> Career %s",
                  pt.sessionDate(),
                  pt.sourceLabel(),
                  UiSupport.formatTpa(pt.matchTpa()),
                  UiSupport.formatTpa(pt.cumulativeTpa()))));
    }
    return card;
  }

  private static LinearLayout buildEqualizerCard(
      Context context, PracticeAnalyticsService.EqualizerDashboard d) {
    LinearLayout eqCard = UiSupport.makeCard(context);
    eqCard.addView(UiSupport.makeSectionTitle(context, "Equalizer & Break Trends"));
    eqCard.addView(UiSupport.makeBodyText(context, formatEightBallLine(d.eightBall())));
    eqCard.addView(UiSupport.makeBodyText(context, formatNineBallLine(d.nineBall())));
    eqCard.addView(
        UiSupport.makeBodyText(
            context,
            String.format(
                Locale.US,
                "Play-the-Ghost: %s (%.1f%% Run-Out)  |  Breaks: %d logged (%.1f%% wet, %.1f%% center, %.1f%% scratch)",
                plural(d.ghostMatches(), "match", "matches"),
                d.ghostRunOutPercent(),
                d.breakSummary().totalBreaks(),
                d.breakSummary().wetBreakPercent(),
                d.breakSummary().centerParkPercent(),
                d.breakSummary().scratchPercent())));
    return eqCard;
  }

  private static String formatEightBallLine(PracticeAnalyticsService.EightBallStats s) {
    return String.format(
        Locale.US,
        "APA 8-Ball: %s | %.1f%% win | %.2f Inn/Rack | %.2f Def/Match | %d B&R | %d 8OB",
        plural(s.matches(), "match", "matches"),
        s.winPercent(),
        s.avgInningsPerRack(),
        s.defensesPerMatch(),
        s.breakAndRuns(),
        s.eightOnBreak());
  }

  private static String formatNineBallLine(PracticeAnalyticsService.NineBallStats s) {
    return String.format(
        Locale.US,
        "APA 9-Ball: %s | %.1f%% win | %.2f PPI | %.1f Avg Pts | %.2f Def/Match | %d B&R | %d 9OS",
        plural(s.matches(), "match", "matches"),
        s.winPercent(),
        s.pointsPerInning(),
        s.avgMatchPoints(),
        s.defensesPerMatch(),
        s.breakAndRuns(),
        s.nineOnSnap());
  }

  private static String plural(int count, String singular) {
    return plural(count, singular, singular + "s");
  }

  private static String plural(int count, String singular, String pluralWord) {
    return count + " " + (count == 1 ? singular : pluralWord);
  }
}
