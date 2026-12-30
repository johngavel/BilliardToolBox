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
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import com.gavel.billiardtoolbox.R;
import java.util.function.BiConsumer;

/** Interactive table-diamond and cut-angle visualizers for the Geometry &amp; Aim Lab. */
final class GeometryDiagramViews {

  private GeometryDiagramViews() {}

  private static float dp(Context context, float value) {
    DisplayMetrics metrics = context.getResources().getDisplayMetrics();
    return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, metrics);
  }

  private static float sp(Context context, float value) {
    DisplayMetrics metrics = context.getResources().getDisplayMetrics();
    return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, metrics);
  }

  /** Interactive Canvas plotting cue-to-rail trajectories across 0..8 diamonds with tap picking. */
  static final class DiamondRailGuideView extends View {

    private static final float MARGIN_DP = 6f;
    private static final float CORNER_RADIUS_DP = 6f;
    private static final float RAIL_STROKE_DP = 1.5f;
    private static final float RAY_STROKE_DP = 1.5f;
    private static final float DOT_OFFSET_DP = 4f;
    private static final float DOT_RADIUS_DP = 1.5f;
    private static final float CUE_OFFSET_DP = 7f;
    private static final float AIM_OFFSET_DP = 7f;
    private static final float CUE_RADIUS_DP = 3f;
    private static final float MAX_DIAMONDS = 8f;
    private static final double MAX_DIAMONDS_D = 8.0;
    private static final double TENTH_SCALE = 10.0;
    private static final float HALF = 0.5f;
    private static final float LABEL_TEXT_SP = 10f;
    private static final float TOP_LABEL_OFFSET_DP = 14f;
    private static final float BOT_LABEL_OFFSET_DP = 6f;
    private static final float MARKER_LABEL_OFFSET_DP = 14f;

    private final Paint feltPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint railPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF felt = new RectF();
    private final float marginPx;
    private final float cornerRadiusPx;
    private final float dotOffsetPx;
    private final float dotRadiusPx;
    private final float cueOffsetPx;
    private final float aimOffsetPx;
    private final float cueRadiusPx;
    private final float topLabelOffsetPx;
    private final float botLabelOffsetPx;
    private final float markerLabelOffsetPx;
    private double cueDia = 5.0;
    private double aimDia = 3.0;
    private BiConsumer<Boolean, Double> tapListener;

    DiamondRailGuideView(Context context) {
      super(context);
      this.marginPx = dp(context, MARGIN_DP);
      this.cornerRadiusPx = dp(context, CORNER_RADIUS_DP);
      this.dotOffsetPx = dp(context, DOT_OFFSET_DP);
      this.dotRadiusPx = dp(context, DOT_RADIUS_DP);
      this.cueOffsetPx = dp(context, CUE_OFFSET_DP);
      this.aimOffsetPx = dp(context, AIM_OFFSET_DP);
      this.cueRadiusPx = dp(context, CUE_RADIUS_DP);
      this.topLabelOffsetPx = dp(context, TOP_LABEL_OFFSET_DP);
      this.botLabelOffsetPx = dp(context, BOT_LABEL_OFFSET_DP);
      this.markerLabelOffsetPx = dp(context, MARKER_LABEL_OFFSET_DP);
      feltPaint.setColor(UiSupport.color(context, R.color.accent_dark));
      railPaint.setColor(UiSupport.color(context, R.color.card_border));
      railPaint.setStyle(Paint.Style.STROKE);
      railPaint.setStrokeWidth(dp(context, RAIL_STROKE_DP));
      rayPaint.setColor(Color.WHITE);
      rayPaint.setStrokeWidth(dp(context, RAY_STROKE_DP));
      dotPaint.setColor(UiSupport.color(context, R.color.ball_1));
      labelPaint.setColor(Color.WHITE);
      labelPaint.setTextAlign(Paint.Align.CENTER);
      labelPaint.setTextSize(sp(context, LABEL_TEXT_SP));
      labelPaint.setFakeBoldText(true);
      setContentDescription(
          "Interactive diamond rail banking diagram; tap top rail for aim or bottom rail for cue");
    }

    void setTapListener(BiConsumer<Boolean, Double> listener) {
      this.tapListener = listener;
    }

    void setCoordinates(double cueDia, double aimDia) {
      this.cueDia = Math.max(0.0, Math.min(MAX_DIAMONDS_D, cueDia));
      this.aimDia = Math.max(0.0, Math.min(MAX_DIAMONDS_D, aimDia));
      invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
      int action = event.getAction();
      if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
        handleTap(event.getX(), event.getY());
        if (action == MotionEvent.ACTION_DOWN) {
          performClick();
        }
        return true;
      }
      return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
      return super.performClick();
    }

    private void handleTap(float x, float y) {
      float width = Math.max(1f, getWidth() - (2f * marginPx));
      double ratio = Math.max(0.0, Math.min(1.0, (x - marginPx) / width));
      double snapped = Math.round(ratio * MAX_DIAMONDS_D * TENTH_SCALE) / TENTH_SCALE;
      boolean bottomRail = y >= getHeight() * HALF;
      if (bottomRail) {
        cueDia = snapped;
      } else {
        aimDia = snapped;
      }
      invalidate();
      if (tapListener != null) {
        tapListener.accept(bottomRail, snapped);
      }
    }

    @Override
    protected void onDraw(Canvas canvas) {
      super.onDraw(canvas);
      float w = getWidth();
      float h = getHeight();
      felt.set(marginPx, marginPx, w - marginPx, h - marginPx);
      canvas.drawRoundRect(felt, cornerRadiusPx, cornerRadiusPx, feltPaint);
      canvas.drawRoundRect(felt, cornerRadiusPx, cornerRadiusPx, railPaint);

      int maxIdx = (int) MAX_DIAMONDS;
      for (int i = 0; i <= maxIdx; i++) {
        float x = felt.left + (felt.width() * i / MAX_DIAMONDS);
        canvas.drawCircle(x, felt.top + dotOffsetPx, dotRadiusPx, dotPaint);
        canvas.drawCircle(x, felt.bottom - dotOffsetPx, dotRadiusPx, dotPaint);
        if (i > 0 && i < maxIdx) {
          canvas.drawText(String.valueOf(i), x, felt.top + topLabelOffsetPx, labelPaint);
          canvas.drawText(String.valueOf(i), x, felt.bottom - botLabelOffsetPx, labelPaint);
        }
      }

      float cueX = felt.left + (felt.width() * (float) (cueDia / MAX_DIAMONDS_D));
      float aimX = felt.left + (felt.width() * (float) (aimDia / MAX_DIAMONDS_D));
      float reboundX = Math.max(felt.left, Math.min(felt.right, aimX + (aimX - cueX)));
      canvas.drawLine(cueX, felt.bottom - cueOffsetPx, aimX, felt.top + aimOffsetPx, rayPaint);
      canvas.drawLine(aimX, felt.top + aimOffsetPx, reboundX, felt.bottom - cueOffsetPx, rayPaint);
      canvas.drawCircle(cueX, felt.bottom - cueOffsetPx, cueRadiusPx, rayPaint);
      canvas.drawText("Aim", aimX, felt.top + aimOffsetPx + markerLabelOffsetPx, labelPaint);
      canvas.drawText("Cue", cueX, felt.bottom - cueOffsetPx - markerLabelOffsetPx, labelPaint);
    }
  }

  /** Visual Canvas showing Object Ball, Ghost Ball, incoming cue path, 90° stun, and 30° roll. */
  static final class CutAngleGuideView extends View {

    private static final float MARGIN_DP = 4f;
    private static final float CORNER_RADIUS_DP = 5f;
    private static final float BALL_RADIUS_RATIO = 0.13f;
    private static final float OB_X_RATIO = 0.62f;
    private static final float OB_Y_RATIO = 0.56f;
    private static final float LINE_STROKE_DP = 1.5f;
    private static final float CUE_RAY_LEN_MULT = 3.0f;
    private static final float TANGENT_LEN_MULT = 2.6f;
    private static final float RIGHT_ANGLE_DEG = 90f;
    private static final float NATURAL_ROLL_MAX_DEG = 30f;
    private static final double DEFAULT_CUT = 30.0;
    private static final double MAX_CUT = 90.0;
    private static final int GHOST_ALPHA = 170;
    private static final float POCKET_LEN_MULT = 2.4f;

    private final Paint feltPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint obPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ghostPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cueLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tangentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rollPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF felt = new RectF();
    private final float marginPx;
    private final float cornerRadiusPx;
    private double cutDegrees = DEFAULT_CUT;

    CutAngleGuideView(Context context) {
      super(context);
      this.marginPx = dp(context, MARGIN_DP);
      this.cornerRadiusPx = dp(context, CORNER_RADIUS_DP);
      float lineStrokePx = dp(context, LINE_STROKE_DP);
      feltPaint.setColor(UiSupport.color(context, R.color.accent_dark));
      obPaint.setColor(UiSupport.color(context, R.color.ball_1));
      ghostPaint.setColor(Color.WHITE);
      ghostPaint.setAlpha(GHOST_ALPHA);
      ghostPaint.setStyle(Paint.Style.STROKE);
      ghostPaint.setStrokeWidth(lineStrokePx);
      cueLinePaint.setColor(Color.WHITE);
      cueLinePaint.setStrokeWidth(lineStrokePx);
      tangentPaint.setColor(UiSupport.color(context, R.color.ball_1));
      tangentPaint.setStrokeWidth(lineStrokePx);
      rollPaint.setColor(UiSupport.color(context, R.color.ball_6));
      rollPaint.setStrokeWidth(lineStrokePx);
      setContentDescription("Cut-angle diagram showing object ball, ghost ball, stun, and roll");
    }

    void setCutDegrees(double cutDegrees) {
      this.cutDegrees = Math.max(0.0, Math.min(MAX_CUT, cutDegrees));
      invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
      super.onDraw(canvas);
      float w = getWidth();
      float h = getHeight();
      felt.set(marginPx, marginPx, w - marginPx, h - marginPx);
      canvas.drawRoundRect(felt, cornerRadiusPx, cornerRadiusPx, feltPaint);

      float r = Math.min(felt.width(), felt.height()) * BALL_RADIUS_RATIO;
      float obX = felt.left + felt.width() * OB_X_RATIO;
      float obY = felt.top + felt.height() * OB_Y_RATIO;
      float ghostX = obX - (2f * r);
      float ghostY = obY;

      canvas.drawLine(obX, obY, Math.min(felt.right - r, obX + r * POCKET_LEN_MULT), obY, obPaint);

      double rad = Math.toRadians(cutDegrees);
      float incomingDx = (float) Math.cos(rad);
      float incomingDy = (float) Math.sin(rad);
      float cueStartX = ghostX - (incomingDx * r * CUE_RAY_LEN_MULT);
      float cueStartY = ghostY + (incomingDy * r * CUE_RAY_LEN_MULT);
      canvas.drawLine(cueStartX, cueStartY, ghostX, ghostY, cueLinePaint);

      double stunRad = Math.toRadians(RIGHT_ANGLE_DEG);
      float stunEndX = ghostX + (float) Math.cos(stunRad) * r * TANGENT_LEN_MULT;
      float stunEndY = ghostY - (float) Math.sin(stunRad) * r * TANGENT_LEN_MULT;
      canvas.drawLine(ghostX, ghostY, stunEndX, stunEndY, tangentPaint);

      double rollSep = Math.min(cutDegrees, NATURAL_ROLL_MAX_DEG);
      double rollRad = Math.toRadians(Math.min(RIGHT_ANGLE_DEG, cutDegrees + rollSep));
      float rollEndX = ghostX + (float) Math.cos(rollRad) * r * TANGENT_LEN_MULT;
      float rollEndY = ghostY - (float) Math.sin(rollRad) * r * TANGENT_LEN_MULT;
      canvas.drawLine(ghostX, ghostY, rollEndX, rollEndY, rollPaint);

      canvas.drawCircle(obX, obY, r, obPaint);
      canvas.drawCircle(ghostX, ghostY, r, ghostPaint);
    }
  }
}
