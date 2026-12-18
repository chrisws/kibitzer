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
) {
  EASY(
    "Easy",
    "Small mazes, few dead ends, a ball that settles quickly.",
    7,
    1,
    13,
    0.35,
    1.8,
    4,
  ),
  MEDIUM(
    "Medium",
    "Bigger mazes, more dead ends, a ball that keeps rolling.",
    9,
    2,
    17,
    0.20,
    1.4,
    6,
  ),
  HARD(
    "Hard",
    "Large mazes, few loops, a fast ball that is hard to stop.",
    11,
    2,
    21,
    0.10,
    1.1,
    8,
  ),
  ;
  /** Maze edge length in tiles for the given 1-based level. */
  fun sizeFor(level: Int): Int {
    val grown = baseSize + growthPerLevel * (level - 1).coerceAtLeast(0)
    return oddAtLeast(grown.coerceAtMost(maxSize))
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