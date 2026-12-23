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
package com.kibitzer.game.lander

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

/**
 * Procedural lunar terrain.
 *
 * The surface is a deterministic function of world X, built from three layers:
 * rolling hills, impact craters with raised rims, and narrow troughs. Because
 * it is a pure function of X the same world is reproduced on every frame, and
 * the terrain can be sampled arbitrarily far left or right as the camera pans.
 */
class LanderTerrain(
  private val seed: Long = 0L,
) {
  /** Surface height in world units at [x]. Positive is up. */
  fun heightAt(x: Float): Float {
    return hills(x) + craters(x) + troughs(x)
  }

  /** Gentle rolling hills from summed sinusoids. */
  private fun hills(x: Float): Float {
    val phase = seed * 0.0001f
    return 4f * sin(x * 0.021f + phase) +
      2.5f * sin(x * 0.047f + 1.3f + phase) +
      1.2f * sin(x * 0.093f + 2.1f + phase)
  }

  /**
   * Impact craters: a parabolic bowl with a raised rim just outside it.
   * Craters are placed on a fixed spacing grid with hashed jitter so the
   * field is unbounded yet reproducible.
   */
  private fun craters(x: Float): Float {
    val first = floor((x - SCAN_RADIUS) / CRATER_SPACING).toInt()
    val last = floor((x + SCAN_RADIUS) / CRATER_SPACING).toInt()
    var height = 0f
    for (index in first..last) {
      val center = index * CRATER_SPACING + (hash(index, 1L) - 0.5f) * CRATER_SPACING * 0.5f
      val radius = 5f + hash(index, 2L) * 7f
      val depth = 2.5f + hash(index, 3L) * 3.5f
      val distance = abs(x - center)
      if (distance <= radius) {
        val t = distance / radius
        height -= depth * (1f - t * t)
      }
      val rimSigma = radius * 0.35f
      val rimOffset = distance - radius
      height += depth * 0.45f * exp(-(rimOffset * rimOffset) / (2f * rimSigma * rimSigma))
    }
    return height
  }

  /** Narrow, deep troughs modelled as Gaussian dips. */
  private fun troughs(x: Float): Float {
    val first = floor((x - SCAN_RADIUS) / TROUGH_SPACING).toInt()
    val last = floor((x + SCAN_RADIUS) / TROUGH_SPACING).toInt()
    var height = 0f
    for (index in first..last) {
      val center = index * TROUGH_SPACING + (hash(index, 11L) - 0.5f) * TROUGH_SPACING * 0.5f
      val width = 2.5f + hash(index, 12L) * 2f
      val depth = 2f + hash(index, 13L) * 2.5f
      val distance = x - center
      height -= depth * exp(-(distance * distance) / (2f * width * width))
    }
    return height
  }

  /** Deterministic 0..1 hash of an integer index and salt. */
  private fun hash(
    index: Int,
    salt: Long,
  ): Float {
    var n = index.toLong() * 374761393L + salt * 668265263L
    n = n xor (n ushr 16)
    n = n * 668265263L
    n = n xor (n ushr 13)
    n = n * 747796405L
    n = n xor (n ushr 16)
    val magnitude = n and 0x7FFF_FFFFL
    return magnitude.toFloat() / 0x7FFF_FFFFL.toFloat()
  }

  private companion object {
    const val CRATER_SPACING = 34f
    const val TROUGH_SPACING = 61f

    /** Widest feature influence, used to bound the scan window. */
    const val SCAN_RADIUS = 20f
  }
}