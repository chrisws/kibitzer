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

import kotlin.random.Random

class BattleBugsAi(
  private val seed: Long = 0L,
  private val difficulty: Difficulty = Difficulty.MEDIUM,
) {
  enum class Difficulty { EASY, MEDIUM, HARD }

  private val rng = Random(seed)

  /**
   * Decide the next move for the given player.
   * Returns a command string: "F{sector}{x}{y}" or "P{sector}{x}{y}".
   * Returns "S000" if done reviewing.
   * Returns "skip:" if not this player's turn.
   */
  fun decide(
    controller: BattleBugsController,
    playerNum: Int,
  ): String {
    if (controller.currentPlayer != playerNum) return "skip:"

    val state = if (playerNum == 1) controller.player1 else controller.player2

    return when (state.mode) {
      BattleBugsState.Mode.REVIEW -> {
        "S000"
      }

      // done reviewing
      BattleBugsState.Mode.ATTACK -> {
        when (difficulty) {
          Difficulty.EASY -> state.easyAttack()
          Difficulty.MEDIUM -> state.nextAttack()
          Difficulty.HARD -> state.hardAttack()
        }
      }

      else -> {
        "skip:"
      } // waiting for opponent
    }
  }
}
