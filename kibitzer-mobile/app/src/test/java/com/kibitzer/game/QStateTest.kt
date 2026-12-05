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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QStateTest {
  @Test
  fun `rankIndex maps 2s to index 12`() {
    assertEquals(12, QState.rankIndex(12))
  }

  @Test
  fun `rankIndex maps 3s to index 0`() {
    assertEquals(0, QState.rankIndex(0))
  }

  @Test
  fun `rankIndex maps Aces to index 11`() {
    assertEquals(11, QState.rankIndex(11))
  }

  @Test
  fun `fromHand counts cards by rank`() {
    val hand =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.THREE_DIAMONDS)
        add(Card.FOUR_CLUBS)
        add(Card.ACE_SPADES)
      }
    val state = QState.fromHand(hand, -1, 1, intArrayOf(13, 13, 13), false)
    assertEquals(2, state.myRankCounts[0]) // 3s
    assertEquals(1, state.myRankCounts[1]) // 4s
    assertEquals(1, state.myRankCounts[11]) // Aces
    assertEquals(0, state.myRankCounts[12]) // 2s
  }

  @Test
  fun `fromHand counts 2s at index 12`() {
    val hand =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.TWO_HEARTS)
      }
    val state = QState.fromHand(hand, -1, 1, intArrayOf(13, 13, 13), false)
    assertEquals(2, state.myRankCounts[12])
  }

  @Test
  fun `equality works with contentEquals`() {
    val s1 = QState(intArrayOf(1, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0), 3, 2, intArrayOf(10, 11, 12), false)
    val s2 = QState(intArrayOf(1, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0), 3, 2, intArrayOf(10, 11, 12), false)
    assertEquals(s1, s2)
    assertEquals(s1.hashCode(), s2.hashCode())
  }

  @Test
  fun `leanKey encodes handSize twos highest lowest lastRank lastSize`() {
    val counts = IntArray(13)
    counts[0] = 2 // two 3s
    counts[1] = 1 // one 4
    counts[11] = 1 // one Ace
    counts[12] = 1 // one 2
    val state = QState(counts, 5, 2, intArrayOf(10, 11, 12), false)
    // handSize=5, twos=1, highest=11(A), lowest=0(3), lastRank=5, lastSize=2
    assertEquals("5|1|11|0|5|2", state.leanKey())
  }

  @Test
  fun `leanKey handles no non-2 cards`() {
    val counts = IntArray(13)
    counts[12] = 3 // three 2s only
    val state = QState(counts, -1, 1, intArrayOf(13, 13, 13), false)
    // handSize=3, twos=3, highest=-1, lowest=-1, lastRank=-1, lastSize=1
    assertEquals("3|3|-1|-1|-1|1", state.leanKey())
  }

  @Test
  fun `leanKey differs for different hand sizes`() {
    val c1 = IntArray(13)
    c1[0] = 1
    val c2 = IntArray(13)
    c2[0] = 2
    val s1 = QState(c1, -1, 1, intArrayOf(13, 13, 13), false)
    val s2 = QState(c2, -1, 1, intArrayOf(13, 13, 13), false)
    assertNotEquals(s1.leanKey(), s2.leanKey())
  }

  @Test
  fun `leanKey ignores opponent counts`() {
    val counts = IntArray(13)
    counts[3] = 1
    val s1 = QState(counts, 0, 1, intArrayOf(13, 13, 13), false)
    val s2 = QState(counts, 0, 1, intArrayOf(5, 8, 11), false)
    assertEquals(s1.leanKey(), s2.leanKey())
  }
}
