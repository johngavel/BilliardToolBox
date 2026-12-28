/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.Drill;
import com.gavel.billiardtoolbox.core.model.DrillSession;
import com.gavel.billiardtoolbox.core.service.DrillStatsService;
import com.gavel.billiardtoolbox.core.service.StatsExporter;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

/**
 * Drills &amp; Geometry Lab tab managing drills, live counters, break logs, and diamond geometry.
 */
public final class DrillsTabView {

  private static final int RECENT_PREVIEW_LIMIT = 10;

  private final Context context;
  private final BilliardToolBoxApp app;
  private final BiConsumer<String, String> exportHandler;
  private final ScrollView root;
  private final LinearLayout content;

  public DrillsTabView(
      Context context, BilliardToolBoxApp app, BiConsumer<String, String> exportHandler) {
    this.context = context;
    this.app = app;
    this.exportHandler = exportHandler;
    this.root = new ScrollView(context);
    this.content = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    content.setPadding(pad, pad, pad, pad);
    root.addView(content);
    render();
  }

  public View view() {
    return root;
  }

  public void render() {
    content.removeAllViews();
    content.addView(buildHeroCard());
    try {
      List<Drill> drills = app.drillService().listDrills();
      List<DrillSession> sessions = app.drillService().listSessions();
      for (Drill drill : drills) {
        content.addView(buildDrillCard(drill, sessions));
      }
      renderRecentSessions(sessions);
    } catch (Exception ex) {
      content.addView(
          UiSupport.makeMutedText(context, "Unable to load drills: " + ex.getMessage()));
    }
  }

  private LinearLayout buildHeroCard() {
    LinearLayout hero = UiSupport.makeCard(context);
    hero.addView(UiSupport.makeSectionTitle(context, "Practice Drills & Diagnostics Lab"));
    hero.addView(
        UiSupport.makeMutedText(
            context,
            "Track drill hit percentages, log break control metrics, and calculate bank/kick/cut geometry offline."));
    hero.addView(UiSupport.verticalSpacer(context, UiSupport.PAD_COMPACT));

    LinearLayout toolsRow = UiSupport.makeRow(context);
    toolsRow.addView(
        UiSupport.makePrimaryButton(
            context, "Geometry & Aim Lab", v -> GeometryLabDialog.show(context)),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    toolsRow.addView(
        UiSupport.makePrimaryButton(
            context,
            "Break Log",
            v -> BreakLogDialogs.showListDialog(context, app, exportHandler, this::render)),
        UiSupport.weightedParams(context, 0));
    hero.addView(toolsRow);
    hero.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));

    LinearLayout secondRow = UiSupport.makeRow(context);
    secondRow.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Custom Drill",
            v -> DrillDialogs.showDrillTemplateDialog(context, app, null, this::render)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    secondRow.addView(
        UiSupport.makeSecondaryButton(context, "Export CSV", v -> exportDrills(true)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    secondRow.addView(
        UiSupport.makeSecondaryButton(context, "Export JSON", v -> exportDrills(false)),
        UiSupport.weightedParams(context, 0));
    hero.addView(secondRow);
    return hero;
  }

  private void exportDrills(boolean csv) {
    try {
      List<DrillSession> sessions = app.drillService().listSessions();
      if (csv) {
        exportHandler.accept(
            "billiardtoolbox-drills.csv", StatsExporter.exportDrillSessionsCsv(sessions));
      } else {
        exportHandler.accept("billiardtoolbox-drills.json", StatsExporter.exportJson(sessions));
      }
    } catch (Exception ex) {
      UiSupport.showError(context, "Export Failed", ex);
    }
  }

  private LinearLayout buildDrillCard(Drill drill, List<DrillSession> allSessions) {
    List<DrillSession> mine =
        allSessions.stream()
            .filter(s -> s.drillId().equals(drill.id()))
            .collect(Collectors.toList());
    DrillStatsService.DrillSummary sum = DrillStatsService.summarize(mine);

    LinearLayout card = UiSupport.makeCard(context);
    LinearLayout top = UiSupport.makeRow(context);
    top.addView(
        UiSupport.makeSectionTitle(context, drill.name()),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    top.addView(UiSupport.makePill(context, drill.skillArea(), drill.builtIn()));
    card.addView(top);
    card.addView(UiSupport.makeMutedText(context, drill.instructions()));
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_XS));
    card.addView(
        UiSupport.makeBodyText(
            context,
            String.format(
                Locale.US,
                "Sessions: %d  |  Hit: %.1f%% (%d/%d)  |  Recent(5): %.1f%%  |  Best Run: %d",
                sum.sessionCount(),
                sum.overallPercent(),
                sum.totalSuccesses(),
                sum.totalAttempts(),
                sum.recentPercent(),
                sum.bestHighRun())));
    card.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    card.addView(buildDrillActions(drill));
    return card;
  }

  private LinearLayout buildDrillActions(Drill drill) {
    LinearLayout actions = UiSupport.makeRow(context);
    actions.addView(
        UiSupport.makePrimaryButton(
            context,
            "Log / Run Drill",
            v -> DrillDialogs.showLogDrillDialog(context, app, drill, this::render)),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    if (!drill.builtIn()) {
      actions.addView(
          UiSupport.makeSecondaryButton(
              context,
              "Edit",
              v -> DrillDialogs.showDrillTemplateDialog(context, app, drill, this::render)),
          UiSupport.weightedParams(context, UiSupport.GAP_XS));
      actions.addView(
          TpaUiWidgets.makeDangerSecondaryButton(
              context,
              "Delete",
              v ->
                  UiSupport.confirmDelete(
                      context,
                      "Delete Custom Drill?",
                      "Delete \"" + drill.name() + "\"? Logged drill sessions are kept.",
                      () -> deleteCustomDrill(drill.id()))),
          UiSupport.weightedParams(context, 0));
    }
    return actions;
  }

  private void deleteCustomDrill(String id) {
    try {
      app.drillService().deleteCustomDrill(id);
      render();
    } catch (Exception ex) {
      UiSupport.showError(context, "Delete Failed", ex);
    }
  }

  private void renderRecentSessions(List<DrillSession> sessions) {
    LinearLayout card = UiSupport.makeCard(context);
    LinearLayout header = UiSupport.makeRow(context);
    header.addView(
        UiSupport.makeSectionTitle(context, "Recent Drill Sessions"),
        UiSupport.weightedParams(context, UiSupport.GAP_SM));
    if (sessions.size() > RECENT_PREVIEW_LIMIT) {
      header.addView(
          UiSupport.makeSmallButton(
              context,
              "View All (" + sessions.size() + ")",
              v -> DrillDialogs.showAllSessionsDialog(context, app, this::render)));
    }
    card.addView(header);
    if (sessions.isEmpty()) {
      card.addView(UiSupport.makeMutedText(context, "No drill sessions logged yet."));
    } else {
      int limit = Math.min(RECENT_PREVIEW_LIMIT, sessions.size());
      for (int i = 0; i < limit; i++) {
        DrillDialogs.appendSessionRow(context, app, card, sessions.get(i), this::render);
      }
    }
    content.addView(card);
  }
}
