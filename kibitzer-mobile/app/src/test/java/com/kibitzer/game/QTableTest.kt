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
import org.junit.Assert.assertTrue
import org.junit.Test

class QTableTest {
  @Test
  fun `get returns 0 for unseen state`() {
    val table = QTable()
    assertEquals(0f, table.get("unknown", 0), 0.001f)
  }

  @Test
  fun `set and get roundtrip`() {
    val table = QTable()
    table.set("state1", 5, 0.75f)
    assertEquals(0.75f, table.get("state1", 5), 0.001f)
  }

  @Test
  fun `update applies q-learning formula`() {
    val table = QTable()
    // Q(s,a) = 0 + 0.1 * (1.0 + 0.9 * 0.5 - 0) = 0.1 * 1.45 = 0.145
    table.update("s", 3, 1.0f, 0.5f, 0.1f, 0.9f)
    assertEquals(0.145f, table.get("s", 3), 0.001f)
  }

  @Test
  fun `update converges toward target`() {
    val table = QTable()
    repeat(100) {
      table.update("s", 0, 1.0f, 0f, 0.1f, 0.9f)
    }
    // Should converge toward 1.0
    assertTrue(table.get("s", 0) > 0.9f)
  }

  @Test
  fun `maxQ returns highest value`() {
    val table = QTable()
    table.set("s", 0, 0.1f)
    table.set("s", 5, 0.9f)
    table.set("s", 10, 0.5f)
    assertEquals(0.9f, table.maxQ("s"), 0.001f)
  }

  @Test
  fun `bestAction returns index of max`() {
    val table = QTable()
    table.set("s", 2, 0.3f)
    table.set("s", 7, 0.8f)
    table.set("s", 12, 0.5f)
    assertEquals(7, table.bestAction("s"))
  }

  @Test
  fun `bestAction returns -1 for unseen state`() {
    val table = QTable()
    assertEquals(-1, table.bestAction("never_seen"))
  }

  @Test
  fun `contains reflects state presence`() {
    val table = QTable()
    assertFalse(table.contains("x"))
    table.set("x", 0, 1f)
    assertTrue(table.contains("x"))
  }

  @Test
  fun `toJson and fromJson roundtrip`() {
    val table = QTable()
    table.set("abc", 3, 0.42f)
    table.set("def", 10, -0.15f)

    val json = table.toJson()
    val restored = QTable.fromJson(json)

    assertEquals(0.42f, restored.get("abc", 3), 0.001f)
    assertEquals(-0.15f, restored.get("def", 10), 0.001f)
    assertEquals(table.size, restored.size)
  }

  @Test
  fun `actionToRank32 maps correctly`() {
    assertEquals(-1, QTable.actionToRank32(QTable.ACTION_PICKUP_DECK))
    assertEquals(-1, QTable.actionToRank32(QTable.ACTION_PICKUP_DISCARD))
    assertEquals(0, QTable.actionToRank32(QTable.ACTION_PLAY_3))
    assertEquals(11, QTable.actionToRank32(QTable.ACTION_PLAY_A))
    assertEquals(12, QTable.actionToRank32(QTable.ACTION_PLAY_2))
  }

  @Test
  fun `rank32ToAction maps correctly`() {
    assertEquals(QTable.ACTION_PLAY_3, QTable.rank32ToAction(0))
    assertEquals(QTable.ACTION_PLAY_A, QTable.rank32ToAction(11))
    assertEquals(QTable.ACTION_PLAY_2, QTable.rank32ToAction(12))
    assertEquals(-1, QTable.rank32ToAction(-1))
  }

  @Test
  fun `size tracks number of states`() {
    val table = QTable()
    assertEquals(0, table.size)
    table.set("a", 0, 1f)
    table.set("b", 0, 1f)
    assertEquals(2, table.size)
  }
}