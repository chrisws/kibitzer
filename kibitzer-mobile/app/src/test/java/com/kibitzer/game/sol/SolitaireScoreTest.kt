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

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SolitaireScoreTest {

  private lateinit var score: SolitaireScore

  @Before
  fun setUp() {
    score = SolitaireScore()
  }

  @Test
  fun initialScoreIsZero() {
    assertEquals(0, score.score)
  }

  @Test
  fun wasteToFoundationAddsTen() {
    score.addWasteToFoundation()
    assertEquals(10, score.score)
  }

  @Test
  fun tableauToFoundationAddsTen() {
    score.addTableauToFoundation()
    assertEquals(10, score.score)
  }

  @Test
  fun foundationToTableauSubtractsFifteen() {
    score.addFoundationToTableau()
    assertEquals(-15, score.score)
  }

  @Test
  fun flipAddsFive() {
    score.addFlip()
    assertEquals(5, score.score)
  }

  @Test
  fun undoSubtractsOne() {
    score.addUndo()
    assertEquals(-1, score.score)
  }

  @Test
  fun combinedScoring() {
    score.addWasteToFoundation()
    score.addFlip()
    score.addFlip()
    score.addUndo()
    assertEquals(10 + 5 + 5 - 1, score.score)
  }

  @Test
  fun scoreCanGoNegative() {
    repeat(20) { score.addFoundationToTableau() }
    assertEquals(-300, score.score)
  }

  @Test
  fun resetClearsScore() {
    score.addWasteToFoundation()
    score.addFlip()
    score.reset()
    assertEquals(0, score.score)
  }
}