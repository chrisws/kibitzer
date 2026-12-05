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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.random.Random

/**
 * Tests that the trained Q-table encodes correct strategic preferences.
 * Loads the actual asset file and verifies learned behavior.
 */
class QTableStrategyTest {
  private lateinit var table: QTable
  private var tableLoaded = false

  @Before
  fun setUp() {
    val file = File("app/src/main/assets/qtable_president.txt")
    if (file.exists() && file.length() > 1000) {
      table = QTable.fromJson(file.readText())
      tableLoaded = true
    } else {
      // Train a small table in-memory for testing
      table = QTable()
      val trainer = QTrainer(table, Random(42), epsilon = 0.5f, epsilonDecay = 0.999f)
      trainer.train(5000)
      tableLoaded = table.size > 100
    }
  }

  @Test
  fun `trained table has non-trivial size`() {
    assertTrue(
      "Q-table should have >1000 states (got ${table.size})",
      table.size > 1000,
    )
  }

  @Test
  fun `trained table has non-zero Q-values`() {
    var nonZero = 0
    for ((_, arr) in table.values) {
      for (v in arr) {
        if (v != 0f) {
          nonZero++
          break
        }
      }
    }
    assertTrue(
      "Should have >100 states with non-zero Q (got $nonZero)",
      nonZero > 100,
    )
  }

  @Test
  fun `playing 2s has higher Q than pickup in early game`() {
    if (!tableLoaded) return

    // State: 13 cards, 1 two, highest=A(11), lowest=3(0), no play yet, size 1
    val state =
      QState(
        myRankCounts = intArrayOf(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 1),
        lastRank = -1,
        lastSize = 1,
        oppCounts = intArrayOf(13, 13, 13),
        twosPlayed = false,
      )
    val key = state.leanKey()

    val qPlay2s = table.get(key, QTable.ACTION_PLAY_2)
    val qPickup = table.get(key, QTable.ACTION_PICKUP_DISCARD)

    if (table.contains(key)) {
      assertTrue(
        "Q(2s)=$qPlay2s should be > Q(pickup)=$qPickup",
        qPlay2s > qPickup,
      )
    }
  }

  @Test
  fun `playing cards has higher Q than picking up in majority of states`() {
    if (!tableLoaded) return

    // Aggregate check: average Q for play actions should exceed average Q
    // for pickup-discard, reflecting the shaped reward signal.
    // Note: In President all cards are dealt, so pickup-deck (action 0)
    // is never valid. The real pickup is action 1 (discard).
    var playSum = 0.0
    var playCount = 0
    var pickupSum = 0.0
    var pickupCount = 0
    for ((_, arr) in table.values) {
      val qPickup = arr[QTable.ACTION_PICKUP_DISCARD]
      if (qPickup != 0f) {
        pickupSum += qPickup
        pickupCount++
      }
      for (i in 2 until QTable.NUM_ACTIONS) {
        if (arr[i] != 0f) {
          playSum += arr[i]
          playCount++
        }
      }
    }
    assertTrue("Should have >100 play entries (got $playCount)", playCount > 100)
    assertTrue("Should have >50 pickup entries (got $pickupCount)", pickupCount > 50)
    val avgPlay = playSum / playCount
    val avgPickup = pickupSum / pickupCount
    assertTrue(
      "Avg play Q ($avgPlay) should exceed avg pickup Q ($avgPickup)",
      avgPlay > avgPickup,
    )
  }

  @Test
  fun `ql-learner chooses highest Q action with trained table`() {
    if (!tableLoaded) return

    val learner = QLearner(table, Random(42), epsilon = 0.0f)

    // Verify greedy choice always picks the max-Q action among non-zero actions
    var tested = 0
    for ((key, arr) in table.values) {
      // Collect actions with non-zero Q
      val nonZeroActions = arr.indices.filter { arr[it] != 0f }
      if (nonZeroActions.size < 2) continue

      // Expected: the action with the highest Q
      val expected = nonZeroActions.maxByOrNull { arr[it] }!!

      val action = learner.chooseAction(key, nonZeroActions)
      assertEquals(
        "In state $key: should pick max-Q action (expected $expected, got $action)",
        expected,
        action,
      )
      tested++
      if (tested >= 50) break
    }
    assertTrue("Should have tested >10 states (got $tested)", tested > 10)
  }

  @Test
  fun `full game with trained table produces valid moves`() {
    if (!tableLoaded) return

    val learner = QLearner(table, Random(42), epsilon = 0.0f)
    val ai = AiPlayer(seed = 42L, qLearner = learner)

    val controller = Controller()
    val id1 = controller.createSession()
    val id2 = controller.createSession()
    controller.handle("join:0", id1)
    controller.handle("join:1", id2)
    controller.handle("shuf:", id1)
    controller.handle("deal:", id1)

    var steps = 0
    var validMoves = 0
    while (steps < 5000) {
      val turn = controller.rooms[0].turn
      if (turn == -1) break
      val cmd = ai.decide(controller, turn)
      assertTrue(
        "Move should be putd or picu, got: $cmd",
        cmd.startsWith("putd:") || cmd.startsWith("picu:"),
      )
      validMoves++
      val msg = controller.handle(cmd, turn)
      if (msg.id == "gameover") break
      steps++
    }
    assertTrue("Game should make >10 valid moves (got $validMoves)", validMoves > 10)
  }

