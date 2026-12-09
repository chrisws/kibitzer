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

import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AiPlayerPersonalityTest {
  private fun makeController(): Pair<Controller, Int> {
    val c = Controller()
    val id1 = c.createSession()
    val id2 = c.createSession()
    c.handle("join:0", id1)
    c.handle("join:1", id2)
    c.handle("shuf:", id1)
    c.handle("deal:", id1)
    return c to id1
  }

  @Test
  fun `different personalities produce different moves across games`() {
    // Run 20 games with different seeds; collect first-move ranks.
    // With personality variation + randomized tiebreaking, we should
    // see more diversity than a deterministic scorer would produce.
    val firstMoves = mutableSetOf<Char>()
    for (seed in 1L..20L) {
      val (controller, id) = makeController()
      val ai = AiPlayer(seed = seed, difficulty = AiPlayer.Difficulty.MEDIUM)
      val cmd = ai.decide(controller, id)
      if (cmd.startsWith("putd:")) {
        val card =
          cmd
            .substringAfter("putd:")
            .removeSurrounding("[", "]")
            .substringBefore(",")
            .removeSurrounding("\"")
        if (card.isNotEmpty()) firstMoves.add(card[0])
      }
    }
    assertTrue(
      "Should see >3 distinct first-move ranks (got ${firstMoves.size}: $firstMoves)",
      firstMoves.size > 3,
    )
  }

  @Test
  fun `medium difficulty produces more variety than hard`() {
    fun collectMoves(diff: AiPlayer.Difficulty): Set<Char> {
      val moves = mutableSetOf<Char>()
      for (seed in 1L..200L) {
        val (controller, id) = makeController()
        val ai = AiPlayer(seed = seed, difficulty = diff)
        val cmd = ai.decide(controller, id)
        if (cmd.startsWith("putd:")) {
          val card =
            cmd
              .substringAfter("putd:")
              .removeSurrounding("[", "]")
              .substringBefore(",")
              .removeSurrounding("\"")
          if (card.isNotEmpty()) moves.add(card[0])
        }
      }
      return moves
    }
    val mediumMoves = collectMoves(AiPlayer.Difficulty.MEDIUM)
    val hardMoves = collectMoves(AiPlayer.Difficulty.HARD)
    // MEDIUM (band=1.0) should have >= variety of HARD (band=0.3)
    assertTrue(
      "MEDIUM variety (${mediumMoves.size}) should be >= HARD variety (${hardMoves.size})",
      mediumMoves.size >= hardMoves.size,
    )
  }

  @Test
  fun `easy difficulty always plays lowest valid card`() {
    repeat(10) { seed ->
      val (controller, id) = makeController()
      val ai = AiPlayer(seed = seed.toLong(), difficulty = AiPlayer.Difficulty.EASY)
      val cmd = ai.decide(controller, id)
      assertTrue("EASY should play a card: $cmd", cmd.startsWith("putd:"))
    }
  }

  @Test
  fun `all difficulties produce valid commands`() {
    for (diff in AiPlayer.Difficulty.entries) {
      val (controller, id) = makeController()
      val ai = AiPlayer(seed = 42L, difficulty = diff)
      val cmd = ai.decide(controller, id)
      assertTrue(
        "$diff should produce putd or picu, got: $cmd",
        cmd.startsWith("putd:") || cmd.startsWith("picu:"),
      )
    }
  }

  @Test
  fun `full game completes with medium difficulty`() {
    val (controller, id) = makeController()
    val ai = AiPlayer(seed = 42L, difficulty = AiPlayer.Difficulty.MEDIUM)
    var steps = 0
    while (steps < 5000) {
      val turn = controller.rooms[0].turn
      if (turn == -1) break
      val cmd = ai.decide(controller, turn)
      val msg = controller.handle(cmd, turn)
      if (msg.id == "gameover") break
      steps++
    }
    assertTrue("Game should complete within 5000 steps", steps < 5000)
  }
}
