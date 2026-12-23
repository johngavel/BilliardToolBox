/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import com.gavel.billiardtoolbox.core.service.GeometryCalculatorService;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Locale;

/** Interactive Geometry, Diamond Bank/Kick, Mirror, and Cut-Angle Lab dialog. */
public final class GeometryLabDialog {

  private static final int DIAGRAM_HEIGHT_DP = 124;
  private static final int CORNER5_MAX = 80;
  private static final int CORNER5_DEFAULT_CUE = 50;
  private static final int CORNER5_DEFAULT_TRACK = 20;
  private static final int PLUS2_SLIDER_MAX = 80;
  private static final int PLUS2_DEFAULT_CUE = 40;
  private static final int PLUS2_DEFAULT_TARGET = 20;
  private static final double TENTH_DIVISOR = 10.0;
  private static final double DEFAULT_CUE_C5 = 50.0;
  private static final double DEFAULT_TRACK_C5 = 20.0;
  private static final double DEFAULT_PLUS2_CUE = 4.0;
  private static final double DEFAULT_PLUS2_TGT = 2.0;
  private static final double DEFAULT_MIRROR_SPAN = 4.0;
  private static final int CUT_MAX_DEG = 90;
  private static final int CUT_DEFAULT_DEG = 30;
  private static final double CUT_DEFAULT_D = 30.0;
  private static final int IDX_OBJ_RAIL = 3;
  private static final int IDX_ALONG_SPAN = 4;

  private GeometryLabDialog() {}

  public static void show(Context context) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout root = UiSupport.makeColumn(context);
    int pad = UiSupport.dp(context, UiSupport.PAD_CARD);
    root.setPadding(pad, UiSupport.dp(context, UiSupport.GAP_MD), pad, 0);
    scroll.addView(root);

