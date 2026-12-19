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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class TiltLevelTest {
  @Test
  fun `level one uses the base maze size`() {
    val level = TiltLevel.create(TiltDifficulty.EASY, 1, Random(1))
    assertEquals(1, level.level)
    assertEquals(TiltDifficulty.EASY.sizeFor(1), level.maze.columns)
    assertEquals(TiltDifficulty.EASY.sizeFor(1), level.maze.rows)
  }
  @Test
  fun `start and goal are open floor at opposite corners`() {
    val level = TiltLevel.create(TiltDifficulty.MEDIUM, 2, Random(2))
    assertEquals(TiltCell(1, 1), level.start)
    assertEquals(TiltCell(level.maze.columns - 2, level.maze.rows - 2), level.goal)
    assertFalse(level.maze.isWall(level.start.column, level.start.row))
    assertFalse(level.maze.isWall(level.goal.column, level.goal.row))
  }
  @Test
  fun `coins are open tiles excluding start and goal`() {
    val level = TiltLevel.create(TiltDifficulty.HARD, 1, Random(3))
    assertEquals(TiltLevel.COINS_PER_LEVEL, level.coins.size)
    assertTrue(level.coins.none { it == level.start || it == level.goal })
    assertTrue(level.coins.all { !level.maze.isWall(it.column, it.row) })
  }
  @Test
  fun `coins are unique`() {
    val level = TiltLevel.create(TiltDifficulty.EASY, 1, Random(4))
    assertEquals(level.coins.size, level.coins.toSet().size)
  }
  @Test
  fun `startBall sits at the centre of the start tile`() {
    val ball = TiltLevel.create(TiltDifficulty.EASY, 1, Random(5)).startBall()
    assertEquals(1.5, ball.x, 1e-9)
    assertEquals(1.5, ball.y, 1e-9)
    assertEquals(0.0, ball.vx, 1e-9)
    assertEquals(0.0, ball.vy, 1e-9)
  }
  @Test
  fun `level numbers below one are clamped`() {
    assertEquals(1, TiltLevel.create(TiltDifficulty.EASY, 0, Random(6)).level)
  }
  @Test
  fun `same seed produces the same level`() {
    val first = TiltLevel.create(TiltDifficulty.MEDIUM, 3, Random(42))
    val second = TiltLevel.create(TiltDifficulty.MEDIUM, 3, Random(42))
    assertEquals(first.maze.render(), second.maze.render())
    assertEquals(first.coins, second.coins)
  }
  @Test
  fun `the goal is open and reachable for every difficulty and level`() {
    for (difficulty in TiltDifficulty.entries) {
      for (level in 1..difficulty.totalLevels) {
        for (seed in 1..25) {
          val created = TiltLevel.create(difficulty, level, Random(seed.toLong()))
          val maze = created.maze
          assertFalse("goal walled off", maze.isWall(created.goal.column, created.goal.row))
          assertEquals("goal unreachable", maze.openTiles().size, reachable(maze, created.start))
        }
      }
    }
  }
  /** Flood fill from [start] across open tiles; returns how many were reached. */
  private fun reachable(maze: TiltMaze, start: TiltCell): Int {
    val seen = mutableSetOf(start)
    val stack = ArrayDeque<TiltCell>()
    stack.addLast(start)
    while (stack.isNotEmpty()) {
      val cell = stack.removeLast()
      for (next in neighbours(cell)) {
        val open = maze.inBounds(next.column, next.row) && !maze.isWall(next.column, next.row)
        if (open && next !in seen) {
          seen.add(next)
          stack.addLast(next)
        }
      }
    }
    return seen.size
  }
  private fun neighbours(cell: TiltCell): List<TiltCell> = listOf(
    TiltCell(cell.column, cell.row - 1),
    TiltCell(cell.column, cell.row + 1),
    TiltCell(cell.column - 1, cell.row),
    TiltCell(cell.column + 1, cell.row),
  )
}