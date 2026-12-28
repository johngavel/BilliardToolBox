/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.BreakLogEntry;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.service.BreakLogService;
import com.gavel.billiardtoolbox.core.service.StatsExporter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/** Break Performance Log list dialog with CSV/JSON export, edit-date, and delete confirmation. */
public final class BreakLogDialogs {

  private BreakLogDialogs() {}

  public static void showListDialog(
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
    Runnable refreshAll =
        () -> {
          reloadRef[0].run();
          if (onUpdated != null) {
            onUpdated.run();
          }
        };
    reloadRef[0] = () -> populateBreakList(context, app, list, refreshAll);

    root.addView(buildTopActionRow(context, app, exportHandler, refreshAll));
    root.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    root.addView(list);
    reloadRef[0].run();

    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Break Performance Log")
            .setView(scroll)
            .setPositiveButton("Close", null)
            .create());
  }

  public static void showLogBreakDialog(
      Context context, BilliardToolBoxApp app, MatchRecord activeMatch, Runnable onSaved) {
    BreakLogFormDialog.showLogDialog(context, app, activeMatch, onSaved);
  }

  private static LinearLayout buildTopActionRow(
      Context context,
      BilliardToolBoxApp app,
      BiConsumer<String, String> exportHandler,
      Runnable refreshAll) {
    LinearLayout topRow = UiSupport.makeRow(context);
    topRow.addView(
        UiSupport.makePrimaryButton(
            context, "+ Log Break", v -> showLogBreakDialog(context, app, null, refreshAll)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    topRow.addView(
        UiSupport.makeSecondaryButton(
            context, "CSV", v -> exportBreaks(context, app, exportHandler, true)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    topRow.addView(
        UiSupport.makeSecondaryButton(
            context, "JSON", v -> exportBreaks(context, app, exportHandler, false)),
        UiSupport.weightedParams(context, 0));
    return topRow;
  }

  private static void exportBreaks(
      Context context,
      BilliardToolBoxApp app,
      BiConsumer<String, String> exportHandler,
      boolean csv) {
    try {
      List<BreakLogEntry> logs = app.breakLogService().listLogs();
      if (csv) {
        exportHandler.accept("billiardtoolbox-breaks.csv", StatsExporter.exportBreakLogsCsv(logs));
      } else {
        exportHandler.accept("billiardtoolbox-breaks.json", StatsExporter.exportJson(logs));
      }
    } catch (Exception ex) {
      UiSupport.showError(context, "Export Failed", ex);
    }
  }

  private static void populateBreakList(
      Context context, BilliardToolBoxApp app, LinearLayout list, Runnable refreshAll) {
    list.removeAllViews();
    try {
      List<BreakLogEntry> entries = app.breakLogService().listLogs();
      BreakLogService.BreakSummary sum = BreakLogService.summarize(entries);
      list.addView(
          UiSupport.makePill(
              context,
              String.format(
                  Locale.US,
                  "Breaks: %d | Wet %.1f%% | Avg %.2f balls | Center %.1f%% | Scratch %.1f%%",
                  sum.totalBreaks(),
                  sum.wetBreakPercent(),
                  sum.avgBallsMade(),
                  sum.centerParkPercent(),
                  sum.scratchPercent()),
              true));
      list.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
      if (entries.isEmpty()) {
        list.addView(UiSupport.makeMutedText(context, "No break shots logged yet."));
        return;
      }
      for (BreakLogEntry entry : entries) {
        list.addView(buildBreakCard(context, app, entry, refreshAll));
      }
    } catch (Exception ex) {
      list.addView(UiSupport.makeMutedText(context, "Error: " + ex.getMessage()));
    }
  }

  private static LinearLayout buildBreakCard(
      Context context, BilliardToolBoxApp app, BreakLogEntry e, Runnable refreshAll) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(
        UiSupport.makeBodyText(
            context,
            e.sessionDate()
                + "  |  "
                + e.playerName()
                + " ("
                + e.discipline().label()
                + ", "
                + UiSupport.tableLabel(e.tableSize())
                + ")"));
    card.addView(
        UiSupport.makeMutedText(
            context,
            "Balls Made: "
                + e.ballsMade()
                + " | Control: "
                + e.cueBallControl().label()
                + (e.instantMoneyBallWin() ? " | Instant Win" : "")));
    card.addView(buildBreakActions(context, app, e, refreshAll));
    return card;
  }

  private static LinearLayout buildBreakActions(
      Context context, BilliardToolBoxApp app, BreakLogEntry e, Runnable refreshAll) {
    LinearLayout actions = UiSupport.makeRow(context);
    actions.addView(
        UiSupport.makeSmallButton(
            context,
            "Edit Date",
            v -> BreakLogFormDialog.showEditDateDialog(context, app, e, refreshAll)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    actions.addView(
        TpaUiWidgets.makeDangerSmallButton(
            context,
            "Delete",
            v ->
                UiSupport.confirmDelete(
                    context,
                    "Delete Break Entry?",
                    "Delete break logged on " + e.sessionDate() + "?",
                    () -> deleteBreak(context, app, e.id(), refreshAll))),
        UiSupport.weightedParams(context, 0));
    return actions;
  }

  private static void deleteBreak(
      Context context, BilliardToolBoxApp app, String id, Runnable refreshAll) {
    try {
      app.breakLogService().deleteLog(id);
      refreshAll.run();
      UiSupport.showToast(context, "Deleted break log");
    } catch (Exception ex) {
      UiSupport.showError(context, "Delete Failed", ex);
    }
  }
}
