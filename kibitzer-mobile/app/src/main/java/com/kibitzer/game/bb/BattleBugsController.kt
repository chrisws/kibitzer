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

class BattleBugsController(
  val player1: BattleBugsState,
  val player2: BattleBugsState,
) {
  var currentPlayer: Int = 1 // 1 or 2
    private set
  var gameOver: Boolean = false
    private set
  var winner: Int = 0 // 1 or 2
    private set

  // Score tracking
  var score1: Int = 0
    private set
  var score2: Int = 0
    private set

  fun startGame() {
    player1.active = true
    player2.active = true
    currentPlayer = 1
    gameOver = false
    winner = 0
    score1 = 0
    score2 = 0
    player1.beginAttack()
  }

  /**
   * Handle a fire command from the current player.
   * The payload is "{sector}{x}{y}" (3 digits).
   * Returns the response packet to send to the opponent.
   */
  fun handleFire(payload: String): String {
    val sector = payload[0].digitToInt()
    val x = payload[1].digitToInt()
    val y = payload[2].digitToInt()

    val attacker = if (currentPlayer == 1) player1 else player2
    val defender = if (currentPlayer == 1) player2 else player1

    attacker.beginAttack()
    val response = defender.onIncomingFire(sector, x, y)

    // Update scores
    if (response[0] == 'H') {
      if (currentPlayer == 1) score1 += 10 else score2 += 10
    }
    if (response[0] == 'D') {
      if (currentPlayer == 1) score1 += 100 else score2 += 100
    }

    return response
  }

  /**
   * Handle a probe command from the current player.
   * The payload is "{sector}{x}{y}" (3 digits).
   * Returns the response packet to send to the opponent.
   */
  fun handleProbe(payload: String): String {
    val sector = payload[0].digitToInt()
    val x = payload[1].digitToInt()
    val y = payload[2].digitToInt()

    val attacker = if (currentPlayer == 1) player1 else player2
    val defender = if (currentPlayer == 1) player2 else player1

    if (!attacker.probeCache.loadProbe()) {
      return "E000" // error: no probes left
    }

    attacker.beginAttack()
    val response = defender.onIncomingProbe(sector, x, y)
    return response
  }

  /**
   * Handle the result of an outgoing fire/probe.
   * Called by the attacker when they receive the defender's response.
   * The packet is the response from handleFire/handleProbe.
   * Advances the turn after processing.
   */
  fun handleResult(packet: String) {
    val attacker = if (currentPlayer == 1) player1 else player2
    val defender = if (currentPlayer == 1) player2 else player1
    attacker.onFireResult(packet)
    // Check for game over after result is processed
    if (!defender.active) {
      gameOver = true
      winner = currentPlayer
    }
    // Advance turn and set next player to attack mode
    if (!gameOver) {
      currentPlayer = if (currentPlayer == 1) 2 else 1
      val nextPlayer = if (currentPlayer == 1) player1 else player2
      nextPlayer.beginAttack()
    }
  }

  /**
   * Handle a review-complete signal.
   */
  fun handleReviewDone() {
    val player = if (currentPlayer == 1) player1 else player2
    player.beginRemote()
  }

  /**
   * Handle a quit signal.
   */
  fun handleQuit() {
    player1.active = false
    player2.active = false
    gameOver = true
  }

  fun isGameOver(): Boolean = gameOver
}
