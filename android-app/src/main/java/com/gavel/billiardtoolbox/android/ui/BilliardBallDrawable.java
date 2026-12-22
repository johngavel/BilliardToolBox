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
    float radius = Math.min(boundsF.width(), boundsF.height()) * 0.43f;
    float alphaFactor = status == BallStatus.DEAD ? 0.35f : 1.0f;

    fillPaint.setAlpha((int) (255 * alphaFactor));
    if (number == ToolboxConstants.NINE_BALL_NUMBER) {
      fillPaint.setColor(Color.WHITE);
      canvas.drawCircle(cx, cy, radius, fillPaint);
      fillPaint.setColor(ballColor);
      bandF.set(cx - radius * 0.92f, cy - radius * 0.42f, cx + radius * 0.92f, cy + radius * 0.42f);
      canvas.drawRoundRect(bandF, radius * 0.35f, radius * 0.35f, fillPaint);
    } else {
      fillPaint.setColor(ballColor);
      canvas.drawCircle(cx, cy, radius, fillPaint);
    }

    fillPaint.setColor(Color.WHITE);
    canvas.drawCircle(cx, cy, radius * 0.45f, fillPaint);

    textPaint.setColor(Color.parseColor("#111827"));
    textPaint.setTextSize(radius * 0.62f);
    Paint.FontMetrics fm = textPaint.getFontMetrics();
    float baseline = cy - (fm.ascent + fm.descent) / 2f;
    canvas.drawText(String.valueOf(number), cx, baseline, textPaint);

    drawStatusRing(canvas, cx, cy, radius);
  }

  private void drawStatusRing(Canvas canvas, float cx, float cy, float radius) {
    strokePaint.setStrokeWidth(radius * 0.16f);
    if (status == BallStatus.PLAYER_ONE) {
      strokePaint.setColor(Color.parseColor("#22C55E"));
      canvas.drawCircle(cx, cy, radius + strokePaint.getStrokeWidth() * 0.5f, strokePaint);
    } else if (status == BallStatus.PLAYER_TWO) {
      strokePaint.setColor(Color.parseColor("#3B82F6"));
      canvas.drawCircle(cx, cy, radius + strokePaint.getStrokeWidth() * 0.5f, strokePaint);
    } else if (status == BallStatus.DEAD) {
      strokePaint.setColor(Color.parseColor("#EF4444"));
      canvas.drawLine(
          cx - radius * 0.65f,
          cy - radius * 0.65f,
          cx + radius * 0.65f,
          cy + radius * 0.65f,
          strokePaint);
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
          case 3 -> R.color.ball_3;
          case 4 -> R.color.ball_4;
          case 5 -> R.color.ball_5;
          case 6 -> R.color.ball_6;
          case 7 -> R.color.ball_7;
          case 8 -> R.color.ball_8;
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
