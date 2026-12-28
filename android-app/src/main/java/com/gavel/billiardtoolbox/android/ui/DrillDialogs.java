/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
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

/** Dialogs for running/logging drills (with live Reset), editing templates, and full history. */
final class DrillDialogs {

  private static final int IDX_HITS = 0;
  private static final int IDX_ATTEMPTS = 1;
  private static final int IDX_RUN = 2;
  private static final int IDX_HIGH_RUN = 3;

  private record SessionForm(Drill drill, EditText[] fields, LocalDate date) {}

  private DrillDialogs() {}

  static void showLogDrillDialog(
      Context context, BilliardToolBoxApp app, Drill drill, Runnable onSaved) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(col);

    EditText hitsInput = UiSupport.makeNumberInput(context, "Hits", "0");
    EditText attemptsInput =
        UiSupport.makeNumberInput(context, "Attempts", String.valueOf(drill.targetAttempts()));
    EditText highRunInput = UiSupport.makeNumberInput(context, "High Run", "0");
    addLiveCounterBlock(
        context, app, col, drill, new EditText[] {hitsInput, attemptsInput, highRunInput});

    UiSupport.addLabeledField(col, context, "Hits", hitsInput);
    UiSupport.addLabeledField(col, context, "Attempts", attemptsInput);
    UiSupport.addLabeledField(col, context, "High Run", highRunInput);
    LocalDate[] date = {LocalDate.now(app.clock())};
    col.addView(UiSupport.makeDateButton(context, date[0], d -> date[0] = d));
    EditText notes = UiSupport.makeInput(context, "Session notes", "");
    UiSupport.addLabeledField(col, context, "Session Notes (Optional)", notes);

