/*
 * kibitzer-mobile — a mobile client for the Kibitzer game server.
 * Copyright (C) 2026  Christopher Wright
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
/**
 * Problem difficulty for the calculus game. Chosen on the lobby setup screen
 * and carried through navigation into the calculus screen.
 *
 * [EASY] reproduces the historical behaviour exactly: the original generator
 * pool, unscaled coefficients and unscaled scoring. Higher levels widen the
 * coefficient ranges, unlock extra generators and multiply points earned.
 *
 * Pure data with no Android dependencies so the scaling can be unit tested.
 *
 * @param pointMultiplier scales the points awarded for a correct answer
 * @param coefficientScale multiplies the integer coefficient ranges used by
 *   [ProblemBank]; 1 leaves generation identical to the original behaviour
 * @param extraGenerators whether the tier-2 generators are unlocked
 */
enum class CalcDifficulty(
  val displayName: String,
  val blurb: String,
  val pointMultiplier: Int,
  val coefficientScale: Int,
  val extraGenerators: Boolean,
) {
  EASY(
    "Easy",
    "Standard problems with small coefficients.",
    1,
    1,
    false,
  ),
  MEDIUM(
    "Medium",
    "Bigger coefficients and extra problem types.",
    2,
    2,
    true,
  ),
  HARD(
    "Hard",
    "Large coefficients, extra types, triple points.",
    3,
    3,
    true,
  ),
  ;
  companion object {
    /** Options used when nothing has been chosen yet. */
    val DEFAULT = EASY
    /**
     * Look up a difficulty by enum name, ignoring case. Unknown or missing
     * names fall back to [DEFAULT] so a bad route never crashes.
     */
    fun fromName(name: String?): CalcDifficulty =
      entries.find { it.name.equals(name, ignoreCase = true) } ?: DEFAULT
  }
}