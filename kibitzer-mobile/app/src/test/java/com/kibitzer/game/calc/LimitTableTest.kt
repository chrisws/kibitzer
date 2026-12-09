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
class LimitTableTest {
  private val f = { x: Double -> x * x } // x²
  @Test
  fun `build produces twice steps rows`() {
    val rows = LimitTable.build(f, 1.0, steps = 5)
    assertEquals(10, rows.size)
  }
  @Test
  fun `rows are sorted farthest first`() {
    val rows = LimitTable.build(f, 1.0, steps = 5)
    for (i in 0 until rows.size - 1) {
      val d1 = Math.abs(rows[i].x - 1.0)
      val d2 = Math.abs(rows[i + 1].x - 1.0)
      assertTrue(d1 >= d2)
    }
  }
  @Test
  fun `values converge toward target value`() {
    val rows = LimitTable.build(f, 1.0, steps = 5)
    val target = f(1.0) // 1.0
    // Last row (closest) should be nearest to target
    val last = rows.last()
    val first = rows.first()
    assertTrue(Math.abs(last.fX - target) < Math.abs(first.fX - target))
  }
  @Test
  fun `both sides of target are represented`() {
    val rows = LimitTable.build(f, 1.0, steps = 3)
    val leftSide = rows.count { it.x < 1.0 }
    val rightSide = rows.count { it.x > 1.0 }
    assertEquals(3, leftSide)
    assertEquals(3, rightSide)
  }
  @Test
  fun `one-sided left produces only left values`() {
    val rows = LimitTable.buildOneSided(f, 1.0, fromLeft = true, steps = 4)
    assertEquals(4, rows.size)
    assertTrue(rows.all { it.x < 1.0 })
  }
  @Test
  fun `one-sided right produces only right values`() {
    val rows = LimitTable.buildOneSided(f, 1.0, fromLeft = false, steps = 4)
    assertEquals(4, rows.size)
    assertTrue(rows.all { it.x > 1.0 })
  }
  @Test
  fun `geometric spacing halves each step`() {
    val rows = LimitTable.buildOneSided(f, 0.0, fromLeft = false, steps = 4, initialGap = 1.0)
    // x values should be 0.5, 0.25, 0.125, 0.0625
    assertEquals(0.5, rows[0].x, 1e-9)
    assertEquals(0.25, rows[1].x, 1e-9)
    assertEquals(0.125, rows[2].x, 1e-9)
    assertEquals(0.0625, rows[3].x, 1e-9)
  }
  @Test
  fun `requires at least one step`() {
    try {
      LimitTable.build(f, 1.0, steps = 0)
      assertTrue("should have thrown", false)
    } catch (e: IllegalArgumentException) {
      assertTrue(e.message!!.contains("step"))
    }
  }
}