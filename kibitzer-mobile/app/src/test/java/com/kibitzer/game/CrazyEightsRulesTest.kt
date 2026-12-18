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
import org.junit.Test
class CrazyEightsRulesTest {
  private val rules = CrazyEightsRules()
  @Test
  fun `name is correct`() {
    assertEquals("Crazy Eights", rules.name())
  }
  @Test
  fun `handSize is 7 for 2 players`() {
    assertEquals(7, rules.handSize(2))
  }
  @Test
  fun `handSize is 5 for 3+ players`() {
    assertEquals(5, rules.handSize(3))
    assertEquals(5, rules.handSize(6))
  }
  @Test
  fun `canPlay with empty hand is false`() {
    val deck = Deck()
    deck.shuffle()
    val hand = Hand()
    assertFalse(rules.canPlay(deck, hand))
  }
  @Test
  fun `canPlay with empty discard is true`() {
    val deck = Deck()
    deck.shuffle()
    val hand = Hand()
    hand.add(Card.ACE_SPADES)
    assertTrue(rules.canPlay(deck, hand))
  }
  @Test
  fun `canPlay with 8 is always true`() {
    val deck = Deck()
    deck.shuffle()
    val played = Hand()
    played.add(Card.ACE_SPADES)
    deck.putdown(played)
    val hand = Hand()
    hand.add(Card.EIGHT_CLUBS)
    assertTrue(rules.canPlay(deck, hand))
  }
  @Test
  fun `canPlay matching rank`() {
    val deck = Deck()
    deck.shuffle()
    val played = Hand()
    played.add(Card.ACE_SPADES)
    deck.putdown(played)
    val hand = Hand()
    hand.add(Card.ACE_HEARTS)
    assertTrue(rules.canPlay(deck, hand))
  }
  @Test
  fun `canPlay non-matching rank is false`() {
    val deck = Deck()
    deck.shuffle()
    val played = Hand()
    played.add(Card.ACE_SPADES)
    deck.putdown(played)
    val hand = Hand()
    hand.add(Card.KING_CLUBS)
    assertFalse(rules.canPlay(deck, hand))
  }
  @Test
  fun `canPlay matching suit`() {
    val deck = Deck()
    deck.shuffle()
    val played = Hand()
    played.add(Card.FIVE_CLUBS)
    deck.putdown(played)
    val hand = Hand()
    hand.add(Card.KING_CLUBS) // same suit as last play
    assertTrue(rules.canPlay(deck, hand))
  }
  @Test
  fun `isValidPlay requires single card`() {
    val deck = Deck()
    deck.shuffle()
    val hand = Hand()
    hand.add(Card.ACE_SPADES)
    hand.add(Card.KING_SPADES)
    assertFalse(rules.isValidPlay(deck, hand))
  }
  @Test
  fun `isValidPlay with empty hand is false`() {
    val deck = Deck()
    val hand = Hand()
    assertFalse(rules.isValidPlay(deck, hand))
  }
  @Test
  fun `isWinningPlay when hand is empty`() {
    val deck = Deck()
    val hand = Hand()
    assertTrue(rules.isWinningPlay(deck, hand))
  }
  @Test
  fun `isWinningPlay with cards is false`() {
    val deck = Deck()
    val hand = Hand()
    hand.add(Card.ACE_SPADES)
    assertFalse(rules.isWinningPlay(deck, hand))
  }
  @Test
  fun `findValidCards with empty discard returns all`() {
    val deck = Deck()
    val hand =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.ACE_SPADES)
      }
    val valid = rules.findValidCards(deck, hand)
    assertEquals(2, valid.size)
  }
  @Test
  fun `findValidCards matches rank or 8s`() {
    val deck = Deck()
    deck.putdown(Hand().apply { add(Card.FIVE_CLUBS) })
    val hand =
      Hand().apply {
        add(Card.FIVE_HEARTS) // rank 5, matches
        add(Card.EIGHT_SPADES) // 8, always valid
        add(Card.KING_DIAMONDS) // rank 13, not valid
      }
    val valid = rules.findValidCards(deck, hand)
    assertEquals(2, valid.size)
    assertTrue(valid.contains(Card.FIVE_HEARTS))
    assertTrue(valid.contains(Card.EIGHT_SPADES))
    assertFalse(valid.contains(Card.KING_DIAMONDS))
  }
  @Test
  fun `canSkip is false`() {
    assertFalse(rules.canSkip())
  }
  @Test
  fun `canRevoke is false`() {
    assertFalse(rules.canRevoke())
  }
  @Test
  fun `clearDiscard is always false`() {
    val hand = Hand()
    hand.add(Card.THREE_CLUBS)
    assertFalse(rules.clearDiscard(hand))
  }
  @Test
  fun `faceDown is false`() {
    assertFalse(rules.faceDown())
  }
  @Test
  fun `noPlayTakesDiscard is true`() {
    assertTrue(rules.noPlayTakesDiscard())
  }
  @Test
  fun `setNextTurn is true`() {
    assertTrue(rules.setNextTurn(Hand()))
  }
  @Test
  fun `pickupExplanation with no last play`() {
    val deck = Deck()
    val hand = Hand()
    val explanation = rules.pickupExplanation(deck, hand)
    assertEquals("no valid plays available", explanation)
  }
  @Test
  fun `pickupExplanation with last play`() {
    val deck = Deck()
    deck.putdown(Hand().apply { add(Card.FIVE_CLUBS) })
    val hand = Hand()
    val explanation = rules.pickupExplanation(deck, hand)
    assertTrue(explanation.contains("rank 5"))
    assertTrue(explanation.contains("suit"))
  }
  @Test
  fun `clearExplanation mentions 8s`() {
    val hand = Hand()
    val explanation = rules.clearExplanation(hand)
    assertTrue(explanation.contains("8s"))
  }
}