/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.view.View;
import android.widget.AdapterView;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.MatchRecord;
import com.gavel.billiardtoolbox.core.model.MatchSetupRequest;
import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.service.GhostMatchEngine;
import com.gavel.billiardtoolbox.core.service.MatchScoringService;
import com.gavel.billiardtoolbox.core.service.MatchSummaryFormatter;
import com.gavel.billiardtoolbox.core.service.StatsExporter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** Match setup and filtered match history / metadata / export dialogs for the Scorekeeper tab. */
public final class MatchSetupAndHistoryDialogs {

  private MatchSetupAndHistoryDialogs() {}

  public static void showNewMatchDialog(
      Context context, BilliardToolBoxApp app, boolean startWithGhost, Runnable onCreated) {
    List<PlayerProfile> profiles = loadProfilesQuietly(app);
    ScrollView scroll = new ScrollView(context);
    LinearLayout form = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 16);
    form.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    scroll.addView(form);

    List<Discipline> disciplines = List.of(Discipline.values());
    Spinner discSpinner = UiSupport.makeSpinner(context, disciplines);
    discSpinner.setSelection(startWithGhost ? 2 : 0);
    form.addView(UiSupport.makeMutedText(context, "Discipline"));
    form.addView(discSpinner);

    Spinner tableSpinner = UiSupport.makeSpinner(context, List.of(TableSize.values()));
    tableSpinner.setSelection(app.settings().defaultTableSize().ordinal());
    form.addView(UiSupport.makeMutedText(context, "Table Size"));
    form.addView(tableSpinner);

    List<String> profileLabels = new ArrayList<>();
    profileLabels.add("(Custom Player)");
    for (PlayerProfile p : profiles) {
      profileLabels.add(p.name() + " (8B SL" + p.eightBallSl() + " / 9B SL" + p.nineBallSl() + ")");
    }
    Spinner p1ProfileSpinner = UiSupport.makeSpinner(context, profileLabels);
    Spinner p2ProfileSpinner = UiSupport.makeSpinner(context, profileLabels);
    EditText p1NameInput = UiSupport.makeInput(context, "Player 1 Name", "Player 1");
    EditText p2NameInput = UiSupport.makeInput(context, "Player 2 Name", "Player 2");
    if (!profiles.isEmpty()) {
      p1ProfileSpinner.setSelection(1);
      p1NameInput.setText(profiles.get(0).name());
    }

    EditText sl1Input = UiSupport.makeNumberInput(context, "P1 Skill Level (2-7 or 1-9)", "4");
    EditText sl2Input = UiSupport.makeNumberInput(context, "P2 Skill Level (2-7 or 1-9)", "4");
    EditText ghostBallsInput = UiSupport.makeNumberInput(context, "Ghost Balls (6,8,9,10)", "9");
    EditText ghostRaceInput = UiSupport.makeNumberInput(context, "Ghost Race Target", "5");
    EditText customT1Input = UiSupport.makeNumberInput(context, "Optional Custom Target P1", "");
    EditText customT2Input = UiSupport.makeNumberInput(context, "Optional Custom Target P2", "");

