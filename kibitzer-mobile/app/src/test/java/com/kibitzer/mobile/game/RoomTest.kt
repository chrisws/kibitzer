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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomTest {
  @Test
  fun `default maxSlots is 6`() {
    val room = Room()
    assertEquals(6, room.slots.size)
  }

  @Test
  fun `custom maxSlots`() {
    val room = Room(4)
    assertEquals(4, room.slots.size)
  }

  @Test
  fun `all slots start as -1`() {
    val room = Room(4)
    for (slot in room.slots) {
      assertEquals(-1, slot)
    }
  }

  @Test
  fun `default rules is PresidentRules`() {
    val room = Room()
    assertTrue(room.rules is PresidentRules)
  }

  @Test
  fun `default turn is -1`() {
    val room = Room()
    assertEquals(-1, room.turn)
  }

  @Test
  fun `default gameOver is false`() {
    val room = Room()
    assertFalse(room.gameOver)
  }

  @Test
  fun `default activeSuit is null`() {
    val room = Room()
    assertNull(room.activeSuit)
  }

  @Test
  fun `deck has 52 cards after shuffle`() {
    val room = Room()
    room.deck.shuffle()
    assertEquals(52, room.deck.packSize)
  }

  @Test
  fun `saveState stores deck and hand`() {
    val room = Room()
    val player = Player(1)
    player.hand.add(Card.TWO_CLUBS)
    player.hand.add(Card.THREE_HEARTS)

    room.saveState(player)

    assertNotNull(room.saveDeck)
    assertNotNull(room.saveHand)
    assertEquals(1, room.saveSessionId)
    assertEquals(player.hand.size, room.saveHand!!.size)
  }

  @Test
  fun `restoreState restores hand to player`() {
    val room = Room()
    val player = Player(1)
    player.hand.add(Card.TWO_CLUBS)
    player.hand.add(Card.THREE_HEARTS)

    room.saveState(player)

    // Modify the hand
    player.hand.clear()
    player.hand.add(Card.FOUR_SPADES)

    // Restore
    room.restoreState(listOf(player))

    assertEquals(2, player.hand.size)
    assertTrue(player.hand.has(Card.TWO_CLUBS))
    assertTrue(player.hand.has(Card.THREE_HEARTS))
    assertFalse(player.hand.has(Card.FOUR_SPADES))
  }

  @Test
  fun `restoreState clears saved state`() {
    val room = Room()
    val player = Player(1)
    player.hand.add(Card.TWO_CLUBS)

    room.saveState(player)
    room.restoreState(listOf(player))

    assertNull(room.saveDeck)
    assertNull(room.saveHand)
    assertEquals(-1, room.saveSessionId)
  }

  @Test
  fun `restoreState with no matching player does not crash`() {
    val room = Room()
    val player = Player(1)
    player.hand.add(Card.TWO_CLUBS)

    room.saveState(player)

    // Restore with a different player list
    val otherPlayer = Player(2)
    room.restoreState(listOf(otherPlayer))

    // Other player's hand should be unchanged
    assertEquals(0, otherPlayer.hand.size)
  }

  @Test
  fun `restoreState with empty player list does not crash`() {
    val room = Room()
    val player = Player(1)
    player.hand.add(Card.TWO_CLUBS)

    room.saveState(player)
    room.restoreState(emptyList())

    // Should not throw
    assertNull(room.saveDeck)
  }

  @Test
  fun `saveState stores deck copy not reference`() {
    val room = Room()
    room.deck.shuffle()
    val player = Player(1)
    player.hand.add(Card.TWO_CLUBS)

    room.saveState(player)

    // Modify the original deck
    room.deck.pickup(player.hand, 1)

    // Saved deck should be different
    assertNotNull(room.saveDeck)
    assertTrue(room.saveDeck!!.packSize > room.deck.packSize)
  }
}