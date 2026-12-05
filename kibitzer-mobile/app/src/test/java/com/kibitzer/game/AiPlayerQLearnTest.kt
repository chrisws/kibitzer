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

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AiPlayerQLearnTest {
  @Test
  fun `ai with q-learner returns valid command`() {
    val trainer = QTrainer(rng = Random(42))
    trainer.train(50)
    val learner = QLearner(trainer.table, Random(42), epsilon = 0.1f)

    val controller = Controller()
    val id1 = controller.createSession()
    val id2 = controller.createSession()
    controller.handle("join:0", id1)
    controller.handle("join:1", id2)
    controller.handle("shuf:", id1)
    controller.handle("deal:", id1)

    val ai = AiPlayer(seed = 42L, qLearner = learner)
    val cmd = ai.decide(controller, id1)
    assertTrue(
      "Expected putd or picu, got: $cmd",
      cmd.startsWith("putd:") || cmd.startsWith("picu:"),
    )
  }

  @Test
  fun `ai with q-learner survives full game`() {
    val trainer = QTrainer(rng = Random(42))
    trainer.train(100)
    val learner = QLearner(trainer.table, Random(42), epsilon = 0.1f)

    val controller = Controller()
    val id1 = controller.createSession()
    val id2 = controller.createSession()
    controller.handle("join:0", id1)
    controller.handle("join:1", id2)
    controller.handle("shuf:", id1)
    controller.handle("deal:", id1)

    val ai = AiPlayer(seed = 42L, qLearner = learner)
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

  @Test
  fun `ai without q-learner uses greedy fallback`() {
    val controller = Controller()
    val id1 = controller.createSession()
    val id2 = controller.createSession()
    controller.handle("join:0", id1)
    controller.handle("join:1", id2)
    controller.handle("shuf:", id1)
    controller.handle("deal:", id1)

    // No Q-learner — should use greedy
    val ai = AiPlayer(seed = 42L)
    val cmd = ai.decide(controller, id1)
    assertTrue(cmd.startsWith("putd:") || cmd.startsWith("picu:"))
  }

  @Test
  fun `q-learner ai produces valid putd hand sizes`() {
    val trainer = QTrainer(rng = Random(42))
    trainer.train(100)
    val learner = QLearner(trainer.table, Random(42), epsilon = 0.0f)

    val controller = Controller()
    val id1 = controller.createSession()
    val id2 = controller.createSession()
    controller.handle("join:0", id1)
    controller.handle("join:1", id2)
    controller.handle("shuf:", id1)
    controller.handle("deal:", id1)

    val ai = AiPlayer(seed = 42L, qLearner = learner)
    var steps = 0
    while (steps < 5000) {
      val turn = controller.rooms[0].turn
      if (turn == -1) break
      val cmd = ai.decide(controller, turn)
      if (cmd.startsWith("putd:")) {
        val hand = Hand.fromJson(cmd.removePrefix("putd:"))
        val deck = controller.rooms[0].deck
        val expectedSize = if (deck.discardSize == 0) 1 else deck.lastSize
        assertTrue(
          "Hand size ${hand.size} should match expected $expectedSize",
          hand.size == expectedSize,
        )
      }
      val msg = controller.handle(cmd, turn)
      if (msg.id == "gameover") break
      steps++
    }
  }

  @Test
  fun `multiple games with q-learner ai do not crash`() {
    val trainer = QTrainer(rng = Random(42))
    trainer.train(50)
    val learner = QLearner(trainer.table, Random(42), epsilon = 0.1f)

    repeat(20) { i ->
      val controller = Controller()
      val id1 = controller.createSession()
      val id2 = controller.createSession()
      controller.handle("join:0", id1)
      controller.handle("join:1", id2)
      controller.handle("shuf:", id1)
      controller.handle("deal:", id1)

      val ai = AiPlayer(seed = i.toLong(), qLearner = learner)
      var steps = 0
      while (steps < 5000) {
        val turn = controller.rooms[0].turn
        if (turn == -1) break
        val cmd = ai.decide(controller, turn)
        val msg = controller.handle(cmd, turn)
        if (msg.id == "gameover") break
        steps++
      }
    }
  }
}
