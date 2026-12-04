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
 * Q-learning trainer for President.
 *
 * Runs simulated 4-player games, updating a Q-table using
 * epsilon-greedy exploration and the standard Q-update rule:
 *
 *   Q(s,a) += alpha * (reward + gamma * max(Q(s',a')) - Q(s,a))
 */
class QTrainer(
  val table: QTable = QTable(),
  private val rng: Random = Random.Default,
  var alpha: Float = 0.5f,
  var gamma: Float = 0.999f,
  var epsilon: Float = 1.0f,
  var epsilonDecay: Float = 0.9999f,
  var epsilonMin: Float = 0.05f,
) {
  data class TrainingStats(
    val episodes: Int,
    val totalTurns: Int,
    val statesLearned: Int,
    val avgWinRate: Float,
    val finalEpsilon: Float,
  )

  var stats: TrainingStats = TrainingStats(0, 0, 0, 0f, 1.0f)
    private set

  /**
   * Run training for [episodes] games.
   * Each game is a full 4-player President round.
   */
  fun train(episodes: Int) {
    var totalTurns = 0
    var wins = 0
    val sim = PresidentSim(rng)

    for (ep in 0 until episodes) {
      sim.newGame()
      var gameTurns = 0

      while (!sim.gameOver && gameTurns < 2000) {
        val playerId = sim.currentPlayer
        val state = sim.currentState()
        val stateKey = state.mediumKey()
        val valid = sim.validActions()

        if (valid.isEmpty()) break

        // Epsilon-greedy action selection
        val action =
          if (rng.nextFloat() < epsilon) {
            valid[rng.nextInt(valid.size)]
          } else {
            var bestA = valid[0]
            var bestQ = table.get(stateKey, bestA)
            for (a in valid) {
              val q = table.get(stateKey, a)
              if (q > bestQ) {
                bestQ = q
                bestA = a
              }
            }
            bestA
          }

        // Shaped reward for dense learning signal
        val shapedReward = when (action) {
          QTable.ACTION_PICKUP_DECK -> -0.05f
          QTable.ACTION_PICKUP_DISCARD -> -0.1f
          QTable.ACTION_PLAY_2 -> 0.2f
          else -> 0.1f
        }

        // Take action
        sim.takeAction(action)
        gameTurns++

        // TD update
        if (!sim.gameOver) {
          val nextState = sim.currentState()
          val nextStateKey = nextState.mediumKey()
          val nextMaxQ = table.maxQ(nextStateKey)
          table.update(stateKey, action, shapedReward, nextMaxQ, alpha, gamma)
        } else {
          // Terminal: add placement reward, no bootstrap
          val result = sim.result()
          val placement = result.placements[playerId]
          val terminalReward =
            when (placement) {
              0 -> 1.0f
              1 -> 0.5f
              2 -> -0.5f
              else -> -1.0f
            }
          table.update(stateKey, action, shapedReward + terminalReward, 0f, alpha, gamma)
          if (placement == 0) wins++
        }
      }

      totalTurns += gameTurns
      epsilon = (epsilon * epsilonDecay).coerceAtLeast(epsilonMin)

      if (ep % 1000 == 0) {
        stats =
          TrainingStats(
            ep,
            totalTurns,
            table.size,
            wins.toFloat() / ep.coerceAtLeast(1),
            epsilon,
          )
      }
    }

    stats =
      TrainingStats(
        episodes,
        totalTurns,
        table.size,
        wins.toFloat() / episodes.coerceAtLeast(1),
        epsilon,
      )
  }

  /**
   * Evaluate the trained Q-table by running [episodes] games.
   * Player 0 uses the greedy Q-table; players 1-3 play randomly.
   * Returns win rate for player 0.
   */
  fun evaluate(episodes: Int): Float {
    val sim = PresidentSim(rng)
    var wins = 0
    for (ep in 0 until episodes) {
      sim.newGame()
      var gameTurns = 0
      while (!sim.gameOver && gameTurns < 2000) {
        val playerId = sim.currentPlayer
        val state = sim.currentState()
        val stateKey = state.mediumKey()
        val valid = sim.validActions()
        if (valid.isEmpty()) break

        val action =
          if (playerId == 0) {
            // Greedy: pick best Q among valid actions
            var bestA = valid[0]
            var bestQ = table.get(stateKey, bestA)
            for (a in valid) {
              val q = table.get(stateKey, a)
              if (q > bestQ) {
                bestQ = q
                bestA = a
              }
            }
            bestA
          } else {
            // Random for opponents
            valid[rng.nextInt(valid.size)]
          }

        sim.takeAction(action)
        gameTurns++
      }
      if (sim.gameOver) {
        val result = sim.result()
        if (result.placements[0] == 0) wins++
      }
    }
    return wins.toFloat() / episodes
  }
}