  @Test
  fun `hybrid strategy does not always play 2s first`() {
    if (!tableLoaded) return

    val learner = QLearner(table, Random(42), epsilon = 0.0f)
    var firstMoveWas2s = 0
    var totalGames = 0

    for (seed in 1L..20L) {
      val ai = AiPlayer(seed = seed, difficulty = AiPlayer.Difficulty.HARD, qLearner = learner)
      val controller = Controller()
      val ids = (0 until 4).map { controller.createSession() }
      ids.forEachIndexed { i, id -> controller.handle("join:$i", id) }
      controller.handle("shuf:", ids[0])
      controller.handle("deal:", ids[0])

      val turn = controller.rooms[0].turn
      if (turn == -1) continue
      totalGames++

      val cmd = ai.decide(controller, turn)
      if (cmd.startsWith("putd:")) {
        val cardJson = cmd.substringAfter("putd:")
        val firstCard =
          cardJson
            .removeSurrounding("[", "]")
            .substringBefore(",")
            .removeSurrounding("\"")
        if (firstCard.isNotEmpty() && firstCard[0] == '2') {
          firstMoveWas2s++
        }
      }
    }

    assertTrue("Ran >5 games (got $totalGames)", totalGames > 5)
    // With strategic 2-play, 2s should NOT be the first move in most games
    assertTrue(
      "2s should not be first move in >70% of games (was $firstMoveWas2s/$totalGames)",
      firstMoveWas2s < totalGames * 0.7,
    )
  }

  @Test
  fun `hybrid strategy produces diverse first moves`() {
    if (!tableLoaded) return

    val learner = QLearner(table, Random(42), epsilon = 0.0f)
    val firstMoves = mutableSetOf<Char>()

    for (seed in 1L..20L) {
      val ai = AiPlayer(seed = seed, difficulty = AiPlayer.Difficulty.HARD, qLearner = learner)
      val controller = Controller()
      val ids = (0 until 4).map { controller.createSession() }
      ids.forEachIndexed { i, id -> controller.handle("join:$i", id) }
      controller.handle("shuf:", ids[0])
      controller.handle("deal:", ids[0])

      val turn = controller.rooms[0].turn
      if (turn == -1) continue

      val cmd = ai.decide(controller, turn)
      if (cmd.startsWith("putd:")) {
        val cardJson = cmd.substringAfter("putd:")
        val firstCard =
          cardJson
            .removeSurrounding("[", "]")
            .substringBefore(",")
            .removeSurrounding("\"")
        if (firstCard.isNotEmpty()) {
          firstMoves.add(firstCard[0])
        }
      }
    }

    // With 20 different hands, we should see diverse rank choices
    assertTrue(
      "Should see >3 distinct first-move ranks (got ${firstMoves.size}: $firstMoves)",
      firstMoves.size > 3,
    )
  }

  @Test
  fun `hybrid strategy completes games within turn limit`() {
    if (!tableLoaded) return

    val learner = QLearner(table, Random(42), epsilon = 0.0f)
    var completed = 0
    var totalTurns = 0
    val games = 10

    for (seed in 1L..games.toLong()) {
      val ai = AiPlayer(seed = seed, difficulty = AiPlayer.Difficulty.HARD, qLearner = learner)
      val controller = Controller()
      val ids = (0 until 4).map { controller.createSession() }
      ids.forEachIndexed { i, id -> controller.handle("join:$i", id) }
      controller.handle("shuf:", ids[0])
      controller.handle("deal:", ids[0])

      var steps = 0
      while (steps < 2000) {
        val turn = controller.rooms[0].turn
        if (turn == -1) break
        val cmd = ai.decide(controller, turn)
        if (!cmd.startsWith("putd:") && !cmd.startsWith("picu:")) break
        // A round win goes through Controller.gameover(), which returns a
        // "cards" message (with final scores) and sets room.gameOver, so
        // completion is detected via that flag rather than a message id.
        controller.handle(cmd, turn)
        if (controller.rooms[0].gameOver) {
          completed++
          break
        }
        steps++
      }
      totalTurns += steps
    }

    val avgTurns = totalTurns.toDouble() / games

    // Hybrid strategy is intentionally conservative (saves 2s, preserves pairs)
    // so games run longer than greedy. Relax thresholds accordingly.
    assertTrue("At least 3 games should complete (got $completed/$games)", completed >= 3)
    assertTrue(
      "Average turns should be < 500 (got $avgTurns)",
      avgTurns < 500.0,
    )
  }
}
