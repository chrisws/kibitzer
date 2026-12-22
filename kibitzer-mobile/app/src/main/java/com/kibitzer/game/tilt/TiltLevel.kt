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
import kotlin.math.abs
import kotlin.math.max
/** Where a ghost starts patrolling a level. */
data class TiltGhostSpawn(val kind: TiltGhostKind, val cell: TiltCell)
/**
 * One level of the Tilt game: a maze, the start and goal tiles, the coins,
 * health items, gems and food scattered through it, and the ghosts that patrol
 * it. Every pickup group is drawn from one shuffled pool, so no tile carries
 * two pickups.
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
  val items: List<TiltCell>,
  val gems: List<TiltCell>,
  val food: List<TiltCell>,
  val ghostSpawns: List<TiltGhostSpawn>,
) {
  /** Ball parked at the centre of the start tile, at rest. */
  fun startBall(): TiltBall = TiltBall(start.column + 0.5, start.row + 0.5, 0.0, 0.0)
  /** A fresh ghost for each spawn point, all facing right. */
  fun spawnGhosts(): List<TiltGhost> =
    ghostSpawns.map { TiltGhost.spawn(it.kind, it.cell) }
  companion object {
    /** Coins scattered per level. */
    const val COINS_PER_LEVEL = 6
    /** Health items scattered per level. */
    const val ITEMS_PER_LEVEL = 2
    /** Speed-boost gems scattered per level. */
    const val GEMS_PER_LEVEL = 2
    /** Slowing food scattered per level. */
    const val FOOD_PER_LEVEL = 2
    /** Smallest ghost distance from the start, in tiles. */
    const val MIN_GHOST_DISTANCE = 3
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
      val pool = shuffled(maze.openTiles().filter { it != start && it != goal }, random)
      val coins = take(pool, COINS_PER_LEVEL, start, 0)
      val items = take(pool, ITEMS_PER_LEVEL, start, 0)
      val gems = take(pool, GEMS_PER_LEVEL, start, 0)
      val food = take(pool, FOOD_PER_LEVEL, start, 0)
      val ghostCells = take(pool, difficulty.ghostCountFor(safeLevel), start, ghostDistance(maze))
      return TiltLevel(
        level = safeLevel,
        maze = maze,
        start = start,
        goal = goal,
        coins = coins,
        items = items,
        gems = gems,
        food = food,
        ghostSpawns = spawnKinds(ghostCells),
      )
    }
    /** Ghosts start far enough from the player to be fair. */
    private fun ghostDistance(maze: TiltMaze): Int =
      max(MIN_GHOST_DISTANCE, maze.columns / 3)
    /** Pair each spawn tile with a ghost kind, cycling through the pack. */
    private fun spawnKinds(cells: List<TiltCell>): List<TiltGhostSpawn> =
      cells.mapIndexed { index, cell -> TiltGhostSpawn(TiltGhostKind.at(index), cell) }
    /** Fisher-Yates shuffle so placement is reproducible for a given seed. */
    private fun shuffled(cells: List<TiltCell>, random: Random): MutableList<TiltCell> {
      val pool = cells.toMutableList()
      for (index in pool.indices.reversed()) {
        val swap = random.nextInt(index + 1)
        val held = pool[index]
        pool[index] = pool[swap]
        pool[swap] = held
      }
      return pool
    }
    /**
     * Take up to [count] tiles from [pool], preferring tiles at least
     * [minDistance] from [start]. Falls back to any tile when the maze is too
     * small to offer enough far ones. Taken tiles leave [pool].
     */
    private fun take(
      pool: MutableList<TiltCell>,
      count: Int,
      start: TiltCell,
      minDistance: Int,
    ): List<TiltCell> {
      val far = pool.filter { distance(it, start) >= minDistance }
      val picked = if (far.size >= count) far.take(count) else pool.take(count)
      pool.removeAll(picked.toSet())
      return picked
    }
    /** Manhattan distance between two tiles. */
    private fun distance(a: TiltCell, b: TiltCell): Int =
      abs(a.column - b.column) + abs(a.row - b.row)
  }
}