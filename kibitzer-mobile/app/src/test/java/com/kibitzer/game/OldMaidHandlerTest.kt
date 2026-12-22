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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OldMaidHandlerTest {
  private lateinit var controller: Controller
  private lateinit var handler: OldMaidHandler
  private lateinit var alice: Player
  private lateinit var bob: Player

  @Before
  fun setup() {
    controller = Controller()
    controller.setGame(Game.OLD_MAID)
    handler = OldMaidHandler()
    alice = addPlayer("Alice", 0)
    bob = addPlayer("Bob", 1)
    controller.handle("shuf:", alice.sessionId)
    controller.handle("deal:", alice.sessionId)
  }

  private fun addPlayer(
    name: String,
    slot: Int,
  ): Player {
    val id = controller.createSession()
    controller.handle("join:$slot", id)
    controller.handle("nicn:$name", id)
    return controller.findSession(id)!!
  }

  @Test
  fun `deal keeps only the Old Maid two in play`() {
    val inPlay = alice.hand.toList() + bob.hand.toList()
    assertEquals(1, inPlay.count { it.rank == 2 })
    assertTrue(inPlay.contains(OldMaidRules.OLD_MAID))
  }

  @Test
  fun `deal discards every complete pair`() {
    assertTrue(OldMaidRules.pairedCards(alice.hand).isEmpty())
    assertTrue(OldMaidRules.pairedCards(bob.hand).isEmpty())
  }

  @Test
  fun `discarding a valid pair removes both cards`() {
    alice.hand.clear()
    alice.hand.add(Card.THREE_CLUBS)
    alice.hand.add(Card.THREE_HEARTS)
    alice.hand.add(Card.FIVE_SPADES)
    bob.hand.clear()
    bob.hand.add(Card.KING_CLUBS)

    val selection =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.THREE_HEARTS)
      }
    val msg = handler.handlePutdown(controller, alice, selection)

    assertEquals("cards", msg.id)
    assertFalse(alice.hand.has(Card.THREE_CLUBS))
    assertFalse(alice.hand.has(Card.THREE_HEARTS))
    assertTrue(alice.hand.has(Card.FIVE_SPADES))
    assertTrue(msg.data.toString().contains("1 pair"))
  }

  @Test
  fun `discarding two pairs reports the pair count`() {
    alice.hand.clear()
    alice.hand.add(Card.THREE_CLUBS)
    alice.hand.add(Card.THREE_HEARTS)
    alice.hand.add(Card.FIVE_SPADES)
    alice.hand.add(Card.FIVE_DIAMONDS)
    alice.hand.add(Card.SEVEN_CLUBS)
    bob.hand.clear()
    bob.hand.add(Card.KING_CLUBS)

    val selection =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.THREE_HEARTS)
        add(Card.FIVE_SPADES)
        add(Card.FIVE_DIAMONDS)
      }
    val msg = handler.handlePutdown(controller, alice, selection)

    assertEquals("cards", msg.id)
    assertTrue(msg.data.toString().contains("2 pairs"))
    assertEquals(1, alice.hand.size)
    assertTrue(alice.hand.has(Card.SEVEN_CLUBS))
  }

  @Test
  fun `rejects a selection that is not a complete pair`() {
    alice.hand.clear()
    alice.hand.add(Card.THREE_CLUBS)
    alice.hand.add(Card.FIVE_HEARTS)
    bob.hand.clear()
    bob.hand.add(Card.KING_CLUBS)

    val selection =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.FIVE_HEARTS)
      }
    val msg = handler.handlePutdown(controller, alice, selection)

    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("complete pairs"))
    assertEquals(2, alice.hand.size)
  }

  @Test
  fun `rejects cards the player does not hold`() {
    alice.hand.clear()
    alice.hand.add(Card.THREE_CLUBS)
    alice.hand.add(Card.THREE_HEARTS)
    bob.hand.clear()
    bob.hand.add(Card.FIVE_SPADES)

    val selection =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.FIVE_SPADES)
      }
    val msg = handler.handlePutdown(controller, alice, selection)

    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("does not hold"))
    assertEquals(2, alice.hand.size)
    assertTrue(bob.hand.has(Card.FIVE_SPADES))
  }

  @Test
  fun `empty selection draws a card from an opponent`() {
    alice.hand.clear()
    alice.hand.add(Card.ACE_SPADES)
    bob.hand.clear()
    bob.hand.add(Card.KING_CLUBS)
    bob.hand.add(Card.KING_HEARTS)

    val msg = handler.handlePutdown(controller, alice, Hand())

    assertEquals("cards", msg.id)
    assertEquals(2, alice.hand.size)
    assertTrue(msg.data.toString().contains("drew"))
  }

  @Test
  fun `drawing is refused when nobody holds cards`() {
    alice.hand.clear()
    bob.hand.clear()

    val msg = handler.handlePutdown(controller, alice, Hand())

    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("no cards to draw"))
  }

  @Test
  fun `emptying your hand does not end the round while others hold cards`() {
    val charlie = addPlayer("Charlie", 2)
    charlie.state = PlayerState.DEALT
    alice.hand.clear()
    alice.hand.add(Card.THREE_CLUBS)
    alice.hand.add(Card.THREE_HEARTS)
    bob.hand.clear()
    bob.hand.add(Card.KING_CLUBS)
    charlie.hand.clear()
    charlie.hand.add(Card.KING_HEARTS)

    val selection =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.THREE_HEARTS)
      }
    val msg = handler.handlePutdown(controller, alice, selection)

    assertEquals("cards", msg.id)
    assertFalse(controller.isGameOver())
    assertTrue(msg.data.toString().contains("out of cards"))
  }

  @Test
  fun `round ends when one player holds all remaining cards`() {
    alice.hand.clear()
    alice.hand.add(Card.THREE_CLUBS)
    alice.hand.add(Card.THREE_HEARTS)
    alice.hand.add(Card.FIVE_SPADES)
    bob.hand.clear()

    val selection =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.THREE_HEARTS)
      }
    val msg = handler.handlePutdown(controller, alice, selection)

    assertEquals("cards", msg.id)
    assertTrue(controller.isGameOver())
    assertTrue(msg.data.toString().contains("(Bob) won the round!"))
  }

  @Test
  fun `drawFromNeighbour takes a card from the lowest-slot opponent`() {
    alice.hand.clear()
    bob.hand.clear()
    bob.hand.add(Card.KING_CLUBS)

    val card = controller.drawFromNeighbour(alice)

    assertNotNull(card)
    assertEquals(Card.KING_CLUBS, card)
    assertTrue(alice.hand.has(Card.KING_CLUBS))
    assertFalse(bob.hand.has(Card.KING_CLUBS))
  }

  @Test
  fun `drawFromNeighbour returns null when no opponent holds cards`() {
    alice.hand.clear()
    bob.hand.clear()

    assertNull(controller.drawFromNeighbour(alice))
  }

  @Test
  fun `stateMessage reports the current turn`() {
    val msg = controller.stateMessage(alice, alice.room, "hello")

    assertEquals("cards", msg.id)
    assertTrue(msg.data.toString().contains("\"turn\":"))
  }
}