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
  var alpha: Float = 0.3f,
  var gamma: Float = 0.99f,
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
      var lastP0Key = ""
      var lastP0Action = -1

      while (!sim.gameOver && gameTurns < 200) {
        val playerId = sim.currentPlayer
        val state = sim.currentState()
        val stateKey = state.leanKey()
        val valid = sim.validActions()

        if (valid.isEmpty()) break

        // Player 0: epsilon-greedy Q-table; Players 1-3: heuristic
        val action =
          if (playerId == 0) {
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
          } else {
            heuristicAction(sim, playerId)
          }

        // Capture hand size before action for reduction bonus
        val handBefore = sim.players[playerId].hand.size

        // Shaped reward — pickup penalties dominate so AI prefers playing cards
        val baseReward =
          when (action) {
            QTable.ACTION_PICKUP_DECK -> -0.10f
            QTable.ACTION_PICKUP_DISCARD -> -0.15f
            QTable.ACTION_PLAY_2 -> 0.05f
            else -> 0.02f
          }

        // Take action
        sim.takeAction(action)
        gameTurns++

        // Bonus for reducing hand size — directly rewards progress toward finishing
        val handAfter = sim.players[playerId].hand.size
        val reductionBonus = 0.10f * (handBefore - handAfter).toFloat()
        val shapedReward = baseReward + reductionBonus

        // TD update — only for player 0 (the AI)
        if (playerId == 0) {
          lastP0Key = stateKey
          lastP0Action = action
          if (!sim.gameOver) {
            val nextState = sim.currentState()
            val nextStateKey = nextState.leanKey()
            val nextMaxQ = table.maxQ(nextStateKey)
            table.update(stateKey, action, shapedReward, nextMaxQ, alpha, gamma)
          } else {
            val result = sim.result()
            val placement = result.placements[playerId]
            val terminalReward =
              when (placement) {
                0 -> 5.0f
                1 -> 2.0f
                2 -> -2.0f
                else -> -5.0f
              }
            table.update(stateKey, action, shapedReward + terminalReward, 0f, alpha, gamma)
            if (placement == 0) wins++
          }
        }
      }

      // Cap hit — give hand-size-based terminal reward to player 0
      if (!sim.gameOver && lastP0Key.isNotEmpty() && lastP0Action >= 0) {
        val p0HandSize = sim.players[0].hand.size
        val capReward = ((13 - p0HandSize).toFloat() / 13.0f) * 10.0f
        table.update(lastP0Key, lastP0Action, capReward, 0f, alpha, gamma)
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
   * Simple heuristic for non-AI opponents during training.
   * Plays lowest valid card, uses 2s when hand > 3, picks up otherwise.
   */
  private fun heuristicAction(
    sim: PresidentSim,
    playerId: Int,
  ): Int {
    val hand = sim.players[playerId].hand
    val valid = sim.validActions()
    if (valid.isEmpty()) return QTable.ACTION_PICKUP_DISCARD

    // Play 2s when hand is large enough
    if (hand.size > 3 && QTable.ACTION_PLAY_2 in valid) {
      return QTable.ACTION_PLAY_2
    }

    // Play lowest valid rank
    val playActions = valid.filter { it in QTable.ACTION_PLAY_3..QTable.ACTION_PLAY_A }
    if (playActions.isNotEmpty()) {
      return playActions.min()
    }

    return QTable.ACTION_PICKUP_DISCARD
  }

  /**
   * Evaluate the trained Q-table by running [episodes] games.
   * Player 0 uses the greedy Q-table; players 1-3 use heuristic.
   * Returns win rate for player 0.
   */
  fun evaluate(episodes: Int): Float {
    val sim = PresidentSim(rng)
    var wins = 0
    for (ep in 0 until episodes) {
      sim.newGame()
      var gameTurns = 0
      while (!sim.gameOver && gameTurns < 200) {
        val playerId = sim.currentPlayer
        val state = sim.currentState()
        val stateKey = state.leanKey()
        val valid = sim.validActions()
        if (valid.isEmpty()) break

        val action =
          if (playerId == 0) {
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
            heuristicAction(sim, playerId)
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
