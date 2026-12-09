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
class PolynomialTest {
  @Test
  fun `evaluate constant polynomial`() {
    val p = Polynomial(listOf(5.0))
    assertEquals(5.0, p.evaluate(0.0), 1e-9)
    assertEquals(5.0, p.evaluate(100.0), 1e-9)
  }
  @Test
  fun `evaluate linear polynomial`() {
    val p = Polynomial(listOf(1.0, 2.0)) // 1 + 2x
    assertEquals(3.0, p.evaluate(1.0), 1e-9)
    assertEquals(11.0, p.evaluate(5.0), 1e-9)
  }
  @Test
  fun `evaluate quadratic polynomial`() {
    val p = Polynomial(listOf(1.0, 0.0, 3.0)) // 1 + 3x²
    assertEquals(4.0, p.evaluate(1.0), 1e-9)
    assertEquals(13.0, p.evaluate(2.0), 1e-9)
  }
  @Test
  fun `degree ignores trailing zeros`() {
    val p = Polynomial(listOf(1.0, 2.0, 0.0, 0.0))
    assertEquals(1, p.degree)
  }
  @Test
  fun `derivative of constant is zero`() {
    val p = Polynomial(listOf(7.0))
    val d = p.derivative()
    assertEquals(0.0, d.evaluate(5.0), 1e-9)
  }
  @Test
  fun `derivative of linear is constant slope`() {
    val p = Polynomial(listOf(1.0, 3.0)) // 1 + 3x
    val d = p.derivative()
    assertEquals(3.0, d.evaluate(0.0), 1e-9)
    assertEquals(3.0, d.evaluate(10.0), 1e-9)
  }
  @Test
  fun `derivative of x squared is 2x`() {
    val p = Polynomial.monomial(2, 1.0) // x²
    val d = p.derivative()
    assertEquals(2.0, d.evaluate(1.0), 1e-9)
    assertEquals(6.0, d.evaluate(3.0), 1e-9)
  }
  @Test
  fun `derivative of 3x cubed is 9x squared`() {
    val p = Polynomial.monomial(3, 3.0) // 3x³
    val d = p.derivative()
    assertEquals(9.0, d.evaluate(1.0), 1e-9)
    assertEquals(36.0, d.evaluate(2.0), 1e-9)
  }
  @Test
  fun `antiderivative of constant is linear`() {
    val p = Polynomial(listOf(4.0)) // 4
    val anti = p.antiderivative()
    assertEquals(0.0, anti.evaluate(0.0), 1e-9)
    assertEquals(4.0, anti.evaluate(1.0), 1e-9)
  }
  @Test
  fun `antiderivative of x is x squared over 2`() {
    val p = Polynomial.monomial(1, 1.0) // x
    val anti = p.antiderivative()
    assertEquals(0.5, anti.evaluate(1.0), 1e-9)
    assertEquals(2.0, anti.evaluate(2.0), 1e-9)
  }
  @Test
  fun `definite integral of x from 0 to 2 is 2`() {
    val p = Polynomial.monomial(1, 1.0) // x
    assertEquals(2.0, p.definiteIntegral(0.0, 2.0), 1e-9)
  }
  @Test
  fun `definite integral of x squared from 0 to 3 is 9`() {
    val p = Polynomial.monomial(2, 1.0) // x²
    assertEquals(9.0, p.definiteIntegral(0.0, 3.0), 1e-9)
  }
  @Test
  fun `definite integral of 2x+1 from 0 to 3 is 12`() {
    val p = Polynomial(listOf(1.0, 2.0)) // 1 + 2x
    assertEquals(12.0, p.definiteIntegral(0.0, 3.0), 1e-9)
  }
  @Test
  fun `toString renders monomial correctly`() {
    val p = Polynomial.monomial(2, 3.0)
    assertEquals("3x²", p.toString())
  }
  @Test
  fun `toString renders linear with intercept`() {
    val p = Polynomial(listOf(-1.0, 2.0)) // -1 + 2x
    assertEquals("2x − 1", p.toString())
  }
  @Test
  fun `toString renders constant`() {
    val p = Polynomial(listOf(7.0))
    assertEquals("7", p.toString())
  }
  @Test
  fun `formatNumber strips trailing zeros`() {
    assertEquals("3", Polynomial.formatNumber(3.0))
    assertEquals("2.5", Polynomial.formatNumber(2.5))
  }
  @Test
  fun `linear helper creates correct polynomial`() {
    val p = Polynomial.linear(2.0, 1.0) // 1 + 2x
    assertEquals(3.0, p.evaluate(1.0), 1e-9)
  }
}