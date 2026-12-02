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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OldMaidHandlerTest {
  private lateinit var controller: Controller
  private lateinit var handler: OldMaidHandler
  private lateinit var player: Player

  @Before
  fun setup() {
    controller = Controller()
    controller.setGame(Game.OLD_MAID)
    handler = OldMaidHandler()

    val id = controller.createSession()
    controller.handle("join:0", id)
    controller.handle("nicn:Alice", id)
    controller.handle("shuf:", id)
    controller.handle("deal:", id)

    player = controller.findSession(id)!!
  }

  @Test
  fun `handlePutdown with no pairs returns message`() {
    // Clear hand and add cards with all unique ranks
    player.hand.clear()
    player.hand.add(Card.TWO_CLUBS)
    player.hand.add(Card.THREE_HEARTS)
    player.hand.add(Card.FOUR_SPADES)

    val hand =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.THREE_HEARTS)
        add(Card.FOUR_SPADES)
      }
    val msg = handler.handlePutdown(controller, player, hand)
    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("no pairs"))
  }

  @Test
  fun `handlePutdown with one pair removes both cards`() {
    player.hand.clear()
    player.hand.add(Card.TWO_CLUBS)
    player.hand.add(Card.TWO_HEARTS)
    player.hand.add(Card.THREE_SPADES)

    val hand =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.TWO_HEARTS)
        add(Card.THREE_SPADES)
      }
    val msg = handler.handlePutdown(controller, player, hand)
    assertEquals("cards", msg.id)
    // The pair should be removed
    assertFalse(player.hand.has(Card.TWO_CLUBS))
    assertFalse(player.hand.has(Card.TWO_HEARTS))
    // The unpaired card remains
    assertTrue(player.hand.has(Card.THREE_SPADES))
  }

  @Test
  fun `handlePutdown with multiple pairs removes all`() {
    player.hand.clear()
    player.hand.add(Card.TWO_CLUBS)
    player.hand.add(Card.TWO_HEARTS)
    player.hand.add(Card.FIVE_SPADES)
    player.hand.add(Card.FIVE_DIAMONDS)
    player.hand.add(Card.SEVEN_CLUBS)

    val hand =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.TWO_HEARTS)
        add(Card.FIVE_SPADES)
        add(Card.FIVE_DIAMONDS)
        add(Card.SEVEN_CLUBS)
      }
    val msg = handler.handlePutdown(controller, player, hand)
    assertEquals("cards", msg.id)
    // Both pairs removed
    assertFalse(player.hand.has(Card.TWO_CLUBS))
    assertFalse(player.hand.has(Card.TWO_HEARTS))
    assertFalse(player.hand.has(Card.FIVE_SPADES))
    assertFalse(player.hand.has(Card.FIVE_DIAMONDS))
    // Unpaired card remains
    assertTrue(player.hand.has(Card.SEVEN_CLUBS))
  }

  @Test
  fun `handlePutdown message includes pair count`() {
    player.hand.clear()
    player.hand.add(Card.TWO_CLUBS)
    player.hand.add(Card.TWO_HEARTS)
    player.hand.add(Card.THREE_SPADES)

    val hand =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.TWO_HEARTS)
        add(Card.THREE_SPADES)
      }
    val msg = handler.handlePutdown(controller, player, hand)
    assertEquals("cards", msg.id)
    assertTrue(msg.data.toString().contains("1 pair"))
  }

  @Test
  fun `handlePutdown with four of same rank finds two pairs`() {
    player.hand.clear()
    player.hand.add(Card.TWO_CLUBS)
    player.hand.add(Card.TWO_HEARTS)
    player.hand.add(Card.TWO_SPADES)
    player.hand.add(Card.TWO_DIAMONDS)

    val hand =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.TWO_HEARTS)
        add(Card.TWO_SPADES)
        add(Card.TWO_DIAMONDS)
      }
    val msg = handler.handlePutdown(controller, player, hand)
    assertEquals("cards", msg.id)
    // All four should be removed (2 pairs)
    assertEquals(0, player.hand.size)
    assertTrue(msg.data.toString().contains("2 pair"))
  }

  @Test
  fun `handlePutdown with single card no pairs`() {
    player.hand.clear()
    player.hand.add(Card.ACE_SPADES)

    val hand = Hand().apply { add(Card.ACE_SPADES) }
    val msg = handler.handlePutdown(controller, player, hand)
    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("no pairs"))
  }

  @Test
  fun `handlePutdown with empty hand no pairs`() {
    player.hand.clear()

    val hand = Hand()
    val msg = handler.handlePutdown(controller, player, hand)
    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("no pairs"))
  }
}
