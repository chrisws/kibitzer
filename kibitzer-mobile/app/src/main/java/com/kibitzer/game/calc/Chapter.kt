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
) {
  LIMITS(
    "Limits",
    "Watch a function settle toward a value as x approaches a point.",
  ),
  DERIVATIVES(
    "Derivatives",
    "Differentiate polynomials with the power, product and chain rules.",
  ),
  INTEGRALS(
    "Integrals",
    "Find antiderivatives and estimate area under a curve with Riemann sums.",
  ),
  ;
  companion object {
    fun fromDisplayName(name: String): Chapter? =
      entries.find { it.displayName.equals(name, ignoreCase = true) }
  }
}