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

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresidentSimTest {
  @Test
  fun `newGame deals 13 cards to each player`() {
    val sim = PresidentSim(Random(42))
    sim.newGame()
    for (p in sim.players) {
      assertEquals(13, p.hand.size)
    }
    // All 52 cards dealt, deck is empty
    assertEquals(0, sim.deck.packSize)
  }

  @Test
  fun `newGame resets state`() {
    val sim = PresidentSim(Random(42))
    sim.newGame()
    val actions = sim.validActions()
    assertTrue("Should have valid actions", actions.isNotEmpty())
    sim.takeAction(actions.first())
    sim.newGame()
    assertEquals(0, sim.currentPlayer)
    assertEquals(false, sim.gameOver)
    assertEquals(0, sim.totalTurns)
  }

  @Test
  fun `currentState returns valid QState`() {
    val sim = PresidentSim(Random(42))
    sim.newGame()
    val state = sim.currentState()
    val total = state.myRankCounts.sum()
    assertEquals(13, total)
  }

  @Test
  fun `validActions has play actions at start`() {
    val sim = PresidentSim(Random(42))
    sim.newGame()
    val actions = sim.validActions()
    assertTrue("Should have play actions at start", actions.isNotEmpty())
    // No pickup available (deck empty, discard empty)
    assertTrue(QTable.ACTION_PICKUP_DECK !in actions)
  }

  @Test
  fun `takeAction play advances turn`() {
    val sim = PresidentSim(Random(42))
    sim.newGame()
    assertEquals(0, sim.currentPlayer)
    // Play the lowest rank available
    val actions = sim.validActions().filter { it >= QTable.ACTION_PLAY_3 }
    assertTrue("Should have play actions", actions.isNotEmpty())
    sim.takeAction(actions.first())
    assertEquals(1, sim.currentPlayer)
  }

  @Test
  fun `full game completes without crashing`() {
    val sim = PresidentSim(Random(42))
    sim.newGame()
    var turns = 0
    while (!sim.gameOver && turns < 5000) {
      val actions = sim.validActions()
      if (actions.isEmpty()) break
      // Prefer 2s to clear discard, then plays, then pickups
      val twos = actions.filter { it == QTable.ACTION_PLAY_2 }
      val plays = actions.filter { it >= QTable.ACTION_PLAY_3 && it != QTable.ACTION_PLAY_2 }
      val action = when {
        twos.isNotEmpty() -> twos[0]
        plays.isNotEmpty() -> plays[turns % plays.size]
        else -> actions[0]
      }
      sim.takeAction(action)
      turns++
    }
    assertTrue("Game should complete within 5000 turns", sim.gameOver)
    assertTrue("Should have turns", turns > 0)
  }

  @Test
  fun `result has valid placements`() {
    val sim = PresidentSim(Random(42))
    sim.newGame()
    var turns = 0
    while (!sim.gameOver && turns < 5000) {
      val actions = sim.validActions()
      if (actions.isEmpty()) break
      val twos = actions.filter { it == QTable.ACTION_PLAY_2 }
      val plays = actions.filter { it >= QTable.ACTION_PLAY_3 && it != QTable.ACTION_PLAY_2 }
      val action = when {
        twos.isNotEmpty() -> twos[0]
        plays.isNotEmpty() -> plays[turns % plays.size]
        else -> actions[0]
      }
      sim.takeAction(action)
      turns++
    }
    val result = sim.result()
    val placements = result.placements.toSet()
    assertEquals(setOf(0, 1, 2, 3), placements)
  }

  @Test
  fun `multiple games run without errors`() {
    val sim = PresidentSim(Random(99))
    repeat(20) {
      sim.newGame()
      var turns = 0
      while (!sim.gameOver && turns < 5000) {
        val actions = sim.validActions()
        if (actions.isEmpty()) break
        val twos = actions.filter { it == QTable.ACTION_PLAY_2 }
        val plays = actions.filter { it >= QTable.ACTION_PLAY_3 && it != QTable.ACTION_PLAY_2 }
        val action = when {
          twos.isNotEmpty() -> twos[0]
          plays.isNotEmpty() -> plays[turns % plays.size]
          else -> actions[0]
        }
        sim.takeAction(action)
        turns++
      }
      assertTrue("Game $it should complete", sim.gameOver)
    }
  }

  @Test
  fun `finalReward gives +10 to winner`() {
    val sim = PresidentSim(Random(42))
    sim.newGame()
    var turns = 0
    while (!sim.gameOver && turns < 5000) {
      val actions = sim.validActions()
      if (actions.isEmpty()) break
      val twos = actions.filter { it == QTable.ACTION_PLAY_2 }
      val plays = actions.filter { it >= QTable.ACTION_PLAY_3 && it != QTable.ACTION_PLAY_2 }
      val action = when {
        twos.isNotEmpty() -> twos[0]
        plays.isNotEmpty() -> plays[turns % plays.size]
        else -> actions[0]
      }
      sim.takeAction(action)
      turns++
    }
    val result = sim.result()
    assertEquals(10f, sim.finalReward(result.winnerId), 0.001f)
  }

  @Test
  fun `deterministic with same seed`() {
    val s1 = PresidentSim(Random(77))
    s1.newGame()
    val s2 = PresidentSim(Random(77))
    s2.newGame()
    // Same seed → same deal
    assertEquals(s1.players[0].hand.toList(), s2.players[0].hand.toList())
    assertEquals(s1.players[1].hand.toList(), s2.players[1].hand.toList())
  }
}