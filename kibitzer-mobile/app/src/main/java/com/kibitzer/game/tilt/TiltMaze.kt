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
/** A single tile position inside a [TiltMaze]. */
data class TiltCell(val column: Int, val row: Int)
/**
 * A rectangular tile maze for the Tilt game. `true` marks a solid wall tile and
 * `false` an open floor tile.
 *
 * Generation uses a recursive backtracker over an odd-sized grid, which
 * guarantees every open tile is reachable from every other. The optional braid
 * pass then opens a fraction of the dead ends so the ball has alternative
 * routes and the maze stays forgiving rather than punishing.
 *
 * Pure data with no Android dependencies so generation can be unit tested.
 */
class TiltMaze(
  val columns: Int,
  val rows: Int,
  private val tiles: BooleanArray,
) {
  init {
    require(columns >= 3 && rows >= 3) { "maze must be at least 3x3" }
    require(tiles.size == columns * rows) { "tile count does not match maze size" }
  }
  /** Out of bounds counts as a wall so the ball can never leave the board. */
  fun isWall(column: Int, row: Int): Boolean {
    if (!inBounds(column, row)) {
      return true
    }
    return tiles[row * columns + column]
  }
  fun inBounds(column: Int, row: Int): Boolean =
    column in 0 until columns && row in 0 until rows
  /** All open tiles in row-major order. */
  fun openTiles(): List<TiltCell> {
    val result = mutableListOf<TiltCell>()
    for (row in 0 until rows) {
      for (column in 0 until columns) {
        if (!isWall(column, row)) {
          result.add(TiltCell(column, row))
        }
      }
    }
    return result
  }
  fun wallCount(): Int = tiles.count { it }
  /** Text snapshot of the grid, handy for tests and debugging. */
  fun render(): List<String> = (0 until rows).map { row ->
    (0 until columns).map { column -> if (isWall(column, row)) '#' else '.' }.joinToString("")
  }
  companion object {
    /**
     * Carve a maze of roughly the requested size. Dimensions are rounded up to
     * odd values so the backtracker always has a wall column between cells.
     */
    fun generate(
      columns: Int,
      rows: Int,
      random: Random,
      braid: Double = 0.0,
    ): TiltMaze {
      val width = oddAtLeast(columns)
      val height = oddAtLeast(rows)
      val tiles = BooleanArray(width * height) { true }
      carve(tiles, width, height, random)
      braid(tiles, width, height, random, braid)
      return TiltMaze(width, height, tiles)
    }
    private fun oddAtLeast(value: Int): Int {
      val bounded = value.coerceAtLeast(3)
      return if (bounded % 2 == 0) bounded + 1 else bounded
    }
    /**
     * Recursive backtracker: every cell is visited exactly once. The current
     * cell is peeked, not popped, so a dead end backtracks to the previous cell
     * on the stack instead of abandoning the walk.
     */
    private fun carve(tiles: BooleanArray, width: Int, height: Int, random: Random) {
      val stack = ArrayDeque<Int>()
      val start = width + 1
      tiles[start] = false
      stack.addLast(start)
      while (stack.isNotEmpty()) {
        val current = stack.last()
        val column = current % width
        val row = current / width
        val next = unvisitedNeighbor(tiles, width, height, column, row, random)
        if (next != null) {
          tiles[next.row * width + next.column] = false
          tiles[((row + next.row) / 2) * width + ((column + next.column) / 2)] = false
          stack.addLast(next.row * width + next.column)
        } else {
          stack.removeLast()
        }
      }
    }
    private fun unvisitedNeighbor(
      tiles: BooleanArray,
      width: Int,
      height: Int,
      column: Int,
      row: Int,
      random: Random,
    ): TiltCell? {
      val candidates = listOf(
        TiltCell(column, row - 2),
        TiltCell(column, row + 2),
        TiltCell(column - 2, row),
        TiltCell(column + 2, row),
      ).filter { cell ->
        cell.column in 1 until width - 1 &&
          cell.row in 1 until height - 1 &&
          tiles[cell.row * width + cell.column]
      }
      return if (candidates.isEmpty()) null else candidates[random.nextInt(candidates.size)]
    }
    /**
     * Open a fraction of interior walls that already connect two open tiles.
     * Only such walls are touched, so braiding can never break connectivity or
     * open the outer border.
     */
    private fun braid(
      tiles: BooleanArray,
      width: Int,
      height: Int,
      random: Random,
      probability: Double,
    ) {
      if (probability <= 0.0) {
        return
      }
      for (row in 1 until height - 1) {
        for (column in 1 until width - 1) {
          val index = row * width + column
          if (!tiles[index]) {
            continue
          }
          val horizontal = !tiles[index - 1] && !tiles[index + 1]
          val vertical = !tiles[index - width] && !tiles[index + width]
          if ((horizontal || vertical) && random.nextDouble() < probability) {
            tiles[index] = false
          }
        }
      }
    }
  }
}