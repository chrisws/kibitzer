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
class PresidentRulesTest {
  private val rules = PresidentRules()
  @Test
  fun `name is correct`() {
    assertEquals("President", rules.name())
  }
  @Test
  fun `handSize divides 52 by players`() {
    assertEquals(26, rules.handSize(2))
    assertEquals(13, rules.handSize(4))
    assertEquals(10, rules.handSize(5))
  }
  @Test
  fun `canPlay with empty hand is false`() {
    val deck = Deck()
    deck.shuffle()
    val hand = Hand()
    assertFalse(rules.canPlay(deck, hand))
  }
  @Test
  fun `canPlay with 2C is always true`() {
    val deck = Deck()
    deck.shuffle()
    val hand = Hand()
    hand.add(Card.TWO_CLUBS)
    assertTrue(rules.canPlay(deck, hand))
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
  fun `canPlay requires higher rank than last play`() {
    val deck = Deck()
    deck.shuffle()
    val played = Hand()
    played.add(Card.ACE_SPADES)
    deck.putdown(played)
    val hand = Hand()
    hand.add(Card.TWO_CLUBS)
    // 2C is always playable
    assertTrue(rules.canPlay(deck, hand))
    val hand2 = Hand()
    hand2.add(Card.THREE_CLUBS)
    // 3 is lower than A in rank32 (A=11, 3=0)
    assertFalse(rules.canPlay(deck, hand2))
  }
  @Test
  fun `clearDiscard on 3C`() {
    val hand = Hand()
    hand.add(Card.THREE_CLUBS)
    assertTrue(rules.clearDiscard(hand))
  }
  @Test
  fun `clearDiscard on 4 cards`() {
    val hand = Hand()
    hand.add(Card.FOUR_CLUBS)
    hand.add(Card.FIVE_CLUBS)
    hand.add(Card.SIX_CLUBS)
    hand.add(Card.SEVEN_CLUBS)
    assertTrue(rules.clearDiscard(hand))
  }
  @Test
  fun `noPlayTakesDiscard is true`() {
    assertTrue(rules.noPlayTakesDiscard())
  }
  @Test
  fun `faceDown is false`() {
    assertFalse(rules.faceDown())
  }
  @Test
  fun `isWinningPlay when hand is empty`() {
    val deck = Deck()
    val hand = Hand()
    assertTrue(rules.isWinningPlay(deck, hand))
  }
  @Test
  fun `findValidCards with empty discard returns all cards`() {
    val deck = Deck()
    val hand =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.FIVE_HEARTS)
      }
    val valid = rules.findValidCards(deck, hand)
    assertEquals(2, valid.size)
  }
  @Test
  fun `findValidCards filters to higher ranks only`() {
    val deck = Deck()
    deck.putdown(Hand().apply { add(Card.FIVE_CLUBS) })
    val hand =
      Hand().apply {
        add(Card.FOUR_HEARTS) // rank 4 < 5, NOT valid
        add(Card.FIVE_SPADES) // rank 5 = same, NOT valid
        add(Card.SIX_DIAMONDS) // rank 6 > 5, valid
        add(Card.TWO_CLUBS) // 2s always valid
        add(Card.TEN_HEARTS) // rank 10 > 5, valid
      }
    val valid = rules.findValidCards(deck, hand)
    assertEquals(3, valid.size)
    assertFalse(valid.contains(Card.FOUR_HEARTS))
    assertFalse(valid.contains(Card.FIVE_SPADES))
    assertTrue(valid.contains(Card.SIX_DIAMONDS))
    assertTrue(valid.contains(Card.TWO_CLUBS))
    assertTrue(valid.contains(Card.TEN_HEARTS))
  }
  @Test
  fun `findValidCards returns all when last was 2s`() {
    val deck = Deck()
    deck.putdown(Hand().apply { add(Card.TWO_CLUBS) })
    val hand =
      Hand().apply {
        add(Card.ACE_SPADES)
        add(Card.THREE_HEARTS)
      }
    val valid = rules.findValidCards(deck, hand)
    assertEquals(2, valid.size)
  }
  // --- invalidReason tests ---
  @Test
  fun `invalidReason for empty hand`() {
    val deck = Deck()
    deck.shuffle()
    val hand = Hand()
    assertEquals("You have no cards to play", rules.invalidReason(deck, hand))
  }
  @Test
  fun `invalidReason for mixed ranks`() {
    val deck = Deck()
    deck.shuffle()
    deck.putdown(Hand().apply { add(Card.FIVE_CLUBS) })
    val hand =
      Hand().apply {
        add(Card.FIVE_HEARTS)
        add(Card.SIX_SPADES)
      }
    assertEquals("All cards must be the same rank", rules.invalidReason(deck, hand))
  }
  @Test
  fun `invalidReason for wrong card count`() {
    val deck = Deck()
    deck.shuffle()
    val played =
      Hand().apply {
        add(Card.NINE_CLUBS)
        add(Card.NINE_HEARTS)
        add(Card.NINE_SPADES)
      }
    deck.putdown(played)
    val hand = Hand().apply { add(Card.TEN_CLUBS) }
    assertEquals("You must play 3 cards (last play was 3)", rules.invalidReason(deck, hand))
  }
  @Test
  fun `invalidReason for rank too low`() {
    val deck = Deck()
    deck.shuffle()
    deck.putdown(Hand().apply { add(Card.ACE_CLUBS) })
    val hand = Hand().apply { add(Card.THREE_CLUBS) }
    assertEquals("Your rank is not high enough to beat Aces", rules.invalidReason(deck, hand))
  }
  @Test
  fun `invalidReason returns generic for empty discard edge case`() {
    val deck = Deck()
    deck.shuffle()
    // Empty discard - should be valid, so reason is the fallback
    val hand = Hand().apply { add(Card.FIVE_CLUBS) }
    assertEquals("Should be valid on an empty discard", rules.invalidReason(deck, hand))
  }
  // --- Bug fix: clearDiscard only on exact 3C or 10C ---
  @Test
  fun `clearDiscard on 3 of diamonds should NOT clear`() {
    val hand = Hand().apply { add(Card.THREE_DIAMONDS) }
    assertFalse(rules.clearDiscard(hand))
  }
  @Test
  fun `clearDiscard on 3 of hearts should NOT clear`() {
    val hand = Hand().apply { add(Card.THREE_HEARTS) }
    assertFalse(rules.clearDiscard(hand))
  }
  @Test
  fun `clearDiscard on 10 of hearts should NOT clear`() {
    val hand = Hand().apply { add(Card.TEN_HEARTS) }
    assertFalse(rules.clearDiscard(hand))
  }
  @Test
  fun `clearDiscard on 10 of spades should NOT clear`() {
    val hand = Hand().apply { add(Card.TEN_SPADES) }
    assertFalse(rules.clearDiscard(hand))
  }
  @Test
  fun `clearDiscard on 3 of clubs should clear`() {
    val hand = Hand().apply { add(Card.THREE_CLUBS) }
    assertTrue(rules.clearDiscard(hand))
  }
  @Test
  fun `clearDiscard on 10 of clubs should clear`() {
    val hand = Hand().apply { add(Card.TEN_CLUBS) }
    assertTrue(rules.clearDiscard(hand))
  }
  // --- Bug fix: isValidPlay count check when last was 2s ---
  @Test
  fun `isValidPlay rejects wrong count when last was 2s`() {
    val deck = Deck()
    deck.shuffle()
    val played =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.TWO_DIAMONDS)
      }
    deck.putdown(played)
    // Last play was 2 cards of 2s; playing 1 card should be rejected
    val hand = Hand().apply { add(Card.FIVE_CLUBS) }
    assertFalse(rules.isValidPlay(deck, hand))
  }
  @Test
  fun `isValidPlay accepts correct count when last was 2s`() {
    val deck = Deck()
    deck.shuffle()
    val played =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.TWO_DIAMONDS)
      }
    deck.putdown(played)
    // Last play was 2 cards of 2s; playing 2 cards of same rank should be accepted
    val hand =
      Hand().apply {
        add(Card.FIVE_CLUBS)
        add(Card.FIVE_HEARTS)
      }
    assertTrue(rules.isValidPlay(deck, hand))
  }
  // --- Bug fix: canPlay count check when last was 2s ---
  @Test
  fun `canPlay false when last was 2s and no matching count`() {
    val deck = Deck()
    deck.shuffle()
    val played =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.TWO_DIAMONDS)
        add(Card.TWO_HEARTS)
      }
    deck.putdown(played)
    // Last play was 3 cards; hand has only 2 of same rank
    val hand =
      Hand().apply {
        add(Card.FIVE_CLUBS)
        add(Card.FIVE_HEARTS)
      }
    assertFalse(rules.canPlay(deck, hand))
  }
  @Test
  fun `canPlay true when last was 2s and matching count exists`() {
    val deck = Deck()
    deck.shuffle()
    val played =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.TWO_DIAMONDS)
      }
    deck.putdown(played)
    // Last play was 2 cards; hand has 2 of same rank
    val hand =
      Hand().apply {
        add(Card.FIVE_CLUBS)
        add(Card.FIVE_HEARTS)
      }
    assertTrue(rules.canPlay(deck, hand))
  }
  // --- Bug fix: invalidReason for 2s-last-play scenario ---
  @Test
  fun `invalidReason for non-2s when last was 2s mentions count`() {
    val deck = Deck()
    deck.shuffle()
    val played =
      Hand().apply {
        add(Card.TWO_CLUBS)
        add(Card.TWO_DIAMONDS)
      }
    deck.putdown(played)
    val hand = Hand().apply { add(Card.FIVE_CLUBS) }
    assertEquals("You must play 2 cards (last play was 2s)", rules.invalidReason(deck, hand))
  }
  @Test
  fun `invalidReason for 2s hand says 2s are always valid`() {
    val deck = Deck()
    deck.shuffle()
    deck.putdown(Hand().apply { add(Card.FIVE_CLUBS) })
    val hand = Hand().apply { add(Card.TWO_CLUBS) }
    assertEquals("2s are always valid", rules.invalidReason(deck, hand))
  }
  @Test
  fun `canSkip is false for default PICKUP variant`() {
    assertFalse(rules.canSkip())
  }
  // --- clearExplanation tests ---
  @Test
  fun `clearExplanation for 3 of clubs`() {
    val hand = Hand().apply { add(Card.THREE_CLUBS) }
    assertEquals("3 of clubs — deck cleared", rules.clearExplanation(hand))
  }
  @Test
  fun `clearExplanation for 10 of clubs`() {
    val hand = Hand().apply { add(Card.TEN_CLUBS) }
    assertEquals("10 of clubs — deck cleared", rules.clearExplanation(hand))
  }
  @Test
  fun `clearExplanation for four of a kind`() {
    val hand =
      Hand().apply {
        add(Card.FOUR_CLUBS)
        add(Card.FOUR_HEARTS)
        add(Card.FOUR_SPADES)
        add(Card.FOUR_DIAMONDS)
      }
    assertEquals("four of a kind — deck cleared", rules.clearExplanation(hand))
  }
  // --- President variant tests ---
  @Test
  fun `PICKUP variant does not allow skip`() {
    val pickupRules = PresidentRules(PresidentVariant.PICKUP)
    assertFalse(pickupRules.canSkip())
  }
  @Test
  fun `SKIP variant allows skip`() {
    val skipRules = PresidentRules(PresidentVariant.SKIP)
    assertTrue(skipRules.canSkip())
  }
  @Test
  fun `default variant is PICKUP`() {
    val defaultRules = PresidentRules()
    assertEquals(PresidentVariant.PICKUP, defaultRules.variant)
  }
}