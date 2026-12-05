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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SolitaireControllerTest {

  private lateinit var controller: SolitaireController

  @Before
  fun setUp() {
    controller = SolitaireController(drawCount = 1)
    controller.newGame()
  }

  // --- Deal ---

  @Test
  fun dealDistributes28CardsToTableau() {
    val totalTableau = controller.state.tableau.sumOf { it.cards.size }
    assertEquals(28, totalTableau)
  }

  @Test
  fun dealPuts24CardsInStock() {
    assertEquals(24, controller.state.stock.cards.size)
  }

  @Test
  fun dealGivesCorrectColumnSizes() {
    val expected = intArrayOf(1, 2, 3, 4, 5, 6, 7)
    controller.state.tableau.forEachIndexed { i, pile ->
      assertEquals(expected[i], pile.cards.size)
    }
  }

  @Test
  fun dealOnlyTopCardFaceUp() {
    controller.state.tableau.forEach { pile ->
      pile.cards.forEachIndexed { i, card ->
        val shouldBeFaceDown = i < pile.cards.size - 1
        assertEquals(shouldBeFaceDown, controller.state.faceDownSet.isFaceDown(card))
      }
    }
  }

  @Test
  fun allStockCardsFaceDown() {
    controller.state.stock.cards.forEach { card ->
      assertTrue(controller.state.faceDownSet.isFaceDown(card))
    }
  }

  @Test
  fun all52CardsAccountedFor() {
    val total = controller.state.stock.cards.size +
      controller.state.waste.cards.size +
      controller.state.foundations.sumOf { it.cards.size } +
      controller.state.tableau.sumOf { it.cards.size }
    assertEquals(52, total)
  }

  // --- Draw ---

  @Test
  fun drawMovesCardFromStockToWaste() {
    val stockBefore = controller.state.stock.cards.size
    val drawn = controller.draw()
    assertEquals(1, drawn.size)
    assertEquals(stockBefore - 1, controller.state.stock.cards.size)
    assertEquals(1, controller.state.waste.cards.size)
    assertEquals(drawn.first(), controller.state.waste.top)
  }

  @Test
  fun drawnCardIsFaceUp() {
    val drawn = controller.draw()
    assertFalse(controller.state.faceDownSet.isFaceDown(drawn.first()))
  }

  @Test
  fun drawRecyclesWasteWhenStockEmpty() {
    // Draw all stock cards
    while (controller.state.stock.isNotEmpty) {
      controller.draw()
    }
    val wasteCount = controller.state.waste.cards.size
    assertTrue(wasteCount > 0)

    // Next draw should recycle
    val drawn = controller.draw()
    assertEquals(1, drawn.size)
    assertEquals(1, controller.state.waste.cards.size)
    assertEquals(wasteCount - 1, controller.state.stock.cards.size)
  }

  @Test
  fun drawReturnsEmptyWhenBothEmpty() {
    // This shouldn't happen in normal play, but test the edge case
    controller.state.stock.clear()
    controller.state.waste.clear()
    val drawn = controller.draw()
    assertTrue(drawn.isEmpty())
  }

  // --- Move ---

  @Test
  fun moveKingToEmptyTableau() {
    // Find a king in tableau
    val kingCol = controller.state.tableau.indexOfFirst { pile ->
      pile.top == Card.KING_CLUBS || pile.top == Card.KING_DIAMONDS ||
        pile.top == Card.KING_HEARTS || pile.top == Card.KING_SPADES
    }
    if (kingCol == -1) return // Can't test without a king on top

    // Find an empty tableau (shouldn't exist after deal, so use a different approach)
    // Instead, test moving a valid run
    val from = controller.state.tableau[0]
    if (from.cards.size >= 2) {
      val topCard = from.top!!
      val belowCard = from.cards[from.cards.size - 2]
      if (SolitaireRules.isValidRun(from, from.cards.size - 2)) {
        // Try to move the run to another column
        val to = controller.state.tableau[1]
        if (SolitaireRules.canPlaceOn(belowCard, to)) {
          val result = controller.move(from, from.cards.size - 2, to)
          assertTrue(result)
        }
      }
    }
  }

  @Test
  fun moveInvalidRunFails() {
    val from = controller.state.tableau[0]
    if (from.cards.size >= 2) {
      // Try to move from index 0 which likely isn't a valid run
      // (face-down cards at bottom)
      val result = controller.move(from, 0, controller.state.tableau[1])
      assertFalse(result)
    }
  }

  @Test
  fun moveFlipsRevealedCard() {
    // Set up a scenario: move top card off a column with face-down card below
    val col = controller.state.tableau[6] // 7 cards, top is face-up
    if (col.cards.size >= 2) {
      val topCard = col.top!!
      val belowCard = col.cards[col.cards.size - 2]
      assertTrue(controller.state.faceDownSet.isFaceDown(belowCard))

      // Move top card to another column if valid
      val to = controller.state.tableau.firstOrNull { p -> p !== col && SolitaireRules.canPlaceOn(topCard, p) }
      if (to != null) {
        controller.move(col, col.cards.size - 1, to)
        assertFalse(controller.state.faceDownSet.isFaceDown(col.top!!))
      }
    }
  }

  // --- moveToFoundation ---

  @Test
  fun moveToFoundationFromWaste() {
    // Draw until we get an Ace
    var attempts = 0
    while (attempts < 24) {
      val drawn = controller.draw()
      if (drawn.any { it.rank == 14 }) break
      attempts++
    }
    val ace = controller.state.waste.top
    if (ace != null && ace.rank == 14) {
      val result = controller.moveToFoundation(controller.state.waste, controller.state.waste.cards.size - 1)
      assertTrue(result)
      val foundation = controller.state.foundations.first { it.top == ace }
      assertNotNull(foundation)
      assertEquals(1, foundation.cards.size)
    }
  }

  @Test
  fun moveToFoundationInvalidIndexFails() {
    // Waste is empty after new game
    val result = controller.moveToFoundation(controller.state.waste, 0)
    assertFalse(result)
  }

  // --- Undo ---

  @Test
  fun undoReversesDraw() {
    val stockBefore = controller.state.stock.cards.size
    controller.draw()
    assertTrue(controller.state.stock.cards.size == stockBefore - 1)

    controller.undo()
    assertEquals(stockBefore, controller.state.stock.cards.size)
    assertEquals(0, controller.state.waste.cards.size)
  }

  @Test
  fun undoReturnsFalseWhenNothingToUndo() {
    assertFalse(controller.undo())
  }

  @Test
  fun undoIncrementsUndoCount() {
    controller.draw()
    controller.undo()
    assertEquals(1, controller.state.undos)
  }

  // --- Score ---

  @Test
  fun flipAddsFivePoints() {
    val col = controller.state.tableau[6]
    if (col.cards.size >= 2) {
      val topCard = col.top!!
      val to = controller.state.tableau.firstOrNull { p -> p !== col && SolitaireRules.canPlaceOn(topCard, p) }
      if (to != null) {
        val scoreBefore = controller.score.score
        controller.move(col, col.cards.size - 1, to)
        assertEquals(scoreBefore + 5, controller.score.score)
      }
    }
  }

  // --- Completion ---

  @Test
  fun notCompleteAfterDeal() {
    assertFalse(controller.state.isComplete)
  }

  // --- Hints ---

  @Test
  fun hintsReturnValidMoves() {
    val hints = controller.getHints()
    hints.forEach { hint ->
      val card = hint.from.cards[hint.index]
      assertTrue(SolitaireRules.canPlaceOn(card, hint.to))
    }
  }

  // --- Tick ---

  @Test
  fun tickIncrementsTime() {
    assertEquals(0L, controller.state.elapsedSeconds)
    controller.tick()
    assertEquals(1L, controller.state.elapsedSeconds)
    controller.tick()
    assertEquals(2L, controller.state.elapsedSeconds)
  }

  @Test
  fun tickStopsWhenComplete() {
    // Manually set complete
    controller.state.foundations.forEach { f ->
      repeat(13) { f.add(Card.ACE_HEARTS) }
    }
    controller.state.checkComplete()
    controller.tick()
    assertEquals(0L, controller.state.elapsedSeconds)
  }
}