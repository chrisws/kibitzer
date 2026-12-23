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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LanderTerrainTest {
  private val step = 0.5f

  private fun sample(
    terrain: LanderTerrain,
    range: Float,
  ): List<Float> {
    val heights = ArrayList<Float>()
    var x = -range
    while (x <= range) {
      heights.add(terrain.heightAt(x))
      x += step
    }
    return heights
  }

  @Test
  fun `same seed reproduces identical terrain`() {
    val a = LanderTerrain(4242L)
    val b = LanderTerrain(4242L)
    var x = -150f
    while (x <= 150f) {
      assertEquals(a.heightAt(x), b.heightAt(x), 0.0001f)
      x += 1f
    }
  }

  @Test
  fun `heights are finite across a wide range`() {
    val terrain = LanderTerrain(99L)
    var x = -500f
    while (x <= 500f) {
      val h = terrain.heightAt(x)
      assertFalse("heightAt($x) was NaN", h.isNaN())
      assertFalse("heightAt($x) was infinite", h.isInfinite())
      x += step
    }
  }

  @Test
  fun `heights stay bounded`() {
    val terrain = LanderTerrain(99L)
    for (h in sample(terrain, 400f)) {
      assertTrue("height $h outside +/-30", abs(h) < 30f)
    }
  }

  @Test
  fun `terrain is not flat`() {
    val heights = sample(LanderTerrain(7L), 200f)
    val spread = heights.max() - heights.min()
    assertTrue("terrain spread was only $spread", spread > 5f)
  }

  @Test
  fun `terrain has local minima for craters and troughs`() {
    val terrain = LanderTerrain(7L)
    var minima = 0
    var x = -400f + step
    while (x <= 400f - step) {
      val h = terrain.heightAt(x)
      if (h < terrain.heightAt(x - step) && h < terrain.heightAt(x + step)) {
        minima++
      }
      x += step
    }
    assertTrue("found only $minima local minima", minima > 8)
  }

  @Test
  fun `terrain has local maxima for rims and crests`() {
    val terrain = LanderTerrain(7L)
    var maxima = 0
    var x = -400f + step
    while (x <= 400f - step) {
      val h = terrain.heightAt(x)
      if (h > terrain.heightAt(x - step) && h > terrain.heightAt(x + step)) {
        maxima++
      }
      x += step
    }
    assertTrue("found only $maxima local maxima", maxima > 8)
  }

  @Test
  fun `a distant seed shifts the hills`() {
    val a = LanderTerrain(0L)
    val b = LanderTerrain(100_000L)
    var worst = 0f
    var x = -100f
    while (x <= 100f) {
      worst = maxOf(worst, abs(a.heightAt(x) - b.heightAt(x)))
      x += step
    }
    assertTrue("seeds produced near-identical terrain (worst $worst)", worst > 0.5f)
  }

  @Test
  fun `terrain is continuous between samples`() {
    val terrain = LanderTerrain(7L)
    var x = -200f
    while (x <= 200f) {
      val jump = abs(terrain.heightAt(x + step) - terrain.heightAt(x))
      assertTrue("discontinuity of $jump at x=$x", jump < 2f)
      x += step
    }
  }
}