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
/**
 * A single calculus problem. All problems are multiple choice for simplicity
 * and testability; the [options] list always contains [answer].
 */
data class Problem(
  val chapter: Chapter,
  val prompt: String,
  val options: List<String>,
  val answer: String,
  val hints: List<String>,
  val explanation: String,
  val plot: PlotSpec? = null,
) {
  init {
    require(options.contains(answer)) { "options must contain the answer" }
  }
  /** True when [given] matches the answer exactly (case-insensitive). */
  fun isCorrect(given: String): Boolean = given.trim().equals(answer.trim(), ignoreCase = true)
}