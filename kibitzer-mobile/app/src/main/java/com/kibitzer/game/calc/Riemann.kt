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
 * Numeric helpers for estimating the area under a curve. Used by the
 * integrals chapter so the player can experiment with Riemann sums before
 * computing the exact integral.
 */
object Riemann {
  /** Which sample point of each subinterval to use for the height. */
  enum class Sample {
    LEFT,
    MIDPOINT,
    RIGHT,
    TRAPEZOID,
  }
  /**
   * Riemann sum of [f] over [a]..[b] using [n] subintervals and the given
   * [sample] strategy.
   */
  fun sum(f: (Double) -> Double, a: Double, b: Double, n: Int, sample: Sample): Double {
    require(n > 0) { "need at least one subinterval" }
    val width = (b - a) / n
    var total = 0.0
    for (i in 0 until n) {
      val x0 = a + i * width
      val x1 = x0 + width
      val height = when (sample) {
        Sample.LEFT -> f(x0)
        Sample.RIGHT -> f(x1)
        Sample.MIDPOINT -> f((x0 + x1) / 2)
        Sample.TRAPEZOID -> (f(x0) + f(x1)) / 2
      }
      total += height * width
    }
    return total
  }
  /**
   * Per-subinterval sample heights for a Riemann sum, in order. The plot
   * canvas uses these to draw one rectangle per subinterval; [sum] is the
   * total of `height * width`.
   */
  fun heights(f: (Double) -> Double, a: Double, b: Double, n: Int, sample: Sample): List<Double> {
    require(n > 0) { "need at least one subinterval" }
    val width = (b - a) / n
    return (0 until n).map { i ->
      val x0 = a + i * width
      val x1 = x0 + width
      when (sample) {
        Sample.LEFT -> f(x0)
        Sample.RIGHT -> f(x1)
        Sample.MIDPOINT -> f((x0 + x1) / 2)
        Sample.TRAPEZOID -> (f(x0) + f(x1)) / 2
      }
    }
  }
  /** Absolute error between an estimate and the exact value. */
  fun error(estimate: Double, exact: Double): Double = abs(estimate - exact)
  /** Relative error as a percentage, guarded against a zero exact value. */
  fun relativeErrorPercent(estimate: Double, exact: Double): Double {
    if (abs(exact) < 1e-9) {
      return 0.0
    }
    return abs(estimate - exact) / abs(exact) * 100.0
  }
}