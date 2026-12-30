/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.core.model.BallStatus;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;

/** Renders color-coded billiard balls (1-9) with visual status badges for 9-Ball racks. */
public final class BilliardBallDrawable extends Drawable {

  private static final float RADIUS_FACTOR = 0.43f;
  private static final float DIMMED_ALPHA = 0.35f;
  private static final int FULL_ALPHA = 255;
  private static final float BAND_WIDTH_RATIO = 0.92f;
  private static final float BAND_HEIGHT_RATIO = 0.42f;
  private static final float BAND_CORNER_RATIO = 0.35f;
  private static final float CENTER_CIRCLE_RATIO = 0.45f;
  private static final float TEXT_SIZE_RATIO = 0.62f;
  private static final float PLAYER_TEXT_SIZE_RATIO = 0.50f;
  private static final float RING_STROKE_RATIO = 0.16f;
  private static final float HALF = 0.5f;
  private static final float DEAD_LINE_RATIO = 0.65f;
  private static final String P1_RING_HEX = "#22C55E";
  private static final String P1_TEXT_HEX = "#15803D";
  private static final String P2_RING_HEX = "#3B82F6";
  private static final String P2_TEXT_HEX = "#1D4ED8";
  private static final int BALL_THREE = 3;
  private static final int BALL_FOUR = 4;
  private static final int BALL_FIVE = 5;
  private static final int BALL_SIX = 6;
  private static final int BALL_SEVEN = 7;
  private static final int BALL_EIGHT = 8;

  private final int number;
  private final BallStatus status;
  private final int ballColor;
  private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF boundsF = new RectF();
  private final RectF bandF = new RectF();

  public BilliardBallDrawable(Context context, int number, BallStatus status) {
    this.number = number;
    this.status = status;
    this.ballColor = resolveBallColor(context, number);
    strokePaint.setStyle(Paint.Style.STROKE);
    textPaint.setTextAlign(Paint.Align.CENTER);
    textPaint.setFakeBoldText(true);
  }

  @Override
  public void draw(Canvas canvas) {
    boundsF.set(getBounds());
    float cx = boundsF.centerX();
    float cy = boundsF.centerY();
    float radius = Math.min(boundsF.width(), boundsF.height()) * RADIUS_FACTOR;
    boolean pocketedByPlayer = status == BallStatus.PLAYER_ONE || status == BallStatus.PLAYER_TWO;
    int bodyAlpha =
        Math.round(FULL_ALPHA * (status == BallStatus.UNPOCKETED ? 1.0f : DIMMED_ALPHA));

    drawBallBody(canvas, cx, cy, radius, bodyAlpha);
    setFill(Color.WHITE, pocketedByPlayer ? FULL_ALPHA : bodyAlpha);
    canvas.drawCircle(cx, cy, radius * CENTER_CIRCLE_RATIO, fillPaint);
    drawCenterLabel(canvas, cx, cy, radius, bodyAlpha);
    drawStatusRing(canvas, cx, cy, radius);
  }

  private void drawCenterLabel(Canvas canvas, float cx, float cy, float radius, int bodyAlpha) {
    String label = String.valueOf(number);
    int textColor = Color.parseColor("#111827");
    int textAlpha = bodyAlpha;
    float ratio = TEXT_SIZE_RATIO;
    if (status == BallStatus.PLAYER_ONE) {
      label = "P1";
      textColor = Color.parseColor(P1_TEXT_HEX);
      textAlpha = FULL_ALPHA;
      ratio = PLAYER_TEXT_SIZE_RATIO;
    } else if (status == BallStatus.PLAYER_TWO) {
      label = "P2";
      textColor = Color.parseColor(P2_TEXT_HEX);
      textAlpha = FULL_ALPHA;
      ratio = PLAYER_TEXT_SIZE_RATIO;
    }
    textPaint.setColor(textColor);
    textPaint.setAlpha(textAlpha);
    textPaint.setTextSize(radius * ratio);
    Paint.FontMetrics fm = textPaint.getFontMetrics();
    float baseline = cy - (fm.ascent + fm.descent) * HALF;
    canvas.drawText(label, cx, baseline, textPaint);
  }

  private void setFill(int color, int alpha) {
    fillPaint.setColor(color);
    fillPaint.setAlpha(alpha);
  }

  private void drawBallBody(Canvas canvas, float cx, float cy, float radius, int alpha) {
    if (number == ToolboxConstants.NINE_BALL_NUMBER) {
      setFill(Color.WHITE, alpha);
      canvas.drawCircle(cx, cy, radius, fillPaint);
      setFill(ballColor, alpha);
      bandF.set(
          cx - radius * BAND_WIDTH_RATIO,
          cy - radius * BAND_HEIGHT_RATIO,
          cx + radius * BAND_WIDTH_RATIO,
          cy + radius * BAND_HEIGHT_RATIO);
      canvas.drawRoundRect(
          bandF, radius * BAND_CORNER_RATIO, radius * BAND_CORNER_RATIO, fillPaint);
    } else {
      setFill(ballColor, alpha);
      canvas.drawCircle(cx, cy, radius, fillPaint);
    }
  }

  private void drawStatusRing(Canvas canvas, float cx, float cy, float radius) {
    strokePaint.setStrokeWidth(radius * RING_STROKE_RATIO);
    if (status == BallStatus.PLAYER_ONE) {
      strokePaint.setColor(Color.parseColor(P1_RING_HEX));
      canvas.drawCircle(cx, cy, radius + strokePaint.getStrokeWidth() * HALF, strokePaint);
    } else if (status == BallStatus.PLAYER_TWO) {
      strokePaint.setColor(Color.parseColor(P2_RING_HEX));
      canvas.drawCircle(cx, cy, radius + strokePaint.getStrokeWidth() * HALF, strokePaint);
    } else if (status == BallStatus.DEAD) {
      strokePaint.setColor(Color.parseColor("#EF4444"));
      float offset = radius * DEAD_LINE_RATIO;
      canvas.drawLine(cx - offset, cy - offset, cx + offset, cy + offset, strokePaint);
    } else {
      strokePaint.setStrokeWidth(2f);
      strokePaint.setColor(Color.parseColor("#94A3B8"));
      canvas.drawCircle(cx, cy, radius, strokePaint);
    }
  }

  private static int resolveBallColor(Context ctx, int number) {
    int resId =
        switch (number) {
          case 1 -> R.color.ball_1;
          case 2 -> R.color.ball_2;
          case BALL_THREE -> R.color.ball_3;
          case BALL_FOUR -> R.color.ball_4;
          case BALL_FIVE -> R.color.ball_5;
          case BALL_SIX -> R.color.ball_6;
          case BALL_SEVEN -> R.color.ball_7;
          case BALL_EIGHT -> R.color.ball_8;
          default -> R.color.ball_9;
        };
    return ContextCompat.getColor(ctx, resId);
  }

  @Override
  public void setAlpha(int alpha) {}

  @Override
  public void setColorFilter(ColorFilter colorFilter) {}

  @Override
  @SuppressWarnings("deprecation")
  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }
}
