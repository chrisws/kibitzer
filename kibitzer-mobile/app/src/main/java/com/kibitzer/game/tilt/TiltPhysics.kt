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
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
/** A ball in tile units. Position is the centre, velocity is tiles per second. */
data class TiltBall(val x: Double, val y: Double, val vx: Double, val vy: Double)
/** A tilt reading in screen space; each component is clamped to -1..1. */
data class TiltVector(val x: Double, val y: Double) {
  companion object {
    val ZERO = TiltVector(0.0, 0.0)
  }
}
/** Tunables for one [TiltPhysics.step]. */
data class TiltPhysicsConfig(
  val acceleration: Double = 9.0,
  val friction: Double = 1.4,
  val maxSpeed: Double = 7.0,
  val bounce: Double = 0.25,
  val radius: Double = 0.34,
)
/**
 * Deterministic ball physics: accelerate from the tilt, apply friction, cap the
 * speed, then move one axis at a time and push the ball out of any wall it
 * overlaps. Axis-separated resolution keeps the ball from sticking in corners.
 *
 * Velocity is in tiles per second, so every displacement is scaled by [dt]. The
 * speed cap combined with [MAX_STEP] guarantees the ball moves less than one tile
 * per step, so it can never tunnel through a wall.
 */
object TiltPhysics {
  /** Largest time step accepted, in seconds. */
  const val MAX_STEP = 0.05
  private const val EPSILON = 1e-6
  fun step(
    ball: TiltBall,
    tilt: TiltVector,
    dt: Double,
    maze: TiltMaze,
    config: TiltPhysicsConfig = TiltPhysicsConfig(),
  ): TiltBall {
    val safeDt = dt.coerceIn(0.0, MAX_STEP)
    if (safeDt <= 0.0) {
      return ball
    }
    val accelerated = accelerate(ball, tilt, safeDt, config)
    val horizontal = moveHorizontal(accelerated, safeDt, maze, config)
    return moveVertical(horizontal, safeDt, maze, config)
  }
  /** True when the ball centre sits inside the given tile. */
  fun isInTile(ball: TiltBall, cell: TiltCell): Boolean =
    floor(ball.x).toInt() == cell.column && floor(ball.y).toInt() == cell.row
  private fun accelerate(
    ball: TiltBall,
    tilt: TiltVector,
    dt: Double,
    config: TiltPhysicsConfig,
  ): TiltBall {
    var vx = ball.vx + tilt.x * config.acceleration * dt
    var vy = ball.vy + tilt.y * config.acceleration * dt
    val damping = exp(-config.friction * dt)
    vx *= damping
    vy *= damping
    val speed = hypot(vx, vy)
    if (speed > config.maxSpeed && speed > 0.0) {
      val scale = config.maxSpeed / speed
      vx *= scale
      vy *= scale
    }
    return TiltBall(ball.x, ball.y, vx, vy)
  }
  private fun moveHorizontal(
    ball: TiltBall,
    dt: Double,
    maze: TiltMaze,
    config: TiltPhysicsConfig,
  ): TiltBall {
    val delta = ball.vx * dt
    if (delta == 0.0) {
      return ball
    }
    val x = ball.x + delta
    val radius = config.radius
    var resolved = x
    var velocity = ball.vx
    for (column in span(x, radius)) {
      if (hitsWallColumn(column, ball.y, radius, maze)) {
        resolved = if (delta > 0.0) column - radius - EPSILON else column + 1.0 + radius + EPSILON
        velocity = -velocity * config.bounce
        break
      }
    }
    return TiltBall(resolved, ball.y, velocity, ball.vy)
  }
  private fun moveVertical(
    ball: TiltBall,
    dt: Double,
    maze: TiltMaze,
    config: TiltPhysicsConfig,
  ): TiltBall {
    val delta = ball.vy * dt
    if (delta == 0.0) {
      return ball
    }
    val y = ball.y + delta
    val radius = config.radius
    var resolved = y
    var velocity = ball.vy
    for (row in span(y, radius)) {
      if (hitsWallRow(row, ball.x, radius, maze)) {
        resolved = if (delta > 0.0) row - radius - EPSILON else row + 1.0 + radius + EPSILON
        velocity = -velocity * config.bounce
        break
      }
    }
    return TiltBall(ball.x, resolved, ball.vx, velocity)
  }
  /** Tiles overlapped by a ball of the given radius centred on [center]. */
  private fun span(center: Double, radius: Double): IntRange {
    val from = floor(center - radius).toInt()
    val to = floor(center + radius).toInt()
    return if (from <= to) from..to else to..from
  }
  private fun hitsWallColumn(column: Int, y: Double, radius: Double, maze: TiltMaze): Boolean {
    for (row in span(y, radius)) {
      if (maze.isWall(column, row)) {
        return true
      }
    }
    return false
  }
  private fun hitsWallRow(row: Int, x: Double, radius: Double, maze: TiltMaze): Boolean {
    for (column in span(x, radius)) {
      if (maze.isWall(column, row)) {
        return true
      }
    }
    return false
  }
}