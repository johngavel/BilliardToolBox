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
import android.view.MotionEvent;
import android.view.View;
import com.gavel.billiardtoolbox.R;
import java.util.function.BiConsumer;

/** Interactive table-diamond and cut-angle visualizers for the Geometry &amp; Aim Lab. */
final class GeometryDiagramViews {

  private GeometryDiagramViews() {}

  /** Interactive Canvas plotting cue-to-rail trajectories across 0..8 diamonds with tap picking. */
  static final class DiamondRailGuideView extends View {

    private static final float MARGIN = 16f;
    private static final float CORNER_RADIUS = 16f;
    private static final float RAIL_STROKE = 4f;
    private static final float RAY_STROKE = 4f;
    private static final float DOT_OFFSET = 10f;
    private static final float DOT_RADIUS = 4f;
    private static final float CUE_OFFSET = 20f;
    private static final float AIM_OFFSET = 20f;
    private static final float CUE_RADIUS = 8f;
    private static final float MAX_DIAMONDS = 8f;
    private static final double MAX_DIAMONDS_D = 8.0;
    private static final double TENTH_SCALE = 10.0;
    private static final float HALF = 0.5f;
    private static final float LABEL_TEXT_PX = 20f;
    private static final float TOP_LABEL_OFFSET = 26f;
    private static final float BOT_LABEL_OFFSET = 12f;
    private static final float MARKER_LABEL_OFFSET = 34f;

    private final Paint feltPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint railPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF felt = new RectF();
    private double cueDia = 5.0;
    private double aimDia = 3.0;
    private BiConsumer<Boolean, Double> tapListener;

    DiamondRailGuideView(Context context) {
      super(context);
      feltPaint.setColor(UiSupport.color(context, R.color.accent_dark));
      railPaint.setColor(UiSupport.color(context, R.color.card_border));
      railPaint.setStyle(Paint.Style.STROKE);
      railPaint.setStrokeWidth(RAIL_STROKE);
      rayPaint.setColor(Color.WHITE);
      rayPaint.setStrokeWidth(RAY_STROKE);
      dotPaint.setColor(UiSupport.color(context, R.color.ball_1));
      labelPaint.setColor(Color.WHITE);
      labelPaint.setTextAlign(Paint.Align.CENTER);
      labelPaint.setTextSize(LABEL_TEXT_PX);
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
      float width = Math.max(1f, getWidth() - (2f * MARGIN));
      double ratio = Math.max(0.0, Math.min(1.0, (x - MARGIN) / width));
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
      felt.set(MARGIN, MARGIN, w - MARGIN, h - MARGIN);
      canvas.drawRoundRect(felt, CORNER_RADIUS, CORNER_RADIUS, feltPaint);
      canvas.drawRoundRect(felt, CORNER_RADIUS, CORNER_RADIUS, railPaint);

      int maxIdx = (int) MAX_DIAMONDS;
      for (int i = 0; i <= maxIdx; i++) {
        float x = felt.left + (felt.width() * i / MAX_DIAMONDS);
        canvas.drawCircle(x, felt.top + DOT_OFFSET, DOT_RADIUS, dotPaint);
        canvas.drawCircle(x, felt.bottom - DOT_OFFSET, DOT_RADIUS, dotPaint);
        if (i > 0 && i < maxIdx) {
          canvas.drawText(String.valueOf(i), x, felt.top + TOP_LABEL_OFFSET, labelPaint);
          canvas.drawText(String.valueOf(i), x, felt.bottom - BOT_LABEL_OFFSET, labelPaint);
        }
      }

      float cueX = felt.left + (felt.width() * (float) (cueDia / MAX_DIAMONDS_D));
      float aimX = felt.left + (felt.width() * (float) (aimDia / MAX_DIAMONDS_D));
      float reboundX = Math.max(felt.left, Math.min(felt.right, aimX + (aimX - cueX)));
      canvas.drawLine(cueX, felt.bottom - CUE_OFFSET, aimX, felt.top + AIM_OFFSET, rayPaint);
      canvas.drawLine(aimX, felt.top + AIM_OFFSET, reboundX, felt.bottom - CUE_OFFSET, rayPaint);
      canvas.drawCircle(cueX, felt.bottom - CUE_OFFSET, CUE_RADIUS, rayPaint);
      canvas.drawText("Aim", aimX, felt.top + AIM_OFFSET + MARKER_LABEL_OFFSET, labelPaint);
      canvas.drawText("Cue", cueX, felt.bottom - CUE_OFFSET - MARKER_LABEL_OFFSET, labelPaint);
    }
  }

  /** Visual Canvas showing Object Ball, Ghost Ball, incoming cue path, 90° stun, and 30° roll. */
  static final class CutAngleGuideView extends View {

    private static final float MARGIN = 12f;
    private static final float CORNER_RADIUS = 14f;
    private static final float BALL_RADIUS_RATIO = 0.13f;
    private static final float OB_X_RATIO = 0.62f;
    private static final float OB_Y_RATIO = 0.56f;
    private static final float LINE_STROKE = 4f;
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
    private double cutDegrees = DEFAULT_CUT;

    CutAngleGuideView(Context context) {
      super(context);
      feltPaint.setColor(UiSupport.color(context, R.color.accent_dark));
      obPaint.setColor(UiSupport.color(context, R.color.ball_1));
      ghostPaint.setColor(Color.WHITE);
      ghostPaint.setAlpha(GHOST_ALPHA);
      ghostPaint.setStyle(Paint.Style.STROKE);
      ghostPaint.setStrokeWidth(LINE_STROKE);
      cueLinePaint.setColor(Color.WHITE);
      cueLinePaint.setStrokeWidth(LINE_STROKE);
      tangentPaint.setColor(UiSupport.color(context, R.color.ball_1));
      tangentPaint.setStrokeWidth(LINE_STROKE);
      rollPaint.setColor(UiSupport.color(context, R.color.ball_6));
      rollPaint.setStrokeWidth(LINE_STROKE);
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
      felt.set(MARGIN, MARGIN, w - MARGIN, h - MARGIN);
      canvas.drawRoundRect(felt, CORNER_RADIUS, CORNER_RADIUS, feltPaint);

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
