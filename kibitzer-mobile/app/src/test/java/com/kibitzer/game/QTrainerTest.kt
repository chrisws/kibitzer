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
import org.junit.Test
import kotlin.random.Random

class QTrainerTest {
  @Test
  fun `train populates q-table`() {
    val trainer = QTrainer(rng = Random(42))
    trainer.train(50)
    assertTrue("Q-table should have states after training", trainer.table.size > 0)
  }

  @Test
  fun `train records stats`() {
    val trainer = QTrainer(rng = Random(42))
    trainer.train(100)
    assertEquals(100, trainer.stats.episodes)
    assertTrue(trainer.stats.totalTurns > 0)
    assertTrue(trainer.stats.statesLearned > 0)
  }

  @Test
  fun `epsilon decays during training`() {
    val trainer =
      QTrainer(
        rng = Random(42),
        epsilon = 1.0f,
        epsilonDecay = 0.95f,
        epsilonMin = 0.05f,
      )
    trainer.train(100)
    assertTrue("Epsilon should have decayed", trainer.epsilon < 1.0f)
    assertTrue("Epsilon should be above minimum", trainer.epsilon >= 0.05f)
  }

  @Test
  fun `evaluate returns value between 0 and 1`() {
    val trainer = QTrainer(rng = Random(42))
    trainer.train(100)
    val winRate = trainer.evaluate(50)
    assertTrue("Win rate should be 0-1", winRate in 0f..1f)
  }

  @Test
  fun `training is deterministic with same seed`() {
    val t1 = QTrainer(rng = Random(123))
    t1.train(20)
    val t2 = QTrainer(rng = Random(123))
    t2.train(20)
    // Same seed should produce same number of learned states
    assertEquals(t1.table.size, t2.table.size)
    // And same total turns
    assertEquals(t1.stats.totalTurns, t2.stats.totalTurns)
  }

  @Test
  fun `q-table serializes after training`() {
    val trainer = QTrainer(rng = Random(42))
    trainer.train(30)
    val json = trainer.table.toJson()
    assertTrue("JSON should not be empty", json.length > 2)
    val restored = QTable.fromJson(json)
    assertEquals(trainer.table.size, restored.size)
  }

  @Test
  fun `longer training increases state coverage`() {
    val t1 = QTrainer(rng = Random(42))
    t1.train(20)
    val t2 = QTrainer(rng = Random(42))
    t2.train(200)
    assertTrue(
      "More training should learn more states",
      t2.table.size >= t1.table.size,
    )
  }
}
