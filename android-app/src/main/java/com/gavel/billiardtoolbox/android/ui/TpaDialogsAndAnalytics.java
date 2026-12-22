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
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.TpaErrorCounts;
import com.gavel.billiardtoolbox.core.model.TpaMatchRecord;
import com.gavel.billiardtoolbox.core.model.TpaPlayerSummary;
import com.gavel.billiardtoolbox.core.model.TpaSourceType;
import com.gavel.billiardtoolbox.core.service.MatchSummaryFormatter;
import com.gavel.billiardtoolbox.core.service.PracticeAnalyticsService;
import com.gavel.billiardtoolbox.core.service.StatsExporter;
import com.gavel.billiardtoolbox.core.service.TpaCalculatorEngine;
import com.gavel.billiardtoolbox.core.service.TpaSessionService;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/** Equalizer Practice Analytics dashboard and unified TPA History dialogs. */
public final class TpaDialogsAndAnalytics {

  private TpaDialogsAndAnalytics() {}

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
                  "Career TPA: %.3f across %d sessions (%d balls pocketed)",
                  career.careerTpa(),
                  career.sessionCount(),
                  career.totalBallsPocketed())));
      card.addView(
          UiSupport.makeMutedText(
              context,
              String.format(
                  Locale.US,
                  "8-Ball: %d matches (%.0f%% win)  |  9-Ball: %d matches (%.2f PPI)  |  Ghost: %d (%.0f%%)",
                  dash.eightBall().matches(),
                  dash.eightBall().winPercent(),
                  dash.nineBall().matches(),
                  dash.nineBall().pointsPerInning(),
                  dash.ghostMatches(),
                  dash.ghostRunOutPercent())));
    } catch (Exception ex) {
      card.addView(UiSupport.makeMutedText(context, "Analytics unavailable: " + ex.getMessage()));
    }
    parent.addView(card);
  }

  public static void showAnalyticsDashboard(
      Context context, BilliardToolBoxApp app, BiConsumer<String, String> exportHandler) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout root = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    root.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    scroll.addView(root);

    EditText playerFilter = UiSupport.makeInput(context, "Filter player (optional)", "");
    List<String> sizeChoices = new ArrayList<>();
    sizeChoices.add("All Tables");
    for (TableSize ts : TableSize.values()) {
      sizeChoices.add(ts.label());
    }
    Spinner sizeSpinner = UiSupport.makeSpinner(context, sizeChoices);
    LocalDate[] dateRange = {null, null};
    LinearLayout dateRow = UiSupport.makeRow(context);
    dateRow.addView(
        UiSupport.makeSmallButton(
            context,
            "From Date",
            v -> UiSupport.pickDate(context, dateRange[0], d -> dateRange[0] = d)),
        UiSupport.weightedParams(context, 4));
    dateRow.addView(
        UiSupport.makeSmallButton(
            context,
            "To Date",
            v -> UiSupport.pickDate(context, dateRange[1], d -> dateRange[1] = d)),
        UiSupport.weightedParams(context, 0));

    LinearLayout report = UiSupport.makeColumn(context);
    Runnable renderDash =
        () -> {
          report.removeAllViews();
          TableSize ts =
              sizeSpinner.getSelectedItemPosition() == 0
                  ? null
                  : TableSize.values()[sizeSpinner.getSelectedItemPosition() - 1];
          try {
            PracticeAnalyticsService.EqualizerDashboard d =
                app.analyticsService()
                    .computeDashboard(
                        playerFilter.getText().toString(), ts, dateRange[0], dateRange[1]);

            LinearLayout tpaCard = UiSupport.makeCard(context);
            tpaCard.addView(UiSupport.makeSectionTitle(context, "Career Accu-Stats TPA"));
            PracticeAnalyticsService.CareerTpaSummary c = d.careerTpa();
            TpaErrorCounts ec = c.errorCounts();
            tpaCard.addView(
                UiSupport.makeBodyText(
                    context,
                    String.format(
                        Locale.US,
                        "Cumulative TPA: %.3f (%d sessions, %d balls, %d errors)",
                        c.careerTpa(),
                        c.sessionCount(),
                        c.totalBallsPocketed(),
                        ec.totalErrors())));
            tpaCard.addView(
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
              tpaCard.addView(
                  UiSupport.makeMutedText(
                      context,
                      String.format(
                          Locale.US,
                          "  %s (%s): Match %.3f -> Career %.3f",
                          pt.sessionDate(),
                          pt.sourceLabel(),
                          pt.matchTpa(),
                          pt.cumulativeTpa())));
            }
            report.addView(tpaCard);

            LinearLayout eqCard = UiSupport.makeCard(context);
            eqCard.addView(UiSupport.makeSectionTitle(context, "Equalizer & Break Trends"));
            eqCard.addView(
                UiSupport.makeBodyText(
                    context,
                    String.format(
                        Locale.US,
                        "APA 8-Ball: %d matches | %.1f%% win | %.2f Inn/Rack | %.2f Def/Match | %d B&R | %d 8OB",
                        d.eightBall().matches(),
                        d.eightBall().winPercent(),
                        d.eightBall().avgInningsPerRack(),
                        d.eightBall().defensesPerMatch(),
                        d.eightBall().breakAndRuns(),
                        d.eightBall().eightOnBreak())));
            eqCard.addView(
                UiSupport.makeBodyText(
                    context,
                    String.format(
                        Locale.US,
                        "APA 9-Ball: %d matches | %.1f%% win | %.2f PPI | %.1f Avg Pts | %.2f Def/Match | %d B&R | %d Snap",
                        d.nineBall().matches(),
                        d.nineBall().winPercent(),
                        d.nineBall().pointsPerInning(),
                        d.nineBall().avgMatchPoints(),
                        d.nineBall().defensesPerMatch(),
                        d.nineBall().breakAndRuns(),
                        d.nineBall().nineOnSnap())));
            eqCard.addView(
                UiSupport.makeBodyText(
                    context,
                    String.format(
                        Locale.US,
                        "Play-the-Ghost: %d matches (%.1f%% Run-Out)  |  Breaks: %d logged (%.1f%% wet, %.1f%% center)",
                        d.ghostMatches(),
                        d.ghostRunOutPercent(),
                        d.breakSummary().totalBreaks(),
                        d.breakSummary().wetBreakPercent(),
                        d.breakSummary().centerParkPercent())));
            report.addView(eqCard);
          } catch (Exception ex) {
            report.addView(UiSupport.makeMutedText(context, "Error: " + ex.getMessage()));
          }
        };

    root.addView(playerFilter);
    root.addView(sizeSpinner);
    root.addView(dateRow);
    LinearLayout actionRow = UiSupport.makeRow(context);
    actionRow.addView(
        UiSupport.makeSmallButton(context, "Refresh Stats", v -> renderDash.run()),
        UiSupport.weightedParams(context, 4));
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
    root.addView(UiSupport.verticalSpacer(context, 8));
    root.addView(report);
    renderDash.run();

    new MaterialAlertDialogBuilder(context)
        .setTitle("Practice Analytics & Equalizer Trends")
        .setView(scroll)
        .setPositiveButton("Close", null)
        .show();
  }

  public static void showTpaHistoryDialog(
      Context context,
      BilliardToolBoxApp app,
      BiConsumer<String, String> exportHandler,
      Runnable onUpdated) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout root = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    root.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    scroll.addView(root);

    List<String> srcChoices = new ArrayList<>();
    srcChoices.add("All Sources");
    for (TpaSourceType s : TpaSourceType.values()) {
      srcChoices.add(s.label());
    }
    Spinner sourceFilter = UiSupport.makeSpinner(context, srcChoices);
    EditText playerFilter = UiSupport.makeInput(context, "Filter player", "");
    LinearLayout list = UiSupport.makeColumn(context);

    Runnable[] reloadRef = new Runnable[1];
    reloadRef[0] =
        () -> {
          list.removeAllViews();
          TpaSourceType st =
              sourceFilter.getSelectedItemPosition() == 0
                  ? null
                  : TpaSourceType.values()[sourceFilter.getSelectedItemPosition() - 1];
          try {
            List<TpaMatchRecord> rows =
                app.tpaService()
                    .listHistory(
                        new TpaSessionService.TpaFilter(
                            st, null, playerFilter.getText().toString(), null, null));
            if (rows.isEmpty()) {
              list.addView(UiSupport.makeMutedText(context, "No TPA sessions logged yet."));
              return;
            }
            for (TpaMatchRecord rec : rows) {
              LinearLayout card = UiSupport.makeCard(context);
              List<TpaPlayerSummary> eval =
                  TpaCalculatorEngine.evaluate(
                      rec.innings(), rec.playerOneName(), rec.playerTwoName());
              String tpaLine =
                  eval.get(0).playerName()
                      + " "
                      + eval.get(0).formattedTpa()
                      + (rec.soloMode() || eval.size() < 2
                          ? ""
                          : " vs " + eval.get(1).playerName() + " " + eval.get(1).formattedTpa());
              card.addView(
                  UiSupport.makeBodyText(
                      context,
                      rec.sessionDate()
                          + "  |  "
                          + rec.sourceType().label()
                          + "  |  "
                          + rec.disciplineLabel()));
              card.addView(UiSupport.makeMutedText(context, tpaLine));
              LinearLayout btns = UiSupport.makeRow(context);
              btns.addView(
                  UiSupport.makeSmallButton(
                      context,
                      "Share",
                      v ->
                          UiSupport.showShareSummaryDialog(
                              context, "TPA Summary", MatchSummaryFormatter.formatTpaSummary(rec))),
                  UiSupport.weightedParams(context, 4));
              btns.addView(
                  UiSupport.makeSmallButton(
                      context,
                      "Edit Date",
                      v ->
                          editTpaDate(
                              context,
                              app,
                              rec,
                              () -> {
                                reloadRef[0].run();
                                onUpdated.run();
                              })),
                  UiSupport.weightedParams(context, 4));
              btns.addView(
                  UiSupport.makeSmallButton(
                      context,
                      "Delete",
                      v -> {
                        try {
                          app.tpaService().deleteSession(rec.id());
                          reloadRef[0].run();
                          onUpdated.run();
                          UiSupport.showToast(context, "Deleted TPA session");
                        } catch (Exception ex) {
                          UiSupport.showError(context, "Delete Failed", ex);
                        }
                      }),
                  UiSupport.weightedParams(context, 0));
              card.addView(btns);
              list.addView(card);
            }
          } catch (Exception ex) {
            UiSupport.showError(context, "TPA History Error", ex);
          }
        };

    root.addView(sourceFilter);
    root.addView(playerFilter);
    LinearLayout topBtns = UiSupport.makeRow(context);
    topBtns.addView(
        UiSupport.makeSmallButton(context, "Filter", v -> reloadRef[0].run()),
        UiSupport.weightedParams(context, 4));
    topBtns.addView(
        UiSupport.makeSmallButton(
            context,
            "Export CSV",
            v -> {
              try {
                exportHandler.accept(
                    "billiardtoolbox-tpa.csv",
                    StatsExporter.exportTpaCsv(app.tpaService().listHistory(null)));
              } catch (Exception ex) {
                UiSupport.showError(context, "Export Failed", ex);
              }
            }),
        UiSupport.weightedParams(context, 4));
    topBtns.addView(
        UiSupport.makeSmallButton(
            context,
            "Export JSON",
            v -> {
              try {
                exportHandler.accept(
                    "billiardtoolbox-tpa.json",
                    StatsExporter.exportJson(app.tpaService().listHistory(null)));
              } catch (Exception ex) {
                UiSupport.showError(context, "Export Failed", ex);
              }
            }),
        UiSupport.weightedParams(context, 0));
    root.addView(topBtns);
    root.addView(UiSupport.verticalSpacer(context, 8));
    root.addView(list);
    reloadRef[0].run();

    new MaterialAlertDialogBuilder(context)
        .setTitle("Unified TPA History")
        .setView(scroll)
        .setPositiveButton("Close", null)
        .show();
  }

  private static void editTpaDate(
      Context context, BilliardToolBoxApp app, TpaMatchRecord rec, Runnable onUpdated) {
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    col.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    LocalDate[] date = {rec.sessionDate()};
    col.addView(UiSupport.makeDateButton(context, date[0], d -> date[0] = d));
    EditText notes = UiSupport.makeInput(context, "Session notes", rec.notes());
    UiSupport.addLabeledField(col, context, "Session Notes", notes);

    new MaterialAlertDialogBuilder(context)
        .setTitle("Edit TPA Session Date & Notes")
        .setView(col)
        .setPositiveButton(
            "Save",
            (d, w) -> {
              try {
                app.tpaService().updateMetadata(rec.id(), date[0], notes.getText().toString());
                onUpdated.run();
                UiSupport.showToast(context, "Updated TPA session");
              } catch (Exception ex) {
                UiSupport.showError(context, "Update Failed", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }
}
