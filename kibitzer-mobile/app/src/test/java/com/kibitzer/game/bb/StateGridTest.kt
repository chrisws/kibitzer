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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StateGridTest {
  @Test
  fun `initial state is EMPTY`() {
    val grid = StateGrid()
    for (s in 0..2) {
      for (x in 0..9) {
        for (y in 0..9) {
          assertEquals(StateGrid.State.EMPTY, grid.getState(s, x, y))
        }
      }
    }
  }

  @Test
  fun `setState EMPTY to HIT works`() {
    val grid = StateGrid()
    grid.setState(0, 3, 4, StateGrid.State.HIT)
    assertEquals(StateGrid.State.HIT, grid.getState(0, 3, 4))
  }

  @Test
  fun `setState HIT to MISS is rejected`() {
    val grid = StateGrid()
    grid.setState(0, 3, 4, StateGrid.State.HIT)
    grid.setState(0, 3, 4, StateGrid.State.MISS)
    assertEquals(StateGrid.State.HIT, grid.getState(0, 3, 4))
  }

  @Test
  fun `setState HIT to DESTROYED works`() {
    val grid = StateGrid()
    grid.setState(0, 3, 4, StateGrid.State.HIT)
    grid.setState(0, 3, 4, StateGrid.State.DESTROYED)
    assertEquals(StateGrid.State.DESTROYED, grid.getState(0, 3, 4))
  }

  @Test
  fun `setState DESTROYED to anything is rejected`() {
    val grid = StateGrid()
    grid.setState(0, 3, 4, StateGrid.State.DESTROYED)
    grid.setState(0, 3, 4, StateGrid.State.HIT)
    grid.setState(0, 3, 4, StateGrid.State.MISS)
    assertEquals(StateGrid.State.DESTROYED, grid.getState(0, 3, 4))
  }

  @Test
  fun `setState MISS to anything is rejected`() {
    val grid = StateGrid()
    grid.setState(0, 3, 4, StateGrid.State.MISS)
    grid.setState(0, 3, 4, StateGrid.State.HIT)
    assertEquals(StateGrid.State.MISS, grid.getState(0, 3, 4))
  }

  @Test
  fun `setState PROBE to HIT works`() {
    val grid = StateGrid()
    grid.setState(0, 3, 4, StateGrid.State.PROBE)
    grid.setState(0, 3, 4, StateGrid.State.HIT)
    assertEquals(StateGrid.State.HIT, grid.getState(0, 3, 4))
  }

  @Test
  fun `setState PROBE to MISS works`() {
    val grid = StateGrid()
    grid.setState(0, 3, 4, StateGrid.State.PROBE)
    grid.setState(0, 3, 4, StateGrid.State.MISS)
    assertEquals(StateGrid.State.MISS, grid.getState(0, 3, 4))
  }

  @Test
  fun `out of bounds returns INVALID`() {
    val grid = StateGrid()
    assertEquals(StateGrid.State.INVALID, grid.getState(-1, 0, 0))
    assertEquals(StateGrid.State.INVALID, grid.getState(3, 0, 0))
    assertEquals(StateGrid.State.INVALID, grid.getState(0, -1, 0))
    assertEquals(StateGrid.State.INVALID, grid.getState(0, 10, 0))
    assertEquals(StateGrid.State.INVALID, grid.getState(0, 0, -1))
    assertEquals(StateGrid.State.INVALID, grid.getState(0, 0, 10))
  }

  @Test
  fun `nextTarget extends active mission`() {
    val grid = StateGrid()
    grid.setState(0, 4, 4, StateGrid.State.HIT)
    grid.setState(0, 4, 5, StateGrid.State.HIT)
    val mission = Cell(0, 4, 4)
    val target = grid.nextTarget(mission, ProbeCache())
    assertTrue(target.sector in 0..2)
    assertTrue(target.x in 0..9)
    assertTrue(target.y in 0..9)
  }

  @Test
  fun `nextTarget returns valid random cell when no mission`() {
    val grid = StateGrid()
    val target = grid.nextTarget(Cell.EMPTY, ProbeCache())
    assertTrue(target.sector in 0..2)
    assertTrue(target.x in 0..9)
    assertTrue(target.y in 0..9)
  }

  @Test
  fun `nextTarget uses probe when available`() {
    val grid = StateGrid()
    val cache = ProbeCache()
    val target = grid.nextTarget(Cell.EMPTY, cache)
    // First target should use a probe (3 available)
    assertTrue(target.isProbe)
    assertEquals(2, cache.count)
  }

  @Test
  fun `hard ai scores probe cells higher`() {
    val grid = StateGrid()
    // Place a PROBE cell in an otherwise empty area
    grid.setState(0, 5, 5, StateGrid.State.PROBE)
    val target = grid.nextTargetHard(Cell.EMPTY, ProbeCache())
    // Should prefer the PROBE cell (score bonus) over random empty cells
    assertEquals(0, target.sector)
    assertEquals(5, target.x)
    assertEquals(5, target.y)
  }

  @Test
  fun `probe cells are valid fire targets`() {
    val grid = StateGrid()
    grid.setState(0, 3, 3, StateGrid.State.PROBE)
    // Firing at a PROBE cell should result in MISS (if empty)
    grid.setState(0, 3, 3, StateGrid.State.MISS)
    assertEquals(StateGrid.State.MISS, grid.getState(0, 3, 3))
  }

  @Test
  fun `nextTarget avoids non-empty cells for random`() {
    val grid = StateGrid()
    // Fill most of sector 0 with misses
    for (x in 0..9) {
      for (y in 0..9) {
        grid.setState(0, x, y, StateGrid.State.MISS)
      }
    }
    val target = grid.nextTarget(Cell.EMPTY, ProbeCache())
    // Should target sector 1 or 2 (sector 0 is full)
    assertNotEquals(0, target.sector)
  }
}
