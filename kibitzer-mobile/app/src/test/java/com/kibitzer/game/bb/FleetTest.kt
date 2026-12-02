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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FleetTest {
  @Test
  fun `canPlace valid position`() {
    val fleet = Fleet()
    assertTrue(fleet.canPlace(0, 0, 0, 0, 0))
  }

  @Test
  fun `canPlace rejects out of bounds`() {
    val fleet = Fleet()
    // Ship 0 setup 0 = 3×3, so left+3 > 10 when left >= 8
    assertFalse(fleet.canPlace(0, 0, 8, 0, 0))
    assertFalse(fleet.canPlace(0, 0, 0, 8, 0))
  }

  @Test
  fun `canPlace rejects overlap`() {
    val fleet = Fleet()
    fleet.placeShip(0, 0, 0, 0, 0) // 3×3 at (0,0)
    assertFalse(fleet.canPlace(1, 0, 0, 0, 5)) // overlaps
    assertFalse(fleet.canPlace(1, 0, 2, 0, 5)) // overlaps
    assertTrue(fleet.canPlace(1, 0, 3, 0, 5)) // no overlap
  }

  @Test
  fun `canPlace rejects hot zone odd ship`() {
    val fleet = Fleet()
    // Ship 1 (odd) → hot zone 2×2 at (4,4)-(5,5)
    assertFalse(fleet.canPlace(1, 0, 4, 4, 5))
    assertFalse(fleet.canPlace(1, 0, 3, 4, 5)) // 3×2 at (3,4) covers (4,4)
    assertFalse(fleet.canPlace(1, 0, 4, 3, 5)) // 3×2 at (4,3) covers (4,4)
  }

  @Test
  fun `canPlace rejects hot zone even ship`() {
    val fleet = Fleet()
    // Ship 0 (even) → hot zone 4×4 at (3,3)-(6,6)
    assertFalse(fleet.canPlace(0, 0, 3, 3, 0))
    assertFalse(fleet.canPlace(0, 0, 2, 3, 0)) // 3×3 at (2,3) covers (3,3)
  }

  @Test
  fun `canPlace rejects 3rd ship in same sector`() {
    val fleet = Fleet()
    fleet.placeShip(0, 0, 0, 0, 0) // 3×3
    fleet.placeShip(1, 0, 6, 6, 5) // 3×2
    // Ship 2 (1×3) can't go in sector 0 (max 2)
    assertFalse(fleet.canPlace(2, 0, 0, 6, 10))
    // But can go in sector 1
    assertTrue(fleet.canPlace(2, 1, 0, 0, 10))
  }

  @Test
  fun `placeShip and removeShip roundtrip`() {
    val fleet = Fleet()
    assertTrue(fleet.placeShip(0, 0, 0, 0, 0))
    assertEquals(1, fleet.ships.size)
    fleet.removeShip(0)
    assertEquals(0, fleet.ships.size)
    assertTrue(fleet.placeShip(0, 0, 0, 7, 0)) // (0,7) is outside hot zone (3,3)-(6,6)
    assertEquals(1, fleet.ships.size)
  }

  @Test
  fun `placeShip rejects duplicate index`() {
    val fleet = Fleet()
    assertTrue(fleet.placeShip(0, 0, 0, 0, 0))
    assertFalse(fleet.placeShip(0, 0, 5, 5, 0))
  }

  @Test
  fun `random fleet is complete and valid`() {
    for (seed in 1L..20L) {
      val fleet = Fleet.random(Random(seed))
      assertTrue("seed=$seed", fleet.isComplete)
      assertEquals(4, fleet.ships.size)
      for (i in fleet.ships.indices) {
        for (j in fleet.ships.indices) {
          if (i == j) continue
          val a = fleet.ships[i]
          val b = fleet.ships[j]
          if (a.sector == b.sector) {
            val ra = Rect(a.left, a.top, a.left + a.width - 1, a.top + a.height - 1)
            val rb = Rect(b.left, b.top, b.left + b.width - 1, b.top + b.height - 1)
            assertFalse("seed=$seed ships $i,$j", ra.intersects(rb))
          }
        }
      }
      for (s in 0..2) {
        assertTrue("seed=$seed sector=$s", fleet.ships.count { it.sector == s } <= 2)
      }
    }
  }

  @Test
  fun `ptOverShip finds ship`() {
    val fleet = Fleet()
    fleet.placeShip(0, 0, 0, 0, 0) // 3×3 at (0,0)
    assertEquals(0, fleet.ptOverShip(0, 0, 0))
    assertEquals(0, fleet.ptOverShip(0, 2, 2))
    assertEquals(-1, fleet.ptOverShip(0, 3, 0))
    assertEquals(-1, fleet.ptOverShip(1, 0, 0))
  }

  @Test
  fun `incomingFire destroys ship after all hits`() {
    val fleet = Fleet()
    fleet.placeShip(2, 0, 0, 0, 10) // 1×3 at (0,0), 3 lives
    val r1 = fleet.incomingFire(0, 0, 0)
    assertTrue(r1 is FireResult.Hit)
    assertEquals(2, fleet.ships[0].lives)
    val r2 = fleet.incomingFire(0, 0, 1)
    assertTrue(r2 is FireResult.Hit)
    assertEquals(1, fleet.ships[0].lives)
    val r3 = fleet.incomingFire(0, 0, 2)
    assertTrue(r3 is FireResult.Destroyed)
    assertEquals(0, fleet.ships[0].lives)
  }

  @Test
  fun `incomingFire hit then destroy`() {
    val fleet = Fleet()
    fleet.placeShip(1, 0, 0, 0, 5) // 3×2 at (0,0), 6 lives
    val cells =
      listOf(
        Cell(0, 0, 0),
        Cell(0, 1, 0),
        Cell(0, 2, 0),
        Cell(0, 0, 1),
        Cell(0, 1, 1),
        Cell(0, 2, 1),
      )
    for (i in 0 until 5) {
      val r = fleet.incomingFire(cells[i].sector, cells[i].x, cells[i].y)
      assertTrue("shot ${i + 1} should be Hit", r is FireResult.Hit)
      assertEquals(5 - i, fleet.ships[0].lives)
    }
    val r6 = fleet.incomingFire(cells[5].sector, cells[5].x, cells[5].y)
    assertTrue("shot 6 should be Destroyed", r6 is FireResult.Destroyed)
    assertEquals(0, fleet.ships[0].lives)
  }
}
