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

import kotlin.math.PI
import kotlin.random.Random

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

/**
 * Lunar Lander game state: physics, scoring, and outcome.
 *
 * Owns the terrain so the renderer and the physics always agree on where the
 * surface is.
 */
class LanderGame(
  private val seed: Long = System.currentTimeMillis(),
) {
  private val random = Random(seed)
  private val terrain = LanderTerrain(seed)
  private var state = LanderState()
  private var status = LanderStatus.FLYING
  private var score = 0
  private var level = 1
  private var message = ""

  init {
    spawn()
  }

  fun snapshot(): LanderSnapshot {
    return LanderSnapshot(
      state = state,
      status = status,
      score = score,
      level = level,
      message = message,
    )
  }

  /** Surface height beneath world X, for rendering. */
  fun terrainHeightAt(x: Float): Float {
    return terrain.heightAt(x)
  }

  /**
   * Steps the game forward by [dt] seconds with the given [input].
   * Judges the outcome once the legs touch down.
   */
  fun step(
    input: LanderInput,
    dt: Float,
  ) {
    if (status != LanderStatus.FLYING) {
      return
    }

    state = LanderPhysics.step(state, input, dt, terrain)

    if (state.grounded) {
      // Thrusters cut out the moment the legs touch down.
      state = state.copy(thrusting = false, thrustDirX = 0f, thrustDirY = 0f)
      if (LanderPhysics.isSafeLanding(state)) {
        status = LanderStatus.LANDED
        score += calculateScore()
        message = "Landed safely! +${calculateScore()} points"
      } else {
        status = LanderStatus.CRASHED
        message =
          "Crashed! ${state.impactSpeed.toInt()} m/s, " +
            "${(state.impactTilt * 180 / PI).toInt()}° tilt"
      }
    }
  }

  /** Spawns the lander high above the surface at a random X. */
  private fun spawn() {
    val startX = random.nextFloat() * 40f - 20f
    state =
      LanderState(
        x = startX,
        y = terrain.heightAt(startX) + 45f,
        vx = random.nextFloat() * 2f - 1f,
        vy = 0f,
        fuel = 100f,
      )
  }

  /** Resets for a new level. */
  fun nextLevel() {
    spawn()
    status = LanderStatus.FLYING
    level++
    message = "Level $level"
  }

  /** Resets the game completely. */
  fun reset() {
    spawn()
    status = LanderStatus.FLYING
    score = 0
    level = 1
    message = ""
  }

  private fun calculateScore(): Int {
    val baseScore = 100
    val fuelBonus = (state.fuel * 2).toInt()
    val speedBonus = ((LanderPhysics.MAX_SAFE_SPEED - state.impactSpeed) * 10).toInt()
    val levelBonus = level * 50
    return baseScore + fuelBonus + speedBonus + levelBonus
  }
}