    p1ProfileSpinner.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          @Override
          public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
            if (pos > 0) {
              PlayerProfile prof = profiles.get(pos - 1);
              p1NameInput.setText(prof.name());
              Discipline d = (Discipline) discSpinner.getSelectedItem();
              sl1Input.setText(
                  String.valueOf(
                      d == Discipline.APA_NINE_BALL ? prof.nineBallSl() : prof.eightBallSl()));
            }
          }

          @Override
          public void onNothingSelected(AdapterView<?> parent) {}
        });
    p2ProfileSpinner.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          @Override
          public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
            if (pos > 0) {
              PlayerProfile prof = profiles.get(pos - 1);
              p2NameInput.setText(prof.name());
              Discipline d = (Discipline) discSpinner.getSelectedItem();
              sl2Input.setText(
                  String.valueOf(
                      d == Discipline.APA_NINE_BALL ? prof.nineBallSl() : prof.eightBallSl()));
            }
          }

          @Override
          public void onNothingSelected(AdapterView<?> parent) {}
        });

    form.addView(UiSupport.makeMutedText(context, "Player 1 Profile (Optional)"));
    form.addView(p1ProfileSpinner);
    UiSupport.addLabeledField(form, context, "Player 1 Name", p1NameInput);
    LinearLayout sl1Field =
        UiSupport.makeLabeledField(context, "P1 Skill Level (8-Ball: 2-7, 9-Ball: 1-9)", sl1Input);
    form.addView(sl1Field);
    form.addView(
        UiSupport.makeSmallButton(
            context,
            "Swap Player 1 <-> Player 2",
            v -> {
              int idx1 = p1ProfileSpinner.getSelectedItemPosition();
              int idx2 = p2ProfileSpinner.getSelectedItemPosition();
              String n1 = p1NameInput.getText().toString();
              String n2 = p2NameInput.getText().toString();
              String s1 = sl1Input.getText().toString();
              String s2 = sl2Input.getText().toString();
              p1ProfileSpinner.setSelection(idx2);
              p2ProfileSpinner.setSelection(idx1);
              p1NameInput.setText(n2);
              p2NameInput.setText(n1);
              sl1Input.setText(s2);
              sl2Input.setText(s1);
            }));
    LinearLayout p2ProfileField =
        UiSupport.makeLabeledField(context, "Player 2 Profile (Optional)", p2ProfileSpinner);
    form.addView(p2ProfileField);
    LinearLayout p2NameField = UiSupport.makeLabeledField(context, "Player 2 Name", p2NameInput);
    LinearLayout sl2Field =
        UiSupport.makeLabeledField(context, "P2 Skill Level (8-Ball: 2-7, 9-Ball: 1-9)", sl2Input);
    LinearLayout ghostBallsField =
        UiSupport.makeLabeledField(context, "Ghost Balls (6, 8, 9, or 10)", ghostBallsInput);
    LinearLayout ghostRaceField =
        UiSupport.makeLabeledField(context, "Ghost Race Target", ghostRaceInput);
    LinearLayout customT1Field =
        UiSupport.makeLabeledField(context, "Custom Target P1 (Optional)", customT1Input);
    LinearLayout customT2Field =
        UiSupport.makeLabeledField(context, "Custom Target P2 (Optional)", customT2Input);
    form.addView(p2NameField);
    form.addView(sl2Field);
    form.addView(ghostBallsField);
    form.addView(ghostRaceField);
    form.addView(customT1Field);
    form.addView(customT2Field);

    Spinner breakerSpinner =
        UiSupport.makeSpinner(context, List.of("Player 1 Breaks", "Player 2 Breaks"));
    LinearLayout breakerField =
        UiSupport.makeLabeledField(context, "Opening Breaker", breakerSpinner);
    CheckBox tpaCheck = new CheckBox(context);
    tpaCheck.setText(R.string.setup_include_tpa);
    LocalDate[] selectedDate = {LocalDate.now(app.clock())};
    form.addView(breakerField);
    form.addView(tpaCheck);
    form.addView(UiSupport.makeDateButton(context, selectedDate[0], d -> selectedDate[0] = d));
    EditText notesInput = UiSupport.makeInput(context, "Optional session notes", "");
    UiSupport.addLabeledField(form, context, "Session Notes (Optional)", notesInput);

    Runnable updateVisibility =
        () -> {
          Discipline d = (Discipline) discSpinner.getSelectedItem();
          boolean ghost = d == Discipline.PLAY_THE_GHOST;
          p2ProfileField.setVisibility(ghost ? View.GONE : View.VISIBLE);
          p2NameField.setVisibility(ghost ? View.GONE : View.VISIBLE);
          sl1Field.setVisibility(ghost ? View.GONE : View.VISIBLE);
          sl2Field.setVisibility(ghost ? View.GONE : View.VISIBLE);
          customT1Field.setVisibility(ghost ? View.GONE : View.VISIBLE);
          customT2Field.setVisibility(ghost ? View.GONE : View.VISIBLE);
          breakerField.setVisibility(ghost ? View.GONE : View.VISIBLE);
          tpaCheck.setVisibility(ghost ? View.GONE : View.VISIBLE);
          ghostBallsField.setVisibility(ghost ? View.VISIBLE : View.GONE);
          ghostRaceField.setVisibility(ghost ? View.VISIBLE : View.GONE);
        };
    discSpinner.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          @Override
          public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
            updateVisibility.run();
          }

          @Override
          public void onNothingSelected(AdapterView<?> parent) {}
        });
    updateVisibility.run();

    new MaterialAlertDialogBuilder(context)
        .setTitle("New Practice Match")
        .setView(scroll)
        .setPositiveButton(
            "Start Match",
            (dialog, which) -> {
              try {
                Discipline d = (Discipline) discSpinner.getSelectedItem();
                TableSize tableSize = (TableSize) tableSpinner.getSelectedItem();
                int p1Idx = p1ProfileSpinner.getSelectedItemPosition();
                String p1ProfId = p1Idx > 0 ? profiles.get(p1Idx - 1).id() : null;
                if (d == Discipline.PLAY_THE_GHOST) {
                  int balls = parseInt(ghostBallsInput.getText().toString(), 9);
                  int race = parseInt(ghostRaceInput.getText().toString(), 5);
                  app.matchService()
                      .startGhostMatch(
                          new GhostMatchEngine.GhostSetupRequest(
                              balls,
                              race,
                              tableSize,
                              p1ProfId,
                              p1NameInput.getText().toString(),
                              selectedDate[0],
                              notesInput.getText().toString()));
                } else {
                  int p2Idx = p2ProfileSpinner.getSelectedItemPosition();
                  String p2ProfId = p2Idx > 0 ? profiles.get(p2Idx - 1).id() : null;
                  int sl1 = parseInt(sl1Input.getText().toString(), 4);
                  int sl2 = parseInt(sl2Input.getText().toString(), 4);
                  Integer ct1 = parseNullableInt(customT1Input.getText().toString());
                  Integer ct2 = parseNullableInt(customT2Input.getText().toString());
                  int breaker = breakerSpinner.getSelectedItemPosition() == 1 ? 2 : 1;
                  app.matchService()
                      .startApaMatch(
                          new MatchSetupRequest(
                              d,
                              null,
                              tableSize,
                              p1ProfId,
                              p2ProfId,
                              p1NameInput.getText().toString(),
                              p2NameInput.getText().toString(),
                              sl1,
                              sl2,
                              ct1,
                              ct2,
                              breaker,
                              tpaCheck.isChecked(),
                              selectedDate[0],
                              notesInput.getText().toString()));
                }
                onCreated.run();
              } catch (Exception ex) {
                UiSupport.showError(context, "Unable to Start Match", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  public static void showMatchHistoryDialog(
      Context context,
      BilliardToolBoxApp app,
      BiConsumer<String, String> exportHandler,
      Runnable onUpdated) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout root = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    root.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    scroll.addView(root);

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
    LocalDate[] dateRange = {null, null};

    LinearLayout listContainer = UiSupport.makeColumn(context);
    Runnable[] refreshRef = new Runnable[1];
    refreshRef[0] =
        () -> {
          listContainer.removeAllViews();
          Discipline dFilter =
              discFilter.getSelectedItemPosition() == 0
                  ? null
                  : Discipline.values()[discFilter.getSelectedItemPosition() - 1];
          TableSize tFilter =
              sizeFilter.getSelectedItemPosition() == 0
                  ? null
                  : TableSize.values()[sizeFilter.getSelectedItemPosition() - 1];
          try {
            List<MatchRecord> matches =
                app.matchService()
                    .listMatches(
                        new MatchScoringService.MatchFilter(
                            dFilter,
                            tFilter,
                            playerSearch.getText().toString(),
                            dateRange[0],
                            dateRange[1]));
            if (matches.isEmpty()) {
              listContainer.addView(
                  UiSupport.makeMutedText(
                      context, "No saved practice matches match these filters."));
              return;
            }
            for (MatchRecord m : matches) {
              LinearLayout rowCard = UiSupport.makeCard(context);
              rowCard.addView(
                  UiSupport.makeBodyText(
                      context,
                      m.sessionDate()
                          + "  |  "
                          + m.discipline().label()
                          + " ("
                          + m.tableSize().label()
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
              LinearLayout actions = UiSupport.makeRow(context);
              actions.addView(
                  UiSupport.makeSmallButton(
                      context,
                      "Details/Share",
                      v ->
                          UiSupport.showShareSummaryDialog(
                              context,
                              "Match Summary",
                              MatchSummaryFormatter.formatMatchSummary(m))),
                  UiSupport.weightedParams(context, 4));
              actions.addView(
                  UiSupport.makeSmallButton(
                      context,
                      "Edit Date",
                      v ->
                          editMatchMetadata(
                              context,
                              app,
                              m,
                              () -> {
                                refreshRef[0].run();
                                onUpdated.run();
                              })),
                  UiSupport.weightedParams(context, 4));
              actions.addView(
                  UiSupport.makeSmallButton(
                      context,
                      "Delete",
                      v -> {
                        try {
                          app.matchService().deleteMatch(m.id());
                          refreshRef[0].run();
                          onUpdated.run();
                          UiSupport.showToast(context, "Deleted match");
                        } catch (Exception ex) {
                          UiSupport.showError(context, "Delete Failed", ex);
                        }
                      }),
                  UiSupport.weightedParams(context, 0));
              rowCard.addView(actions);
              listContainer.addView(rowCard);
            }
          } catch (Exception ex) {
            UiSupport.showError(context, "Load History Error", ex);
          }
        };

    root.addView(discFilter);
    root.addView(sizeFilter);
    root.addView(playerSearch);
    LinearLayout filterBtnRow = UiSupport.makeRow(context);
    filterBtnRow.addView(
        UiSupport.makeSmallButton(context, "Apply Filter", v -> refreshRef[0].run()),
        UiSupport.weightedParams(context, 4));
    filterBtnRow.addView(
        UiSupport.makeSmallButton(
            context,
            "Export CSV",
            v -> {
              try {
                List<MatchRecord> all = app.matchService().listMatches(null);
                exportHandler.accept(
                    "billiardtoolbox-matches.csv", StatsExporter.exportMatchesCsv(all));
              } catch (Exception ex) {
                UiSupport.showError(context, "Export Failed", ex);
              }
            }),
        UiSupport.weightedParams(context, 4));
    filterBtnRow.addView(
        UiSupport.makeSmallButton(
            context,
            "Export JSON",
            v -> {
              try {
                List<MatchRecord> all = app.matchService().listMatches(null);
                exportHandler.accept("billiardtoolbox-matches.json", StatsExporter.exportJson(all));
              } catch (Exception ex) {
                UiSupport.showError(context, "Export Failed", ex);
              }
            }),
        UiSupport.weightedParams(context, 0));
    root.addView(filterBtnRow);
    root.addView(UiSupport.verticalSpacer(context, 8));
    root.addView(listContainer);
    refreshRef[0].run();

    new MaterialAlertDialogBuilder(context)
        .setTitle("Match History")
        .setView(scroll)
        .setPositiveButton("Close", null)
        .show();
  }

  private static void editMatchMetadata(
      Context context, BilliardToolBoxApp app, MatchRecord m, Runnable onDone) {
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    col.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    LocalDate[] date = {m.sessionDate()};
    col.addView(UiSupport.makeDateButton(context, date[0], picked -> date[0] = picked));
    EditText notes = UiSupport.makeInput(context, "Session notes", m.notes());
    UiSupport.addLabeledField(col, context, "Session Notes", notes);

    new MaterialAlertDialogBuilder(context)
        .setTitle("Edit Session Date & Notes")
        .setView(col)
        .setPositiveButton(
            "Save",
            (d, w) -> {
              try {
                app.matchService()
                    .updateSavedMatchMetadata(m.id(), date[0], notes.getText().toString());
                onDone.run();
                UiSupport.showToast(context, "Updated match metadata");
              } catch (Exception ex) {
                UiSupport.showError(context, "Update Failed", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  private static List<PlayerProfile> loadProfilesQuietly(BilliardToolBoxApp app) {
    try {
      return app.playerService().listProfiles();
    } catch (IOException ex) {
      return List.of();
    }
  }

  private static int parseInt(String raw, int fallback) {
    try {
      return Integer.parseInt(raw.trim());
    } catch (Exception ex) {
      return fallback;
    }
  }

  private static Integer parseNullableInt(String raw) {
    try {
      String clean = raw == null ? "" : raw.trim();
      return clean.isEmpty() ? null : Integer.parseInt(clean);
    } catch (Exception ex) {
      return null;
    }
  }
}
