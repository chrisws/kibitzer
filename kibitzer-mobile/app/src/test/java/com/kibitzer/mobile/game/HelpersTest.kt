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

package com.kibitzer.mobile.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HelpersTest {
  // --- rankToChar ---

  @Test
  fun `rankToChar maps 0 to 2`() {
    assertEquals('2', rankToChar(0))
  }

  @Test
  fun `rankToChar maps 1 to 3`() {
    assertEquals('3', rankToChar(1))
  }

  @Test
  fun `rankToChar maps 2 to 4`() {
    assertEquals('4', rankToChar(2))
  }

  @Test
  fun `rankToChar maps 3 to 5`() {
    assertEquals('5', rankToChar(3))
  }

  @Test
  fun `rankToChar maps 4 to 6`() {
    assertEquals('6', rankToChar(4))
  }

  @Test
  fun `rankToChar maps 5 to 7`() {
    assertEquals('7', rankToChar(5))
  }

  @Test
  fun `rankToChar maps 6 to 8`() {
    assertEquals('8', rankToChar(6))
  }

  @Test
  fun `rankToChar maps 7 to 9`() {
    assertEquals('9', rankToChar(7))
  }

  @Test
  fun `rankToChar maps 8 to X`() {
    assertEquals('X', rankToChar(8))
  }

  @Test
  fun `rankToChar maps 9 to J`() {
    assertEquals('J', rankToChar(9))
  }

  @Test
  fun `rankToChar maps 10 to Q`() {
    assertEquals('Q', rankToChar(10))
  }

  @Test
  fun `rankToChar maps 11 to K`() {
    assertEquals('K', rankToChar(11))
  }

  @Test
  fun `rankToChar maps 12 to A`() {
    assertEquals('A', rankToChar(12))
  }

  @Test
  fun `rankToChar returns question mark for out of range`() {
    assertEquals('?', rankToChar(-1))
    assertEquals('?', rankToChar(13))
    assertEquals('?', rankToChar(100))
  }

  // --- cardDisplayName ---

  @Test
  fun `cardDisplayName two of clubs`() {
    assertEquals("Two of Clubs", cardDisplayName(Card.TWO_CLUBS))
  }

  @Test
  fun `cardDisplayName three of diamonds`() {
    assertEquals("Three of Diamonds", cardDisplayName(Card.THREE_DIAMONDS))
  }

  @Test
  fun `cardDisplayName four of hearts`() {
    assertEquals("Four of Hearts", cardDisplayName(Card.FOUR_HEARTS))
  }

  @Test
  fun `cardDisplayName five of spades`() {
    assertEquals("Five of Spades", cardDisplayName(Card.FIVE_SPADES))
  }

  @Test
  fun `cardDisplayName six of clubs`() {
    assertEquals("Six of Clubs", cardDisplayName(Card.SIX_CLUBS))
  }

  @Test
  fun `cardDisplayName seven of diamonds`() {
    assertEquals("Seven of Diamonds", cardDisplayName(Card.SEVEN_DIAMONDS))
  }

  @Test
  fun `cardDisplayName eight of hearts`() {
    assertEquals("Eight of Hearts", cardDisplayName(Card.EIGHT_HEARTS))
  }

  @Test
  fun `cardDisplayName nine of spades`() {
    assertEquals("Nine of Spades", cardDisplayName(Card.NINE_SPADES))
  }

  @Test
  fun `cardDisplayName ten of clubs`() {
    assertEquals("Ten of Clubs", cardDisplayName(Card.TEN_CLUBS))
  }

  @Test
  fun `cardDisplayName jack of diamonds`() {
    assertEquals("Jack of Diamonds", cardDisplayName(Card.JACK_DIAMONDS))
  }

  @Test
  fun `cardDisplayName queen of hearts`() {
    assertEquals("Queen of Hearts", cardDisplayName(Card.QUEEN_HEARTS))
  }

  @Test
  fun `cardDisplayName king of spades`() {
    assertEquals("King of Spades", cardDisplayName(Card.KING_SPADES))
  }

  @Test
  fun `cardDisplayName ace of clubs`() {
    assertEquals("Ace of Clubs", cardDisplayName(Card.ACE_CLUBS))
  }

  @Test
  fun `cardDisplayName ace of diamonds`() {
    assertEquals("Ace of Diamonds", cardDisplayName(Card.ACE_DIAMONDS))
  }

  @Test
  fun `cardDisplayName ace of hearts`() {
    assertEquals("Ace of Hearts", cardDisplayName(Card.ACE_HEARTS))
  }

  @Test
  fun `cardDisplayName ace of spades`() {
    assertEquals("Ace of Spades", cardDisplayName(Card.ACE_SPADES))
  }

  // --- randomElement ---

  @Test
  fun `randomElement returns element from list`() {
    val list = listOf("a", "b", "c")
    val rng = Random(42)
    val result = list.randomElement(rng)
    assertTrue(result in list)
  }

  @Test
  fun `randomElement single element list`() {
    val list = listOf(42)
    val rng = Random(42)
    assertEquals(42, list.randomElement(rng))
  }

  @Test
  fun `randomElement with fixed seed is deterministic`() {
    val list = listOf(1, 2, 3, 4, 5)
    val r1 = list.randomElement(Random(123))
    val r2 = list.randomElement(Random(123))
    assertEquals(r1, r2)
  }

  // --- rank2A ---

  @Test
  fun `rank2A maps 2 to 0`() {
    assertEquals(0, rank2A(Card.TWO_CLUBS))
  }

  @Test
  fun `rank2A maps 3 to 1`() {
    assertEquals(1, rank2A(Card.THREE_CLUBS))
  }

  @Test
  fun `rank2A maps A to 12`() {
    assertEquals(12, rank2A(Card.ACE_CLUBS))
  }

  @Test
  fun `rank2A maps X to 8`() {
    assertEquals(8, rank2A(Card.TEN_CLUBS))
  }

  @Test
  fun `rank2A maps J to 9`() {
    assertEquals(9, rank2A(Card.JACK_CLUBS))
  }

  @Test
  fun `rank2A maps Q to 10`() {
    assertEquals(10, rank2A(Card.QUEEN_CLUBS))
  }

  @Test
  fun `rank2A maps K to 11`() {
    assertEquals(11, rank2A(Card.KING_CLUBS))
  }
}