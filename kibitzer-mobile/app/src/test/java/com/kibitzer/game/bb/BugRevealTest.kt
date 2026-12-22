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

class BugRevealTest {
  @Test
  fun `reveals full footprint of a destroyed bug`() {
    val fleet = Fleet()
    assertTrue(fleet.placeBug(0, 0, 2, 2, 0)) // 3×3 at (2,2)
    fleet.ships[0].lives = 0
    val grid = StateGrid()
    for (x in 2..4) {
      for (y in 2..4) {
        grid.setState(0, x, y, StateGrid.State.DESTROYED)
      }
    }

    val revealed = BugReveal.revealedCells(fleet, grid)

    assertEquals(9, revealed.size)
    assertTrue(Cell(0, 2, 2) in revealed)
    assertTrue(Cell(0, 4, 4) in revealed)
    assertFalse(Cell(0, 5, 4) in revealed)
  }

  @Test
  fun `does not reveal a damaged bug`() {
    val fleet = Fleet()
    assertTrue(fleet.placeBug(0, 0, 2, 2, 0)) // 3×3, 9 lives
    val grid = StateGrid()
    grid.setState(0, 2, 2, StateGrid.State.HIT)

    assertTrue(BugReveal.revealedCells(fleet, grid).isEmpty())
  }

  @Test
  fun `only reveals cells the grid marks destroyed`() {
    val fleet = Fleet()
    assertTrue(fleet.placeBug(0, 0, 2, 2, 0))
    fleet.ships[0].lives = 0
    val grid = StateGrid()
    grid.setState(0, 2, 2, StateGrid.State.DESTROYED)
    grid.setState(0, 3, 3, StateGrid.State.HIT)

    val revealed = BugReveal.revealedCells(fleet, grid)

    assertEquals(setOf(Cell(0, 2, 2)), revealed)
  }

  @Test
  fun `returns empty when no bugs are destroyed`() {
    val fleet = Fleet.random(Random(42))
    val grid = StateGrid()
    grid.setState(0, 0, 0, StateGrid.State.HIT)

    assertTrue(BugReveal.revealedCells(fleet, grid).isEmpty())
  }

  @Test
  fun `reveals only the destroyed bug across sectors`() {
    val fleet = Fleet()
    assertTrue(fleet.placeBug(0, 0, 1, 1, 0)) // 3×3 sector 0 at (1,1)
    assertTrue(fleet.placeBug(1, 1, 6, 6, 5)) // 3×2 sector 1 at (6,6)
    fleet.ships[1].lives = 0
    val grid = StateGrid()
    for (x in 6..8) {
      for (y in 6..7) {
        grid.setState(1, x, y, StateGrid.State.DESTROYED)
      }
    }

    val revealed = BugReveal.revealedCells(fleet, grid)

    assertEquals(6, revealed.size)
    assertTrue(revealed.all { it.sector == 1 })
    assertTrue(Cell(1, 7, 6) in revealed)
  }

  @Test
  fun `reveals enemy bug after destroy packet is processed`() {
    val defender = BattleBugsState(Fleet())
    assertTrue(defender.localFleet.placeBug(0, 1, 3, 3, 0)) // 3×3 sector 1 at (3,3)
    val attacker = BattleBugsState(Fleet())
    val bug = defender.localFleet.ships[0]

    for (dx in 0 until bug.width) {
      for (dy in 0 until bug.height) {
        val packet = defender.onIncomingFire(bug.sector, bug.left + dx, bug.top + dy)
        attacker.onFireResult(packet)
      }
    }

    assertTrue(bug.isDestroyed())
    val revealed = BugReveal.revealedCells(defender.localFleet, attacker.remoteGrid)
    assertEquals(9, revealed.size)
    assertTrue(Cell(1, 3, 3) in revealed)
    assertTrue(Cell(1, 5, 5) in revealed)
  }

  @Test
  fun `revealed cells survive a grid reset being cleared`() {
    val fleet = Fleet()
    assertTrue(fleet.placeBug(0, 0, 2, 2, 0))
    fleet.ships[0].lives = 0
    val grid = StateGrid()
    for (x in 2..4) {
      for (y in 2..4) {
        grid.setState(0, x, y, StateGrid.State.DESTROYED)
      }
    }
    grid.reset()

    assertTrue(BugReveal.revealedCells(fleet, grid).isEmpty())
  }
}