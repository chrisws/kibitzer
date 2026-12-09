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
import kotlin.math.abs
/**
 * A single row in a limit-approach table: the x value and the corresponding
 * f(x) value.
 */
data class LimitRow(
  val x: Double,
  val fX: Double,
)
/**
 * Builds a table of f(x) values as x approaches a target point from both
 * sides. Used by the "Limit Lab" interactive in the limits chapter so the
 * player can *watch* the values settle.
 */
object LimitTable {
  /**
   * Generate [steps] sample points on each side of [target], approaching it
   * geometrically. Returns rows sorted by |x − target| descending (farthest
   * first) so the table reads as a convergence.
   *
   * @param f the function to evaluate
   * @param target the point x is approaching
   * @param steps number of samples per side (default 5, giving 10 rows)
   * @param initialGap starting distance from target (default 1.0)
   */
  fun build(
    f: (Double) -> Double,
    target: Double,
    steps: Int = 5,
    initialGap: Double = 1.0,
  ): List<LimitRow> {
    require(steps > 0) { "need at least one step" }
    val rows = mutableListOf<LimitRow>()
    for (i in 1..steps) {
      val gap = initialGap / Math.pow(2.0, i.toDouble())
      val xLeft = target - gap
      val xRight = target + gap
      rows.add(LimitRow(xLeft, f(xLeft)))
      rows.add(LimitRow(xRight, f(xRight)))
    }
    // Sort farthest first so the table reads as convergence
    return rows.sortedByDescending { abs(it.x - target) }
  }
  /**
   * Build a table approaching [target] from one side only (left or right).
   * Useful for one-sided limits.
   */
  fun buildOneSided(
    f: (Double) -> Double,
    target: Double,
    fromLeft: Boolean,
    steps: Int = 5,
    initialGap: Double = 1.0,
  ): List<LimitRow> {
    require(steps > 0) { "need at least one step" }
    val rows = mutableListOf<LimitRow>()
    for (i in 1..steps) {
      val gap = initialGap / Math.pow(2.0, i.toDouble())
      val x = if (fromLeft) target - gap else target + gap
      rows.add(LimitRow(x, f(x)))
    }
    return rows.sortedByDescending { abs(it.x - target) }
  }
}