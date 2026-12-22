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
package com.kibitzer.game.lander

import kotlin.random.Random

/**
 * Game state for Lunar Lander.
 *
 * Manages the lander physics, scoring, and game status.
 */
enum class LanderStatus {
  FLYING,
  LANDED,
  CRASHED,
}

data class LanderSnapshot(
  val state: LanderState,
  val status: LanderStatus,
  val score: Int,
  val level: Int,
  val message: String,
)

class LanderGame(
  private val seed: Long = System.currentTimeMillis(),
) {
  private val random = Random(seed)
  private var state = LanderState()
  private var status = LanderStatus.FLYING
  private var score = 0
  private var level = 1
  private var message = ""

  fun snapshot(): LanderSnapshot {
    return LanderSnapshot(
      state = state,
      status = status,
      score = score,
      level = level,
      message = message,
    )
  }

  /**
   * Steps the game forward by [dt] seconds with the given [input].
   * Updates physics, checks for landing/crash, and updates score.
   */
  fun step(
    input: LanderInput,
    dt: Float,
  ) {
    if (status != LanderStatus.FLYING) return

    state = LanderPhysics.step(state, input, dt)

    // Check if landed on ground
    if (state.isOnGround) {
      if (LanderPhysics.isSafeLanding(state)) {
        status = LanderStatus.LANDED
        score += calculateScore()
        message = "Landed safely! +${score} points"
      } else {
        status = LanderStatus.CRASHED
        message = "Crashed! Speed: ${state.speed.toInt()} m/s, Angle: ${(state.angle * 180 / 3.14159).toInt()}°"
      }
    }
  }

  /**
   * Resets the game for a new level.
   * Places the lander at a random position at the top of the screen.
   */
  fun nextLevel() {
    val startX = random.nextFloat() * 20f - 10f // -10 to 10
    val startY = 50f // Start high up
    state =
      LanderState(
        x = startX,
        y = startY,
        vx = random.nextFloat() * 2f - 1f, // -1 to 1 m/s horizontal
        vy = 0f,
        angle = 0f,
        fuel = 100f,
      )
    status = LanderStatus.FLYING
    level++
    message = "Level $level"
  }

  /**
   * Resets the game completely.
   */
  fun reset() {
    state = LanderState()
    status = LanderStatus.FLYING
    score = 0
    level = 1
    message = ""
  }

  private fun calculateScore(): Int {
    // Base score for landing
    val baseScore = 100
    // Bonus for remaining fuel
    val fuelBonus = (state.fuel * 2).toInt()
    // Bonus for slow landing speed
    val speedBonus = ((LanderPhysics.MAX_SAFE_SPEED - state.speed) * 10).toInt()
    // Bonus for level
    val levelBonus = level * 50
    return baseScore + fuelBonus + speedBonus + levelBonus
  }
}