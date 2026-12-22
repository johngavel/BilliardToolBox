/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.Drill;
import com.gavel.billiardtoolbox.core.model.DrillSession;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.service.DrillStatsService;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

/** Drills & Geometry Lab tab managing drills, live counters, break logs, and diamond geometry. */
public final class DrillsTabView {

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
    int pad = UiSupport.dp(context, 14);
    content.setPadding(pad, pad, pad, pad);
    root.addView(content);
    render();
  }

  public View view() {
    return root;
  }

  public void render() {
    content.removeAllViews();
    LinearLayout hero = UiSupport.makeCard(context);
    hero.addView(UiSupport.makeSectionTitle(context, "Practice Drills & Diagnostics Lab"));
    hero.addView(
        UiSupport.makeMutedText(
            context,
            "Track drill hit percentages, log break control metrics, and calculate bank/kick/cut geometry offline."));
    hero.addView(UiSupport.verticalSpacer(context, 10));

    LinearLayout toolsRow = UiSupport.makeRow(context);
    toolsRow.addView(
        UiSupport.makePrimaryButton(
            context,
            "Geometry & Aim Lab",
            v -> GeometryAndBreakDialogs.showGeometryLabDialog(context)),
        UiSupport.weightedParams(context, 6));
    toolsRow.addView(
        UiSupport.makePrimaryButton(
            context,
            "Break Log",
            v ->
                GeometryAndBreakDialogs.showBreakLogListDialog(
                    context, app, exportHandler, this::render)),
        UiSupport.weightedParams(context, 0));
    hero.addView(toolsRow);
    hero.addView(UiSupport.verticalSpacer(context, 8));

    LinearLayout secondRow = UiSupport.makeRow(context);
    secondRow.addView(
        UiSupport.makeSecondaryButton(
            context, "Create Custom Drill", v -> showCreateCustomDrillDialog()),
        UiSupport.weightedParams(context, 6));
    secondRow.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Export Drills CSV",
            v -> {
              try {
                exportHandler.accept(
                    "billiardtoolbox-drills.csv",
                    com.gavel.billiardtoolbox.core.service.StatsExporter.exportDrillSessionsCsv(
                        app.drillService().listSessions()));
              } catch (Exception ex) {
                UiSupport.showError(context, "Export Failed", ex);
              }
            }),
        UiSupport.weightedParams(context, 0));
    hero.addView(secondRow);
    content.addView(hero);

    try {
      List<Drill> drills = app.drillService().listDrills();
      List<DrillSession> sessions = app.drillService().listSessions();
      for (Drill drill : drills) {
        List<DrillSession> mine =
            sessions.stream()
                .filter(s -> s.drillId().equals(drill.id()))
                .collect(Collectors.toList());
        DrillStatsService.DrillSummary sum = DrillStatsService.summarize(mine);

        LinearLayout card = UiSupport.makeCard(context);
        LinearLayout top = UiSupport.makeRow(context);
        top.addView(
            UiSupport.makeSectionTitle(context, drill.name()),
            UiSupport.weightedParams(context, 6));
        top.addView(UiSupport.makePill(context, drill.skillArea(), drill.builtIn()));
        card.addView(top);
        card.addView(UiSupport.makeMutedText(context, drill.instructions()));
        card.addView(UiSupport.verticalSpacer(context, 4));
        card.addView(
            UiSupport.makeBodyText(
                context,
                String.format(
                    Locale.US,
                    "Sessions: %d  |  Hit Rate: %.1f%% (%d/%d)  |  Best High Run: %d",
                    sum.sessionCount(),
                    sum.overallPercent(),
                    sum.totalSuccesses(),
                    sum.totalAttempts(),
                    sum.bestHighRun())));
        card.addView(UiSupport.verticalSpacer(context, 6));

        LinearLayout actions = UiSupport.makeRow(context);
        actions.addView(
            UiSupport.makePrimaryButton(context, "Log / Run Drill", v -> showLogDrillDialog(drill)),
            UiSupport.weightedParams(context, 6));
        if (!drill.builtIn()) {
          actions.addView(
              UiSupport.makeSecondaryButton(context, "Edit", v -> showDrillTemplateDialog(drill)),
              UiSupport.weightedParams(context, 4));
          actions.addView(
              UiSupport.makeSecondaryButton(
                  context,
                  "Delete",
                  v -> {
                    try {
                      app.drillService().deleteCustomDrill(drill.id());
                      render();
                    } catch (Exception ex) {
                      UiSupport.showError(context, "Delete Failed", ex);
                    }
                  }),
              UiSupport.weightedParams(context, 0));
        }
        card.addView(actions);
        content.addView(card);
      }

      renderRecentSessions(sessions);
    } catch (Exception ex) {
      content.addView(
          UiSupport.makeMutedText(context, "Unable to load drills: " + ex.getMessage()));
    }
  }

  private void renderRecentSessions(List<DrillSession> sessions) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(UiSupport.makeSectionTitle(context, "Recent Drill Sessions"));
    if (sessions.isEmpty()) {
      card.addView(UiSupport.makeMutedText(context, "No drill sessions logged yet."));
    } else {
      int limit = Math.min(10, sessions.size());
      for (int i = 0; i < limit; i++) {
        DrillSession s = sessions.get(i);
        card.addView(
            UiSupport.makeBodyText(
                context,
                String.format(
                    Locale.US,
                    "%s  |  %s: %d/%d (%.1f%%)  High Run: %d",
                    s.sessionDate(),
                    s.drillNameSnapshot(),
                    s.successCount(),
                    s.attemptCount(),
                    s.successPercent(),
                    s.highRun())));
        LinearLayout row = UiSupport.makeRow(context);
        row.addView(
            UiSupport.makeSmallButton(context, "Edit Date", v -> showEditDrillSessionDialog(s)),
            UiSupport.weightedParams(context, 4));
        row.addView(
            UiSupport.makeSmallButton(
                context,
                "Delete",
                v -> {
                  try {
                    app.drillService().deleteSession(s.id());
                    render();
                  } catch (Exception ex) {
                    UiSupport.showError(context, "Delete Failed", ex);
                  }
                }),
            UiSupport.weightedParams(context, 0));
        card.addView(row);
        card.addView(UiSupport.verticalSpacer(context, 4));
      }
    }
    content.addView(card);
  }

  private void showLogDrillDialog(Drill drill) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    col.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    scroll.addView(col);

    int[] live = {0, 0, 0, 0}; // hits, attempts, currentRun, highRun
    TextView liveView = UiSupport.makeSectionTitle(context, "Live: 0 / 0 (0.0%)  |  High Run: 0");
    EditText hitsInput = UiSupport.makeNumberInput(context, "Hits", "0");
    EditText attemptsInput =
        UiSupport.makeNumberInput(context, "Attempts", String.valueOf(drill.targetAttempts()));
    EditText highRunInput = UiSupport.makeNumberInput(context, "High Run", "0");

    Runnable syncInputs =
        () -> {
          double pct = live[1] == 0 ? 0.0 : (live[0] * ToolboxConstants.PERCENT_SCALE) / live[1];
          liveView.setText(
              String.format(
                  Locale.US,
                  "Live: %d / %d (%.1f%%)  |  Run: %d  |  High Run: %d",
                  live[0],
                  live[1],
                  pct,
                  live[2],
                  live[3]));
          hitsInput.setText(String.valueOf(live[0]));
          attemptsInput.setText(String.valueOf(Math.max(1, live[1])));
          highRunInput.setText(String.valueOf(live[3]));
        };

    LinearLayout counterRow = UiSupport.makeRow(context);
    counterRow.addView(
        UiSupport.makePrimaryButton(
            context,
            "+ Hit",
            v -> {
              live[0]++;
              live[1]++;
              live[2]++;
              live[3] = Math.max(live[3], live[2]);
              syncInputs.run();
            }),
        UiSupport.weightedParams(context, 6));
    counterRow.addView(
        UiSupport.makeSecondaryButton(
            context,
            "+ Miss",
            v -> {
              live[1]++;
              live[2] = 0;
              syncInputs.run();
            }),
        UiSupport.weightedParams(context, 0));
    col.addView(liveView);
    col.addView(counterRow);
    col.addView(UiSupport.verticalSpacer(context, 8));
    col.addView(UiSupport.makeMutedText(context, "Or enter final counts directly:"));
    UiSupport.addLabeledField(col, context, "Hits", hitsInput);
    UiSupport.addLabeledField(col, context, "Attempts", attemptsInput);
    UiSupport.addLabeledField(col, context, "High Run", highRunInput);

    LocalDate[] date = {LocalDate.now(app.clock())};
    col.addView(UiSupport.makeDateButton(context, date[0], d -> date[0] = d));
    EditText notes = UiSupport.makeInput(context, "Session notes", "");
    UiSupport.addLabeledField(col, context, "Session Notes (Optional)", notes);

    new MaterialAlertDialogBuilder(context)
        .setTitle("Log Drill: " + drill.name())
        .setView(scroll)
        .setPositiveButton(
            "Save Session",
            (d, w) -> {
              try {
                int hits = Integer.parseInt(hitsInput.getText().toString().trim());
                int attempts = Integer.parseInt(attemptsInput.getText().toString().trim());
                int highRun = Integer.parseInt(highRunInput.getText().toString().trim());
                app.drillService()
                    .logSession(
                        new DrillStatsService.DrillSessionRequest(
                            drill.id(),
                            drill.name(),
                            hits,
                            attempts,
                            highRun,
                            notes.getText().toString(),
                            date[0]));
                render();
                UiSupport.showToast(context, "Logged drill session");
              } catch (Exception ex) {
                UiSupport.showError(context, "Save Drill Error", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  private void showCreateCustomDrillDialog() {
    showDrillTemplateDialog(null);
  }

  private void showDrillTemplateDialog(Drill existing) {
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    col.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    EditText name =
        UiSupport.makeInput(context, "Drill name", existing == null ? "" : existing.name());
    EditText area =
        UiSupport.makeInput(
            context,
            "Skill area (e.g., Cut Shots)",
            existing == null ? "Shotmaking" : existing.skillArea());
    EditText desc =
        UiSupport.makeInput(
            context, "Setup / instructions", existing == null ? "" : existing.instructions());
    EditText target =
        UiSupport.makeNumberInput(
            context,
            "Target attempts",
            existing == null ? "15" : String.valueOf(existing.targetAttempts()));
    UiSupport.addLabeledField(col, context, "Drill Name", name);
    UiSupport.addLabeledField(col, context, "Skill Area (e.g., Cut Shots)", area);
    UiSupport.addLabeledField(col, context, "Setup / Instructions", desc);
    UiSupport.addLabeledField(col, context, "Target Attempts", target);

    new MaterialAlertDialogBuilder(context)
        .setTitle(existing == null ? "Create Custom Drill" : "Edit Custom Drill")
        .setView(col)
        .setPositiveButton(
            existing == null ? "Create" : "Save",
            (d, w) -> {
              try {
                int tgt = Integer.parseInt(target.getText().toString().trim());
                if (existing == null) {
                  app.drillService()
                      .createCustomDrill(
                          name.getText().toString(),
                          area.getText().toString(),
                          desc.getText().toString(),
                          tgt);
                } else {
                  app.drillService()
                      .updateCustomDrill(
                          existing.id(),
                          name.getText().toString(),
                          area.getText().toString(),
                          desc.getText().toString(),
                          tgt);
                }
                render();
              } catch (Exception ex) {
                UiSupport.showError(context, "Invalid Drill", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  private void showEditDrillSessionDialog(DrillSession session) {
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    col.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    LocalDate[] date = {session.sessionDate()};
    col.addView(UiSupport.makeDateButton(context, date[0], d -> date[0] = d));
    EditText notes = UiSupport.makeInput(context, "Session notes", session.notes());
    UiSupport.addLabeledField(col, context, "Session Notes", notes);

    new MaterialAlertDialogBuilder(context)
        .setTitle("Edit Drill Session")
        .setView(col)
        .setPositiveButton(
            "Save",
            (d, w) -> {
              try {
                app.drillService()
                    .updateSessionDateAndNotes(session.id(), date[0], notes.getText().toString());
                render();
              } catch (Exception ex) {
                UiSupport.showError(context, "Update Failed", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }
}
