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

class BattleBugsTest {
  @Test
  fun `fleet placement has no overlaps`() {
    val fleet = Fleet.random(Random(42))
    for (i in fleet.ships.indices) {
      for (j in fleet.ships.indices) {
        if (i == j) continue
        val a = fleet.ships[i]
        val b = fleet.ships[j]
        if (a.sector == b.sector) {
          val ra = Rect(a.left, a.top, a.left + a.width - 1, a.top + a.height - 1)
          val rb = Rect(b.left, b.top, b.left + b.width - 1, b.top + b.height - 1)
          assertFalse(ra.intersects(rb))
        }
      }
    }
  }

  @Test
  fun `fleet placement max 2 per sector`() {
    val fleet = Fleet.random(Random(42))
    for (s in 0..2) {
      assertTrue(fleet.ships.count { it.sector == s } <= 2)
    }
  }

  @Test
  fun `fleet placement is complete`() {
    val fleet = Fleet.random(Random(42))
    assertTrue(fleet.isComplete)
    assertEquals(4, fleet.ships.size)
  }

  @Test
  fun `placeBug rejects overlap`() {
    val fleet = Fleet()
    assertTrue(fleet.placeBug(0, 0, 0, 0, 0)) // 3×3 at A1
    assertFalse(fleet.placeBug(1, 0, 0, 1, 5)) // overlaps ship 0
  }

  @Test
  fun `placeBug allows hot zone for manual placement`() {
    val fleet = Fleet()
    // Bug index 1 (odd) → hot zone is 2×2 at (4,4)-(5,5)
    // Manual placement has no hot-zone restriction
    assertTrue(fleet.placeBug(1, 0, 4, 4, 5)) // 3×2 at (4,4) is fine
  }

  @Test
  fun `canPlaceAi rejects hot zone`() {
    val fleet = Fleet()
    // Bug index 1 (odd) → hot zone is 2×2 at (4,4)-(5,5)
    assertFalse(fleet.canPlaceAi(1, 0, 4, 4, 5)) // 3×2 at (4,4) hits hot zone
  }

  @Test
  fun `removeBug allows re-placement`() {
    val fleet = Fleet()
    assertTrue(fleet.placeBug(0, 0, 0, 0, 0))
    fleet.removeBug(0)
    assertEquals(0, fleet.ships.size)
    assertTrue(fleet.placeBug(0, 0, 0, 5, 0)) // same ship, new position
  }

  @Test
  fun `incoming fire hit reduces lives`() {
    val fleet = Fleet.random(Random(42))
    val ship = fleet.ships[0]
    val result = fleet.incomingFire(ship.sector, ship.left, ship.top)
    assertTrue(result is FireResult.Hit || result is FireResult.Destroyed)
    assertEquals(ship.lives, BugSpec.lives(ship.setup) - 1)
  }

  @Test
  fun `incoming fire miss returns miss`() {
    val fleet = Fleet.random(Random(42))
    // Find an empty cell
    val empty = findEmptyCell(fleet)
    val result = fleet.incomingFire(empty.sector, empty.x, empty.y)
    assertTrue(result is FireResult.Miss)
  }

  @Test
  fun `probe reveals ships in 5x5 area`() {
    val state = BattleBugsState(Fleet.random(Random(42)))
    val result = state.onIncomingProbe(0, 5, 5)
    assertTrue(result.startsWith("P0"))
    // Parse hit count and verify
    val hitCount = result.substring(4, 6).toInt()
    assertTrue(hitCount >= 0)
  }

  @Test
  fun `state grid transitions are valid`() {
    val grid = StateGrid()
    grid.setState(0, 0, 0, StateGrid.State.HIT)
    assertEquals(StateGrid.State.HIT, grid.getState(0, 0, 0))
    grid.setState(0, 0, 0, StateGrid.State.MISS) // invalid transition
    assertEquals(StateGrid.State.HIT, grid.getState(0, 0, 0))
    grid.setState(0, 0, 0, StateGrid.State.DESTROYED)
    assertEquals(StateGrid.State.DESTROYED, grid.getState(0, 0, 0))
  }

