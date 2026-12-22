/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.android.app.BilliardToolBoxApp;
import com.gavel.billiardtoolbox.core.model.BreakControl;
import com.gavel.billiardtoolbox.core.model.BreakLogEntry;
import com.gavel.billiardtoolbox.core.model.Discipline;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.gavel.billiardtoolbox.core.service.BreakLogService;
import com.gavel.billiardtoolbox.core.service.GeometryCalculatorService;
import com.gavel.billiardtoolbox.core.service.StatsExporter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/** Break Performance Logger and Interactive Geometry / Bank / Cut-Angle Lab dialogs. */
public final class GeometryAndBreakDialogs {

  private GeometryAndBreakDialogs() {}

  public static void showGeometryLabDialog(Context context) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout root = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    root.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    scroll.addView(root);

    DiamondRailGuideView diagram = new DiamondRailGuideView(context);
    diagram.setLayoutParams(
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, UiSupport.dp(context, 120)));
    root.addView(diagram);
    root.addView(UiSupport.verticalSpacer(context, 8));

    LinearLayout c5Card = UiSupport.makeCard(context);
    c5Card.addView(UiSupport.makeSectionTitle(context, "Corner-5 (0-80) Diamond System"));
    EditText cueInput = UiSupport.makeDecimalInput(context, "Cue Number (0-80)", "50");
    EditText trackInput = UiSupport.makeDecimalInput(context, "Arrival Track (0-80)", "20");
    TextView c5Result = UiSupport.makeBodyText(context, "First Rail Aim: 30.0");
    UiSupport.addLabeledField(c5Card, context, "Cue Number (0-80)", cueInput);
    UiSupport.addLabeledField(c5Card, context, "Arrival Track (0-80)", trackInput);
    c5Card.addView(c5Result);
    c5Card.addView(
        UiSupport.makePrimaryButton(
            context,
            "Compute Corner-5 Aim",
            v -> {
              GeometryCalculatorService.CornerFiveResult res =
                  GeometryCalculatorService.calculateCornerFive(
                      parseDouble(cueInput.getText().toString(), 50.0),
                      parseDouble(trackInput.getText().toString(), 20.0));
              c5Result.setText(
                  String.format(
                      Locale.US,
                      "Cue %.1f - Track %.1f = First Rail Aim %.1f",
                      res.cueBallDiamond(),
                      res.targetTrackDiamond(),
                      res.railAimDiamond()));
              diagram.setCoordinates(res.cueBallDiamond() / 10.0, res.railAimDiamond() / 10.0);
            }));
    root.addView(c5Card);

    LinearLayout plusCard = UiSupport.makeCard(context);
    plusCard.addView(
        UiSupport.makeSectionTitle(context, "Plus-2 & Mirror Bank/Kick (0-8 Diamonds)"));
    EditText cueDia = UiSupport.makeDecimalInput(context, "Cue Diamond (0-8)", "4");
    EditText tgtDia = UiSupport.makeDecimalInput(context, "Target/Object Diamond (0-8)", "2");
    TextView bankResult = UiSupport.makeBodyText(context, "Plus-2 Aim: 4.0  |  Mirror Offset: 2.0");
    UiSupport.addLabeledField(plusCard, context, "Cue Diamond (0-8)", cueDia);
    UiSupport.addLabeledField(plusCard, context, "Target / Object Diamond (0-8)", tgtDia);
    plusCard.addView(bankResult);
    plusCard.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Compute Bank / Kick",
            v -> {
              double c = parseDouble(cueDia.getText().toString(), 4.0);
              double t = parseDouble(tgtDia.getText().toString(), 2.0);
              double plus2 = GeometryCalculatorService.calculatePlusTwoRailAim(c, t);
              double mirror =
                  GeometryCalculatorService.calculateMirrorAimOffset(
                      2.0, 2.0, Math.abs(c - t) + 2.0);
              bankResult.setText(
                  String.format(
                      Locale.US,
                      "Plus-2 Rail Aim: %.2f  |  Mirror Offset: %.2f diamonds",
                      plus2,
                      mirror));
              diagram.setCoordinates(c, plus2);
            }));
    root.addView(plusCard);

    LinearLayout cutCard = UiSupport.makeCard(context);
    cutCard.addView(UiSupport.makeSectionTitle(context, "Cut Angle & Deflection Guide"));
    EditText cutDeg = UiSupport.makeDecimalInput(context, "Cut Angle (0-90 deg)", "30");
    TextView cutOut = UiSupport.makeBodyText(context, "Hit Fraction: 86.6% | Stun Tangent: 90 deg");
    UiSupport.addLabeledField(cutCard, context, "Cut Angle (0-90 deg)", cutDeg);
    cutCard.addView(cutOut);
    cutCard.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Compute Cut Angle",
            v -> {
              GeometryCalculatorService.CutAngleResult res =
                  GeometryCalculatorService.calculateCutAngleGuide(
                      parseDouble(cutDeg.getText().toString(), 30.0));
              cutOut.setText(
                  String.format(
                      Locale.US,
                      "Cut %.1f deg -> Hit Fraction %.1f%% | Stun %.0f deg | Natural Roll ~%.1f deg",
                      res.cutAngleDegrees(),
                      res.hitFractionPercent(),
                      res.stunTangentAngleDegrees(),
                      res.naturalRollSeparationDegrees()));
            }));
    root.addView(cutCard);

    new MaterialAlertDialogBuilder(context)
        .setTitle("Geometry, Bank & Cut-Angle Lab")
        .setView(scroll)
        .setPositiveButton("Close", null)
        .show();
  }

  public static void showBreakLogListDialog(
      Context context,
      BilliardToolBoxApp app,
      BiConsumer<String, String> exportHandler,
      Runnable onUpdated) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout root = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    root.setPadding(pad, UiSupport.dp(context, 8), pad, 0);
    scroll.addView(root);

    LinearLayout list = UiSupport.makeColumn(context);
    Runnable[] reloadRef = new Runnable[1];
    reloadRef[0] =
        () -> {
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
            list.addView(UiSupport.verticalSpacer(context, 8));
            for (BreakLogEntry e : entries) {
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
                          + e.tableSize().label()
                          + ")"));
              card.addView(
                  UiSupport.makeMutedText(
                      context,
                      "Balls Made: "
                          + e.ballsMade()
                          + " | Control: "
                          + e.cueBallControl().label()
                          + (e.instantMoneyBallWin() ? " | Instant Win" : "")));
              card.addView(
                  UiSupport.makeSmallButton(
                      context,
                      "Delete",
                      v -> {
                        try {
                          app.breakLogService().deleteLog(e.id());
                          reloadRef[0].run();
                          onUpdated.run();
                          UiSupport.showToast(context, "Deleted break log");
                        } catch (Exception ex) {
                          UiSupport.showError(context, "Delete Failed", ex);
                        }
                      }));
              list.addView(card);
            }
          } catch (Exception ex) {
            list.addView(UiSupport.makeMutedText(context, "Error: " + ex.getMessage()));
          }
        };

    LinearLayout topRow = UiSupport.makeRow(context);
    topRow.addView(
        UiSupport.makePrimaryButton(
            context,
            "+ Log Break",
            v ->
                showLogBreakDialog(
                    context,
                    app,
                    Discipline.APA_NINE_BALL.label(),
                    app.settings().defaultTableSize(),
                    LocalDate.now(app.clock()),
                    () -> {
                      reloadRef[0].run();
                      onUpdated.run();
                    })),
        UiSupport.weightedParams(context, 6));
    topRow.addView(
        UiSupport.makeSecondaryButton(
            context,
            "Export CSV",
            v -> {
              try {
                exportHandler.accept(
                    "billiardtoolbox-breaks.csv",
                    StatsExporter.exportBreakLogsCsv(app.breakLogService().listLogs()));
              } catch (Exception ex) {
                UiSupport.showError(context, "Export Failed", ex);
              }
            }),
        UiSupport.weightedParams(context, 0));
    root.addView(topRow);
    root.addView(UiSupport.verticalSpacer(context, 8));
    root.addView(list);
    reloadRef[0].run();

    new MaterialAlertDialogBuilder(context)
        .setTitle("Break Performance Log")
        .setView(scroll)
        .setPositiveButton("Close", null)
        .show();
  }

  public static void showLogBreakDialog(
      Context context,
      BilliardToolBoxApp app,
      String disciplineHint,
      TableSize defaultTable,
      LocalDate defaultDate,
      Runnable onSaved) {
    LinearLayout col = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, 14);
    col.setPadding(pad, UiSupport.dp(context, 8), pad, 0);

    EditText playerInput = UiSupport.makeInput(context, "Player Name", "Player 1");
    Spinner discSpinner = UiSupport.makeSpinner(context, List.of(Discipline.values()));
    if (disciplineHint != null && disciplineHint.contains("8-Ball")) {
      discSpinner.setSelection(0);
    } else {
      discSpinner.setSelection(1);
    }
    Spinner tableSpinner = UiSupport.makeSpinner(context, List.of(TableSize.values()));
    tableSpinner.setSelection(defaultTable.ordinal());
    EditText ballsInput = UiSupport.makeNumberInput(context, "Balls pocketed on break", "1");
    Spinner controlSpinner = UiSupport.makeSpinner(context, List.of(BreakControl.values()));
    CheckBox moneyCheck = new CheckBox(context);
    moneyCheck.setText(R.string.break_instant_win);
    LocalDate[] date = {defaultDate};
    EditText notes = UiSupport.makeInput(context, "Notes", "");

    UiSupport.addLabeledField(col, context, "Player Name", playerInput);
    UiSupport.addLabeledField(col, context, "Discipline", discSpinner);
    UiSupport.addLabeledField(col, context, "Table Size", tableSpinner);
    UiSupport.addLabeledField(col, context, "Balls Pocketed on Break", ballsInput);
    UiSupport.addLabeledField(col, context, "Cue Ball Control", controlSpinner);
    col.addView(moneyCheck);
    col.addView(UiSupport.makeDateButton(context, date[0], d -> date[0] = d));
    UiSupport.addLabeledField(col, context, "Notes (Optional)", notes);

    new MaterialAlertDialogBuilder(context)
        .setTitle("Log Break Shot")
        .setView(col)
        .setPositiveButton(
            "Save Break",
            (d, w) -> {
              try {
                int made = Integer.parseInt(ballsInput.getText().toString().trim());
                app.breakLogService()
                    .logBreak(
                        new BreakLogService.BreakLogRequest(
                            null,
                            null,
                            playerInput.getText().toString(),
                            (Discipline) discSpinner.getSelectedItem(),
                            (TableSize) tableSpinner.getSelectedItem(),
                            made,
                            moneyCheck.isChecked(),
                            (BreakControl) controlSpinner.getSelectedItem(),
                            notes.getText().toString(),
                            date[0]));
                UiSupport.showToast(context, "Break shot logged");
                if (onSaved != null) {
                  onSaved.run();
                }
              } catch (Exception ex) {
                UiSupport.showError(context, "Invalid Break Entry", ex);
              }
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  private static double parseDouble(String raw, double fallback) {
    try {
      return Double.parseDouble(raw.trim());
    } catch (Exception ex) {
      return fallback;
    }
  }

  /** Lightweight Canvas visualizer plotting cue-to-rail trajectory across 0..8 diamonds. */
  private static final class DiamondRailGuideView extends View {

    private final Paint feltPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint railPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF felt = new RectF();
    private double cueDia = 5.0;
    private double aimDia = 3.0;

    DiamondRailGuideView(Context context) {
      super(context);
      feltPaint.setColor(UiSupport.color(context, R.color.accent_dark));
      railPaint.setColor(UiSupport.color(context, R.color.text_muted));
      railPaint.setStrokeWidth(4f);
      rayPaint.setColor(Color.WHITE);
      rayPaint.setStrokeWidth(4f);
      dotPaint.setColor(UiSupport.color(context, R.color.ball_1));
    }

    void setCoordinates(double cueDia, double aimDia) {
      this.cueDia = Math.max(0.0, Math.min(8.0, cueDia));
      this.aimDia = Math.max(0.0, Math.min(8.0, aimDia));
      invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
      super.onDraw(canvas);
      float w = getWidth();
      float h = getHeight();
      felt.set(16f, 16f, w - 16f, h - 16f);
      canvas.drawRoundRect(felt, 16f, 16f, feltPaint);

      for (int i = 0; i <= 8; i++) {
        float x = felt.left + (felt.width() * i / 8f);
        canvas.drawCircle(x, felt.top + 8f, 4f, dotPaint);
        canvas.drawCircle(x, felt.bottom - 8f, 4f, dotPaint);
      }

      float cueX = felt.left + (felt.width() * (float) (cueDia / 8.0));
      float aimX = felt.left + (felt.width() * (float) (aimDia / 8.0));
      float reboundX = Math.max(felt.left, Math.min(felt.right, aimX + (aimX - cueX)));
      canvas.drawLine(cueX, felt.bottom - 14f, aimX, felt.top + 12f, rayPaint);
      canvas.drawLine(aimX, felt.top + 12f, reboundX, felt.bottom - 14f, rayPaint);
      canvas.drawCircle(cueX, felt.bottom - 14f, 9f, Color.WHITE == 0 ? dotPaint : rayPaint);
    }
  }
}
