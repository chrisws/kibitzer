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
  fun `probe reports bug count in 3x3 area`() {
    val state = BattleBugsState(Fleet.random(Random(42)))
    val result = state.onIncomingProbe(0, 5, 5)
    assertTrue(result.startsWith("P055"))
    // Parse hit count (2 digits at positions 4-5)
    val hitCount = result.substring(4, 6).toInt()
    assertTrue("Hit count should be 0-9, got $hitCount", hitCount in 0..9)
    // No coords in response — just the count
    assertEquals("Response should be 6 chars", 6, result.length)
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

  @Test
  fun `probe cooldown prevents consecutive probes`() {
    val p1 = BattleBugsState(Fleet.random(Random(42)))
    val p2 = BattleBugsState(Fleet.random(Random(43)))
    val controller = BattleBugsController(p1, p2)
    controller.startGame()

    // Player 1 probes
    val r1 = controller.handleProbe("055")
    assertTrue("First probe should succeed", r1.startsWith("P"))
    controller.handleResult(r1)

    // Player 2 probes (allowed — different player)
    val r2 = controller.handleProbe("155")
    assertTrue("Player 2 probe should succeed", r2.startsWith("P"))
    controller.handleResult(r2)

    // Player 1 tries to probe again (blocked — consecutive for p1)
    val r3 = controller.handleProbe("255")
    assertTrue("Player 1 second consecutive probe should be blocked", r3.startsWith("E"))
  }

  @Test
  fun `probe cooldown resets after fire`() {
    val p1 = BattleBugsState(Fleet.random(Random(42)))
    val p2 = BattleBugsState(Fleet.random(Random(43)))
    val controller = BattleBugsController(p1, p2)
    controller.startGame()

    // Player 1 probes
    val r1 = controller.handleProbe("055")
    assertTrue(r1.startsWith("P"))
    controller.handleResult(r1)

    // Player 2 fires (resets p2's cooldown)
    val r2 = controller.handleFire("155")
    controller.handleResult(r2)

    // Player 1 fires (resets p1's cooldown)
    val r3 = controller.handleFire("255")
    controller.handleResult(r3)

    // Player 1 can probe again
    val r4 = controller.handleProbe("033")
    assertTrue("Probe after fire should succeed", r4.startsWith("P"))
  }

  @Test
  fun `probe cache starts at 3`() {
    val cache = ProbeCache()
    assertEquals(3, cache.count)
  }

  @Test
  fun `probe cache cannot exceed max`() {
    val cache = ProbeCache()
    cache.loadProbe()
    cache.loadProbe()
    cache.loadProbe()
    assertEquals(0, cache.count)
    // No incr() method anymore — can't refill
  }

  @Test
  fun `startGame resets tracking state`() {
    val p1 = BattleBugsState(Fleet.random(Random(42)))
    val p2 = BattleBugsState(Fleet.random(Random(43)))
    val controller = BattleBugsController(p1, p2)
    controller.startGame()

    // Play a few turns to dirty the state
    val r1 = controller.handleFire("000")
    controller.handleResult(r1)
    val r2 = controller.handleFire("111")
    controller.handleResult(r2)

    // Verify state is dirty
    assertTrue(p1.remoteGrid.getState(0, 0, 0) != StateGrid.State.EMPTY)

    // Reset
    controller.startGame()

    // Verify all tracking state is clean
    assertEquals(1, controller.currentPlayer)
    assertFalse(controller.gameOver)
    assertEquals(0, controller.winner)
    assertEquals(0, controller.score1)
    assertEquals(0, controller.score2)

    // Player 1 state
    assertTrue(p1.active)
    assertEquals(BattleBugsState.Mode.ATTACK, p1.mode)
    assertEquals(Cell.EMPTY, p1.mission)
    assertFalse(p1.lastActionWasProbe)
    assertEquals(3, p1.probeCache.count)
    // Fleet is preserved (ships still placed)
    assertEquals(4, p1.localFleet.ships.size)
    for (s in 0..2) {
      for (x in 0..9) {
        for (y in 0..9) {
          assertEquals(StateGrid.State.EMPTY, p1.remoteGrid.getState(s, x, y))
        }
      }
    }

    // Player 2 state
    assertTrue(p2.active)
    assertEquals(BattleBugsState.Mode.REMOTE, p2.mode)
    assertEquals(Cell.EMPTY, p2.mission)
    assertFalse(p2.lastActionWasProbe)
    assertEquals(3, p2.probeCache.count)
    assertEquals(4, p2.localFleet.ships.size)
    for (s in 0..2) {
      for (x in 0..9) {
        for (y in 0..9) {
          assertEquals(StateGrid.State.EMPTY, p2.remoteGrid.getState(s, x, y))
        }
      }
    }
  }

  @Test
  fun `resetAll clears fleet and tracking state`() {
    val p1 = BattleBugsState(Fleet.random(Random(42)))
    p1.remoteGrid.setState(0, 3, 3, StateGrid.State.HIT)
    p1.probeCache.loadProbe()
    p1.mission = Cell(0, 3, 3)
    p1.lastActionWasProbe = true

    p1.resetAll()

    assertEquals(0, p1.localFleet.ships.size)
    assertEquals(Cell.EMPTY, p1.mission)
    assertFalse(p1.lastActionWasProbe)
    assertEquals(3, p1.probeCache.count)
    assertTrue(p1.active)
    assertEquals(BattleBugsState.Mode.REMOTE, p1.mode)
    for (s in 0..2) {
      for (x in 0..9) {
        for (y in 0..9) {
          assertEquals(StateGrid.State.EMPTY, p1.remoteGrid.getState(s, x, y))
        }
      }
    }
  }

  @Test
  fun `stateGrid reset clears all cells`() {
    val grid = StateGrid()
    grid.setState(0, 0, 0, StateGrid.State.HIT)
    grid.setState(1, 5, 5, StateGrid.State.MISS)
    grid.setState(2, 3, 7, StateGrid.State.DESTROYED)
    grid.setState(0, 8, 2, StateGrid.State.PROBE)

    grid.reset()

    for (s in 0..2) {
      for (x in 0..9) {
        for (y in 0..9) {
          assertEquals(StateGrid.State.EMPTY, grid.getState(s, x, y))
        }
      }
    }
  }

  @Test
  fun `probeCache reset restores count`() {
    val cache = ProbeCache()
    cache.loadProbe()
    cache.loadProbe()
    assertEquals(1, cache.count)

    cache.reset()
    assertEquals(3, cache.count)
  }

  @Test
  fun `fleet reset clears ships`() {
    val fleet = Fleet.random(Random(42))
    assertEquals(4, fleet.ships.size)

    fleet.reset()
    assertEquals(0, fleet.ships.size)
    assertFalse(fleet.isComplete)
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
