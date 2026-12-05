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
import kotlin.random.Random

class QLearnerTest {
  @Test
  fun `chooseAction returns valid action`() {
    val table = QTable()
    table.set("s", 2, 0.5f)
    table.set("s", 5, 0.9f)
    val learner = QLearner(table, Random(42), epsilon = 0f)
    val action = learner.chooseAction("s", listOf(2, 5, 10))
    assertTrue(action in listOf(2, 5, 10))
  }

  @Test
  fun `chooseAction picks best Q with epsilon 0`() {
    val table = QTable()
    table.set("s", 2, 0.3f)
    table.set("s", 5, 0.9f)
    table.set("s", 10, 0.5f)
    val learner = QLearner(table, Random(42), epsilon = 0f)
    assertEquals(5, learner.chooseAction("s", listOf(2, 5, 10)))
  }

  @Test
  fun `chooseAction returns -1 for empty actions`() {
    val learner = QLearner(QTable(), Random(42))
    assertEquals(-1, learner.chooseAction("s", emptyList()))
  }

  @Test
  fun `chooseAction with epsilon 1 is random`() {
    val table = QTable()
    table.set("s", 2, 0.9f)
    table.set("s", 5, 0.1f)
    val learner = QLearner(table, Random(42), epsilon = 1.0f)
    // With epsilon=1, should always be random (not necessarily best)
    val actions = (1 until 20).map { learner.chooseAction("s", listOf(2, 5)) }
    // Should see both actions at least once with 20 samples
    assertTrue("Should see action 2", 2 in actions)
    assertTrue("Should see action 5", 5 in actions)
  }

  @Test
  fun `hasSeenState reflects table contents`() {
    val table = QTable()
    table.set("known", 0, 1f)
    val learner = QLearner(table, Random(42))
    assertTrue(learner.hasSeenState("known"))
    assertFalse(learner.hasSeenState("unknown"))
  }

  @Test
  fun `greedy selection is deterministic with epsilon 0`() {
    val table = QTable()
    table.set("s", 3, 0.7f)
    table.set("s", 8, 0.3f)
    val l1 = QLearner(table, Random(1), epsilon = 0f)
    val l2 = QLearner(table, Random(2), epsilon = 0f)
    assertEquals(l1.chooseAction("s", listOf(3, 8)), l2.chooseAction("s", listOf(3, 8)))
  }
}