    GeometryDiagramViews.DiamondRailGuideView diagram =
        new GeometryDiagramViews.DiamondRailGuideView(context);
    diagram.setLayoutParams(
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, UiSupport.dp(context, DIAGRAM_HEIGHT_DP)));
    root.addView(
        UiSupport.makeMutedText(
            context, "Tap bottom rail for Cue diamond or top rail for Aim/Track diamond:"));
    root.addView(diagram);
    root.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));

    CornerFiveControls c5 = addCornerFiveCard(context, root, diagram);
    addPlusTwoAndMirrorCard(context, root, diagram);
    addCutAngleCard(context, root);

    diagram.setTapListener(
        (bottomRail, dia) -> {
          int scaled = (int) Math.round(dia * TENTH_DIVISOR);
          if (bottomRail) {
            c5.cueSlider().setProgress(scaled);
          } else {
            int track = Math.max(0, c5.cueSlider().getProgress() - scaled);
            c5.trackSlider().setProgress(Math.min(CORNER5_MAX, track));
          }
        });

    new MaterialAlertDialogBuilder(context)
        .setTitle("Geometry, Bank & Cut-Angle Lab")
        .setView(scroll)
        .setPositiveButton("Close", null)
        .show();
  }

  private record CornerFiveControls(SeekBar cueSlider, SeekBar trackSlider) {}

  private static CornerFiveControls addCornerFiveCard(
      Context context, LinearLayout root, GeometryDiagramViews.DiamondRailGuideView diagram) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(UiSupport.makeSectionTitle(context, "Corner-5 (0-80) Diamond System"));
    EditText cueInput = UiSupport.makeDecimalInput(context, "Cue Number (0-80)", "50");
    EditText trackInput = UiSupport.makeDecimalInput(context, "Arrival Track (0-80)", "20");
    SeekBar cueSeek = makeSeekBar(context, CORNER5_MAX, CORNER5_DEFAULT_CUE);
    SeekBar trackSeek = makeSeekBar(context, CORNER5_MAX, CORNER5_DEFAULT_TRACK);
    TextView result =
        UiSupport.makeBodyText(context, "Cue 50.0 - Track 20.0 = First Rail Aim 30.0");

    Runnable recompute =
        () -> {
          GeometryCalculatorService.CornerFiveResult res =
              GeometryCalculatorService.calculateCornerFive(
                  parseDouble(cueInput.getText().toString(), DEFAULT_CUE_C5),
                  parseDouble(trackInput.getText().toString(), DEFAULT_TRACK_C5));
          result.setText(
              String.format(
                  Locale.US,
                  "Cue %.1f - Track %.1f = First Rail Aim %.1f",
                  res.cueBallDiamond(),
                  res.targetTrackDiamond(),
                  res.railAimDiamond()));
          diagram.setCoordinates(
              res.cueBallDiamond() / TENTH_DIVISOR, res.railAimDiamond() / TENTH_DIVISOR);
        };
    bindIntSlider(cueSeek, cueInput, recompute);
    bindIntSlider(trackSeek, trackInput, recompute);

    UiSupport.addLabeledField(card, context, "Cue Number (0-80)", cueInput);
    card.addView(cueSeek);
    UiSupport.addLabeledField(card, context, "Arrival Track (0-80)", trackInput);
    card.addView(trackSeek);
    card.addView(result);
    card.addView(
        UiSupport.makePrimaryButton(context, "Compute Corner-5 Aim", v -> recompute.run()));
    root.addView(card);
    return new CornerFiveControls(cueSeek, trackSeek);
  }

  private static void addPlusTwoAndMirrorCard(
      Context context, LinearLayout root, GeometryDiagramViews.DiamondRailGuideView diagram) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(UiSupport.makeSectionTitle(context, "Plus-2 & Mirror Bank/Kick (0-8 Diamonds)"));
    EditText cueDia = UiSupport.makeDecimalInput(context, "Cue Diamond (0-8)", "4.0");
    EditText tgtDia = UiSupport.makeDecimalInput(context, "Target Diamond (0-8)", "2.0");
    SeekBar cueSeek = makeSeekBar(context, PLUS2_SLIDER_MAX, PLUS2_DEFAULT_CUE);
    SeekBar tgtSeek = makeSeekBar(context, PLUS2_SLIDER_MAX, PLUS2_DEFAULT_TARGET);
    EditText cueRailDist = UiSupport.makeDecimalInput(context, "Cue-to-Rail Distance", "2.0");
    EditText objRailDist = UiSupport.makeDecimalInput(context, "Object-to-Rail Distance", "2.0");
    EditText alongSpan = UiSupport.makeDecimalInput(context, "Along-Rail Span (Diamonds)", "4.0");
    TextView out =
        UiSupport.makeBodyText(context, "Plus-2 Rail Aim: 4.00  |  Mirror Offset: 2.00 diamonds");

    EditText[] inputs = {cueDia, tgtDia, cueRailDist, objRailDist, alongSpan};
    Runnable recompute = () -> updateBankOutputs(inputs, out, diagram);
    bindTenthSlider(cueSeek, cueDia, recompute);
    bindTenthSlider(tgtSeek, tgtDia, recompute);

    UiSupport.addLabeledField(card, context, "Plus-2 Cue Diamond (0-8)", cueDia);
    card.addView(cueSeek);
    UiSupport.addLabeledField(card, context, "Plus-2 Target Diamond (0-8)", tgtDia);
    card.addView(tgtSeek);
    UiSupport.addLabeledField(card, context, "Mirror Cue-to-Rail Distance", cueRailDist);
    UiSupport.addLabeledField(card, context, "Mirror Object-to-Rail Distance", objRailDist);
    UiSupport.addLabeledField(card, context, "Mirror Along-Rail Span (Diamonds)", alongSpan);
    card.addView(out);
    card.addView(
        UiSupport.makeSecondaryButton(context, "Compute Bank / Kick", v -> recompute.run()));
    root.addView(card);
  }

  private static void updateBankOutputs(
      EditText[] in, TextView out, GeometryDiagramViews.DiamondRailGuideView diagram) {
    double c = parseDouble(in[0].getText().toString(), DEFAULT_PLUS2_CUE);
    double t = parseDouble(in[1].getText().toString(), DEFAULT_PLUS2_TGT);
    double plus2 = GeometryCalculatorService.calculatePlusTwoRailAim(c, t);
    double mirror =
        GeometryCalculatorService.calculateMirrorAimOffset(
            parseDouble(in[2].getText().toString(), DEFAULT_PLUS2_TGT),
            parseDouble(in[IDX_OBJ_RAIL].getText().toString(), DEFAULT_PLUS2_TGT),
            parseDouble(in[IDX_ALONG_SPAN].getText().toString(), DEFAULT_MIRROR_SPAN));
    out.setText(
        String.format(
            Locale.US, "Plus-2 Rail Aim: %.2f  |  Mirror Offset: %.2f diamonds", plus2, mirror));
    diagram.setCoordinates(c, plus2);
  }

  private static void addCutAngleCard(Context context, LinearLayout root) {
    LinearLayout card = UiSupport.makeCard(context);
    card.addView(UiSupport.makeSectionTitle(context, "Cut Angle, Ghost-Ball & Tangent Guide"));
    GeometryDiagramViews.CutAngleGuideView cutDiagram =
        new GeometryDiagramViews.CutAngleGuideView(context);
    cutDiagram.setLayoutParams(
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, UiSupport.dp(context, DIAGRAM_HEIGHT_DP)));
    card.addView(cutDiagram);
    card.addView(
        UiSupport.makeMutedText(
            context,
            "White = Incoming & Ghost Ball | Amber = 90° Stun | Green = 30° Natural Roll"));

    EditText cutDeg = UiSupport.makeDecimalInput(context, "Cut Angle (0-90 deg)", "30");
    SeekBar cutSeek = makeSeekBar(context, CUT_MAX_DEG, CUT_DEFAULT_DEG);
    TextView cutOut =
        UiSupport.makeBodyText(
            context, "Cut 30.0 deg -> Hit Fraction 50.0% | Stun 90 deg | Natural Roll ~30.0 deg");

    Runnable recompute =
        () -> {
          double deg = parseDouble(cutDeg.getText().toString(), CUT_DEFAULT_D);
          GeometryCalculatorService.CutAngleResult res =
              GeometryCalculatorService.calculateCutAngleGuide(deg);
          cutOut.setText(
              String.format(
                  Locale.US,
                  "Cut %.1f deg -> Hit Fraction %.1f%% | Stun %.0f deg | Natural Roll ~%.1f deg",
                  res.cutAngleDegrees(),
                  res.hitFractionPercent(),
                  res.stunTangentAngleDegrees(),
                  res.naturalRollSeparationDegrees()));
          cutDiagram.setCutDegrees(res.cutAngleDegrees());
        };
    bindIntSlider(cutSeek, cutDeg, recompute);

    UiSupport.addLabeledField(card, context, "Cut Angle (0-90 deg)", cutDeg);
    card.addView(cutSeek);
    card.addView(cutOut);
    card.addView(UiSupport.makeSecondaryButton(context, "Compute Cut Angle", v -> recompute.run()));
    root.addView(card);
  }

  private static SeekBar makeSeekBar(Context context, int max, int progress) {
    SeekBar bar = new SeekBar(context);
    bar.setMax(max);
    bar.setProgress(progress);
    return bar;
  }

  private static void bindIntSlider(SeekBar bar, EditText input, Runnable recompute) {
    bar.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          @Override
          public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            input.setText(String.valueOf(progress));
            recompute.run();
          }

          @Override
          public void onStartTrackingTouch(SeekBar seekBar) {}

          @Override
          public void onStopTrackingTouch(SeekBar seekBar) {}
        });
  }

  private static void bindTenthSlider(SeekBar bar, EditText input, Runnable recompute) {
    bar.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          @Override
          public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            input.setText(String.format(Locale.US, "%.1f", progress / TENTH_DIVISOR));
            recompute.run();
          }

          @Override
          public void onStartTrackingTouch(SeekBar seekBar) {}

          @Override
          public void onStopTrackingTouch(SeekBar seekBar) {}
        });
  }

  private static double parseDouble(String raw, double fallback) {
    try {
      return Double.parseDouble(raw.trim());
    } catch (Exception ex) {
      return fallback;
    }
  }
}
