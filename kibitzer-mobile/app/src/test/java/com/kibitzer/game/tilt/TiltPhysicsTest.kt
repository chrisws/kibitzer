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
import kotlin.math.floor
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class TiltPhysicsTest {
  /** 7x3 board with a single open corridor along the middle row. */
  private fun corridor(): TiltMaze {
    val columns = 7
    val rows = 3
    val tiles = BooleanArray(columns * rows) { true }
    for (column in 0 until columns) {
      tiles[rows / 2 * columns + column] = false
    }
    return TiltMaze(columns, rows, tiles)
  }
  @Test
  fun `zero dt leaves the ball unchanged`() {
    val ball = TiltBall(1.5, 1.5, 1.0, 0.0)
    assertEquals(ball, TiltPhysics.step(ball, TiltVector(1.0, 0.0), 0.0, corridor()))
  }
  @Test
  fun `negative dt leaves the ball unchanged`() {
    val ball = TiltBall(1.5, 1.5, 1.0, 0.0)
    assertEquals(ball, TiltPhysics.step(ball, TiltVector(1.0, 0.0), -1.0, corridor()))
  }
  @Test
  fun `no tilt and no velocity keeps the ball still`() {
    val stepped = TiltPhysics.step(
      TiltBall(1.5, 1.5, 0.0, 0.0),
      TiltVector.ZERO,
      TiltPhysics.MAX_STEP,
      corridor(),
    )
    assertEquals(1.5, stepped.x, 1e-9)
    assertEquals(1.5, stepped.y, 1e-9)
  }
  @Test
  fun `tilt accelerates the ball`() {
    val stepped = TiltPhysics.step(
      TiltBall(1.5, 1.5, 0.0, 0.0),
      TiltVector(1.0, 0.0),
      TiltPhysics.MAX_STEP,
      corridor(),
    )
    assertTrue(stepped.vx > 0.0)
    assertTrue(stepped.x > 1.5)
  }
  @Test
  fun `speed is capped`() {
    val config = TiltPhysicsConfig()
    var ball = TiltBall(1.5, 1.5, 0.0, 0.0)
    for (step in 0 until 200) {
      ball = TiltPhysics.step(
        ball,
        TiltVector(1.0, 0.0),
        TiltPhysics.MAX_STEP,
        corridor(),
        config,
      )
      assertTrue(hypot(ball.vx, ball.vy) <= config.maxSpeed + 1e-9)
    }
  }
  @Test
  fun `ball bounces off a wall`() {
    val stepped = TiltPhysics.step(
      TiltBall(6.5, 1.5, 5.0, 0.0),
      TiltVector.ZERO,
      TiltPhysics.MAX_STEP,
      corridor(),
    )
    assertTrue(stepped.vx < 0.0)
    assertTrue(stepped.x < 6.7)
  }
  @Test
  fun `ball never ends a step inside a wall`() {
    val maze = TiltMaze.generate(11, 11, Random(13))
    val config = TiltPhysicsConfig()
    val tilts = listOf(
      TiltVector(1.0, 0.0),
      TiltVector(-1.0, 0.0),
      TiltVector(0.0, 1.0),
      TiltVector(0.0, -1.0),
      TiltVector(1.0, 1.0),
      TiltVector(-1.0, -1.0),
    )
    var ball = TiltBall(1.5, 1.5, 0.0, 0.0)
    for (step in 0 until 500) {
      ball = TiltPhysics.step(
        ball,
        tilts[step % tilts.size],
        TiltPhysics.MAX_STEP,
        maze,
        config,
      )
      val column = floor(ball.x).toInt()
      val row = floor(ball.y).toInt()
      assertFalse("ball entered a wall at ($column, $row)", maze.isWall(column, row))
    }
  }
  @Test
  fun `isInTile uses the floor of the centre`() {
    assertTrue(TiltPhysics.isInTile(TiltBall(1.5, 1.5, 0.0, 0.0), TiltCell(1, 1)))
    assertTrue(TiltPhysics.isInTile(TiltBall(2.0, 2.0, 0.0, 0.0), TiltCell(2, 2)))
    assertFalse(TiltPhysics.isInTile(TiltBall(1.5, 1.5, 0.0, 0.0), TiltCell(2, 1)))
  }
}