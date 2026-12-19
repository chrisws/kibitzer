/*
 * This file is part of kibitzer
 *
 * Copyright (C) 2026 Chris Warren-Smith. All rights reserved.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.kibitzer.game.tilt
import kotlin.math.abs
/**
 * Turns raw accelerometer readings into a screen-space [TiltVector].
 *
 * Readings are made relative to a captured [Neutral] baseline so the player can
 * hold the phone at any comfortable angle, then scaled so a [FULL_SCALE] radian
 * tilt saturates the axis, clamped to -1..1, and passed through a dead zone so a
 * level-held phone leaves the ball still.
 *
 * Sign convention, derived from the documented Android baseline of
 * (0, 0, 9.81) when the phone lies flat:
 * - tipping the right edge down makes `rawX` fall, and the ball must roll right,
 *   so the X axis is negated;
 * - tipping the top edge down makes `rawY` fall, and the ball must roll toward
 *   the top edge (screen up), so the Y axis keeps its sign.
 *
 * Pure data with no Android dependencies so the mapping can be unit tested.
 */
object TiltInput {
  /** Tilt in radians that saturates an axis. */
  const val FULL_SCALE = 0.55
  /** Smallest normalised deflection that moves the ball. */
  const val DEAD_ZONE = 0.06
  /** The phone angle captured as "level" for the current game. */
  data class Neutral(val x: Float, val y: Float)
  /**
   * The Android baseline for a phone lying flat on a table, which reads
   * (0, 0, 9.81): both in-plane axes are zero and gravity sits on Z.
   *
   * Only a fallback. A player's grip is almost never flat, so the screen
   * calibrates from the first real sensor reading instead of this constant.
   */
  val FLAT = Neutral(0f, 0f)
  /**
   * Pick the baseline for one frame: an explicitly captured [neutral] wins,
   * otherwise the first real sensor [reading] is adopted. Null means no sensor
   * data has arrived yet, so the caller should skip the frame.
   */
  fun resolve(neutral: Neutral?, reading: Neutral?): Neutral? = neutral ?: reading
  /** Map one raw reading against the baseline. */
  fun map(
    rawX: Float,
    rawY: Float,
    neutral: Neutral,
  ): TiltVector {
    val x = scale(-(rawX - neutral.x))
    val y = scale(rawY - neutral.y)
    return TiltVector(deadZone(x), deadZone(y))
  }
  private fun scale(delta: Float): Double =
    (delta.toDouble() / FULL_SCALE).coerceIn(-1.0, 1.0)
  private fun deadZone(value: Double): Double =
    if (abs(value) < DEAD_ZONE) 0.0 else value
}