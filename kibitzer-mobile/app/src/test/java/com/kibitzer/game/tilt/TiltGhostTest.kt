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
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
class TiltGhostTest {
  @Test
  fun `spawn parks the ghost at the centre of its tile`() {
    val ghost = TiltGhost.spawn(TiltGhostKind.BLINKY, TiltCell(3, 4))
    assertEquals(3.5, ghost.x, 1e-9)
    assertEquals(4.5, ghost.y, 1e-9)
    assertEquals(TiltCell(3, 4), ghost.cell())
    assertEquals(1.0, ghost.dx, 1e-9)
    assertEquals(0.0, ghost.dy, 1e-9)
  }
  @Test
  fun `ghost kinds cycle through the pack`() {
    assertEquals(TiltGhostKind.BLINKY, TiltGhostKind.at(0))
    assertEquals(TiltGhostKind.BLINKY, TiltGhostKind.at(TiltGhostKind.entries.size))
    assertEquals(TiltGhostKind.CLYDE, TiltGhostKind.at(-1))
  }
  @Test
  fun `every kind is fully described`() {
    for (kind in TiltGhostKind.entries) {
      assertTrue(kind.displayName.isNotEmpty())
      assertTrue(kind.emoji.isNotEmpty())
      assertTrue(kind.speed > 0.0)
      assertTrue(kind.chaseChance in 0.0..1.0)
    }
  }
  @Test
  fun `a non positive step leaves the ghost untouched`() {
    val ghost = TiltGhost.spawn(TiltGhostKind.INKY, TiltCell(1, 1))
    assertSame(ghost, TiltGhostMovement.step(ghost, 0.0, maze(), ball(), Random(1)))
    assertSame(ghost, TiltGhostMovement.step(ghost, -2.0, maze(), ball(), Random(1)))
  }
  @Test
  fun `an oversized step is clamped to the physics maximum`() {
    val maze = maze()
    val ghost = TiltGhost.spawn(TiltGhostKind.BLINKY, TiltCell(1, 1))
    val clamped = TiltGhostMovement.step(ghost, 1000.0, maze, ball(), Random(2))
    val capped = TiltGhostMovement.step(ghost, TiltPhysics.MAX_STEP, maze, ball(), Random(2))
    assertEquals(capped.x, clamped.x, 1e-9)
    assertEquals(capped.y, clamped.y, 1e-9)
  }
  @Test
  fun `ghosts never wander into walls`() {
    val maze = maze()
    val random = Random(3)
    var ghosts = pack(maze)
    repeat(600) { tick ->
      ghosts = TiltGhostMovement.stepAll(ghosts, 0.05, maze, ball(), random)
      for (ghost in ghosts) {
        val cell = ghost.cell()
        assertTrue("walled tile ${ghost.kind.name}", maze.inBounds(cell.column, cell.row))
        assertFalse("walled tile ${ghost.kind.name}", maze.isWall(cell.column, cell.row))
        assertTrue("outside maze ${ghost.kind.name}", ghost.x in 0.0..maze.columns.toDouble())
        assertTrue("outside maze ${ghost.kind.name}", ghost.y in 0.0..maze.rows.toDouble())
        assertTrue("stalled ${ghost.kind.name}", ghost.dx != 0.0 || ghost.dy != 0.0)
      }
      assertTrue("ghost $tick vanished", ghosts.size == pack(maze).size)
    }
  }
  @Test
  fun `turns always land on a tile centre`() {
    val maze = maze()
    val random = Random(4)
    var ghost = TiltGhost.spawn(TiltGhostKind.PINKY, TiltCell(1, 1))
    var turns = 0
    repeat(400) {
      val before = ghost
      ghost = TiltGhostMovement.step(ghost, 0.05, maze, ball(), random)
      if (ghost.dx != before.dx || ghost.dy != before.dy) {
        turns++
        assertEquals(0.5, ghost.x - ghost.x.toInt(), 1e-9)
        assertEquals(0.5, ghost.y - ghost.y.toInt(), 1e-9)
      }
    }
    assertTrue("no turns were taken", turns > 0)
  }
  @Test
  fun `ghosts only reverse at dead ends`() {
    val maze = maze()
    val random = Random(5)
    var ghost = TiltGhost.spawn(TiltGhostKind.CLYDE, TiltCell(1, 1))
    repeat(400) {
      val before = ghost
      ghost = TiltGhostMovement.step(ghost, 0.05, maze, ball(), random)
      val turned = ghost.dx != before.dx || ghost.dy != before.dy
      if (turned && TiltStep(ghost.dx.toInt(), ghost.dy.toInt()).reverses(before)) {
        assertEquals("reversed in an open corridor", 1, openNeighbours(maze, before.cell()))
      }
    }
  }
  @Test
  fun `stepAll keeps the pack intact`() {
    val maze = maze()
    val ghosts = pack(maze)
    val moved = TiltGhostMovement.stepAll(ghosts, 0.05, maze, ball(), Random(6))
    assertEquals(ghosts.size, moved.size)
    assertEquals(ghosts.map { it.kind }, moved.map { it.kind })
  }
  @Test
  fun `catches uses the centre radius`() {
    val ghost = TiltGhost.spawn(TiltGhostKind.BLINKY, TiltCell(4, 4))
    assertTrue(TiltGhostMovement.catches(TiltBall(4.5, 4.5, 0.0, 0.0), ghost))
    assertTrue(TiltGhostMovement.catches(TiltBall(4.9, 4.5, 0.0, 0.0), ghost))
    assertFalse(TiltGhostMovement.catches(TiltBall(5.2, 4.5, 0.0, 0.0), ghost))
    assertFalse(TiltGhostMovement.catches(TiltBall(4.5, 6.0, 0.0, 0.0), ghost))
  }
  @Test
  fun `anyCatches reports the first ghost in range`() {
    val far = TiltGhost.spawn(TiltGhostKind.INKY, TiltCell(1, 1))
    val near = TiltGhost.spawn(TiltGhostKind.BLINKY, TiltCell(8, 8))
    val target = TiltBall(8.2, 8.4, 0.0, 0.0)
    assertSame(near, TiltGhostMovement.anyCatches(target, listOf(far, near)))
    assertNull(TiltGhostMovement.anyCatches(TiltBall(4.5, 4.5, 0.0, 0.0), listOf(far)))
    assertNull(TiltGhostMovement.anyCatches(TiltBall(4.5, 4.5, 0.0, 0.0), emptyList()))
  }
  @Test
  fun `distanceTo measures the centre gap`() {
    val ghost = TiltGhost.spawn(TiltGhostKind.BLINKY, TiltCell(2, 2))
    assertEquals(1.0, ghost.distanceTo(TiltBall(3.5, 2.5, 0.0, 0.0)), 1e-9)
    assertEquals(0.0, ghost.distanceTo(TiltBall(2.5, 2.5, 0.0, 0.0)), 1e-9)
  }
  private fun maze(): TiltMaze = TiltMaze.generate(11, 11, Random(99), 0.25)
  private fun ball(): TiltBall = TiltBall(5.5, 5.5, 0.0, 0.0)
  private fun pack(maze: TiltMaze): List<TiltGhost> =
    TiltGhostKind.entries.map { TiltGhost.spawn(it, TiltCell(1, 1)) }
  private fun openNeighbours(maze: TiltMaze, cell: TiltCell): Int =
    listOf(
      TiltStep(0, -1),
      TiltStep(0, 1),
      TiltStep(-1, 0),
      TiltStep(1, 0),
    ).count {
      val next = it.from(cell)
      maze.inBounds(next.column, next.row) && !maze.isWall(next.column, next.row)
    }
}