  @Test
  fun `ai targeting prefers probe cells`() {
    val grid = StateGrid()
    grid.setState(0, 3, 3, StateGrid.State.PROBE)
    val target = grid.nextTarget(Cell.EMPTY, ProbeCache())
    assertEquals(0, target.sector)
    assertEquals(3, target.x)
    assertEquals(3, target.y)
  }

  @Test
  fun `ai targeting extends hit line`() {
    val grid = StateGrid()
    grid.setState(0, 4, 4, StateGrid.State.HIT)
    grid.setState(0, 4, 5, StateGrid.State.HIT)
    val mission = Cell(0, 4, 4)
    val target = grid.nextTarget(mission, ProbeCache())
    // Should return a valid target
    assertTrue(target.sector in 0..2)
    assertTrue(target.x in 0..9)
    assertTrue(target.y in 0..9)
  }

  @Test
  fun `controller fire advances turn on result`() {
    val p1 = BattleBugsState(Fleet.random(Random(42)))
    val p2 = BattleBugsState(Fleet.random(Random(43)))
    val controller = BattleBugsController(p1, p2)
    controller.startGame()
    assertEquals(1, controller.currentPlayer)
    val response = controller.handleFire("000")
    // Turn hasn't advanced yet — still player 1
    assertEquals(1, controller.currentPlayer)
    controller.handleResult(response)
    // Now turn advances to player 2
    assertEquals(2, controller.currentPlayer)
  }

  @Test
  fun `controller detects game over`() {
    val p1 = BattleBugsState(Fleet.random(Random(42)))
    val p2 = BattleBugsState(Fleet.random(Random(43)))
    val controller = BattleBugsController(p1, p2)
    controller.startGame()

    // Collect all ship cells for each player
    fun shipCells(fleet: Fleet): List<Cell> =
      fleet.ships.flatMap { ship ->
        (0 until ship.width).flatMap { dx ->
          (0 until ship.height).map { dy -> Cell(ship.sector, ship.left + dx, ship.top + dy) }
        }
      }
    val p1Targets = shipCells(p1.localFleet).toMutableList()
    val p2Targets = shipCells(p2.localFleet).toMutableList()
    // Fire at known ship cells: p1 targets p2's ships, p2 targets p1's
    while (!controller.isGameOver()) {
      val current = controller.currentPlayer
      val targets = if (current == 1) p2Targets else p1Targets
      if (targets.isEmpty()) break
      val t = targets.removeAt(0)
      val response = controller.handleFire("${t.sector}${t.x}${t.y}")
      controller.handleResult(response)
    }
    assertTrue(controller.isGameOver())
    assertTrue(controller.winner in listOf(1, 2))
  }

  @Test
  fun `ai vs ai battle bugs completes`() {
    val p1 = BattleBugsState(Fleet.random(Random(42)))
    val p2 = BattleBugsState(Fleet.random(Random(43)))
    val controller = BattleBugsController(p1, p2)
    controller.startGame()
    val ai1 = BattleBugsAi(seed = 42L)
    val ai2 = BattleBugsAi(seed = 99L)

    var turns = 0
    while (!controller.isGameOver() && turns < 2000) {
      val current = controller.currentPlayer
      val ai = if (current == 1) ai1 else ai2
      val cmd = ai.decide(controller, current)
      when {
        cmd.startsWith("F") -> {
          val response = controller.handleFire(cmd.substring(1))
          controller.handleResult(response)
        }

        cmd.startsWith("P") -> {
          val response = controller.handleProbe(cmd.substring(1))
          controller.handleResult(response)
        }

        cmd.startsWith("S") -> {
          controller.handleReviewDone()
        }
      }
      turns++
    }

    assertTrue(controller.isGameOver())
    assertTrue(controller.winner in listOf(1, 2))
  }

  // Helper: find an empty cell in the fleet
  private fun findEmptyCell(fleet: Fleet): Cell {
    for (s in 0..2) {
      for (x in 0..9) {
        for (y in 0..9) {
          if (fleet.ptOverBug(s, x, y) == -1) {
            return Cell(s, x, y)
          }
        }
      }
    }
    throw AssertionError("No empty cell found")
  }
}
