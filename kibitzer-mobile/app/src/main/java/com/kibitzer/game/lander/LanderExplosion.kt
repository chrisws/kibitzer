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
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * A single fire particle from a lander explosion, in world space.
 *
 * [heat] is 0..1 and drives the fire colour: 1 is white-hot, 0 is deep red.
 * It cools as [life] runs out.
 */
data class ExplosionParticle(
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val life: Float,
  val maxLife: Float,
  val size: Float,
  val heat: Float,
)

/**
 * Pure particle system for the crash explosion.
 *
 * [spawn] is deterministic for a given seed so it can be unit tested; the
 * screen feeds it a time-based seed for variety. Particles expand radially,
 * are slowed by drag, pulled down by gravity, and are removed once their life
 * expires.
 */
object LanderExplosion {
  const val PARTICLE_COUNT = 56
  const val GRAVITY = -16f
  const val DRAG = 0.965f
  const val MAX_STEP = 0.05f

  /** Creates [count] particles bursting outward from ([x], [y]). */
  fun spawn(
    x: Float,
    y: Float,
    seed: Long,
    count: Int = PARTICLE_COUNT,
  ): List<ExplosionParticle> {
    val random = Random(seed)
    return (0 until count).map {
      val angle = random.nextFloat() * 2f * PI.toFloat()
      val speed = 3f + random.nextFloat() * 18f
      val life = 0.45f + random.nextFloat() * 0.95f
      ExplosionParticle(
        x = x,
        y = y,
        vx = cos(angle) * speed,
        vy = sin(angle) * speed + 3f,
        life = life,
        maxLife = life,
        size = 0.6f + random.nextFloat() * 1.4f,
        heat = 0.55f + random.nextFloat() * 0.45f,
      )
    }
  }

  /** Advances every particle by [dt] seconds, dropping the expired ones. */
  fun step(
    particles: List<ExplosionParticle>,
    dt: Float,
  ): List<ExplosionParticle> {
    val clamped = dt.coerceIn(0f, MAX_STEP)
    return particles.mapNotNull { p ->
      val life = p.life - clamped
      if (life <= 0f) {
        return@mapNotNull null
      }
      val vx = p.vx * DRAG
      val vy = p.vy * DRAG + GRAVITY * clamped
      p.copy(
        x = p.x + vx * clamped,
        y = p.y + vy * clamped,
        vx = vx,
        vy = vy,
        life = life,
      )
    }
  }
}