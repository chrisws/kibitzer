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
class TiltMazeTest {
  @Test
  fun `generate rounds dimensions up to odd`() {
    assertEquals(7, TiltMaze.generate(6, 6, Random(1)).columns)
    assertEquals(7, TiltMaze.generate(6, 6, Random(1)).rows)
    assertEquals(5, TiltMaze.generate(4, 4, Random(1)).columns)
    assertEquals(3, TiltMaze.generate(2, 2, Random(1)).columns)
  }
  @Test
  fun `outer border is always wall`() {
    val maze = TiltMaze.generate(9, 9, Random(7))
    for (index in 0 until maze.columns) {
      assertTrue(maze.isWall(index, 0))
      assertTrue(maze.isWall(index, maze.rows - 1))
    }
    for (index in 0 until maze.rows) {
      assertTrue(maze.isWall(0, index))
      assertTrue(maze.isWall(maze.columns - 1, index))
    }
  }
  @Test
  fun `every open tile is reachable from the start`() {
    val maze = TiltMaze.generate(11, 11, Random(3))
    assertEquals(maze.openTiles().size, reachable(maze))
  }
  @Test
  fun `every odd cell is carved`() {
    val maze = TiltMaze.generate(11, 11, Random(3))
    for (row in 1 until maze.rows - 1 step 2) {
      for (column in 1 until maze.columns - 1 step 2) {
        assertFalse(maze.isWall(column, row))
      }
    }
  }
  @Test
  fun `the far inner corner is always open`() {
    val maze = TiltMaze.generate(9, 9, Random(8))
    assertFalse(maze.isWall(maze.columns - 2, maze.rows - 2))
  }
  @Test
  fun `open tiles never touch the border`() {
    val maze = TiltMaze.generate(9, 9, Random(4))
    assertTrue(
      maze.openTiles().all {
        it.column in 1 until maze.columns - 1 && it.row in 1 until maze.rows - 1
      },
    )
  }
  @Test
  fun `wallCount plus openTiles equals the grid`() {
    val maze = TiltMaze.generate(9, 9, Random(2))
    assertEquals(maze.columns * maze.rows, maze.wallCount() + maze.openTiles().size)
  }
  @Test
  fun `braiding only opens walls`() {
    val tight = TiltMaze.generate(11, 11, Random(11), braid = 0.0)
    val loose = TiltMaze.generate(11, 11, Random(11), braid = 1.0)
    assertTrue(loose.openTiles().size >= tight.openTiles().size)
    assertEquals(tight.columns, loose.columns)
    assertEquals(tight.rows, loose.rows)
  }
  @Test
  fun `braiding keeps every tile reachable`() {
    val maze = TiltMaze.generate(11, 11, Random(12), braid = 1.0)
    assertEquals(maze.openTiles().size, reachable(maze))
  }
  @Test
  fun `render matches the grid`() {
    val maze = TiltMaze.generate(7, 7, Random(5))
    val lines = maze.render()
    assertEquals(maze.rows, lines.size)
    assertTrue(lines.all { it.length == maze.columns })
    assertEquals(maze.openTiles().size, lines.sumOf { line -> line.count { it == '.' } })
  }
  @Test
  fun `out of bounds counts as wall`() {
    val maze = TiltMaze.generate(7, 7, Random(1))
    assertTrue(maze.isWall(-1, 1))
    assertTrue(maze.isWall(maze.columns, 1))
    assertTrue(maze.isWall(1, -1))
    assertTrue(maze.isWall(1, maze.rows))
  }
  @Test
  fun `inBounds matches the grid`() {
    val maze = TiltMaze.generate(7, 7, Random(1))
    assertTrue(maze.inBounds(0, 0))
    assertTrue(maze.inBounds(6, 6))
    assertFalse(maze.inBounds(7, 0))
    assertFalse(maze.inBounds(0, 7))
    assertFalse(maze.inBounds(-1, 0))
  }
  @Test
  fun `same seed produces the same maze`() {
    val first = TiltMaze.generate(9, 9, Random(99))
    val second = TiltMaze.generate(9, 9, Random(99))
    assertEquals(first.render(), second.render())
  }
  /** Flood fill from (1, 1) across open tiles; returns how many were reached. */
  private fun reachable(maze: TiltMaze): Int {
    val start = TiltCell(1, 1)
    val seen = mutableSetOf(start)
    val stack = ArrayDeque<TiltCell>()
    stack.addLast(start)
    while (stack.isNotEmpty()) {
      val cell = stack.removeLast()
      val neighbours = listOf(
        TiltCell(cell.column, cell.row - 1),
        TiltCell(cell.column, cell.row + 1),
        TiltCell(cell.column - 1, cell.row),
        TiltCell(cell.column + 1, cell.row),
      )
      for (next in neighbours) {
        val open = maze.inBounds(next.column, next.row) && !maze.isWall(next.column, next.row)
        if (open && next !in seen) {
          seen.add(next)
          stack.addLast(next)
        }
      }
    }
    return seen.size
  }
}