/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.ToolboxConstants;

/**
 * Pure-Java billiard geometry helper implementing Corner-5 (0–80), Plus-2, Mirror bank/kick math,
 * and cut-angle / tangent-line guides.
 */
public final class GeometryCalculatorService {

  private static final double MIN_VALUE = 0.0;
  private static final double PLUS_TWO_OFFSET = 2.0;
  private static final double RIGHT_ANGLE = 90.0;
  private static final double NATURAL_ROLL_ANGLE = 30.0;
  private static final double PERCENT_SCALE = 100.0;

  private GeometryCalculatorService() {}

  /** Corner-5 (0–80) aiming computation result. */
  public record CornerFiveResult(
      double cueBallDiamond, double targetTrackDiamond, double railAimDiamond) {}

  /** Cut-angle computation result with tangent stun and natural roll deflection estimates. */
  public record CutAngleResult(
      double cutAngleDegrees,
      double hitFractionPercent,
      double stunTangentAngleDegrees,
      double naturalRollSeparationDegrees) {}

  /**
   * Computes Corner-5 rail aim diamond using the {@code 0–80} system ({@code RailAim = Cue - Track}
   * clamped cleanly to {@code [0, 80]}).
   *
   * @param cueBallDiamond cue-ball rail number ({@code 0..80})
   * @param targetTrackDiamond target arrival track number ({@code 0..80})
   * @return calculated Corner-5 result
   */
  public static CornerFiveResult calculateCornerFive(
      double cueBallDiamond, double targetTrackDiamond) {
    double cue = clamp(cueBallDiamond, MIN_VALUE, ToolboxConstants.CORNER_FIVE_MAX);
    double track = clamp(targetTrackDiamond, MIN_VALUE, ToolboxConstants.CORNER_FIVE_MAX);
    double aim = Math.max(MIN_VALUE, cue - track);
    return new CornerFiveResult(cue, track, aim);
  }

  /**
   * Computes Plus-2 bank/kick rail aim point from object-ball diamond distance and desired pocket
   * offset.
   *
   * @param cueDiamond cue-ball diamond coordinate ({@code 0..8})
   * @param targetCushionDiamond object/target cushion coordinate ({@code 0..8})
   * @return recommended first-rail aim diamond ({@code 0..8})
   */
  public static double calculatePlusTwoRailAim(double cueDiamond, double targetCushionDiamond) {
    double cue = clamp(cueDiamond, MIN_VALUE, ToolboxConstants.FULL_DIAMOND_SPAN);
    double target = clamp(targetCushionDiamond, MIN_VALUE, ToolboxConstants.FULL_DIAMOND_SPAN);
    return clamp(
        (cue + target) / 2.0 + (PLUS_TWO_OFFSET / 2.0), 0.0, ToolboxConstants.FULL_DIAMOND_SPAN);
  }

  /**
   * Computes standard Mirror / Double-the-Distance bank/kick rail aim diamond.
   *
   * @param cueToRailDiamonds perpendicular distance from cue ball to rail ({@code >= 0})
   * @param objectToRailDiamonds perpendicular distance from object ball to rail ({@code >= 0})
   * @param spanDiamonds diamond span separating the two balls along the rail
   * @return distance from cue ball line along the cushion to the aim point
   */
  public static double calculateMirrorAimOffset(
      double cueToRailDiamonds, double objectToRailDiamonds, double spanDiamonds) {
    if (!Double.isFinite(cueToRailDiamonds)
        || !Double.isFinite(objectToRailDiamonds)
        || !Double.isFinite(spanDiamonds)) {
      return 0.0;
    }
    double cueDist = Math.max(0.0, cueToRailDiamonds);
    double objDist = Math.max(0.0, objectToRailDiamonds);
    double span = Math.max(0.0, spanDiamonds);
    double denom = cueDist + objDist;
    if (denom <= 0.0) {
      return 0.0;
    }
    return span * (cueDist / denom);
  }

  /**
   * Computes ghost-ball hit fraction and cue-ball separation guidance for a cut angle.
   *
   * @param cutAngleDegrees cut angle in degrees ({@code 0..90})
   * @return computed cut-angle guidance
   */
  public static CutAngleResult calculateCutAngleGuide(double cutAngleDegrees) {
    double angle = clamp(cutAngleDegrees, MIN_VALUE, RIGHT_ANGLE);
    double hitFraction = (1.0 - Math.sin(Math.toRadians(angle))) * PERCENT_SCALE;
    double naturalSeparation = angle < NATURAL_ROLL_ANGLE ? angle : NATURAL_ROLL_ANGLE;
    return new CutAngleResult(angle, hitFraction, RIGHT_ANGLE, naturalSeparation);
  }

  private static double clamp(double value, double min, double max) {
    if (Double.isNaN(value) || value < min) {
      return min;
    }
    return Math.min(value, max);
  }
}
