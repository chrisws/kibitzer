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
/** The three learning chapters of the calculus game. */
enum class Chapter(
  val displayName: String,
  val blurb: String,
  val reference: List<String>,
) {
  LIMITS(
    "Limits",
    "Watch a function settle toward a value as x approaches a point.",
    listOf(
      "Polynomials are continuous: lim x→a of P(x) = P(a)",
      "lim x→0 of sin(x)/x = 1",
      "lim x→∞ of (1 + 1/x)^x = e ≈ 2.718",
      "If f(x) = g(x)·h(x) and both limits exist, lim f = lim g · lim h",
      "Factor and cancel before substituting (0/0 → factor)",
    ),
  ),
  DERIVATIVES(
    "Derivatives",
    "Differentiate polynomials with the power, product and chain rules.",
    listOf(
      "Power rule: d/dx [c·x^n] = c·n·x^(n−1)",
      "Sum rule: d/dx [f + g] = f' + g'",
      "Product rule: d/dx [f·g] = f'·g + f·g'",
      "Constant: d/dx [c] = 0",
      "Evaluate: find f'(x) first, then plug in x = a",
    ),
  ),
  INTEGRALS(
    "Integrals",
    "Find antiderivatives and estimate area under a curve with Riemann sums.",
    listOf(
      "Power rule: ∫ c·x^n dx = c·x^(n+1)/(n+1) + C",
      "Fundamental Thm: ∫[a,b] f dx = F(b) − F(a) where F' = f",
      "∫ c dx = c·x + C",
      "Always add + C for indefinite integrals",
      "Check: differentiate your answer to verify",
    ),
  ),
  ;
  companion object {
    fun fromDisplayName(name: String): Chapter? =
      entries.find { it.displayName.equals(name, ignoreCase = true) }
  }
}