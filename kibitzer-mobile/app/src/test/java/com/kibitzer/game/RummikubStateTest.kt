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

class RummikubStateTest {
  private lateinit var state: RummikubState

  @Before
  fun setUp() {
    state = RummikubState()
    state.init(listOf(1, 2))
  }

  @Test
  fun `init deals 14 tiles to each player`() {
    assertEquals(14, state.rack[1]!!.size)
    assertEquals(14, state.rack[2]!!.size)
  }

  @Test
  fun `init creates pool with remaining tiles`() {
    // Total tiles: 4 colors × 13 numbers × 2 copies = 104
    val totalDealt = state.rack.values.sumOf { it.size }
    assertEquals(104, state.pool.size + totalDealt)
  }

  @Test
  fun `init sets first player as current`() {
    assertEquals(1, state.currentPlayer)
    assertFalse(state.gameOver)
    assertEquals(-1, state.winner)
  }

  @Test
  fun `drawTile removes from pool and adds to rack`() {
    val poolBefore = state.pool.size
    val rackBefore = state.rack[1]!!.size
    val tile = state.drawTile(1)
    assertNotNull(tile)
    assertEquals(poolBefore - 1, state.pool.size)
    assertEquals(rackBefore + 1, state.rack[1]!!.size)
  }

  @Test
  fun `drawTile returns null when pool empty`() {
    state.pool.clear()
    assertNull(state.drawTile(1))
  }

  @Test
  fun `tile id format is color+number`() {
    val tile = RummikubState.Tile(5, 'R')
    assertEquals("R5", tile.id)
  }

  @Test
  fun `row valid run of 3 consecutive same color`() {
    val row = RummikubState.Row(
      mutableListOf(
        RummikubState.Tile(1, 'R'),
        RummikubState.Tile(2, 'R'),
        RummikubState.Tile(3, 'R'),
      ),
    )
    assertTrue(row.isValid())
  }

  @Test
  fun `row valid run of 4 consecutive same color`() {
    val row = RummikubState.Row(
      mutableListOf(
        RummikubState.Tile(4, 'B'),
        RummikubState.Tile(5, 'B'),
        RummikubState.Tile(6, 'B'),
        RummikubState.Tile(7, 'B'),
      ),
    )
    assertTrue(row.isValid())
  }

  @Test
  fun `row invalid non-consecutive run`() {
    val row = RummikubState.Row(
      mutableListOf(
        RummikubState.Tile(1, 'R'),
        RummikubState.Tile(3, 'R'),
        RummikubState.Tile(4, 'R'),
      ),
    )
    assertFalse(row.isValid())
  }

  @Test
  fun `row valid triplet same number different colors`() {
    val row = RummikubState.Row(
      mutableListOf(
        RummikubState.Tile(7, 'R'),
        RummikubState.Tile(7, 'G'),
        RummikubState.Tile(7, 'B'),
      ),
    )
    assertTrue(row.isValid())
  }

  @Test
  fun `row invalid fewer than 3 tiles`() {
    val row = RummikubState.Row(
      mutableListOf(
        RummikubState.Tile(1, 'R'),
        RummikubState.Tile(2, 'R'),
      ),
    )
    assertFalse(row.isValid())
  }

  @Test
  fun `row invalid mixed colors non-consecutive`() {
    val row = RummikubState.Row(
      mutableListOf(
        RummikubState.Tile(1, 'R'),
        RummikubState.Tile(2, 'G'),
        RummikubState.Tile(3, 'B'),
      ),
    )
    assertFalse(row.isValid())
  }

  @Test
  fun `row score sums tile numbers`() {
    val row = RummikubState.Row(
      mutableListOf(
        RummikubState.Tile(3, 'R'),
        RummikubState.Tile(4, 'R'),
        RummikubState.Tile(5, 'R'),
      ),
    )
    assertEquals(12, row.score())
  }

  @Test
  fun `placeTiles valid new row`() {
    // Set up a known rack for player 1
    state.rack[1] =
      mutableListOf(
        RummikubState.Tile(1, 'R'),
        RummikubState.Tile(2, 'R'),
        RummikubState.Tile(3, 'R'),
        RummikubState.Tile(4, 'R'),
        RummikubState.Tile(5, 'R'),
        RummikubState.Tile(6, 'R'),
        RummikubState.Tile(7, 'R'),
        RummikubState.Tile(8, 'R'),
        RummikubState.Tile(9, 'R'),
        RummikubState.Tile(10, 'R'),
        RummikubState.Tile(11, 'R'),
        RummikubState.Tile(12, 'R'),
        RummikubState.Tile(13, 'R'),
        RummikubState.Tile(1, 'G'),
      )

    // First move needs score >= 30, so use a big run
    // 1-10 R = 55 points
    val result = state.placeTiles(1, listOf("R1", "R2", "R3", "R4", "R5", "R6", "R7", "R8", "R9", "R10"))
    assertEquals(RummikubState.PlaceResult.PLACED, result)
    assertEquals(1, state.table.size)
    assertEquals(10, state.table[0].tiles.size)
    assertEquals(4, state.rack[1]!!.size)
    assertTrue(state.firstMoveDone)
  }

