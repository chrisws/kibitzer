/*
 * This file is part of kibitzer
 *
 * Copyright (C) 2026 Chris Warren-Smith. All rights reserved.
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
package com.kibitzer.game.tilt
import java.util.Random
import kotlin.math.min
/**
 * One level of the Tilt game: a maze, the start and goal tiles, and the coins
 * scattered through it.
 *
 * The backtracker always carves cells on odd coordinates, so (1, 1) and
 * (columns - 2, rows - 2) are guaranteed open floor and sit at opposite corners.
 *
 * Pure data with no Android dependencies so generation can be unit tested.
 */
data class TiltLevel(
  val level: Int,
  val maze: TiltMaze,
  val start: TiltCell,
  val goal: TiltCell,
  val coins: List<TiltCell>,
) {
  /** Ball parked at the centre of the start tile, at rest. */
  fun startBall(): TiltBall = TiltBall(start.column + 0.5, start.row + 0.5, 0.0, 0.0)
  companion object {
    /** Coins scattered per level, capped by the number of tiles available. */
    const val COINS_PER_LEVEL = 5
    fun create(
      difficulty: TiltDifficulty,
      level: Int,
      random: Random,
    ): TiltLevel {
      val safeLevel = level.coerceAtLeast(1)
      val size = difficulty.sizeFor(safeLevel)
      val maze = TiltMaze.generate(size, size, random, difficulty.braid)
      val start = TiltCell(1, 1)
      val goal = TiltCell(maze.columns - 2, maze.rows - 2)
      return TiltLevel(safeLevel, maze, start, goal, placeCoins(maze, start, goal, random))
    }
    /** Random open tiles, excluding the start and goal so neither is pre-collected. */
    private fun placeCoins(
      maze: TiltMaze,
      start: TiltCell,
      goal: TiltCell,
      random: Random,
    ): List<TiltCell> {
      val candidates = maze.openTiles().filter { it != start && it != goal }
      val shuffled = candidates.toMutableList()
      for (index in shuffled.indices.reversed()) {
        val swap = random.nextInt(index + 1)
        val held = shuffled[index]
        shuffled[index] = shuffled[swap]
        shuffled[swap] = held
      }
      return shuffled.take(min(COINS_PER_LEVEL, shuffled.size))
    }
  }
}