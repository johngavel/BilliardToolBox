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
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.service.MatchScoringService;
import com.gavel.billiardtoolbox.core.service.MatchSummaryFormatter;
import com.gavel.billiardtoolbox.core.service.StatsExporter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/** Match History dialog with discipline/table/player/date filters, summary stats, and exports. */
public final class MatchHistoryDialog {

  private record FilterBar(
      Spinner discFilter, Spinner sizeFilter, EditText playerSearch, LocalDate[] dateRange) {}

  private MatchHistoryDialog() {}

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

    LinearLayout listContainer = UiSupport.makeColumn(context);
    Runnable[] refreshRef = new Runnable[1];
    FilterBar filters = buildFilters(context, app, root, () -> refreshRef[0].run());
    Runnable refreshAll =
        () -> {
          refreshRef[0].run();
          if (onUpdated != null) {
            onUpdated.run();
          }
        };
    refreshRef[0] = () -> populateMatches(context, app, filters, listContainer, refreshAll);

    root.addView(buildActionRow(context, app, filters, exportHandler, () -> refreshRef[0].run()));
    root.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
    root.addView(listContainer);
    refreshRef[0].run();

    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Match History")
            .setView(scroll)
            .setPositiveButton("Close", null)
            .create());
  }

  private static FilterBar buildFilters(
      Context context, BilliardToolBoxApp app, LinearLayout root, Runnable onApply) {
    List<String> discChoices = new ArrayList<>();
    discChoices.add("All Disciplines");
    for (Discipline d : Discipline.values()) {
      discChoices.add(d.label());
    }
    Spinner discFilter = UiSupport.makeSpinner(context, discChoices);

    List<String> sizeChoices = new ArrayList<>();
    sizeChoices.add("All Tables");
    for (TableSize t : TableSize.values()) {
      sizeChoices.add(t.label());
    }
    Spinner sizeFilter = UiSupport.makeSpinner(context, sizeChoices);
    EditText playerSearch = UiSupport.makeInput(context, "Filter player name", "");
    DateFilterBar.bindSpinnerRefresh(discFilter, onApply);
    DateFilterBar.bindSpinnerRefresh(sizeFilter, onApply);
    root.addView(discFilter);
    root.addView(sizeFilter);
    root.addView(playerSearch);
    LocalDate[] dateRange = DateFilterBar.attach(context, app.clock(), root, false, onApply);
    return new FilterBar(discFilter, sizeFilter, playerSearch, dateRange);
  }

  private static LinearLayout buildActionRow(
      Context context,
      BilliardToolBoxApp app,
      FilterBar filters,
      BiConsumer<String, String> exportHandler,
      Runnable onApply) {
    LinearLayout row = UiSupport.makeRow(context);
    row.addView(
        UiSupport.makeSmallButton(context, "Apply Filter", v -> onApply.run()),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    row.addView(
        UiSupport.makeSmallButton(
            context, "Export CSV", v -> exportMatches(context, app, filters, exportHandler, true)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    row.addView(
        UiSupport.makeSmallButton(
            context,
            "Export JSON",
            v -> exportMatches(context, app, filters, exportHandler, false)),
        UiSupport.weightedParams(context, 0));
    return row;
  }

  private static void exportMatches(
      Context context,
      BilliardToolBoxApp app,
      FilterBar f,
      BiConsumer<String, String> exportHandler,
      boolean csv) {
    try {
      List<MatchRecord> filtered = app.matchService().listMatches(toMatchFilter(f));
      if (csv) {
        exportHandler.accept(
            "billiardtoolbox-matches.csv", StatsExporter.exportMatchesCsv(filtered));
      } else {
        exportHandler.accept("billiardtoolbox-matches.json", StatsExporter.exportJson(filtered));
      }
    } catch (Exception ex) {
      UiSupport.showError(context, "Export Failed", ex);
    }
  }

  private static MatchScoringService.MatchFilter toMatchFilter(FilterBar f) {
    Discipline dFilter =
        f.discFilter().getSelectedItemPosition() == 0
            ? null
            : Discipline.values()[f.discFilter().getSelectedItemPosition() - 1];
    TableSize tFilter =
        f.sizeFilter().getSelectedItemPosition() == 0
            ? null
            : TableSize.values()[f.sizeFilter().getSelectedItemPosition() - 1];
    return new MatchScoringService.MatchFilter(
        dFilter,
        tFilter,
        f.playerSearch().getText().toString(),
        f.dateRange()[0],
        f.dateRange()[1]);
  }

  private static void populateMatches(
      Context context,
      BilliardToolBoxApp app,
      FilterBar f,
      LinearLayout listContainer,
      Runnable refreshAll) {
    listContainer.removeAllViews();
    try {
      List<MatchRecord> matches = app.matchService().listMatches(toMatchFilter(f));
      String primaryId = findPrimaryProfileId(app);
      appendSummaryHeader(
          context, matches, f.playerSearch().getText().toString(), primaryId, listContainer);
      if (matches.isEmpty()) {
        listContainer.addView(
            UiSupport.makeMutedText(context, "No saved practice matches match these filters."));
        return;
      }
      for (MatchRecord m : matches) {
        listContainer.addView(buildMatchCard(context, app, m, refreshAll));
      }
    } catch (Exception ex) {
      UiSupport.showError(context, "Load History Error", ex);
    }
  }

  private static void appendSummaryHeader(
      Context context,
      List<MatchRecord> matches,
      String playerQuery,
      String primaryId,
      LinearLayout listContainer) {
    int completed = 0;
    int wins = 0;
    int apaMatches = 0;
    int totalInnings = 0;
    for (MatchRecord m : matches) {
      if (m.completed() && !m.endedEarly()) {
        completed++;
        if (isTrackedSideWinner(m, playerQuery, primaryId)) {
          wins++;
        }
      }
      if (m.discipline() != Discipline.PLAY_THE_GHOST) {
        apaMatches++;
        totalInnings += m.inningCount();
      }
    }
    double avgInn = apaMatches == 0 ? 0.0 : (double) totalInnings / apaMatches;
    double winPct = completed == 0 ? 0.0 : (wins * ToolboxConstants.PERCENT_SCALE) / completed;
    listContainer.addView(
        UiSupport.makePill(
            context,
            String.format(
                Locale.US,
                "Matches: %d | Completed: %d (Win %.0f%%) | Avg Inn: %.1f",
                matches.size(),
                completed,
                winPct,
                avgInn),
            true));
    listContainer.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
  }

  private static boolean isTrackedSideWinner(MatchRecord m, String query, String primaryId) {
    String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
    int trackedSide = 1;
    if (!q.isEmpty()) {
      boolean p1Match = m.playerOneName().toLowerCase(Locale.US).contains(q);
      boolean p2Match = m.playerTwoName().toLowerCase(Locale.US).contains(q);
      if (p2Match && !p1Match) {
        trackedSide = 2;
      }
    } else if (primaryId != null && primaryId.equals(m.playerTwoProfileId())) {
      trackedSide = 2;
    } else if (PlayerProfile.isGenericId(m.playerOneProfileId())
        && !PlayerProfile.isGenericId(m.playerTwoProfileId())) {
      trackedSide = 2;
    }
    return m.winnerPlayer() == trackedSide;
  }

  private static String findPrimaryProfileId(BilliardToolBoxApp app) {
    try {
      for (PlayerProfile p : app.playerService().listProfiles()) {
        if (p.primaryUser()) {
          return p.id();
        }
      }
    } catch (Exception ignored) {
      // Fallback to non-generic side.
    }
    return null;
  }

  private static LinearLayout buildMatchCard(
      Context context, BilliardToolBoxApp app, MatchRecord m, Runnable refreshAll) {
    LinearLayout rowCard = UiSupport.makeCard(context);
    rowCard.addView(
        UiSupport.makeBodyText(
            context,
            m.sessionDate()
                + "  |  "
                + m.discipline().label()
                + " ("
                + UiSupport.tableLabel(m.tableSize())
                + ")"));
    rowCard.addView(
        UiSupport.makeMutedText(
            context,
            m.playerOneName()
                + " "
                + m.playerOneScore()
                + "/"
                + m.playerOneTarget()
                + " vs "
                + m.playerTwoName()
                + " "
                + m.playerTwoScore()
                + "/"
                + m.playerTwoTarget()
                + "  |  "
                + m.inningCount()
                + " Inn"
                + (m.endedEarly() ? " (Ended Early)" : "")));
    rowCard.addView(buildMatchActions(context, app, m, refreshAll));
    return rowCard;
  }

  private static LinearLayout buildMatchActions(
      Context context, BilliardToolBoxApp app, MatchRecord m, Runnable refreshAll) {
    LinearLayout actions = UiSupport.makeRow(context);
    actions.addView(
        UiSupport.makeSmallButton(
            context,
            "Details/Share",
            v ->
                UiSupport.showShareSummaryDialog(
                    context, "Match Summary", MatchSummaryFormatter.formatMatchSummary(m))),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    actions.addView(
        UiSupport.makeSmallButton(
            context, "Edit Date", v -> editMatchMetadata(context, app, m, refreshAll)),
        UiSupport.weightedParams(context, UiSupport.GAP_XS));
    actions.addView(
        TpaUiWidgets.makeDangerSmallButton(
            context,
            "Delete",
            v ->
                UiSupport.confirmDelete(
                    context,
                    "Delete Match?",
                    "Delete match from " + m.sessionDate() + " (and any linked TPA entry)?",
                    () -> deleteMatch(context, app, m.id(), refreshAll))),
        UiSupport.weightedParams(context, 0));
    return actions;
  }

  private static void deleteMatch(
      Context context, BilliardToolBoxApp app, String id, Runnable refreshAll) {
    try {
      app.matchService().deleteMatch(id);
      refreshAll.run();
      UiSupport.showToast(context, "Deleted match");
    } catch (Exception ex) {
      UiSupport.showError(context, "Delete Failed", ex);
    }
  }

  private static void editMatchMetadata(
      Context context, BilliardToolBoxApp app, MatchRecord m, Runnable onDone) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    col.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(col);
    LocalDate[] date = {m.sessionDate()};
    col.addView(UiSupport.makeDateButton(context, date[0], picked -> date[0] = picked));
    EditText notes = UiSupport.makeInput(context, "Session notes", m.notes());
    UiSupport.addLabeledField(col, context, "Session Notes", notes);
    DialogLifecycleHelper.showValidated(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle("Edit Session Date & Notes")
            .setView(scroll)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create(),
        () -> {
          try {
            app.matchService()
                .updateSavedMatchMetadata(m.id(), date[0], notes.getText().toString());
            onDone.run();
            UiSupport.showToast(context, "Updated match metadata");
            return true;
          } catch (Exception ex) {
            UiSupport.showError(context, "Update Failed", ex);
            return false;
          }
        });
  }
}
