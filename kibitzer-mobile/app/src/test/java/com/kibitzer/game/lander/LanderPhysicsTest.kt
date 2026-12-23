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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class LanderPhysicsTest {
  private val terrain = LanderTerrain(7L)
  private val dt = LanderPhysics.MAX_STEP
  private val gravityStep = LanderPhysics.GRAVITY * dt

  /** A start point far above any terrain so contact cannot interfere. */
  private fun airborne(
    fuel: Float = 100f,
    angle: Float = 0f,
  ) = LanderState(x = 0f, y = 500f, fuel = fuel, angle = angle)

  @Test
  fun `speed is the magnitude of velocity`() {
    assertEquals(5f, LanderState(vx = 3f, vy = 4f).speed, 0.0001f)
    assertEquals(0f, LanderState().speed, 0.0001f)
  }

  @Test
  fun `gravity accelerates downward with no thrust`() {
    val next = LanderPhysics.step(airborne(), LanderInput(), dt, terrain)
    assertEquals(gravityStep, next.vy, 0.0001f)
    assertEquals(500f + gravityStep * dt, next.y, 0.0001f)
    assertFalse(next.grounded)
    assertFalse(next.thrusting)
    assertEquals(100f, next.fuel, 0.0001f)
  }

  @Test
  fun `upward thrust overcomes gravity`() {
    val next = LanderPhysics.step(airborne(), LanderInput(thrustY = 1f), dt, terrain)
    assertEquals(gravityStep + LanderPhysics.THRUST_POWER * dt, next.vy, 0.0001f)
    assertTrue(next.thrusting)
    assertEquals(0f, next.angle, 0.0001f)
  }

  @Test
  fun `thrust consumes fuel`() {
    val next = LanderPhysics.step(airborne(), LanderInput(thrustY = 1f), dt, terrain)
    assertEquals(100f - LanderPhysics.FUEL_CONSUMPTION * dt, next.fuel, 0.0001f)
  }

  @Test
  fun `half deflection consumes half the fuel`() {
    val next = LanderPhysics.step(airborne(), LanderInput(thrustY = 0.5f), dt, terrain)
    assertEquals(100f - LanderPhysics.FUEL_CONSUMPTION * 0.5f * dt, next.fuel, 0.0001f)
  }

  @Test
  fun `sideways thrust swings the airframe to face it`() {
    val next = LanderPhysics.step(airborne(), LanderInput(thrustX = 1f), dt, terrain)
    assertEquals((PI / 2).toFloat(), next.angle, 0.0001f)
    assertEquals(LanderPhysics.THRUST_POWER * dt, next.vx, 0.0001f)
    assertEquals(gravityStep, next.vy, 0.0001f)
  }

  @Test
  fun `thrust direction is normalised to a unit vector`() {
    // A 3-4-5 vector is longer than 1; the direction must still be unit length.
    val next = LanderPhysics.step(airborne(), LanderInput(thrustX = 3f, thrustY = 4f), dt, terrain)
    assertEquals(0.6f, next.thrustDirX, 0.0001f)
    assertEquals(0.8f, next.thrustDirY, 0.0001f)
    assertEquals(100f - LanderPhysics.FUEL_CONSUMPTION * dt, next.fuel, 0.0001f)
  }

  @Test
  fun `drag below the deadzone produces no thrust`() {
    val next = LanderPhysics.step(airborne(angle = 0.3f), LanderInput(thrustX = 0.03f), dt, terrain)
    assertFalse(next.thrusting)
    assertEquals(100f, next.fuel, 0.0001f)
    assertEquals(0.3f, next.angle, 0.0001f)
    assertEquals(gravityStep, next.vy, 0.0001f)
  }

  @Test
  fun `empty fuel blocks thrust`() {
    val next = LanderPhysics.step(airborne(fuel = 0f), LanderInput(thrustY = 1f), dt, terrain)
    assertFalse(next.thrusting)
    assertEquals(0f, next.fuel, 0.0001f)
    assertEquals(gravityStep, next.vy, 0.0001f)
  }

  @Test
  fun `dt is clamped to the maximum step`() {
    val next = LanderPhysics.step(airborne(), LanderInput(), 10f, terrain)
    assertEquals(gravityStep, next.vy, 0.0001f)
  }

  @Test
  fun `horizontal thrust moves the lander sideways`() {
    val next = LanderPhysics.step(airborne(), LanderInput(thrustX = 1f), dt, terrain)
    assertEquals(LanderPhysics.THRUST_POWER * dt * dt, next.x, 0.0001f)
  }

  @Test
  fun `lander comes to rest on the terrain`() {
    var state = airborne()
    var steps = 0
    while (!state.grounded && steps < 400) {
      state = LanderPhysics.step(state, LanderInput(), dt, terrain)
      steps++
    }
    assertTrue("lander never touched down", state.grounded)
    val groundY = terrain.heightAt(state.x) + LanderPhysics.LANDER_HEIGHT / 2f
    assertEquals(groundY, state.y, 0.001f)
    assertEquals(0f, state.vx, 0.0001f)
    assertEquals(0f, state.vy, 0.0001f)
    assertTrue("impact speed was not captured", state.impactSpeed > 0f)
  }

  @Test
  fun `gentle level touchdown is safe`() {
    val state = LanderState(impactSpeed = 3f, impactTilt = 0.1f)
    assertTrue(LanderPhysics.isSafeLanding(state))
    assertFalse(LanderPhysics.isCrash(state))
  }

  @Test
  fun `excessive speed crashes`() {
    assertTrue(LanderPhysics.isCrash(LanderState(impactSpeed = 20f, impactTilt = 0f)))
  }

  @Test
  fun `excessive tilt crashes`() {
    assertTrue(LanderPhysics.isCrash(LanderState(impactSpeed = 1f, impactTilt = 1f)))
  }

  @Test
  fun `safe thresholds are inclusive`() {
    val state =
      LanderState(
        impactSpeed = LanderPhysics.MAX_SAFE_SPEED,
        impactTilt = LanderPhysics.MAX_SAFE_TILT,
      )
    assertTrue(LanderPhysics.isSafeLanding(state))
  }

  @Test
  fun `game spawns above the surface and flying`() {
    val game = LanderGame(1234L)
    val snapshot = game.snapshot()
    assertEquals(LanderStatus.FLYING, snapshot.status)
    assertEquals(100f, snapshot.state.fuel, 0.0001f)
    assertTrue(snapshot.state.y > game.terrainHeightAt(snapshot.state.x))
  }

  @Test
  fun `an uncontrolled fall crashes`() {
    val game = LanderGame(1234L)
    var steps = 0
    while (game.snapshot().status == LanderStatus.FLYING && steps < 2000) {
      game.step(LanderInput(), dt)
      steps++
    }
    assertEquals(LanderStatus.CRASHED, game.snapshot().status)
    assertTrue(game.snapshot().state.grounded)
  }

  @Test
  fun `stepping a resolved game is a no-op`() {
    val game = LanderGame(1234L)
    var steps = 0
    while (game.snapshot().status == LanderStatus.FLYING && steps < 2000) {
      game.step(LanderInput(), dt)
      steps++
    }
    val before = game.snapshot()
    game.step(LanderInput(thrustY = 1f), dt)
    val after = game.snapshot()
    assertEquals(before.state, after.state)
    assertEquals(before.status, after.status)
    assertEquals(before.score, after.score)
  }

  @Test
  fun `next level resets flight and increments level`() {
    val game = LanderGame(1234L)
    game.nextLevel()
    val snapshot = game.snapshot()
    assertEquals(2, snapshot.level)
    assertEquals(LanderStatus.FLYING, snapshot.status)
    assertEquals(100f, snapshot.state.fuel, 0.0001f)
  }

  @Test
  fun `reset clears score and level`() {
    val game = LanderGame(1234L)
    game.nextLevel()
    game.reset()
    val snapshot = game.snapshot()
    assertEquals(1, snapshot.level)
    assertEquals(0, snapshot.score)
    assertEquals(LanderStatus.FLYING, snapshot.status)
  }
}