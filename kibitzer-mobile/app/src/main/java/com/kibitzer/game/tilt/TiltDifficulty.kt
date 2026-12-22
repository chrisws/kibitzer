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
/**
 * Tilt difficulty. Higher levels grow the maze; [braid] controls how many dead
 * ends are opened up, and [friction] how quickly the ball slows when the phone
 * is held level.
 *
 * [startingHealth] is the health the run begins with and [ghostCount] how many
 * ghosts patrol level one; both grow with the level.
 *
 * Pure data with no Android dependencies so it can be unit tested.
 */
enum class TiltDifficulty(
  val displayName: String,
  val blurb: String,
  val baseSize: Int,
  val growthPerLevel: Int,
  val maxSize: Int,
  val braid: Double,
  val friction: Double,
  val totalLevels: Int,
  val startingHealth: Int,
  val ghostCount: Int,
) {
  EASY(
    "Easy",
    "Small mazes, few dead ends, one ghost, a ball that settles quickly.",
    9,
    1,
    15,
    0.40,
    1.8,
    4,
    5,
    1,
  ),
  MEDIUM(
    "Medium",
    "Bigger mazes, more dead ends, two ghosts, a ball that keeps rolling.",
    11,
    2,
    19,
    0.25,
    1.4,
    6,
    4,
    2,
  ),
  HARD(
    "Hard",
    "Large mazes, few loops, three ghosts, a fast ball that is hard to stop.",
    13,
    2,
    23,
    0.12,
    1.1,
    8,
    3,
    3,
  ),
  ;
  /** Maze edge length in tiles for the given 1-based level. */
  fun sizeFor(level: Int): Int {
    val grown = baseSize + growthPerLevel * (level - 1).coerceAtLeast(0)
    return oddAtLeast(grown.coerceAtMost(maxSize))
  }
  /** Ghosts patrolling the given 1-based level, one added every two levels. */
  fun ghostCountFor(level: Int): Int {
    val grown = ghostCount + (level - 1).coerceAtLeast(0) / 2
    return grown.coerceAtMost(TiltGhostKind.entries.size)
  }
  /** Physics tuned for this difficulty. */
  fun physics(): TiltPhysicsConfig = TiltPhysicsConfig(friction = friction)
  companion object {
    val DEFAULT = EASY
    /** Case-insensitive lookup; unknown names fall back to [DEFAULT]. */
    fun fromName(name: String?): TiltDifficulty =
      entries.find { it.name.equals(name, ignoreCase = true) } ?: DEFAULT
    private fun oddAtLeast(value: Int): Int {
      val bounded = value.coerceAtLeast(3)
      return if (bounded % 2 == 0) bounded + 1 else bounded
    }
  }
}