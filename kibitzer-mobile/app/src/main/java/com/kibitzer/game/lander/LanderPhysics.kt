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

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Physics simulation for the Lunar Lander.
 *
 * The lander has position (x, y), velocity (vx, vy), and rotation angle.
 * Gravity pulls downward, thrust accelerates in the direction the lander faces.
 */
data class LanderState(
  val x: Float = 0f,
  val y: Float = 0f,
  val vx: Float = 0f,
  val vy: Float = 0f,
  val angle: Float = 0f, // radians, 0 = pointing up
  val fuel: Float = 100f,
  val thrusting: Boolean = false,
  val rotatingLeft: Boolean = false,
  val rotatingRight: Boolean = false,
) {
  val speed: Float get() = sqrt(vx * vx + vy * vy)
  val isOnGround: Boolean get() = y <= LanderPhysics.GROUND_Y + LanderPhysics.LANDER_HEIGHT / 2
}

data class LanderInput(
  val thrust: Boolean = false,
  val rotateLeft: Boolean = false,
  val rotateRight: Boolean = false,
)

object LanderPhysics {
  const val GRAVITY = -9.81f // m/s² (negative = downward)
  const val THRUST_POWER = 15f // m/s²
  const val ROTATION_SPEED = 2f // rad/s
  const val FUEL_CONSUMPTION = 10f // per second
  const val MAX_STEP = 0.1f // seconds

  const val GROUND_Y = 0f
  const val LANDER_WIDTH = 2f
  const val LANDER_HEIGHT = 2f

  // Safe landing thresholds
  const val MAX_SAFE_SPEED = 5f // m/s
  const val MAX_SAFE_ANGLE = 0.2f // radians (~11 degrees)

  /**
   * Steps the physics simulation forward by [dt] seconds.
   * Returns the new state after applying gravity, thrust, and rotation.
   */
  fun step(
    state: LanderState,
    input: LanderInput,
    dt: Float,
  ): LanderState {
    val clampedDt = dt.coerceIn(0f, MAX_STEP)
    var x = state.x
    var y = state.y
    var vx = state.vx
    var vy = state.vy
    var angle = state.angle
    var fuel = state.fuel
    var thrusting = false
    var rotatingLeft = false
    var rotatingRight = false

    // Apply gravity
    vy += GRAVITY * clampedDt

    // Apply thrust
    if (input.thrust && fuel > 0) {
      thrusting = true
      fuel = (fuel - FUEL_CONSUMPTION * clampedDt).coerceAtLeast(0f)
      // Thrust in the direction the lander is facing
      // angle 0 = up, so thrust is (sin(angle), cos(angle))
      vx += sin(angle) * THRUST_POWER * clampedDt
      vy += cos(angle) * THRUST_POWER * clampedDt
    }

    // Apply rotation
    if (input.rotateLeft) {
      rotatingLeft = true
      angle += ROTATION_SPEED * clampedDt
    }
    if (input.rotateRight) {
      rotatingRight = true
      angle -= ROTATION_SPEED * clampedDt
    }

    // Update position
    x += vx * clampedDt
    y += vy * clampedDt

    // Ground collision
    if (y <= GROUND_Y + LANDER_HEIGHT / 2) {
      y = GROUND_Y + LANDER_HEIGHT / 2
      vx = 0f
      vy = 0f
    }

    return LanderState(
      x = x,
      y = y,
      vx = vx,
      vy = vy,
      angle = angle,
      fuel = fuel,
      thrusting = thrusting,
      rotatingLeft = rotatingLeft,
      rotatingRight = rotatingRight,
    )
  }

  /**
   * Checks if the landing was successful.
   * Returns true if speed and angle are within safe limits.
   */
  fun isSafeLanding(state: LanderState): Boolean {
    return state.speed <= MAX_SAFE_SPEED && abs(state.angle) <= MAX_SAFE_ANGLE
  }

  /**
   * Checks if the lander crashed.
   * Returns true if speed or angle exceeded safe limits on impact.
   */
  fun isCrash(state: LanderState): Boolean {
    return !isSafeLanding(state)
  }
}