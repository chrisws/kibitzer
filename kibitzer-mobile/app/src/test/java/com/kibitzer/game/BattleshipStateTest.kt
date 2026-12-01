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

package com.kibitzer.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BattleshipStateTest {
  private lateinit var state: BattleshipState

  @Before
  fun setUp() {
    state = BattleshipState()
    state.init(listOf(1, 2))
  }

  // ── init ──────────────────────────────────────────────

  @Test
  fun `init creates 3-sector grids for all players`() {
    assertEquals(2, state.grids.size)
    assertNotNull(state.grids[1])
    assertNotNull(state.grids[2])
    assertEquals(BattleshipState.SECTOR_MAX, state.grids[1]!!.size)
    assertEquals(BattleshipState.GRID_SIZE, state.grids[1]!![0].size)
    assertEquals(BattleshipState.GRID_SIZE, state.grids[1]!![0][0].size)
    assertEquals('.', state.grids[1]!![0][0][0])
  }

  @Test
  fun `init sets placing phase`() {
    assertEquals(BattleshipState.Phase.PLACING, state.phase)
    assertEquals(1, state.placingPlayer)
    assertEquals(0, state.placingShipIndex)
  }

  @Test
  fun `init creates probe caches with max probes`() {
    assertEquals(BattleshipState.MAX_PROBES, state.probeCaches[1]!!.count)
    assertEquals(BattleshipState.MAX_PROBES, state.probeCaches[2]!!.count)
  }

  // ── canPlace ──────────────────────────────────────────

  @Test
  fun `canPlace true for Mega Bug 3x3 in corner`() {
    assertTrue(state.canPlace(1, 0, 0, 0, BattleshipState.Orientation.H, 3, 3))
  }

  @Test
  fun `canPlace true for Jumbo Bug 2x3 horizontal`() {
    assertTrue(state.canPlace(1, 0, 0, 0, BattleshipState.Orientation.H, 2, 3))
  }

  @Test
  fun `canPlace true for Jumbo Bug 2x3 vertical`() {
    assertTrue(state.canPlace(1, 0, 0, 0, BattleshipState.Orientation.V, 2, 3))
  }

  @Test
  fun `canPlace true for Squad Bug 2x2`() {
    assertTrue(state.canPlace(1, 0, 0, 0, BattleshipState.Orientation.H, 2, 2))
  }

  @Test
  fun `canPlace true for Nano Bug 1x3 vertical`() {
    assertTrue(state.canPlace(1, 0, 0, 0, BattleshipState.Orientation.V, 1, 3))
  }

  @Test
  fun `canPlace true in sector 1 and 2`() {
    assertTrue(state.canPlace(1, 1, 0, 0, BattleshipState.Orientation.H, 3, 3))
    assertTrue(state.canPlace(1, 2, 0, 0, BattleshipState.Orientation.H, 3, 3))
  }

  @Test
  fun `canPlace false for sector out of bounds`() {
    assertFalse(state.canPlace(1, -1, 0, 0, BattleshipState.Orientation.H, 3, 3))
    assertFalse(state.canPlace(1, 3, 0, 0, BattleshipState.Orientation.H, 3, 3))
  }

  @Test
  fun `canPlace false for Mega Bug exceeding right edge`() {
    assertFalse(state.canPlace(1, 0, 0, 8, BattleshipState.Orientation.H, 3, 3))
  }

  @Test
  fun `canPlace false for Mega Bug exceeding bottom edge`() {
    assertFalse(state.canPlace(1, 0, 8, 0, BattleshipState.Orientation.H, 3, 3))
  }

  @Test
  fun `canPlace false for Jumbo Bug V exceeding right edge`() {
    assertFalse(state.canPlace(1, 0, 0, 8, BattleshipState.Orientation.V, 2, 3))
  }

  @Test
  fun `canPlace false for Nano Bug V exceeding right edge`() {
    assertFalse(state.canPlace(1, 0, 0, 8, BattleshipState.Orientation.V, 1, 3))
  }

  @Test
  fun `canPlace false for negative coordinates`() {
    assertFalse(state.canPlace(1, 0, -1, 0, BattleshipState.Orientation.H, 2, 2))
    assertFalse(state.canPlace(1, 0, 0, -1, BattleshipState.Orientation.V, 2, 2))
  }

  @Test
  fun `canPlace false for overlapping ships`() {
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    assertFalse(state.canPlace(1, 0, 0, 1, BattleshipState.Orientation.H, 2, 3))
    assertFalse(state.canPlace(1, 0, 1, 0, BattleshipState.Orientation.H, 2, 3))
  }

  @Test
  fun `canPlace false for 3rd ship in same sector`() {
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    state.placeShip(1, 0, 4, 0, BattleshipState.Orientation.H)
    // 2 ships already in sector 0
    assertFalse(state.canPlace(1, 0, 8, 0, BattleshipState.Orientation.H, 2, 2))
    // But sector 1 is fine
    assertTrue(state.canPlace(1, 1, 0, 0, BattleshipState.Orientation.H, 2, 2))
  }

  // ── hot zone ──────────────────────────────────────────

  @Test
  fun `canPlace false for even ship in 4x4 hot zone`() {
    // placingShipIndex=0 (even) → hot zone rows 3-6, cols 3-6
    // Mega 3x3 at (3,3) H → rows 3-5, cols 3-5 → overlaps
    assertFalse(state.canPlace(1, 0, 3, 3, BattleshipState.Orientation.H, 3, 3))
    // Mega 3x3 at (4,4) H → rows 4-6, cols 4-6 → overlaps
    assertFalse(state.canPlace(1, 0, 4, 4, BattleshipState.Orientation.H, 3, 3))
  }

  @Test
  fun `canPlace true for even ship outside 4x4 hot zone`() {
    // placingShipIndex=0 (even) → hot zone rows 3-6, cols 3-6
    // Mega 3x3 at (0,0) H → rows 0-2, cols 0-2 → no overlap
    assertTrue(state.canPlace(1, 0, 0, 0, BattleshipState.Orientation.H, 3, 3))
    // Mega 3x3 at (7,7) H → rows 7-9, cols 7-9 → no overlap
    assertTrue(state.canPlace(1, 0, 7, 7, BattleshipState.Orientation.H, 3, 3))
  }

  @Test
  fun `canPlace false for odd ship in 2x2 hot zone`() {
    // Place Mega first to advance placingShipIndex to 1 (odd)
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    // Jumbo 2x3 at (4,4) H → rows 4-5, cols 4-6 → overlaps 2x2 zone (rows 4-5, cols 4-5)
    assertFalse(state.canPlace(1, 0, 4, 4, BattleshipState.Orientation.H, 2, 3))
    // Jumbo 2x3 at (4,5) H → rows 4-5, cols 5-6 → overlaps
    assertFalse(state.canPlace(1, 0, 4, 5, BattleshipState.Orientation.H, 2, 3))
  }

  @Test
  fun `canPlace true for odd ship outside 2x2 hot zone`() {
    // Place Mega first to advance placingShipIndex to 1 (odd)
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    // Jumbo 2x3 at (4,0) H → rows 4-5, cols 0-1 → no overlap with 2x2 zone
    assertTrue(state.canPlace(1, 0, 4, 0, BattleshipState.Orientation.H, 2, 3))
    // Jumbo 2x3 at (0,4) H → rows 0-1, cols 4-6 → no overlap
    assertTrue(state.canPlace(1, 0, 0, 4, BattleshipState.Orientation.H, 2, 3))
  }

  // ── placeShip ─────────────────────────────────────────

  @Test
  fun `placeShip places Mega Bug first`() {
    val ship = state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    assertNotNull(ship)
    assertEquals("Mega Bug", ship!!.name)
    assertEquals(3, ship.width)
    assertEquals(3, ship.height)
    assertEquals(0, ship.sector)
    assertEquals(1, state.ships[1]!!.size)
    for (r in 0..2) {
      for (c in 0..2) {
        assertEquals('S', state.grids[1]!![0][r][c])
      }
    }
  }

  @Test
  fun `placeShip advances to next ship`() {
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    assertEquals(1, state.placingShipIndex)
    val ship = state.placeShip(1, 0, 4, 0, BattleshipState.Orientation.H)
    assertNotNull(ship)
    assertEquals("Jumbo Bug", ship!!.name)
    assertEquals(2, ship.width)
    assertEquals(3, ship.height)
  }

  @Test
  fun `placeShip returns null for out of bounds`() {
    val ship = state.placeShip(1, 0, 8, 0, BattleshipState.Orientation.H)
    assertNull(ship)
  }

  @Test
  fun `placeShip in different sectors is independent`() {
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    // Same position in sector 1 should be fine
    state.placeShip(1, 1, 0, 0, BattleshipState.Orientation.H)
    assertEquals(2, state.ships[1]!!.size)
    assertEquals('S', state.grids[1]!![0][0][0])
    assertEquals('S', state.grids[1]!![1][0][0])
  }

  @Test
  fun `placeShip Jumbo Bug horizontal occupies 2 cols 3 rows`() {
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    state.placeShip(1, 0, 4, 0, BattleshipState.Orientation.H)
    for (r in 4..6) {
      for (c in 0..1) {
        assertEquals('S', state.grids[1]!![0][r][c])
      }
    }
  }

  @Test
  fun `placeShip Jumbo Bug vertical occupies 3 cols 2 rows`() {
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    state.placeShip(1, 0, 4, 0, BattleshipState.Orientation.V)
    for (r in 4..5) {
      for (c in 0..2) {
        assertEquals('S', state.grids[1]!![0][r][c])
      }
    }
  }

  @Test
  fun `placeShip Nano Bug vertical occupies 3 cols 1 row`() {
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    state.placeShip(1, 0, 4, 0, BattleshipState.Orientation.H)
    state.placeShip(1, 1, 0, 0, BattleshipState.Orientation.H)
    state.placeShip(1, 1, 0, 5, BattleshipState.Orientation.V)
    for (c in 5..7) {
      assertEquals('S', state.grids[1]!![1][0][c])
    }
  }

  // ── phase transition ──────────────────────────────────

  @Test
  fun `all 4 ships placed per player transitions to playing`() {
    placeAllShips(1)
    assertEquals(2, state.placingPlayer)
    assertEquals(0, state.placingShipIndex)

    placeAllShips(2)
    assertEquals(BattleshipState.Phase.PLAYING, state.phase)
    assertEquals(1, state.currentPlayer)
  }

  // ── fire ──────────────────────────────────────────────

  @Test
  fun `fire hit marks cell and returns HIT`() {
    setupPlayingPhase()
    val result = state.fire(1, 2, 0, 4, 0)
    assertEquals(BattleshipState.FireResult.HIT, result)
    assertEquals('X', state.grids[2]!![0][4][0])
  }

  @Test
  fun `fire miss marks cell and returns MISS`() {
    setupPlayingPhase()
    val result = state.fire(1, 2, 0, 9, 9)
    assertEquals(BattleshipState.FireResult.MISS, result)
    assertEquals('O', state.grids[2]!![0][9][9])
  }

  @Test
  fun `fire in different sectors is independent`() {
    setupPlayingPhase()
    // Fire at sector 0 — miss
    state.fire(1, 2, 0, 9, 9)
    // Same coords in sector 1 — should be a new shot
    val result = state.fire(1, 2, 1, 9, 9)
    assertEquals(BattleshipState.FireResult.MISS, result)
    assertEquals('O', state.grids[2]!![0][9][9])
    assertEquals('O', state.grids[2]!![1][9][9])
  }

  @Test
  fun `fire returns INVALID for out of bounds`() {
    setupPlayingPhase()
    assertEquals(BattleshipState.FireResult.INVALID, state.fire(1, 2, 0, -1, 0))
    assertEquals(BattleshipState.FireResult.INVALID, state.fire(1, 2, 0, 10, 0))
    assertEquals(BattleshipState.FireResult.INVALID, state.fire(1, 2, 0, 0, -1))
    assertEquals(BattleshipState.FireResult.INVALID, state.fire(1, 2, 0, 0, 10))
    assertEquals(BattleshipState.FireResult.INVALID, state.fire(1, 2, -1, 0, 0))
    assertEquals(BattleshipState.FireResult.INVALID, state.fire(1, 2, 3, 0, 0))
  }

  @Test
  fun `fire returns ALREADY_FIRED for duplicate shot`() {
    setupPlayingPhase()
    state.fire(1, 2, 0, 0, 0)
    assertEquals(BattleshipState.FireResult.ALREADY_FIRED, state.fire(1, 2, 0, 0, 0))
  }

  @Test
  fun `sinking a rectangular ship marks it sunk`() {
    setupPlayingPhase()
    // Player 2 Mega Bug at sector 0, (0,5) H → rows 0-2, cols 5-7
    for (r in 0..2) {
      for (c in 5..7) {
        state.fire(1, 2, 0, r, c)
      }
    }
    val mega = state.ships[2]!![0]
    assertTrue(mega.sunk)
    assertEquals("Mega Bug", mega.name)
  }

  @Test
  fun `sinking all ships returns WIN`() {
    setupPlayingPhase()
    // Player 2 ships:
    //   Mega  (3x3) sector 0, (0,5) H → rows 0-2, cols 5-7
    //   Jumbo (2x3) sector 0, (4,5) H → rows 4-6, cols 5-6
    //   Squad (2x2) sector 1, (0,5) H → rows 0-1, cols 5-6
    //   Nano  (1x3) sector 1, (3,0) V → rows 3-5, col 0
    for (r in 0..2) {
      for (c in 5..7) {
        state.fire(1, 2, 0, r, c)
      }
    }
    for (r in 4..6) {
      for (c in 0..1) {
        state.fire(1, 2, 0, r, c)
      }
    }
    for (r in 0..1) {
      for (c in 5..6) {
        state.fire(1, 2, 1, r, c)
      }
    }
    state.fire(1, 2, 1, 3, 0)
    state.fire(1, 2, 1, 4, 0)
    assertEquals(BattleshipState.FireResult.WIN, state.fire(1, 2, 1, 5, 0))
    assertEquals(BattleshipState.Phase.OVER, state.phase)
    assertEquals(1, state.winner)
  }

  // ── fireProbe ─────────────────────────────────────────

  @Test
  fun `fireProbe scans 5x5 area and returns hit cells`() {
    setupPlayingPhase()
    // Player 2 Mega Bug at sector 0, (0,5) H → rows 0-2, cols 5-7
    val result = state.fireProbe(1, 2, 0, 1, 6)
    assertNotNull(result)
    assertEquals(0, result!!.sector)
    assertEquals(1, result.centerRow)
    assertEquals(6, result.centerCol)
    // Should find ship cells in the 5x5 area
    assertTrue(result.hitCells.isNotEmpty())
    // All hit cells should be within the 5x5 area
    for ((r, c) in result.hitCells) {
      assertTrue(r in 0..3)
      assertTrue(c in 4..8)
    }
  }

  @Test
  fun `fireProbe marks non-ship cells as shots`() {
    setupPlayingPhase()
    // Probe at empty area — sector 2, center (5,5)
    val result = state.fireProbe(1, 2, 2, 5, 5)
    assertNotNull(result)
    assertEquals(0, result!!.hitCells.size)
    // All 25 cells in the 5x5 should be marked as shots
    for (r in 3..7) {
      for (c in 3..7) {
        val key = BattleshipState.shotKey(2, r, c)
        assertTrue(state.shots[1]!!.contains(key))
      }
    }
  }

  @Test
  fun `fireProbe reveals ship cells in probeReveals`() {
    setupPlayingPhase()
    // Probe near Mega Bug at sector 0, (0,5) H
    state.fireProbe(1, 2, 0, 1, 6)
    // Ship cells should be in probeReveals
    val reveals = state.probeReveals[1]!!
    assertTrue(reveals.contains(BattleshipState.shotKey(0, 0, 5)))
    assertTrue(reveals.contains(BattleshipState.shotKey(0, 0, 6)))
    assertTrue(reveals.contains(BattleshipState.shotKey(0, 1, 5)))
  }

  @Test
  fun `fireProbe decrements probe count`() {
    setupPlayingPhase()
    assertEquals(4, state.probeCount(1))
    state.fireProbe(1, 2, 0, 0, 0)
    assertEquals(3, state.probeCount(1))
    state.fireProbe(1, 2, 1, 0, 0)
    assertEquals(2, state.probeCount(1))
  }

  @Test
  fun `fireProbe returns null when no probes left`() {
    setupPlayingPhase()
    state.fireProbe(1, 2, 0, 0, 0)
    state.fireProbe(1, 2, 1, 0, 0)
    state.fireProbe(1, 2, 2, 0, 0)
    state.fireProbe(1, 2, 0, 5, 5)
    assertEquals(0, state.probeCount(1))
    assertNull(state.fireProbe(1, 2, 1, 5, 5))
  }

  @Test
  fun `fireProbe returns null for out of bounds`() {
    setupPlayingPhase()
    assertNull(state.fireProbe(1, 2, -1, 0, 0))
    assertNull(state.fireProbe(1, 2, 3, 0, 0))
    assertNull(state.fireProbe(1, 2, 0, -1, 0))
    assertNull(state.fireProbe(1, 2, 0, 10, 0))
  }

  @Test
  fun `ship destroyed returns a probe`() {
    setupPlayingPhase()
    assertEquals(4, state.probeCount(1))
    // Use one probe first to bring count down
    state.fireProbe(1, 2, 0, 9, 9)
    assertEquals(3, state.probeCount(1))
    // Sink the Nano Bug in sector 1, (3,0) H → rows 3-5, col 0
    state.fire(1, 2, 1, 3, 0)
    state.fire(1, 2, 1, 4, 0)
    state.fire(1, 2, 1, 5, 0)
    // Nano Bug should be sunk, probe count should increase
    val nano = state.ships[2]!![3]
    assertTrue(nano.sunk)
    assertEquals(4, state.probeCount(1))
  }

  @Test
  fun `probe count capped at MAX_PROBES`() {
    setupPlayingPhase()
    // Start at max (4)
    assertEquals(4, state.probeCount(1))
    // Sink Nano Bug → would be +1 but capped at 4
    state.fire(1, 2, 1, 3, 0)
    state.fire(1, 2, 1, 4, 0)
    state.fire(1, 2, 1, 5, 0)
    assertEquals(4, state.probeCount(1))
    // Sink Squad Bug → still capped at 4
    for (r in 0..1) {
      for (c in 5..6) {
        state.fire(1, 2, 1, r, c)
      }
    }
    assertEquals(4, state.probeCount(1))
  }

  // ── gridJson / shipsJson ──────────────────────────────

  @Test
  fun `gridJson shows ships to owner`() {
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    val json = state.gridJson(1, 1)
    assertTrue(json.contains("SSS"))
  }

  @Test
  fun `gridJson hides ships from opponent`() {
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    val json = state.gridJson(1, 2)
    assertFalse(json.contains("S"))
  }

  @Test
  fun `gridJson shows probe reveals as P to opponent`() {
    setupPlayingPhase()
    state.fireProbe(1, 2, 0, 1, 6)
    val json = state.gridJson(2, 1)
    assertTrue(json.contains("P"))
  }

  @Test
  fun `gridJson returns 3 sector grids`() {
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    val json = state.gridJson(1, 1)
    // Should have 3 sector arrays
    val sectorCount = json.split("], [").size
    assertEquals(3, sectorCount)
  }

  @Test
  fun `shipsJson includes sector and dimensions`() {
    state.placeShip(1, 0, 0, 0, BattleshipState.Orientation.H)
    val json = state.shipsJson(1)
    assertTrue(json.contains("\"width\":3"))
    assertTrue(json.contains("\"height\":3"))
    assertTrue(json.contains("\"sector\":0"))
    assertTrue(json.contains("Mega Bug"))
  }

  // ── Ship.cells() ──────────────────────────────────────

  @Test
  fun `ship cells 3x3 horizontal`() {
    val ship = BattleshipState.Ship("Mega", 3, 3, 0, 1, 2, BattleshipState.Orientation.H)
    val cells = ship.cells()
    assertEquals(9, cells.size)
    assertEquals(1 to 2, cells[0])
    assertEquals(1 to 4, cells[2])
    assertEquals(3 to 2, cells[6])
    assertEquals(3 to 4, cells[8])
  }

  @Test
  fun `ship cells 2x3 horizontal`() {
    val ship = BattleshipState.Ship("Jumbo", 2, 3, 0, 0, 0, BattleshipState.Orientation.H)
    val cells = ship.cells()
    assertEquals(6, cells.size)
    assertEquals(0 to 0, cells[0])
    assertEquals(0 to 1, cells[1])
    assertEquals(2 to 1, cells[5])
  }

  @Test
  fun `ship cells 2x3 vertical`() {
    val ship = BattleshipState.Ship("Jumbo", 2, 3, 0, 0, 0, BattleshipState.Orientation.V)
    val cells = ship.cells()
    assertEquals(6, cells.size)
    assertEquals(0 to 0, cells[0])
    assertEquals(0 to 2, cells[2])
    assertEquals(1 to 2, cells[5])
  }

  @Test
  fun `ship cells 1x3 horizontal`() {
    val ship = BattleshipState.Ship("Nano", 1, 3, 0, 0, 0, BattleshipState.Orientation.H)
    val cells = ship.cells()
    assertEquals(3, cells.size)
    assertEquals(0 to 0, cells[0])
    assertEquals(1 to 0, cells[1])
    assertEquals(2 to 0, cells[2])
  }

  @Test
  fun `ship cells 1x3 vertical`() {
    val ship = BattleshipState.Ship("Nano", 1, 3, 0, 0, 0, BattleshipState.Orientation.V)
    val cells = ship.cells()
    assertEquals(3, cells.size)
    assertEquals(0 to 0, cells[0])
    assertEquals(0 to 1, cells[1])
    assertEquals(0 to 2, cells[2])
  }

  @Test
  fun `ship cells 2x2 is square in both orientations`() {
    val h = BattleshipState.Ship("Squad", 2, 2, 0, 3, 3, BattleshipState.Orientation.H)
    val v = BattleshipState.Ship("Squad", 2, 2, 0, 3, 3, BattleshipState.Orientation.V)
    assertEquals(h.cells(), v.cells())
    assertEquals(4, h.cells().size)
  }

  // ── shotKey ───────────────────────────────────────────

  @Test
  fun `shotKey format is sector-row-col`() {
    assertEquals("0:3:7", BattleshipState.shotKey(0, 3, 7))
    assertEquals("2:0:9", BattleshipState.shotKey(2, 0, 9))
  }

  // ── helpers ───────────────────────────────────────────

  private fun placeAllShips(playerId: Int) {
    state.placeShip(playerId, 0, 0, 0, BattleshipState.Orientation.H)
    state.placeShip(playerId, 0, 4, 0, BattleshipState.Orientation.H)
    state.placeShip(playerId, 1, 0, 0, BattleshipState.Orientation.H)
    state.placeShip(playerId, 1, 3, 0, BattleshipState.Orientation.V)
  }

  private fun setupPlayingPhase() {
    placeAllShips(1)
    state.placeShip(2, 0, 0, 5, BattleshipState.Orientation.H)
    state.placeShip(2, 0, 4, 0, BattleshipState.Orientation.H)
    state.placeShip(2, 1, 0, 5, BattleshipState.Orientation.H)
    state.placeShip(2, 1, 3, 0, BattleshipState.Orientation.H)
  }
}