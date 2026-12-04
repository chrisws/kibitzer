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
 * Headless 4-player President simulation for Q-learning training.
 * No Android dependencies — pure Kotlin.
 */
class PresidentSim(
  private val rng: Random = Random.Default,
) {
  companion object {
    const val MAX_TURNS = 2000
  }
  data class SimPlayer(
    val id: Int,
    val hand: Hand = Hand(),
  )

  data class SimResult(
    val winnerId: Int,
    val placements: IntArray,
    val totalTurns: Int,
  )

  val players: List<SimPlayer> = (0 until 4).map { SimPlayer(it) }
  val deck = Deck()
  var currentPlayer: Int = 0
  var twosPlayed: Boolean = false
  var gameOver: Boolean = false
  var totalTurns: Int = 0
  private val finishOrder = mutableListOf<Int>()
  private val mustPlay = BooleanArray(4)

  fun newGame() {
    // Reset deck state deterministically
    deck.clearDiscard()
    deck.pack.clear()
    for (card in Card.entries) {
      deck.pack.add(card)
    }
    // Fisher-Yates shuffle with injected RNG for determinism
    for (i in deck.pack.size - 1 downTo 1) {
      val j = rng.nextInt(i + 1)
      deck.pack.swap(i, j)
    }
    players.forEach { p ->
      p.hand.clear()
      repeat(13) {
        if (deck.packSize > 0) {
          p.hand.add(deck.pack.pop())
        }
      }
      p.hand.sort(::rank32)
    }
    currentPlayer = 0
    twosPlayed = false
    gameOver = false
    totalTurns = 0
    finishOrder.clear()
    mustPlay.fill(false)
  }

  fun currentState(): QState {
    val p = players[currentPlayer]
    val lastRank = deck.lastPlay?.let { rank32(it) } ?: -1
    val lastSize = if (deck.discardSize == 0) 1 else deck.lastSize
    val oppCounts = IntArray(3)
    var oppIdx = 0
    for (i in players.indices) {
      if (i != currentPlayer) {
        oppCounts[oppIdx++] = players[i].hand.size
      }
    }
    return QState.fromHand(p.hand, lastRank, lastSize, oppCounts, twosPlayed)
  }

  fun validActions(): List<Int> {
    val p = players[currentPlayer]
    val actions = mutableListOf<Int>()
    val hand = p.hand

    if (!mustPlay[currentPlayer] && hand.size <= 13) {
      if (deck.packSize > 0) {
        actions.add(QTable.ACTION_PICKUP_DECK)
      }
      if (deck.discardSize > 0) {
        actions.add(QTable.ACTION_PICKUP_DISCARD)
      }
    }

    val lastRank = deck.lastPlay?.let { rank32(it) }
    val neededSize = if (deck.discardSize == 0) 1 else deck.lastSize
    val byRank = hand.toList().groupBy { rank32(it) }
    val forcedPlay = mustPlay[currentPlayer]

    for ((rank, cards) in byRank) {
      if (cards.size < neededSize) continue
      val valid =
        if (rank == 12) true
        else if (lastRank == null) true
        else if (lastRank == 12) true
        else if (forcedPlay) true
        else rank > lastRank
      if (valid) {
        val action = QTable.rank32ToAction(rank)
        if (action >= 0) {
          actions.add(action)
        }
      }
    }
    // If no actions available, force-play lowest rank (clears discard)
    if (actions.isEmpty()) {
      val lowest = hand.toList().minByOrNull { rank32(it) }
      if (lowest != null) {
        val action = QTable.rank32ToAction(rank32(lowest))
        if (action >= 0) {
          actions.add(action)
        }
      }
    }
    return actions
  }

  fun takeAction(action: Int): Float {
    if (gameOver) return 0f
    if (totalTurns >= MAX_TURNS) {
      forceEnd()
      return 0f
    }
    totalTurns++
    val p = players[currentPlayer]
    var reward = -0.01f

    when {
      action == QTable.ACTION_PICKUP_DECK -> {
        deck.pickup(p.hand, 1)
        p.hand.sort(::rank32)
      }

      action == QTable.ACTION_PICKUP_DISCARD -> {
        deck.takeDiscard(p.hand)
        p.hand.sort(::rank32)
        mustPlay[p.id] = true
      }

      else -> {
        val rank = QTable.actionToRank32(action)
        if (rank < 0) return 0f
        val lastRankBefore = deck.lastPlay?.let { rank32(it) }
        val neededSize = if (deck.discardSize == 0) 1 else deck.lastSize
        val rankCount = p.hand.toList().count { rank32(it) == rank }
        val playCount = if (rankCount == 4) 4 else neededSize
        val toPlay = p.hand.toList().filter { rank32(it) == rank }.take(playCount)
        val playHand = Hand()
        toPlay.forEach {
          playHand.add(it)
          p.hand.remove(it)
        }
        if (rank == 12) twosPlayed = true
        mustPlay[p.id] = false
        deck.putdown(playHand)

        if (rank == 12 || toPlay.size == 4) {
          deck.clearDiscard()
        } else if (lastRankBefore != null && rank < lastRankBefore) {
          deck.clearDiscard()
        }

        if (p.hand.size == 0) {
          finishOrder.add(p.id)
          reward += 10f
          if (finishOrder.size == 4) {
            gameOver = true
          } else {
            advanceTurnSkippingFinished()
            return reward
          }
        } else {
          advanceTurn()
        }
      }
    }
    return reward
  }

  fun finalReward(playerId: Int): Float {
    val placement = finishOrder.indexOf(playerId)
    return when (placement) {
      0 -> 10f
      1 -> 3f
      2 -> -3f
      3 -> -10f
      else -> 0f
    }
  }

  fun result(): SimResult {
    val placements = IntArray(4) { 3 }
    finishOrder.forEachIndexed { idx, pid -> placements[pid] = idx }
    return SimResult(finishOrder.firstOrNull() ?: -1, placements, totalTurns)
  }

  private fun advanceTurn() {
    var next = (currentPlayer + 1) % 4
    var count = 0
    while (players[next].hand.size == 0 && count < 4) {
      next = (next + 1) % 4
      count++
    }
    currentPlayer = next
  }

  private fun advanceTurnSkippingFinished() {
    var next = (currentPlayer + 1) % 4
    var count = 0
    while (players[next].hand.size == 0 && count < 4) {
      next = (next + 1) % 4
      count++
    }
    currentPlayer = next
  }

  private fun forceEnd() {
    val remaining = players.filter { it.hand.size > 0 }
      .sortedBy { it.hand.size }
    remaining.forEach { p ->
      if (p.id !in finishOrder) {
        finishOrder.add(p.id)
      }
    }
    gameOver = true
  }
}