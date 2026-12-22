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
import kotlin.math.floor
import kotlin.math.hypot
/**
 * The pacman-style ghosts that patrol a level.
 *
 * Each kind differs by [speed] and by [chaseChance], the probability that it
 * picks the corridor step closest to the ball rather than wandering. Together
 * they give the pack a spread of personalities without any pathfinding.
 *
 * Pure data with no Android dependencies so movement can be unit tested.
 */
enum class TiltGhostKind(
  val displayName: String,
  val emoji: String,
  val speed: Double,
  val chaseChance: Double,
) {
  BLINKY("Blinky", "\uD83D\uDC7B", 2.4, 0.75),
  PINKY("Pinky", "\uD83D\uDC7E", 2.9, 0.45),
  INKY("Inky", "\uD83E\uDD16", 2.1, 0.25),
  CLYDE("Clyde", "\uD83D\uDC80", 1.7, 0.60),
  ;
  companion object {
    /** Ghost kinds cycle through the pack in order. */
    fun at(index: Int): TiltGhostKind = entries[index.mod(entries.size)]
  }
}
/** A ghost in tile units: its centre position plus a unit direction. */
data class TiltGhost(
  val kind: TiltGhostKind,
  val x: Double,
  val y: Double,
  val dx: Double,
  val dy: Double,
) {
  /** The tile the ghost centre currently sits in. */
  fun cell(): TiltCell = TiltCell(floor(x).toInt(), floor(y).toInt())
  fun distanceTo(ball: TiltBall): Double = hypot(ball.x - x, ball.y - y)
  /** Same ghost re-centred on [cell], keeping its direction. */
  fun copyAt(cell: TiltCell): TiltGhost =
    copy(x = cell.column + 0.5, y = cell.row + 0.5)
  fun facing(step: TiltStep): TiltGhost =
    copy(dx = step.dx.toDouble(), dy = step.dy.toDouble())
  companion object {
    /** A ghost parked at the centre of [cell], facing right. */
    fun spawn(kind: TiltGhostKind, cell: TiltCell): TiltGhost =
      TiltGhost(kind, cell.column + 0.5, cell.row + 0.5, 1.0, 0.0)
    /** Centre distance at which a ghost catches the ball. */
    const val CATCH_RADIUS = 0.55
  }
}
/** One of the four corridor steps a ghost can take. */
data class TiltStep(val dx: Int, val dy: Int) {
  /** True when this step undoes [ghost]'s current direction. */
  fun reverses(ghost: TiltGhost): Boolean =
    dx.toDouble() == -ghost.dx && dy.toDouble() == -ghost.dy
  fun from(cell: TiltCell): TiltCell = TiltCell(cell.column + dx, cell.row + dy)
}
/**
 * Moves ghosts along open corridors.
 *
 * A ghost travels continuously in its current direction. When the next position
 * would be inside a wall it snaps back to the centre of the tile it is leaving
 * and turns. Turning never reverses unless the tile is a dead end, so ghosts
 * patrol corridors the way pacman ghosts do rather than bouncing in place.
 *
 * [chaseChance] decides whether a turn is greedy (step closest to the ball) or
 * random, which is what makes each [TiltGhostKind] feel different.
 */
object TiltGhostMovement {
  private val STEPS = listOf(
    TiltStep(0, -1),
    TiltStep(0, 1),
    TiltStep(-1, 0),
    TiltStep(1, 0),
  )
  /** Advance every ghost by [dt] seconds. */
  fun stepAll(
    ghosts: List<TiltGhost>,
    dt: Double,
    maze: TiltMaze,
    ball: TiltBall,
    random: Random,
  ): List<TiltGhost> = ghosts.map { step(it, dt, maze, ball, random) }
  /** Advance one ghost by [dt] seconds, turning at walls. */
  fun step(
    ghost: TiltGhost,
    dt: Double,
    maze: TiltMaze,
    ball: TiltBall,
    random: Random,
  ): TiltGhost {
    val safeDt = dt.coerceIn(0.0, TiltPhysics.MAX_STEP)
    if (safeDt <= 0.0) {
      return ghost
    }
    val origin = ghost.cell()
    val x = ghost.x + ghost.dx * ghost.kind.speed * safeDt
    val y = ghost.y + ghost.dy * ghost.kind.speed * safeDt
    if (isOpenPoint(x, y, maze)) {
      return ghost.copy(x = x, y = y)
    }
    return turn(ghost, origin, maze, ball, random)
  }
  /** True when a ghost is close enough to catch the ball. */
  fun catches(ball: TiltBall, ghost: TiltGhost): Boolean =
    ghost.distanceTo(ball) < TiltGhost.CATCH_RADIUS
  /** True when any ghost in [ghosts] has caught [ball]. */
  fun anyCatches(ball: TiltBall, ghosts: List<TiltGhost>): TiltGhost? =
    ghosts.firstOrNull { catches(ball, it) }
  /** Snap to the tile centre and pick a new direction from there. */
  private fun turn(
    ghost: TiltGhost,
    origin: TiltCell,
    maze: TiltMaze,
    ball: TiltBall,
    random: Random,
  ): TiltGhost {
    val options = STEPS.filter { isOpen(it.from(origin).column, it.from(origin).row, maze) }
    if (options.isEmpty()) {
      return ghost.copyAt(origin)
    }
    val forward = options.filterNot { it.reverses(ghost) }
    val choices = if (forward.isEmpty()) options else forward
    val step = if (random.nextDouble() < ghost.kind.chaseChance) {
      chase(choices, origin, ball)
    } else {
      choices[random.nextInt(choices.size)]
    }
    return ghost.copyAt(origin).facing(step)
  }
  /** The option whose destination tile is closest to the ball's tile. */
  private fun chase(options: List<TiltStep>, from: TiltCell, ball: TiltBall): TiltStep {
    val target = TiltCell(floor(ball.x).toInt(), floor(ball.y).toInt())
    return options.minByOrNull { option ->
      val next = option.from(from)
      abs(next.column - target.column) + abs(next.row - target.row)
    } ?: options.first()
  }
  private fun isOpen(column: Int, row: Int, maze: TiltMaze): Boolean =
    maze.inBounds(column, row) && !maze.isWall(column, row)
  /** True when the tile under the point ([x], [y]) is open floor. */
  private fun isOpenPoint(x: Double, y: Double, maze: TiltMaze): Boolean =
    isOpen(floor(x).toInt(), floor(y).toInt(), maze)
}