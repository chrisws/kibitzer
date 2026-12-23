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

class ExplosionTest {
  @Test
  fun `spawn creates the requested number of particles at the origin`() {
    val particles = LanderExplosion.spawn(5f, 10f, seed = 1L, count = 20)
    assertEquals(20, particles.size)
    assertTrue(particles.all { it.x == 5f && it.y == 10f })
  }

  @Test
  fun `spawn is deterministic for a given seed`() {
    val a = LanderExplosion.spawn(0f, 0f, seed = 42L, count = 12)
    val b = LanderExplosion.spawn(0f, 0f, seed = 42L, count = 12)
    assertEquals(a, b)
  }

  @Test
  fun `different seeds produce different velocities`() {
    val a = LanderExplosion.spawn(0f, 0f, seed = 1L, count = 12)
    val b = LanderExplosion.spawn(0f, 0f, seed = 2L, count = 12)
    assertFalse(a.map { it.vx } == b.map { it.vx })
  }

  @Test
  fun `particles burst outward in many directions`() {
    val particles = LanderExplosion.spawn(0f, 0f, seed = 7L, count = 40)
    assertTrue(particles.any { it.vx > 0f })
    assertTrue(particles.any { it.vx < 0f })
    assertTrue(particles.any { it.vy > 0f })
    assertTrue(particles.any { it.vy < 0f })
  }

  @Test
  fun `step reduces life and moves particles`() {
    val particles = LanderExplosion.spawn(0f, 0f, seed = 3L, count = 10)
    val stepped = LanderExplosion.step(particles, dt = 0.05f)
    assertEquals(particles.size, stepped.size)
    assertTrue(stepped.all { it.life < particles.first().maxLife })
    assertTrue(stepped.any { it.x != 0f || it.y != 0f })
  }

  @Test
  fun `gravity pulls downward velocity down over time`() {
    val particles = LanderExplosion.spawn(0f, 0f, seed = 5L, count = 10)
    val before = particles.first().vy
    val after = LanderExplosion.step(particles, dt = 0.05f).first().vy
    assertTrue(after < before)
  }

  @Test
  fun `expired particles are removed`() {
    val particles = LanderExplosion.spawn(0f, 0f, seed = 9L, count = 8)
    // Step well past the longest possible life (0.45 + 0.95 = 1.4s).
    var cleared = particles
    repeat(40) { cleared = LanderExplosion.step(cleared, dt = 0.05f) }
    assertTrue(cleared.isEmpty())
  }
}