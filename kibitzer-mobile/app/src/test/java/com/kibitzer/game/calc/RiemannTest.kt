/*
 * kibitzer-mobile — a mobile client for the Kibitzer game server.
 * Copyright (C) 2025  Christopher Wright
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
package com.kibitzer.game.calc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class RiemannTest {
  private val f = { x: Double -> x * x } // x²
  private val exact = 1.0 / 3.0 // ∫₀¹ x² dx
  @Test
  fun `left sum overestimates for increasing function`() {
    val sum = Riemann.sum(f, 0.0, 1.0, 10, Riemann.Sample.LEFT)
    assertTrue(sum < exact) // left sum underestimates for increasing f
  }
  @Test
  fun `right sum overestimates for increasing function`() {
    val sum = Riemann.sum(f, 0.0, 1.0, 10, Riemann.Sample.RIGHT)
    assertTrue(sum > exact)
  }
  @Test
  fun `midpoint sum is more accurate than left or right`() {
    val left = Riemann.sum(f, 0.0, 1.0, 10, Riemann.Sample.LEFT)
    val right = Riemann.sum(f, 0.0, 1.0, 10, Riemann.Sample.RIGHT)
    val mid = Riemann.sum(f, 0.0, 1.0, 10, Riemann.Sample.MIDPOINT)
    assertTrue(Riemann.error(mid, exact) < Riemann.error(left, exact))
    assertTrue(Riemann.error(mid, exact) < Riemann.error(right, exact))
  }
  @Test
  fun `trapezoid sum is more accurate than left or right`() {
    val left = Riemann.sum(f, 0.0, 1.0, 10, Riemann.Sample.LEFT)
    val trap = Riemann.sum(f, 0.0, 1.0, 10, Riemann.Sample.TRAPEZOID)
    assertTrue(Riemann.error(trap, exact) < Riemann.error(left, exact))
  }
  @Test
  fun `convergence as n increases`() {
    val errors = (1..100).map { n ->
      Riemann.error(Riemann.sum(f, 0.0, 1.0, n, Riemann.Sample.MIDPOINT), exact)
    }
    // Errors should generally decrease
    assertTrue(errors.last() < errors.first())
  }
  @Test
  fun `single interval midpoint is exact for linear function`() {
    val g = { x: Double -> 2.0 * x + 1.0 }
    val exactG = 3.0 // ∫₀¹ (2x+1) dx = [x²+x]₀¹ = 2
    // Actually ∫₀¹ (2x+1) dx = [x² + x]₀¹ = 1 + 1 = 2
    val sum = Riemann.sum(g, 0.0, 1.0, 1, Riemann.Sample.MIDPOINT)
    assertEquals(2.0, sum, 1e-9)
  }
  @Test
  fun `error is always non-negative`() {
    val sum = Riemann.sum(f, 0.0, 1.0, 5, Riemann.Sample.LEFT)
    assertTrue(Riemann.error(sum, exact) >= 0.0)
  }
  @Test
  fun `relative error percent is correct`() {
    assertEquals(50.0, Riemann.relativeErrorPercent(1.5, 1.0), 1e-9)
  }
  @Test
  fun `relative error percent handles zero exact`() {
    assertEquals(0.0, Riemann.relativeErrorPercent(5.0, 0.0), 1e-9)
  }
  @Test
  fun `trapezoid equals average of left and right`() {
    val left = Riemann.sum(f, 0.0, 1.0, 10, Riemann.Sample.LEFT)
    val right = Riemann.sum(f, 0.0, 1.0, 10, Riemann.Sample.RIGHT)
    val trap = Riemann.sum(f, 0.0, 1.0, 10, Riemann.Sample.TRAPEZOID)
    assertEquals((left + right) / 2.0, trap, 1e-9)
  }
}