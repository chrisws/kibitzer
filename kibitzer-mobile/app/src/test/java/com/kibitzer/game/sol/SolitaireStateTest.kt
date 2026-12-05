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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SolitaireStateTest {

  private lateinit var state: SolitaireState

  @Before
  fun setUp() {
    state = SolitaireState()
  }

  @Test
  fun initialStateHasEmptyPiles() {
    assertTrue(state.stock.isEmpty)
    assertTrue(state.waste.isEmpty)
    state.foundations.forEach { assertTrue(it.isEmpty) }
    state.tableau.forEach { assertTrue(it.isEmpty) }
  }

  @Test
  fun initialStateHasZeroMoves() {
    assertEquals(0, state.moves)
  }

  @Test
  fun initialStateNotComplete() {
    assertFalse(state.isComplete)
  }

  @Test
  fun recordMoveIncrementsCounter() {
    val move = CardMove(state.stock, state.waste, listOf(Card.ACE_HEARTS))
    state.recordMove(listOf(move))
    assertEquals(1, state.moves)
    state.recordMove(listOf(move))
    assertEquals(2, state.moves)
  }

  @Test
  fun undoReturnsFalseWhenEmpty() {
    assertFalse(state.undo())
  }

  @Test
  fun undoReversesCardPosition() {
    val card = Card.ACE_HEARTS
    state.stock.add(card)
    val move = CardMove(state.stock, state.waste, listOf(card))
    state.recordMove(listOf(move))
    state.stock.removeTop()
    state.waste.add(card)

    assertTrue(state.undo())
    assertTrue(state.waste.isEmpty)
    assertEquals(card, state.stock.top)
  }

  @Test
  fun undoIncrementsUndoCount() {
    val card = Card.ACE_HEARTS
    state.stock.add(card)
    state.recordMove(listOf(CardMove(state.stock, state.waste, listOf(card))))
    state.stock.removeTop()
    state.waste.add(card)

    state.undo()
    assertEquals(1, state.undos)
  }

  @Test
  fun checkCompleteWithAllFoundationsFull() {
    // Fill all foundations with 13 cards each
    state.foundations.forEach { f ->
      repeat(13) { f.add(Card.ACE_HEARTS) }
    }
    state.checkComplete()
    assertTrue(state.isComplete)
  }

  @Test
  fun checkCompleteWithOneFoundationShort() {
    state.foundations.forEach { f ->
      repeat(13) { f.add(Card.ACE_HEARTS) }
    }
    state.foundations[0].removeTop()
    state.checkComplete()
    assertFalse(state.isComplete)
  }

  @Test
  fun resetClearsEverything() {
    state.stock.add(Card.ACE_HEARTS)
    state.waste.add(Card.TWO_HEARTS)
    state.foundations[0].add(Card.ACE_SPADES)
    state.tableau[0].add(Card.KING_CLUBS)
    state.faceDownSet.setFaceDown(Card.KING_CLUBS, true)
    state.recordMove(listOf(CardMove(state.stock, state.waste, listOf(Card.ACE_HEARTS))))

    state.reset()

    assertTrue(state.stock.isEmpty)
    assertTrue(state.waste.isEmpty)
    state.foundations.forEach { assertTrue(it.isEmpty) }
    state.tableau.forEach { assertTrue(it.isEmpty) }
    assertFalse(state.faceDownSet.isFaceDown(Card.KING_CLUBS))
    assertEquals(0, state.moves)
    assertEquals(0, state.undos)
    assertEquals(0L, state.elapsedSeconds)
    assertFalse(state.isComplete)
  }

  @Test
  fun pileRemoveRangeWorks() {
    val pile = Pile(PileType.TABLEAU, 0)
    pile.add(Card.ACE_HEARTS)
    pile.add(Card.TWO_SPADES)
    pile.add(Card.THREE_DIAMONDS)

    val removed = pile.removeRange(1)
    assertEquals(listOf(Card.TWO_SPADES, Card.THREE_DIAMONDS), removed)
    assertEquals(1, pile.cards.size)
    assertEquals(Card.ACE_HEARTS, pile.top)
  }

  @Test
  fun pileRemoveRangeInvalidIndex() {
    val pile = Pile(PileType.TABLEAU, 0)
    pile.add(Card.ACE_HEARTS)

    assertTrue(pile.removeRange(1).isEmpty())
    assertTrue(pile.removeRange(-1).isEmpty())
  }
}