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
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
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
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/** Unified TPA History dialog with source/table/player/date filters and filtered Career TPA bar. */
public final class TpaHistoryDialog {

  private static final int PROGRESSION_PREVIEW = 5;

  private record FilterControls(
      Spinner sourceFilter, Spinner tableFilter, EditText playerFilter, LocalDate[] dateRange) {}

  private TpaHistoryDialog() {}

  public static void show(
      Context context,
      BilliardToolBoxApp app,
      BiConsumer<String, String> exportHandler,
      Runnable onUpdated) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout root = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    root.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(root);

    LinearLayout list = UiSupport.makeColumn(context);
    Runnable[] reloadRef = new Runnable[1];
    FilterControls f = buildFilters(context, app, root, () -> reloadRef[0].run());
    reloadRef[0] =
        () ->
            populateHistory(
                context,
                app,
                f,
                list,
                () -> {
                  reloadRef[0].run();
                  if (onUpdated != null) {
                    onUpdated.run();
                  }
                });

    root.addView(buildActionRow(context, app, f, exportHandler, () -> reloadRef[0].run()));
    root.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    root.addView(list);
    reloadRef[0].run();

    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Unified TPA History")
            .setView(scroll)
            .setPositiveButton("Close", null)
            .create());
  }

  private static FilterControls buildFilters(
      Context context, BilliardToolBoxApp app, LinearLayout root, Runnable onApply) {
    List<String> srcChoices = new ArrayList<>();
    srcChoices.add("All Sources");
    for (TpaSourceType s : TpaSourceType.values()) {
      srcChoices.add(s.label());
    }
    Spinner sourceFilter = UiSupport.makeSpinner(context, srcChoices);

    List<String> sizeChoices = new ArrayList<>();
    sizeChoices.add("All Tables");
    for (TableSize ts : TableSize.values()) {
      sizeChoices.add(ts.label());
    }
    Spinner tableFilter = UiSupport.makeSpinner(context, sizeChoices);
    EditText playerFilter = UiSupport.makeInput(context, "Filter player", "");
    DateFilterBar.bindSpinnerRefresh(sourceFilter, onApply);
    DateFilterBar.bindSpinnerRefresh(tableFilter, onApply);
    root.addView(sourceFilter);
    root.addView(tableFilter);
    root.addView(playerFilter);
    LocalDate[] dateRange = DateFilterBar.attach(context, app.clock(), root, true, onApply);
    return new FilterControls(sourceFilter, tableFilter, playerFilter, dateRange);
  }

  private static LinearLayout buildActionRow(
      Context context,
      BilliardToolBoxApp app,
      FilterControls f,
      BiConsumer<String, String> exportHandler,
      Runnable onApply) {
    LinearLayout topBtns = UiSupport.makeRow(context);
    topBtns.addView(
        UiSupport.makeSmallButton(context, "Filter", v -> onApply.run()),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    topBtns.addView(
        UiSupport.makeSmallButton(
            context, "Export CSV", v -> exportFiltered(context, app, f, exportHandler, true)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    topBtns.addView(
        UiSupport.makeSmallButton(
            context, "Export JSON", v -> exportFiltered(context, app, f, exportHandler, false)),
        UiSupport.weightedParams(context, 0));
    return topBtns;
  }

  private static void exportFiltered(
      Context context,
      BilliardToolBoxApp app,
      FilterControls f,
      BiConsumer<String, String> exportHandler,
      boolean csv) {
    try {
      List<TpaMatchRecord> filtered = app.tpaService().listHistory(toTpaFilter(f));
      if (csv) {
        exportHandler.accept("billiardtoolbox-tpa.csv", StatsExporter.exportTpaCsv(filtered));
      } else {
        exportHandler.accept("billiardtoolbox-tpa.json", StatsExporter.exportJson(filtered));
      }
    } catch (Exception ex) {
      UiSupport.showError(context, "Export Failed", ex);
    }
  }

  private static TpaSessionService.TpaFilter toTpaFilter(FilterControls f) {
    TpaSourceType st =
        f.sourceFilter().getSelectedItemPosition() == 0
            ? null
            : TpaSourceType.values()[f.sourceFilter().getSelectedItemPosition() - 1];
    TableSize ts =
        f.tableFilter().getSelectedItemPosition() == 0
            ? null
            : TableSize.values()[f.tableFilter().getSelectedItemPosition() - 1];
    return new TpaSessionService.TpaFilter(
        st, ts, f.playerFilter().getText().toString(), f.dateRange()[0], f.dateRange()[1]);
  }

  private static void populateHistory(
      Context context,
      BilliardToolBoxApp app,
      FilterControls f,
      LinearLayout list,
      Runnable refreshAll) {
    list.removeAllViews();
    String query = f.playerFilter().getText().toString();
    try {
      List<TpaMatchRecord> rows = app.tpaService().listHistory(toTpaFilter(f));
      appendSummaryBanner(context, app, rows, query, list);
      if (rows.isEmpty()) {
        list.addView(UiSupport.makeMutedText(context, "No TPA sessions match these filters."));
        return;
      }
      for (TpaMatchRecord rec : rows) {
        list.addView(buildRecordCard(context, app, rec, refreshAll));
      }
    } catch (Exception ex) {
      UiSupport.showError(context, "TPA History Error", ex);
    }
  }

  private static void appendSummaryBanner(
      Context context,
      BilliardToolBoxApp app,
      List<TpaMatchRecord> rows,
      String query,
      LinearLayout list)
      throws IOException {
    Map<String, String> names = app.playerService().nameMap();
    String primaryId = findPrimaryId(app);
    PracticeAnalyticsService.CareerTpaSummary sum =
        PracticeAnalyticsService.computeCareerTpa(rows, query, names, primaryId);
    TpaErrorCounts e = sum.errorCounts();
    list.addView(
        UiSupport.makePill(
            context,
            "Filtered Career TPA: "
                + UiSupport.formatTpa(sum.careerTpa())
                + " ("
                + sum.sessionCount()
                + " sess, "
                + sum.totalBallsPocketed()
                + "B/"
                + e.totalErrors()
                + "E | M:"
                + e.missErrors()
                + " B:"
                + e.breakErrors()
                + " K:"
                + e.kickErrors()
                + " S:"
                + e.safetyErrors()
                + " P:"
                + e.positionErrors()
                + ")",
            true));
    appendProgressionLine(context, sum.progression(), list);
    list.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
  }

  private static void appendProgressionLine(
      Context context,
      List<PracticeAnalyticsService.TpaProgressionPoint> points,
      LinearLayout list) {
    if (points.isEmpty()) {
      return;
    }
    StringBuilder sb = new StringBuilder("Progression: ");
    int start = Math.max(0, points.size() - PROGRESSION_PREVIEW);
    for (int i = start; i < points.size(); i++) {
      PracticeAnalyticsService.TpaProgressionPoint pt = points.get(i);
      if (i > start) {
        sb.append(" -> ");
      }
      sb.append(pt.sessionDate()).append(' ').append(UiSupport.formatTpa(pt.cumulativeTpa()));
    }
    list.addView(UiSupport.makeMutedText(context, sb.toString()));
  }

  private static LinearLayout buildRecordCard(
      Context context, BilliardToolBoxApp app, TpaMatchRecord rec, Runnable refreshAll) {
    LinearLayout card = UiSupport.makeCard(context);
    List<TpaPlayerSummary> eval =
        TpaCalculatorEngine.evaluate(rec.innings(), rec.playerOneName(), rec.playerTwoName());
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
                + rec.disciplineLabel()
                + " ("
                + UiSupport.tableLabel(rec.tableSize())
                + ")"));
    card.addView(
        UiSupport.makeMutedText(context, tpaLine + (rec.endedEarly() ? "  (Saved Early)" : "")));
    card.addView(buildRecordActions(context, app, rec, refreshAll));
    return card;
  }

  private static LinearLayout buildRecordActions(
      Context context, BilliardToolBoxApp app, TpaMatchRecord rec, Runnable refreshAll) {
    LinearLayout btns = UiSupport.makeRow(context);
    btns.addView(
        UiSupport.makeSmallButton(
            context,
            "Share",
            v ->
                UiSupport.showShareSummaryDialog(
                    context, "TPA Summary", MatchSummaryFormatter.formatTpaSummary(rec))),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    btns.addView(
        UiSupport.makeSmallButton(
            context, "Edit Date", v -> editTpaDate(context, app, rec, refreshAll)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    btns.addView(
        TpaUiWidgets.makeDangerSmallButton(
            context,
            "Delete",
            v ->
                UiSupport.confirmDelete(
                    context,
                    "Delete TPA Session?",
                    "Delete TPA session from " + rec.sessionDate() + "?",
                    () -> deleteSession(context, app, rec.id(), refreshAll))),
        UiSupport.weightedParams(context, 0));
    return btns;
  }

  private static void deleteSession(
      Context context, BilliardToolBoxApp app, String id, Runnable refreshAll) {
    try {
      app.tpaService().deleteSession(id);
      refreshAll.run();
      UiSupport.showToast(context, "Deleted TPA session");
    } catch (Exception ex) {
      UiSupport.showError(context, "Delete Failed", ex);
    }
  }

  private static void editTpaDate(
      Context context, BilliardToolBoxApp app, TpaMatchRecord rec, Runnable onUpdated) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(col);
    LocalDate[] date = {rec.sessionDate()};
    col.addView(UiSupport.makeDateButton(context, date[0], d -> date[0] = d));
    EditText notes = UiSupport.makeInput(context, "Session notes", rec.notes());
    UiSupport.addLabeledField(col, context, "Session Notes", notes);
    DialogLifecycleHelper.showValidated(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Edit TPA Session Date & Notes")
            .setView(scroll)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create(),
        () -> {
          try {
            app.tpaService().updateMetadata(rec.id(), date[0], notes.getText().toString());
            onUpdated.run();
            UiSupport.showToast(context, "Updated TPA session");
            return true;
          } catch (Exception ex) {
            UiSupport.showError(context, "Update Failed", ex);
            return false;
          }
        });
  }

  private static String findPrimaryId(BilliardToolBoxApp app) throws IOException {
    for (PlayerProfile p : app.playerService().listProfiles()) {
      if (p.primaryUser()) {
        return p.id();
      }
    }
    return null;
  }
}
