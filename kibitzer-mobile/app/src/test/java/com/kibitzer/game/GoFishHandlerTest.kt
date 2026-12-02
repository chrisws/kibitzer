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

class GoFishHandlerTest {
  private lateinit var controller: Controller
  private lateinit var handler: GoFishHandler
  private lateinit var player1: Player
  private lateinit var player2: Player
  private var id1 = 0
  private var id2 = 0

  @Before
  fun setup() {
    controller = Controller()
    controller.setGame(Game.GO_FISH)
    handler = GoFishHandler()

    id1 = controller.createSession()
    id2 = controller.createSession()
    controller.handle("join:0", id1)
    controller.handle("join:1", id2)
    controller.handle("nicn:Alice", id1)
    controller.handle("nicn:Bob", id2)
    controller.handle("shuf:", id1)
    controller.handle("deal:", id1)

    player1 = controller.findSession(id1)!!
    player2 = controller.findSession(id2)!!
  }

  @Test
  fun `handlePutdown with non-set of 4 returns go fish message`() {
    val hand =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.THREE_HEARTS)
      }
    val msg = handler.handlePutdown(controller, player1, hand)
    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("use ask"))
  }

  @Test
  fun `handlePutdown with set of 4 discards`() {
    val hand =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.TWO_HEARTS)
        add(Card.TWO_SPADES)
        add(Card.TWO_DIAMONDS)
      }
    // Add these to player's hand first
    player1.hand.addAll(hand)
    val msg = handler.handlePutdown(controller, player1, hand)
    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("discarded a set of 4"))
    // Cards should be removed from player's hand
    assertFalse(player1.hand.has(Card.TWO_CLUBS))
    assertFalse(player1.hand.has(Card.TWO_HEARTS))
    assertFalse(player1.hand.has(Card.TWO_SPADES))
    assertFalse(player1.hand.has(Card.TWO_DIAMONDS))
  }

  @Test
  fun `handleAsk with invalid format returns error`() {
    val msg = handler.handleAsk(controller, player1, "")
    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("invalid"))
  }

  @Test
  fun `handleAsk with non-numeric target returns error`() {
    val msg = handler.handleAsk(controller, player1, "abc:K")
    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("invalid target"))
  }

  @Test
  fun `handleAsk with unknown target returns not found`() {
    val msg = handler.handleAsk(controller, player1, "999:K")
    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("target not found"))
  }

  @Test
  fun `handleAsk go fish when target has no matching cards`() {
    // Find a rank that player2 definitely doesn't have
    val player2Ranks =
      player2.hand
        .toList()
        .map { rank2A(it) }
        .toSet()
    // Find a rank not in player2's hand
    val missingRank = (0..12).first { it !in player2Ranks }
    val rankChar = rankToChar(missingRank)

    val handSizeBefore = player1.hand.size
    val msg = handler.handleAsk(controller, player1, "$id2:$rankChar")
    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("Go fish"))
    // Player should have drawn 1 card from deck
    assertEquals(handSizeBefore + 1, player1.hand.size)
  }

  @Test
  fun `handleAsk hit when target has matching cards`() {
    // Find a rank that player2 has
    val player2Ranks =
      player2.hand
        .toList()
        .map { rank2A(it) }
        .toSet()
    assertTrue(player2Ranks.isNotEmpty())
    val targetRank = player2Ranks.first()
    val rankChar = rankToChar(targetRank)

    val matchingCount = player2.hand.toList().count { rank2A(it) == targetRank }
    val handSizeBefore = player1.hand.size

    val msg = handler.handleAsk(controller, player1, "$id2:$rankChar")
    assertEquals("message", msg.id)
    assertTrue(msg.data.toString().contains("gave"))
    assertTrue(msg.data.toString().contains("$matchingCount card(s)"))
    // Player should have received the matching cards
    assertEquals(handSizeBefore + matchingCount, player1.hand.size)
    // Target should have lost those cards
    val remaining = player2.hand.toList().count { rank2A(it) == targetRank }
    assertEquals(0, remaining)
  }

  @Test
  fun `handleAsk discards completed sets after hit`() {
    // Set up player1 to have 3 of a rank, and player2 has 1 of same rank
    val targetRank = 0 // rank 2
    val rankChar = rankToChar(targetRank)

    // Clear hands and set up specific cards
    player1.hand.clear()
    player2.hand.clear()
    player1.hand.add(Card.TWO_CLUBS)
    player1.hand.add(Card.TWO_HEARTS)
    player1.hand.add(Card.TWO_SPADES)
    player2.hand.add(Card.TWO_DIAMONDS)

    val msg = handler.handleAsk(controller, player1, "$id2:$rankChar")
    assertEquals("message", msg.id)
    // Player1 should have received the 4th card, then discarded the set of 4
    assertEquals(0, player1.hand.size)
    // Player2 should have lost the card
    assertEquals(0, player2.hand.size)
  }

  @Test
  fun `handleAsk sorts hand after receiving cards`() {
    player1.hand.clear()
    player2.hand.clear()
    player1.hand.add(Card.KING_SPADES)
    player1.hand.add(Card.TWO_CLUBS)
    player2.hand.add(Card.THREE_HEARTS)

    val msg = handler.handleAsk(controller, player1, "$id2:3")
    assertEquals("message", msg.id)
    // Hand should be sorted: 2, 3, K
    val cards = player1.hand.toList()
    assertEquals(3, cards.size)
    assertEquals(0, rank2A(cards[0]))
    assertEquals(1, rank2A(cards[1]))
    assertEquals(11, rank2A(cards[2]))
  }
}
