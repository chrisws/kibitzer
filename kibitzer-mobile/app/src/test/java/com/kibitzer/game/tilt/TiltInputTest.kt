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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
class TiltInputTest {
  private val flat = TiltInput.Neutral(0f, 0f)
  private fun map(rawX: Float, rawY: Float): TiltVector = TiltInput.map(rawX, rawY, flat)
  private fun full(): Float = TiltInput.FULL_SCALE.toFloat()
  @Test
  fun `a level phone produces no tilt`() {
    assertEquals(TiltVector.ZERO, map(0f, 0f))
  }
  @Test
  fun `tipping the right edge rolls right`() {
    assertEquals(TiltVector(1.0, 0.0), map(-full(), 0f))
  }
  @Test
  fun `tipping the left edge rolls left`() {
    assertEquals(TiltVector(-1.0, 0.0), map(full(), 0f))
  }
  @Test
  fun `tipping the top edge rolls up the screen`() {
    assertEquals(TiltVector(0.0, -1.0), map(0f, -full()))
  }
  @Test
  fun `tipping the bottom edge rolls down the screen`() {
    assertEquals(TiltVector(0.0, 1.0), map(0f, full()))
  }
  @Test
  fun `large tilts are clamped to one`() {
    assertEquals(TiltVector(1.0, 1.0), map(-100f, 100f))
  }
  @Test
  fun `small tilts fall inside the dead zone`() {
    assertEquals(TiltVector.ZERO, map(0.005f, 0.005f))
  }
  @Test
  fun `the baseline is subtracted before scaling`() {
    val tilted = TiltInput.Neutral(full(), -full())
    assertEquals(TiltVector(1.0, 1.0), TiltInput.map(0f, 0f, tilted))
  }
  @Test
  fun `the flat baseline is the flat on table reading`() {
    assertEquals(TiltInput.Neutral(0f, 0f), TiltInput.FLAT)
  }
  @Test
  fun `a hardcoded baseline cannot cover every grip`() {
    assertEquals(TiltVector(0.0, 1.0), TiltInput.map(0f, 9.81f, TiltInput.FLAT))
  }
  @Test
  fun `an explicit baseline wins over the sensor reading`() {
    val explicit = TiltInput.Neutral(1f, 2f)
    assertEquals(explicit, TiltInput.resolve(explicit, TiltInput.Neutral(3f, 4f)))
  }
  @Test
  fun `the first sensor reading is adopted when no baseline is set`() {
    val reading = TiltInput.Neutral(3f, 4f)
    assertEquals(reading, TiltInput.resolve(null, reading))
  }
  @Test
  fun `no baseline and no reading leaves the frame unstepped`() {
    assertNull(TiltInput.resolve(null, null))
  }
}