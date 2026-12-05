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

package com.kibitzer.game.sol

import com.kibitzer.game.Card
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SolitaireRulesTest {

  // --- canPlaceOn: Foundation ---

  @Test
  fun aceOnEmptyFoundation() {
    val pile = Pile(PileType.FOUNDATION, 0)
    assertTrue(SolitaireRules.canPlaceOn(Card.ACE_HEARTS, pile))
  }

  @Test
  fun kingOnEmptyFoundation() {
    val pile = Pile(PileType.FOUNDATION, 0)
    assertFalse(SolitaireRules.canPlaceOn(Card.KING_HEARTS, pile))
  }

  @Test
  fun twoOnAceFoundation() {
    val pile = Pile(PileType.FOUNDATION, 0)
    pile.add(Card.ACE_HEARTS)
    assertTrue(SolitaireRules.canPlaceOn(Card.TWO_HEARTS, pile))
  }

  @Test
  fun twoWrongSuitOnAceFoundation() {
    val pile = Pile(PileType.FOUNDATION, 0)
    pile.add(Card.ACE_HEARTS)
    assertFalse(SolitaireRules.canPlaceOn(Card.TWO_SPADES, pile))
  }

  @Test
  fun threeOnTwoFoundation() {
    val pile = Pile(PileType.FOUNDATION, 0)
    pile.add(Card.ACE_SPADES)
    pile.add(Card.TWO_SPADES)
    assertTrue(SolitaireRules.canPlaceOn(Card.THREE_SPADES, pile))
  }

  @Test
  fun skipRankOnFoundation() {
    val pile = Pile(PileType.FOUNDATION, 0)
    pile.add(Card.ACE_CLUBS)
    assertFalse(SolitaireRules.canPlaceOn(Card.THREE_CLUBS, pile))
  }

  // --- canPlaceOn: Tableau ---

  @Test
  fun kingOnEmptyTableau() {
    val pile = Pile(PileType.TABLEAU, 0)
    assertTrue(SolitaireRules.canPlaceOn(Card.KING_CLUBS, pile))
  }

  @Test
  fun aceOnEmptyTableau() {
    val pile = Pile(PileType.TABLEAU, 0)
    assertFalse(SolitaireRules.canPlaceOn(Card.ACE_CLUBS, pile))
  }

  @Test
  fun oppositeColorDescendingOnTableau() {
    val pile = Pile(PileType.TABLEAU, 0)
    pile.add(Card.KING_HEARTS) // red
    assertTrue(SolitaireRules.canPlaceOn(Card.QUEEN_SPADES, pile)) // black
  }

  @Test
  fun sameColorOnTableau() {
    val pile = Pile(PileType.TABLEAU, 0)
    pile.add(Card.KING_HEARTS) // red
    assertFalse(SolitaireRules.canPlaceOn(Card.QUEEN_DIAMONDS, pile)) // red
  }

  @Test
  fun wrongRankOnTableau() {
    val pile = Pile(PileType.TABLEAU, 0)
    pile.add(Card.KING_HEARTS)
    assertFalse(SolitaireRules.canPlaceOn(Card.JACK_SPADES, pile))
  }

  // --- canPlaceOn: Stock/Waste ---

  @Test
  fun cannotPlaceOnStock() {
    val pile = Pile(PileType.STOCK, -1)
    assertFalse(SolitaireRules.canPlaceOn(Card.ACE_HEARTS, pile))
  }

  @Test
  fun cannotPlaceOnWaste() {
    val pile = Pile(PileType.WASTE, -1)
    assertFalse(SolitaireRules.canPlaceOn(Card.ACE_HEARTS, pile))
  }

  // --- isValidRun ---

  @Test
  fun singleCardIsValidRun() {
    val pile = Pile(PileType.TABLEAU, 0)
    pile.add(Card.KING_HEARTS)
    assertTrue(SolitaireRules.isValidRun(pile, 0))
  }

  @Test
  fun validTwoCardRun() {
    val pile = Pile(PileType.TABLEAU, 0)
    pile.add(Card.KING_HEARTS)
    pile.add(Card.QUEEN_SPADES)
    assertTrue(SolitaireRules.isValidRun(pile, 0))
  }

  @Test
  fun invalidSameColorRun() {
    val pile = Pile(PileType.TABLEAU, 0)
    pile.add(Card.KING_HEARTS)
    pile.add(Card.QUEEN_DIAMONDS)
    assertFalse(SolitaireRules.isValidRun(pile, 0))
  }

  @Test
  fun invalidRankGap() {
    val pile = Pile(PileType.TABLEAU, 0)
    pile.add(Card.KING_HEARTS)
    pile.add(Card.JACK_SPADES)
    assertFalse(SolitaireRules.isValidRun(pile, 0))
  }

  @Test
  fun validThreeCardRun() {
    val pile = Pile(PileType.TABLEAU, 0)
    pile.add(Card.KING_CLUBS)
    pile.add(Card.QUEEN_HEARTS)
    pile.add(Card.JACK_SPADES)
    assertTrue(SolitaireRules.isValidRun(pile, 0))
  }

  @Test
  fun invalidIndexOutOfBounds() {
    val pile = Pile(PileType.TABLEAU, 0)
    pile.add(Card.KING_HEARTS)
    assertFalse(SolitaireRules.isValidRun(pile, 1))
    assertFalse(SolitaireRules.isValidRun(pile, -1))
  }

  // --- Color helpers ---

  @Test
  fun redSuits() {
    assertTrue(SolitaireRules.isRed(Card.ACE_HEARTS))
    assertTrue(SolitaireRules.isRed(Card.ACE_DIAMONDS))
    assertFalse(SolitaireRules.isRed(Card.ACE_CLUBS))
    assertFalse(SolitaireRules.isRed(Card.ACE_SPADES))
  }

  @Test
  fun oppositeColorCheck() {
    assertTrue(SolitaireRules.oppositeColor(Card.ACE_HEARTS, Card.ACE_SPADES))
    assertFalse(SolitaireRules.oppositeColor(Card.ACE_HEARTS, Card.ACE_DIAMONDS))
  }
}