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

/**
 * Wraps a trained QTable for action selection during gameplay.
 * Falls back to greedy heuristic if the state is unseen.
 */
class QLearner(
  val table: QTable,
  private val rng: Random = Random.Default,
  var epsilon: Float = 0.1f,
) {
  /**
   * Select an action for the given state.
   *
   * @param stateKey the encoded state key
   * @param validActions list of valid action indices
   * @return the chosen action index, or -1 if no valid actions
   */
  fun chooseAction(
    stateKey: String,
    validActions: List<Int>,
  ): Int {
    if (validActions.isEmpty()) return -1

    // Epsilon-greedy
    if (rng.nextFloat() < epsilon) {
      return validActions[rng.nextInt(validActions.size)]
    }

    // Greedy: pick highest Q among valid actions
    var bestA = validActions[0]
    var bestQ = table.get(stateKey, bestA)
    for (a in validActions) {
      val q = table.get(stateKey, a)
      if (q > bestQ) {
        bestQ = q
        bestA = a
      }
    }
    return bestA
  }

  /**
   * Check if the Q-table has seen this state before.
   */
  fun hasSeenState(stateKey: String): Boolean = table.contains(stateKey)
}