    EditText[] all = {hitsInput, attemptsInput, highRunInput, notes};
    DialogLifecycleHelper.showValidated(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Log Drill: " + drill.name())
            .setView(scroll)
            .setPositiveButton("Save Session", null)
            .setNegativeButton("Cancel", null)
            .create(),
        () -> saveSession(context, app, new SessionForm(drill, all, date[0]), onSaved));
  }

  private static void addLiveCounterBlock(
      Context context,
      BilliardToolBoxApp app,
      LinearLayout col,
      Drill drill,
      EditText[] countFields) {
    int[] live = app.getOrCreateDrillDraft(drill.id());
    TextView liveView = UiSupport.makeSectionTitle(context, "Live: 0 / 0 (0.0%)  |  High Run: 0");
    Runnable sync = () -> syncLiveInputs(live, drill.targetAttempts(), liveView, countFields);
    col.addView(liveView);
    col.addView(buildLiveCounterRow(context, live, sync));
    col.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    col.addView(UiSupport.makeMutedText(context, "Or enter final counts directly:"));
    sync.run();
  }

  private static void syncLiveInputs(
      int[] live, int defaultTarget, TextView liveView, EditText[] countFields) {
    double pct =
        live[IDX_ATTEMPTS] == 0
            ? 0.0
            : (live[IDX_HITS] * ToolboxConstants.PERCENT_SCALE) / live[IDX_ATTEMPTS];
    liveView.setText(
        String.format(
            Locale.US,
            "Live: %d / %d (%.1f%%)  |  Run: %d  |  High Run: %d",
            live[IDX_HITS],
            live[IDX_ATTEMPTS],
            pct,
            live[IDX_RUN],
            live[IDX_HIGH_RUN]));
    countFields[IDX_HITS].setText(String.valueOf(live[IDX_HITS]));
    countFields[IDX_ATTEMPTS].setText(
        String.valueOf(live[IDX_ATTEMPTS] == 0 ? defaultTarget : live[IDX_ATTEMPTS]));
    countFields[IDX_RUN].setText(String.valueOf(live[IDX_HIGH_RUN]));
  }

  private static LinearLayout buildLiveCounterRow(Context context, int[] live, Runnable sync) {
    LinearLayout row = UiSupport.makeRow(context);
    row.addView(
        UiSupport.makePrimaryButton(
            context,
            "+ Hit",
            v -> {
              live[IDX_HITS]++;
              live[IDX_ATTEMPTS]++;
              live[IDX_RUN]++;
              live[IDX_HIGH_RUN] = Math.max(live[IDX_HIGH_RUN], live[IDX_RUN]);
              sync.run();
            }),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    row.addView(
        UiSupport.makeSecondaryButton(
            context,
            "+ Miss",
            v -> {
              live[IDX_ATTEMPTS]++;
              live[IDX_RUN] = 0;
              sync.run();
            }),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    row.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Reset",
            v -> {
              live[IDX_HITS] = 0;
              live[IDX_ATTEMPTS] = 0;
              live[IDX_RUN] = 0;
              live[IDX_HIGH_RUN] = 0;
              sync.run();
            }),
        UiSupport.weightedParams(context, 0));
    return row;
  }

  private static boolean saveSession(
      Context context, BilliardToolBoxApp app, SessionForm f, Runnable onSaved) {
    try {
      EditText[] fields = f.fields();
      int hits = Integer.parseInt(fields[IDX_HITS].getText().toString().trim());
      int attempts = Integer.parseInt(fields[IDX_ATTEMPTS].getText().toString().trim());
      int highRun = Integer.parseInt(fields[IDX_RUN].getText().toString().trim());
      app.drillService()
          .logSession(
              new DrillStatsService.DrillSessionRequest(
                  f.drill().id(),
                  f.drill().name(),
                  hits,
                  attempts,
                  highRun,
                  fields[IDX_HIGH_RUN].getText().toString(),
                  f.date()));
      app.clearDrillDraft(f.drill().id());
      onSaved.run();
      UiSupport.showToast(context, "Logged drill session");
      return true;
    } catch (Exception ex) {
      UiSupport.showError(context, "Save Drill Error", ex);
      return false;
    }
  }

  static void showDrillTemplateDialog(
      Context context, BilliardToolBoxApp app, Drill existing, Runnable onSaved) {
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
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

    EditText[] fields = {name, area, desc, target};
    ScrollView scroll = new ScrollView(context);
    scroll.addView(col);
    DialogLifecycleHelper.showValidated(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle(existing == null ? "Create Custom Drill" : "Edit Custom Drill")
            .setView(scroll)
            .setPositiveButton(existing == null ? "Create" : "Save", null)
            .setNegativeButton("Cancel", null)
            .create(),
        () -> saveTemplate(context, app, existing, fields, onSaved));
  }

  private static boolean saveTemplate(
      Context context,
      BilliardToolBoxApp app,
      Drill existing,
      EditText[] fields,
      Runnable onSaved) {
    try {
      int tgt = Integer.parseInt(fields[IDX_HIGH_RUN].getText().toString().trim());
      String n = fields[IDX_HITS].getText().toString();
      String a = fields[IDX_ATTEMPTS].getText().toString();
      String desc = fields[IDX_RUN].getText().toString();
      if (existing == null) {
        app.drillService().createCustomDrill(n, a, desc, tgt);
      } else {
        app.drillService().updateCustomDrill(existing.id(), n, a, desc, tgt);
      }
      onSaved.run();
      return true;
    } catch (Exception ex) {
      UiSupport.showError(context, "Invalid Drill", ex);
      return false;
    }
  }

  static void showEditSessionDialog(
      Context context, BilliardToolBoxApp app, DrillSession session, Runnable onMutated) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(col);
    LocalDate[] date = {session.sessionDate()};
    col.addView(UiSupport.makeDateButton(context, date[0], d -> date[0] = d));
    EditText notes = UiSupport.makeInput(context, "Session notes", session.notes());
    UiSupport.addLabeledField(col, context, "Session Notes", notes);
    DialogLifecycleHelper.showValidated(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Edit Drill Session")
            .setView(scroll)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create(),
        () -> {
          try {
            app.drillService()
                .updateSessionDateAndNotes(session.id(), date[0], notes.getText().toString());
            onMutated.run();
            return true;
          } catch (Exception ex) {
            UiSupport.showError(context, "Update Failed", ex);
            return false;
          }
        });
  }

  static void showAllSessionsDialog(
      Context context, BilliardToolBoxApp app, Runnable onParentRefresh) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout list = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    list.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(list);

    Runnable[] reloadRef = new Runnable[1];
    reloadRef[0] =
        () -> {
          list.removeAllViews();
          try {
            List<DrillSession> all = app.drillService().listSessions();
            if (all.isEmpty()) {
              list.addView(UiSupport.makeMutedText(context, "No drill sessions logged."));
              return;
            }
            for (DrillSession s : all) {
              appendSessionRow(
                  context,
                  app,
                  list,
                  s,
                  () -> {
                    reloadRef[0].run();
                    onParentRefresh.run();
                  });
            }
          } catch (Exception ex) {
            list.addView(UiSupport.makeMutedText(context, "Error: " + ex.getMessage()));
          }
        };
    reloadRef[0].run();

    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("All Drill Sessions")
            .setView(scroll)
            .setPositiveButton("Close", null)
            .create());
  }

  static void appendSessionRow(
      Context context,
      BilliardToolBoxApp app,
      LinearLayout parent,
      DrillSession s,
      Runnable onMutated) {
    parent.addView(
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
        UiSupport.makeSmallButton(
            context, "Edit Date", v -> showEditSessionDialog(context, app, s, onMutated)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    row.addView(
        TpaUiWidgets.makeDangerSmallButton(
            context,
            "Delete",
            v ->
                UiSupport.confirmDelete(
                    context,
                    "Delete Drill Session?",
                    "Delete session from " + s.sessionDate() + "?",
                    () -> deleteSession(context, app, s.id(), onMutated))),
        UiSupport.weightedParams(context, 0));
    parent.addView(row);
    parent.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_XS));
  }

  private static void deleteSession(
      Context context, BilliardToolBoxApp app, String id, Runnable onMutated) {
    try {
      app.drillService().deleteSession(id);
      onMutated.run();
    } catch (Exception ex) {
      UiSupport.showError(context, "Delete Failed", ex);
    }
  }
}
