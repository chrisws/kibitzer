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

class OldMaidRulesTest {
  private val rules = OldMaidRules()

  @Test
  fun `name is correct`() {
    assertEquals("Old Maid", rules.name())
  }

  @Test
  fun `handSize divides 49 by players`() {
    assertEquals(24, rules.handSize(2))
    assertEquals(16, rules.handSize(3))
    assertEquals(12, rules.handSize(4))
  }

  @Test
  fun `canPlay is false when nothing is paired`() {
    val hand =
      Hand().apply {
        add(Card.ACE_SPADES)
        add(Card.KING_HEARTS)
      }
    assertFalse(rules.canPlay(Deck(), hand))
  }

  @Test
  fun `canPlay is true when a pair is present`() {
    val hand =
      Hand().apply {
        add(Card.ACE_SPADES)
        add(Card.ACE_HEARTS)
      }
    assertTrue(rules.canPlay(Deck(), hand))
  }

  @Test
  fun `canRevoke is false`() {
    assertFalse(rules.canRevoke())
  }

  @Test
  fun `clearDiscard is always false`() {
    val hand = Hand().apply { add(Card.THREE_CLUBS) }
    assertFalse(rules.clearDiscard(hand))
  }

  @Test
  fun `faceDown is true`() {
    assertTrue(rules.faceDown())
  }

  @Test
  fun `isValidPlay requires every card to be paired`() {
    val paired =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.THREE_HEARTS)
      }
    assertTrue(rules.isValidPlay(Deck(), paired))

    val mixed =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.THREE_HEARTS)
        add(Card.FIVE_SPADES)
      }
    assertFalse(rules.isValidPlay(Deck(), mixed))
  }

  @Test
  fun `isValidPlay is false for an empty hand`() {
    assertFalse(rules.isValidPlay(Deck(), Hand()))
  }

  @Test
  fun `isWinningPlay when hand is empty`() {
    assertTrue(rules.isWinningPlay(Deck(), Hand()))
  }

  @Test
  fun `isWinningPlay with cards is false`() {
    val hand = Hand().apply { add(Card.ACE_SPADES) }
    assertFalse(rules.isWinningPlay(Deck(), hand))
  }

  @Test
  fun `noPlayTakesDiscard is false`() {
    assertFalse(rules.noPlayTakesDiscard())
  }

  @Test
  fun `setNextTurn is true`() {
    assertTrue(rules.setNextTurn(Hand()))
  }

  @Test
  fun `canSkip is false`() {
    assertFalse(rules.canSkip())
  }

  @Test
  fun `getRank is rank2A`() {
    assertEquals(::rank2A, rules.getRank())
  }

  @Test
  fun `OLD_MAID is two of spades`() {
    assertEquals(Card.TWO_SPADES, OldMaidRules.OLD_MAID)
  }

  @Test
  fun `DECK_CARDS has 49 cards`() {
    assertEquals(49, OldMaidRules.DECK_CARDS.size)
  }

  @Test
  fun `DECK_CARDS excludes 2C 2D 2H`() {
    assertFalse(OldMaidRules.DECK_CARDS.contains(Card.TWO_CLUBS))
    assertFalse(OldMaidRules.DECK_CARDS.contains(Card.TWO_DIAMONDS))
    assertFalse(OldMaidRules.DECK_CARDS.contains(Card.TWO_HEARTS))
  }

  @Test
  fun `DECK_CARDS includes 2S`() {
    assertTrue(OldMaidRules.DECK_CARDS.contains(Card.TWO_SPADES))
  }

  @Test
  fun `pairedCards returns only cards with a rank mate`() {
    val hand =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.THREE_HEARTS)
        add(Card.FIVE_SPADES)
        add(Card.SEVEN_CLUBS)
      }
    val paired = OldMaidRules.pairedCards(hand)
    assertEquals(2, paired.size)
    assertTrue(paired.contains(Card.THREE_CLUBS))
    assertTrue(paired.contains(Card.THREE_HEARTS))
    assertFalse(paired.contains(Card.FIVE_SPADES))
    assertFalse(paired.contains(Card.SEVEN_CLUBS))
  }

  @Test
  fun `pairedCards is empty when nothing matches`() {
    val hand =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.FIVE_SPADES)
        add(Card.SEVEN_CLUBS)
      }
    assertTrue(OldMaidRules.pairedCards(hand).isEmpty())
  }

  @Test
  fun `pairedCards counts four of a rank as two pairs`() {
    val hand =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.TWO_HEARTS)
        add(Card.TWO_SPADES)
        add(Card.TWO_DIAMONDS)
      }
    assertEquals(4, OldMaidRules.pairedCards(hand).size)
  }

  @Test
  fun `isAllPairs is true only when every card is paired`() {
    val all =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.THREE_HEARTS)
        add(Card.FIVE_SPADES)
        add(Card.FIVE_DIAMONDS)
      }
    assertTrue(OldMaidRules.isAllPairs(all))

    val leftover =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.THREE_HEARTS)
        add(Card.FIVE_SPADES)
      }
    assertFalse(OldMaidRules.isAllPairs(leftover))
  }

  @Test
  fun `isAllPairs is false for an empty hand`() {
    assertFalse(OldMaidRules.isAllPairs(Hand()))
  }

  @Test
  fun `findValidCards lists the paired cards`() {
    val hand =
      Hand().apply {
        add(Card.THREE_CLUBS)
        add(Card.THREE_HEARTS)
        add(Card.FIVE_SPADES)
      }
    assertEquals(2, rules.findValidCards(Deck(), hand).size)
  }

  @Test
  fun `invalidReason explains an empty selection`() {
    assertTrue(rules.invalidReason(Deck(), Hand()).contains("select cards"))
  }

  @Test
  fun `invalidReason explains an unpaired selection`() {
    val hand = Hand().apply { add(Card.FIVE_SPADES) }
    assertTrue(rules.invalidReason(Deck(), hand).contains("complete pairs"))
  }

  @Test
  fun `pickupExplanation mentions drawing a card`() {
    val hand = Hand().apply { add(Card.FIVE_SPADES) }
    assertTrue(rules.pickupExplanation(Deck(), hand).contains("draw a card"))
  }
}