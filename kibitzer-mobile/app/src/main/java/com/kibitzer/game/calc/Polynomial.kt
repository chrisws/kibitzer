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
import java.util.Locale
/**
 * A polynomial in one variable, stored as coefficients where index [i] holds the
 * coefficient of x^i. For example `[2, 0, 3]` is 2 + 3x².
 *
 * Used by the problem generators to compute derivatives, antiderivatives and
 * definite integrals exactly (no floating point integration needed).
 */
data class Polynomial(val coefficients: List<Double>) {
  init {
    require(coefficients.isNotEmpty()) { "polynomial needs at least one coefficient" }
  }
  /** Highest power with a non-negligible coefficient. */
  val degree: Int
    get() {
      var d = coefficients.size - 1
      while (d > 0 && abs(coefficients[d]) < EPS) {
        d--
      }
      return d
    }
  fun coefficient(power: Int): Double =
    if (power in coefficients.indices) coefficients[power] else 0.0
  fun evaluate(x: Double): Double {
    var result = 0.0
    for (i in coefficients.indices.reversed()) {
      result = result * x + coefficients[i]
    }
    return result
  }
  /** Formal derivative. The derivative of a constant is the zero polynomial. */
  fun derivative(): Polynomial {
    if (degree == 0) {
      return Polynomial(listOf(0.0))
    }
    val derived = (1..degree).map { p -> p * coefficient(p) }
    return Polynomial(trim(derived))
  }
  /** Antiderivative with the constant of integration set to zero. */
  fun antiderivative(): Polynomial {
    val result = MutableList(coefficients.size + 1) { 0.0 }
    for (p in coefficients.indices) {
      result[p + 1] = coefficients[p] / (p + 1)
    }
    return Polynomial(trim(result))
  }
  /** Exact definite integral from [a] to [b] using the antiderivative. */
  fun definiteIntegral(a: Double, b: Double): Double {
    val anti = antiderivative()
    return anti.evaluate(b) - anti.evaluate(a)
  }
  private fun trim(coeffs: List<Double>): List<Double> {
    var end = coeffs.size
    while (end > 1 && abs(coeffs[end - 1]) < EPS) {
      end--
    }
    return coeffs.take(end)
  }
  /** Human-readable form, e.g. "3x² + 2x − 1". Uses unicode superscripts. */
  override fun toString(): String {
    if (degree == 0) {
      return formatNumber(coefficients[0])
    }
    val sb = StringBuilder()
    for (p in coefficients.indices.reversed()) {
      val c = coefficients[p]
      if (abs(c) < EPS) {
        continue
      }
      if (sb.isNotEmpty()) {
        sb.append(if (c < 0) " − " else " + ")
      } else if (c < 0) {
        sb.append("−")
      }
      val mag = abs(c)
      val coefText = when {
        p == 0 || (mag == 1.0 && p > 0) -> formatNumber(mag)
        else -> formatNumber(mag)
      }
      sb.append(coefText)
      if (p > 0) {
        sb.append("x")
        if (p > 1) {
          sb.append(superscript(p))
        }
      }
    }
    return sb.toString()
  }
  companion object {
    private const val EPS = 1e-9
    fun linear(slope: Double, intercept: Double): Polynomial =
      Polynomial(listOf(intercept, slope))
    fun monomial(power: Int, coefficient: Double): Polynomial {
      val coeffs = MutableList(power + 1) { 0.0 }
      coeffs[power] = coefficient
      return Polynomial(coeffs)
    }
    fun of(x: Double): Polynomial = Polynomial(listOf(0.0, x))
    /** Render a number without a trailing ".0" when it is integral. */
    fun formatNumber(value: Double): String {
      if (abs(value - value.toInt()) < EPS) {
        return value.toInt().toString()
      }
      return value.toString()
    }
    private fun superscript(power: Int): String = buildString {
      for (ch in power.toString()) {
        append(
          when (ch) {
            '0' -> '⁰'
            '1' -> '¹'
            '2' -> '²'
            '3' -> '³'
            '4' -> '⁴'
            '5' -> '⁵'
            '6' -> '⁶'
            '7' -> '⁷'
            '8' -> '⁸'
            else -> '⁹'
          },
        )
      }
    }
  }
}