  @Test
  fun `placeTiles first move too low returns FIRST_MOVE_TOO_LOW`() {
    state.rack[1] =
      mutableListOf(
        RummikubState.Tile(1, 'R'),
        RummikubState.Tile(2, 'R'),
        RummikubState.Tile(3, 'R'),
        RummikubState.Tile(4, 'R'),
        RummikubState.Tile(5, 'R'),
        RummikubState.Tile(6, 'R'),
        RummikubState.Tile(7, 'R'),
        RummikubState.Tile(8, 'R'),
        RummikubState.Tile(9, 'R'),
        RummikubState.Tile(10, 'R'),
        RummikubState.Tile(11, 'R'),
        RummikubState.Tile(12, 'R'),
        RummikubState.Tile(13, 'R'),
        RummikubState.Tile(1, 'G'),
      )

    // 1+2+3 = 6 < 30
    val result = state.placeTiles(1, listOf("R1", "R2", "R3"))
    assertEquals(RummikubState.PlaceResult.FIRST_MOVE_TOO_LOW, result)
  }

  @Test
  fun `placeTiles invalid row returns INVALID_ROW`() {
    state.firstMoveDone = true
    state.rack[1] =
      mutableListOf(
        RummikubState.Tile(1, 'R'),
        RummikubState.Tile(3, 'R'),
        RummikubState.Tile(5, 'R'),
        RummikubState.Tile(4, 'R'),
        RummikubState.Tile(5, 'R'),
        RummikubState.Tile(6, 'R'),
        RummikubState.Tile(7, 'R'),
        RummikubState.Tile(8, 'R'),
        RummikubState.Tile(9, 'R'),
        RummikubState.Tile(10, 'R'),
        RummikubState.Tile(11, 'R'),
        RummikubState.Tile(12, 'R'),
        RummikubState.Tile(13, 'R'),
        RummikubState.Tile(1, 'G'),
      )

    // 1,3,5 is not a valid run
    val result = state.placeTiles(1, listOf("R1", "R3", "R5"))
    assertEquals(RummikubState.PlaceResult.INVALID_ROW, result)
  }

  @Test
  fun `placeTiles invalid tile id returns INVALID`() {
    state.firstMoveDone = true
    state.rack[1] =
      mutableListOf(
        RummikubState.Tile(1, 'R'),
        RummikubState.Tile(2, 'R'),
        RummikubState.Tile(3, 'R'),
        RummikubState.Tile(4, 'R'),
        RummikubState.Tile(5, 'R'),
        RummikubState.Tile(6, 'R'),
        RummikubState.Tile(7, 'R'),
        RummikubState.Tile(8, 'R'),
        RummikubState.Tile(9, 'R'),
        RummikubState.Tile(10, 'R'),
        RummikubState.Tile(11, 'R'),
        RummikubState.Tile(12, 'R'),
        RummikubState.Tile(13, 'R'),
        RummikubState.Tile(1, 'G'),
      )

    val result = state.placeTiles(1, listOf("X99"))
    assertEquals(RummikubState.PlaceResult.INVALID, result)
  }

  @Test
  fun `placeTiles win when rack empty`() {
    state.firstMoveDone = true
    state.rack[1] =
      mutableListOf(
        RummikubState.Tile(1, 'R'),
        RummikubState.Tile(2, 'R'),
        RummikubState.Tile(3, 'R'),
      )
    state.rack[2] = mutableListOf()

    val result = state.placeTiles(1, listOf("R1", "R2", "R3"))
    assertEquals(RummikubState.PlaceResult.WIN, result)
    assertTrue(state.gameOver)
    assertEquals(1, state.winner)
  }

  @Test
  fun `rackJson returns valid json`() {
    state.rack[1] =
      mutableListOf(
        RummikubState.Tile(1, 'R'),
        RummikubState.Tile(2, 'G'),
      )
    val json = state.rackJson(1)
    assertTrue(json.contains("\"R1\""))
    assertTrue(json.contains("\"G2\""))
  }

  @Test
  fun `toJson includes all state`() {
    state.rack[1] = mutableListOf(RummikubState.Tile(1, 'R'))
    val json = state.toJson(1)
    assertTrue(json.contains("\"rack\""))
    assertTrue(json.contains("\"table\""))
    assertTrue(json.contains("\"pool\""))
    assertTrue(json.contains("\"currentPlayer\""))
  }
}