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

/**
 * Compact state representation for Q-learning in President.
 *
 * Encodes:
 * - myRankCounts: 13 values (0-4) for ranks 3..A, 2s
 * - lastRank: 0-12 (rank index, 12 = 2s), -1 = no play yet
 * - lastSize: 1-4
 * - oppCounts: 3 values (0-13) for the other 3 players
 * - twosPlayed: whether 2s have been played this round
 */
data class QState(
  val myRankCounts: IntArray, // 13 entries: index 0=3s, 1=4s, ..., 10=As, 11=2s
  val lastRank: Int, // 0-12, -1 for no play
  val lastSize: Int, // 1-4
  val oppCounts: IntArray, // 3 entries
  val twosPlayed: Boolean,
) {
  companion object {
    const val NUM_RANKS = 13
    const val NUM_OPPONENTS = 3

    /**
     * Index into myRankCounts for a given rank32 value.
     * rank32 values are already 0-12: 3s=0, 4s=1, ..., As=11, 2s=12
     */
    fun rankIndex(rank32Value: Int): Int = rank32Value

    /** Build a QState from a hand and game context. */
    fun fromHand(
      hand: Hand,
      lastRank: Int,
      lastSize: Int,
      oppCounts: IntArray,
      twosPlayed: Boolean,
    ): QState {
      val counts = IntArray(NUM_RANKS)
      for (card in hand.toList()) {
        val idx = rankIndex(rank32(card))
        counts[idx]++
      }
      return QState(counts, lastRank, lastSize, oppCounts, twosPlayed)
    }
  }

  /** Produce a compact string key for use in a hash map. */
  fun key(): String {
    val sb = StringBuilder(64)
    for (c in myRankCounts) {
      sb.append(c)
    }
    sb.append('|').append(lastRank)
    sb.append('|').append(lastSize)
    for (c in oppCounts) {
      sb.append(c)
    }
    sb.append(if (twosPlayed) 'T' else 'F')
    return sb.toString()
  }

  /**
   * Simplified key that omits opponent counts and twosPlayed.
   * Reduces state space by ~2744x for a more compact Q-table.
   */
  fun simpleKey(): String {
    val sb = StringBuilder(32)
    for (c in myRankCounts) {
      sb.append(c)
    }
    sb.append('|').append(lastRank)
    sb.append('|').append(lastSize)
    return sb.toString()
  }

  /**
   * Bounded compact key for practical Q-table size.
   *
   * Encodes only the decision-relevant features:
   * - handSize (1-16)
   * - twosCount (0-4)
   * - acesCount (0-4)
   * - lowestPlayableRank (0-12, -1 if only 2s)
   * - lastRank (-1 to 12)
   * - lastSize (1-4)
   *
   * Max state space: 16 x 5 x 5 x 14 x 14 x 4 = 313,600
   * This ensures the Q-table stays bounded and converges with training.
   */
  fun compactKey(): String {
    val handSize = myRankCounts.sum()
    val twos = myRankCounts[12] // index 12 = 2s
    val aces = myRankCounts[10] // index 10 = Aces
    val lowest =
      (0 until 12)
        .firstOrNull { myRankCounts[it] > 0 }
        ?: -1
    val sb = StringBuilder(24)
    sb.append(handSize)
    sb.append('|').append(twos)
    sb.append('|').append(aces)
    sb.append('|').append(lowest)
    sb.append('|').append(lastRank)
    sb.append('|').append(lastSize)
    return sb.toString()
  }

  /**
   * Medium-granularity key for Q-learning.
   *
   * Adds highestRank to compactKey to break symmetry and increase
   * state discrimination without exploding the state space.
   *
   * Features:
   * - handSize (1-16)
   * - twosCount (0-4)
   * - highestRank (0-12, -1 if empty)
   * - lowestRank (0-12, -1 if only 2s)
   * - lastRank (-1 to 12)
   * - lastSize (1-4)
   *
   * Max state space: 16 x 5 x 14 x 14 x 14 x 4 = 4,390,400
   * In practice: ~50K-200K reachable states.
   */
  fun mediumKey(): String {
    val handSize = myRankCounts.sum()
    val twos = myRankCounts[12] // index 12 = 2s
    val highest =
      (11 downTo 0)
        .firstOrNull { myRankCounts[it] > 0 }
        ?: -1
    val lowest =
      (0 until 12)
        .firstOrNull { myRankCounts[it] > 0 }
        ?: -1
    val sb = StringBuilder(24)
    sb.append(handSize)
    sb.append('|').append(twos)
    sb.append('|').append(highest)
    sb.append('|').append(lowest)
    sb.append('|').append(lastRank)
    sb.append('|').append(lastSize)
    return sb.toString()
  }

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is QState) return false
    return myRankCounts.contentEquals(other.myRankCounts) &&
      lastRank == other.lastRank &&
      lastSize == other.lastSize &&
      oppCounts.contentEquals(other.oppCounts) &&
      twosPlayed == other.twosPlayed
  }

  override fun hashCode(): Int {
    var result = myRankCounts.contentHashCode()
    result = 31 * result + lastRank
    result = 31 * result + lastSize
    result = 31 * result + oppCounts.contentHashCode()
    result = 31 * result + twosPlayed.hashCode()
    return result
  }
}