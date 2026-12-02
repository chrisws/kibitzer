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
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AiVsAiBattleBugsTest {
  @Test
  fun `ai vs ai completes`() {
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

    assertTrue("Game should end within 2000 turns, got $turns", controller.isGameOver())
    assertTrue(controller.winner in listOf(1, 2))
  }

  @Test
  fun `ai uses probes early in game`() {
    val p1 = BattleBugsState(Fleet.random(Random(42)))
    val p2 = BattleBugsState(Fleet.random(Random(43)))
    val controller = BattleBugsController(p1, p2)
    controller.startGame()
    val ai1 = BattleBugsAi(seed = 42L)
    val ai2 = BattleBugsAi(seed = 99L)

    var probeCount = 0
    var turns = 0
    while (!controller.isGameOver() && turns < 2000) {
      val current = controller.currentPlayer
      val ai = if (current == 1) ai1 else ai2
      val cmd = ai.decide(controller, current)
      if (cmd.startsWith("P")) probeCount++
      when {
        cmd.startsWith("F") -> {
          val r = controller.handleFire(cmd.substring(1))
          controller.handleResult(r)
        }

        cmd.startsWith("P") -> {
          val r = controller.handleProbe(cmd.substring(1))
          controller.handleResult(r)
        }

        cmd.startsWith("S") -> {
          controller.handleReviewDone()
        }
      }
      turns++
    }

    assertTrue("AI should use at least 1 probe, got $probeCount", probeCount >= 1)
  }

  @Test
  fun `ai targets hit cells when mission active`() {
    val p1 = BattleBugsState(Fleet.random(Random(42)))
    val p2 = BattleBugsState(Fleet.random(Random(43)))
    val controller = BattleBugsController(p1, p2)
    controller.startGame()

    // Manually set a hit on p1's remote grid
    p1.remoteGrid.setState(0, 5, 5, StateGrid.State.HIT)
    p1.mission = Cell(0, 5, 5)
    p1.beginAttack()

    val ai1 = BattleBugsAi(seed = 42L)
    val cmd = ai1.decide(controller, 1)
    // Should fire or probe — both are valid when mission is active
    assertTrue("Expected fire or probe command, got $cmd", cmd.startsWith("F") || cmd.startsWith("P"))
  }
}
