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

package com.kibitzer.game.bb

import kotlin.random.Random

class Fleet {
  val ships = mutableListOf<Bug>()

  val isComplete: Boolean get() = ships.size == 4
  val unplacedIndices: List<Int>
    get() = (0..3).filter { idx -> ships.none { it.index == idx } }

  /**
   * Validate a manual (human) placement without committing.
   * Checks bounds and overlap only.
   * (Hot-zone and max-2-per-sector are AI-only rules — see canPlaceAi.)
   */
  fun canPlace(
    index: Int,
    sector: Int,
    left: Int,
    top: Int,
    setup: Int,
  ): Boolean {
    val w = BugSpec.width(setup)
    val h = BugSpec.height(setup)
    if (left + w > 10 || top + h > 10) return false

    val rc = Rect(left, top, left + w - 1, top + h - 1)
    for (s in ships) {
      if (s.sector != sector) continue
      val rcNext = Rect(s.left, s.top, s.left + s.width - 1, s.top + s.height - 1)
      if (rc.intersects(rcNext)) return false
    }
    return true
  }

  /**
   * Validate an AI placement without committing.
   * Checks bounds, overlap, hot-zone, and max-2-per-sector.
   * (Ported from C++ CFleet::OverlappedShip — AI-only constraints.)
   */
  fun canPlaceAi(
    index: Int,
    sector: Int,
    left: Int,
    top: Int,
    setup: Int,
  ): Boolean {
    if (!canPlace(index, sector, left, top, setup)) return false

    val w = BugSpec.width(setup)
    val h = BugSpec.height(setup)
    val rc = Rect(left, top, left + w - 1, top + h - 1)

    // Hot-zone avoidance (centre 2×2 for odd, 4×4 for even)
    val hotZone = if (index % 2 == 1) Rect(4, 4, 5, 5) else Rect(3, 3, 6, 6)
    if (rc.intersects(hotZone)) return false

    // Max 2 ships per sector
    if (ships.count { it.sector == sector } >= 2) return false
    return true
  }

  /**
   * Place a ship at the given position. Returns false if invalid.
   */
  fun placeBug(
    index: Int,
    sector: Int,
    left: Int,
    top: Int,
    setup: Int,
  ): Boolean {
    if (index !in 0..3 || ships.any { it.index == index }) return false
    if (!canPlace(index, sector, left, top, setup)) return false
    ships.add(Bug(index, sector, left, top, setup, BugSpec.lives(setup)))
    return true
  }

  /**
   * Remove a previously placed ship (re-drag during setup).
   */
  fun removeBug(index: Int) {
    ships.removeAll { it.index == index }
  }

  fun ptOverBug(
    sector: Int,
    x: Int,
    y: Int,
  ): Int {
    for (i in ships.indices) {
      val s = ships[i]
      if (s.sector == sector &&
        x in s.left until s.left + s.width &&
        y in s.top until s.top + s.height &&
        s.lives != 0
      ) {
        return i
      }
    }
    return -1
  }

  fun incomingFire(
    sector: Int,
    x: Int,
    y: Int,
  ): FireResult {
    val hitBug = ptOverBug(sector, x, y)
    if (hitBug == -1) return FireResult.Miss(sector, x, y)

    ships[hitBug].lives--
    if (ships[hitBug].lives == 0) {
      val remaining = ships.count { it.lives > 0 }
      return FireResult.Destroyed(
        sector,
        x,
        y,
        hitBug,
        ships[hitBug].setup,
        ships[hitBug].left,
        ships[hitBug].top,
        remaining,
      )
    }
    return FireResult.Hit(sector, x, y)
  }

  /**
   * Clear all ships (for game reset).
   */
  fun reset() {
    ships.clear()
  }

  /**
   * Serialize the fleet to a compact JSON string.
   */
  fun toJson(): String {
    val parts =
      ships.map { s ->
        """{"i":${s.index},"s":${s.sector},"l":${s.left},"t":${s.top},"w":${s.width},"h":${s.height},"lv":${s.lives}}"""
      }
    return """{"ships":[${parts.joinToString(", ")}]}"""
  }

  companion object {
    /**
     * Generate a fleet with all 4 ships randomly placed (for AI).
     * Uses canPlaceAi which enforces hot-zone and max-2-per-sector.
     */
    fun random(rng: Random): Fleet {
      val fleet = Fleet()
      for (i in 0..3) {
        val rotation = rng.nextInt(4)
        val setup = rotation * 4 + i
        var placed = false
        while (!placed) {
          val sector = rng.nextInt(3)
          val left = rng.nextInt(10 - BugSpec.width(setup))
          val top = rng.nextInt(10 - BugSpec.height(setup))
          if (fleet.canPlaceAi(i, sector, left, top, setup)) {
            fleet.ships.add(Bug(i, sector, left, top, setup, BugSpec.lives(setup)))
            placed = true
          }
        }
      }
      return fleet
    }
  }
}
