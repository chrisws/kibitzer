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

import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Live state of the lander.
 *
 * [angle] is radians from upright, positive tilting right. [thrustDirX] and
 * [thrustDirY] hold the unit direction of the last applied thrust so the
 * renderer can aim the exhaust plume opposite to it.
 */
data class LanderState(
  val x: Float = 0f,
  val y: Float = 0f,
  val vx: Float = 0f,
  val vy: Float = 0f,
  val angle: Float = 0f,
  val fuel: Float = 100f,
  val thrusting: Boolean = false,
  val thrustDirX: Float = 0f,
  val thrustDirY: Float = 0f,
  val grounded: Boolean = false,
  val impactSpeed: Float = 0f,
  val impactTilt: Float = 0f,
) {
  val speed: Float get() = sqrt(vx * vx + vy * vy)
}

/**
 * Thrust is requested as a world-space direction with magnitude 0..1,
 * produced by dragging on the screen.
 */
data class LanderInput(
  val thrustX: Float = 0f,
  val thrustY: Float = 0f,
)

object LanderPhysics {
  const val GRAVITY = -9.81f // m/s², negative is down
  const val THRUST_POWER = 22f // m/s² at full deflection
  const val FUEL_CONSUMPTION = 12f // per second at full deflection
  const val MAX_STEP = 0.05f // seconds

  const val LANDER_WIDTH = 2f
  const val LANDER_HEIGHT = 2f

  // Safe landing thresholds
  const val MAX_SAFE_SPEED = 5f // m/s
  const val MAX_SAFE_TILT = 0.2f // radians (~11 degrees)

  /** Minimum drag magnitude treated as "no thrust". */
  const val THRUST_DEADZONE = 0.05f

  /**
   * Steps the simulation forward by [dt] seconds.
   *
   * Gravity always acts. Thrust accelerates along the requested direction,
   * and the airframe swings to face it. Contact is tested against the terrain
   * height beneath the lander, and the impact velocity is captured before it
   * is zeroed so the outcome can be judged afterwards.
   */
  fun step(
    state: LanderState,
    input: LanderInput,
    dt: Float,
    terrain: LanderTerrain,
  ): LanderState {
    val clampedDt = dt.coerceIn(0f, MAX_STEP)
    var vx = state.vx
    var vy = state.vy
    var fuel = state.fuel
    var angle = state.angle
    var thrusting = false
    var dirX = 0f
    var dirY = 0f

    // Gravity is always active.
    vy += GRAVITY * clampedDt

    val requested = sqrt(input.thrustX * input.thrustX + input.thrustY * input.thrustY)
    if (requested > THRUST_DEADZONE && fuel > 0f) {
      val magnitude = min(1f, requested)
      thrusting = true
      // Normalise by the true magnitude so the direction is always a unit
      // vector, even if a caller passes a vector longer than 1.
      dirX = input.thrustX / requested
      dirY = input.thrustY / requested
      fuel = (fuel - FUEL_CONSUMPTION * magnitude * clampedDt).coerceAtLeast(0f)
      vx += dirX * THRUST_POWER * magnitude * clampedDt
      vy += dirY * THRUST_POWER * magnitude * clampedDt
      // Swing the airframe to face the thrust direction.
      angle = atan2(dirX, dirY)
    }

    var x = state.x + vx * clampedDt
    var y = state.y + vy * clampedDt

    var grounded = state.grounded
    var impactSpeed = state.impactSpeed
    var impactTilt = state.impactTilt

    val groundY = terrain.heightAt(x) + LANDER_HEIGHT / 2f
    if (y <= groundY) {
      impactSpeed = sqrt(vx * vx + vy * vy)
      impactTilt = atan2(kotlin.math.abs(vx), kotlin.math.abs(vy) + 0.0001f)
      y = groundY
      grounded = true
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
      thrustDirX = dirX,
      thrustDirY = dirY,
      grounded = grounded,
      impactSpeed = impactSpeed,
      impactTilt = impactTilt,
    )
  }

  /** True when the touchdown was gentle and level enough to survive. */
  fun isSafeLanding(state: LanderState): Boolean {
    return state.impactSpeed <= MAX_SAFE_SPEED && state.impactTilt <= MAX_SAFE_TILT
  }

  /** True when the touchdown exceeded safe limits. */
  fun isCrash(state: LanderState): Boolean {
    return !isSafeLanding(state)
  }
}