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

import java.io.File
import kotlin.random.Random

/**
 * Offline training entry point for the President Q-learning AI.
 *
 * Run via: ./gradlew :app:train
 *
 * Trains a Q-table over [episodes] simulated games, then saves
 * the result to the assets directory.
 */
fun main(args: Array<String>) {
  val episodes = args.firstOrNull()?.toIntOrNull() ?: 300_000
  val seed = args.getOrNull(1)?.toLongOrNull() ?: 42L
  val outputPath =
    args.getOrNull(2)
      ?: "src/main/assets/qtable_president.txt"

  println("=== President Q-Learning Trainer ===")
  println("Episodes: $episodes")
  println("Seed: $seed")
  println("Output: $outputPath")
  println()

  val rng = Random(seed)
  val trainer =
    QTrainer(
      rng = rng,
      alpha = 0.3f,
      gamma = 0.99f,
      epsilon = 1.0f,
      epsilonDecay = 0.99995f,
      epsilonMin = 0.05f,
    )

  val start = System.currentTimeMillis()
  trainer.train(episodes)
  val elapsed = System.currentTimeMillis() - start

  println()
  println("=== Training Complete ===")
  println("Time: ${elapsed}ms (${elapsed / 1000}.${(elapsed % 1000) / 100}s)")
  println("States learned: ${trainer.stats.statesLearned}")
  println("Total turns: ${trainer.stats.totalTurns}")
  println("Final epsilon: ${"%.4f".format(trainer.stats.finalEpsilon)}")
  println()

  // Evaluate with greedy policy
  println("=== Evaluation (greedy vs random, 1000 episodes) ===")
  val evalStart = System.currentTimeMillis()
  val winRate = trainer.evaluate(1000)
  val evalElapsed = System.currentTimeMillis() - evalStart
  println("Win rate (player 0): ${"%.1f".format(winRate * 100)}%")
  println("Eval time: ${evalElapsed}ms")
  println()

  // Diagnostic: run 5 games with detailed output
  println("=== Diagnostic (5 games) ===")
  val debugRng = Random(99L)
  val debugSim = PresidentSim(debugRng)
  for (g in 1..5) {
    debugSim.newGame()
    var turns = 0
    var p0Actions = mutableListOf<String>()
    while (!debugSim.gameOver && turns < 200) {
      val pid = debugSim.currentPlayer
      val state = debugSim.currentState()
      val key = state.leanKey()
      val valid = debugSim.validActions()
      if (valid.isEmpty()) break

      val action =
        if (pid == 0) {
          var bestA = valid[0]
          var bestQ = trainer.table.get(key, bestA)
          for (a in valid) {
            val q = trainer.table.get(key, a)
            if (q > bestQ) {
              bestQ = q
              bestA = a
            }
          }
          bestA
        } else {
          valid[debugRng.nextInt(valid.size)]
        }

      if (pid == 0 && p0Actions.size < 8) {
        p0Actions.add("t$turns:a$action(Q=${"%.2f".format(trainer.table.get(key, action))})")
      }
      debugSim.takeAction(action)
      turns++
    }
    val result = debugSim.result()
    println("Game $g: $turns turns, placements=${result.placements.contentToString()}")
    println("  P0 actions: ${p0Actions.joinToString(" ")}")
  }
  println()

  // Save Q-table
  val outFile = File(outputPath).absoluteFile
  println("Working dir: ${System.getProperty("user.dir")}")
  println("Absolute output: ${outFile.path}")
  outFile.parentFile?.mkdirs()
  val json = trainer.table.toJson()
  outFile.writeText(json)
  println("Saved Q-table to: ${outFile.path}")
  println("File exists: ${outFile.exists()}")
  println("File size: ${"%.1f".format(outFile.length() / 1024.0)} KB")
  println("States: ${trainer.table.size}")
}
