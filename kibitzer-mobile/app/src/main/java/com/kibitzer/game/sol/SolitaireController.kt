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
import kotlin.random.Random

class SolitaireController(
  private val drawCount: Int = 1,
) {
  val state = SolitaireState()
  val score = SolitaireScore()
  private val rng = Random.Default

  private data class UndoEntry(
    val moves: List<CardMove>,
    val faceDownSnapshot: Set<Card>,
  )

  private val undoStack = mutableListOf<UndoEntry>()

  fun newGame() {
    state.reset()
    score.reset()
    undoStack.clear()
    deal()
  }

  private fun deal() {
    val deck = Card.entries.shuffled(rng)

    var i = 0
    for (col in 0..6) {
      for (row in 0 until col + 1) {
        val card = deck[i++]
        if (row < col) {
          state.faceDownSet.setFaceDown(card, true)
        } else {
          state.faceDownSet.setFaceDown(card, false)
        }
        state.tableau[col].add(card)
      }
    }
    state.stock.cards.addAll(deck.drop(i))
    state.stock.cards.forEach { state.faceDownSet.setFaceDown(it, true) }
  }

  fun draw(): List<Card> {
    if (state.stock.isEmpty) {
      if (state.waste.isEmpty) return emptyList()
      val recycled = state.waste.cards.reversed().toList()
      state.waste.cards.clear()
      recycled.forEach { state.faceDownSet.setFaceDown(it, true) }
      state.stock.cards.addAll(recycled)
    }
    val count = minOf(drawCount, state.stock.cards.size)
    val drawn = (0 until count).map {
      val card = state.stock.removeTop()!!
      state.faceDownSet.setFaceDown(card, false)
      card
    }
    state.waste.cards.addAll(drawn)
    recordUndo(listOf(CardMove(state.stock, state.waste, drawn)))
    return drawn
  }

  fun move(from: Pile, index: Int, to: Pile): Boolean {
    if (!SolitaireRules.isValidRun(from, index)) return false
    val cards = from.removeRange(index)
    if (cards.isEmpty()) return false
    if (!SolitaireRules.canPlaceOn(cards.first(), to)) return false
    to.cards.addAll(cards)
    recordUndo(listOf(CardMove(from, to, cards)))
    flipTop(from)
    state.checkComplete()
    return true
  }

  fun moveToFoundation(from: Pile, index: Int): Boolean {
    if (index != from.cards.size - 1) return false
    val card = from.top!!
    val foundation = state.foundations.firstOrNull {
      SolitaireRules.canPlaceOn(card, it)
    } ?: return false
    from.removeTop()
    foundation.add(card)
    recordUndo(listOf(CardMove(from, foundation, listOf(card))))
    flipTop(from)
    if (from.type == PileType.WASTE) {
      score.addWasteToFoundation()
    } else if (from.type == PileType.TABLEAU) {
      score.addTableauToFoundation()
    }
    state.checkComplete()
    return true
  }

  fun undo(): Boolean {
    if (undoStack.isEmpty()) return false
    val entry = undoStack.removeLast()
    entry.moves.forEach { move ->
      move.to.cards.removeAll(move.cards)
      move.from.cards.addAll(move.cards)
    }
    // Restore face-down state
    state.faceDownSet.clear()
    entry.faceDownSnapshot.forEach { state.faceDownSet.setFaceDown(it, true) }
    state.incrementUndos()
    score.addUndo()
    state.checkComplete()
    return true
  }

  fun tick() {
    state.tick()
  }

  fun getHints(): List<Hint> {
    return findHints()
  }

  fun autoComplete() {
    var safety = 200
    while (!state.isComplete && safety > 0) {
      val hints = findHints()
      val foundationHints = hints.filter { it.to.type == PileType.FOUNDATION }
      val move = foundationHints.firstOrNull() ?: hints.firstOrNull()
      if (move == null) break
      executeHint(move)
      safety--
    }
  }

  private fun flipTop(pile: Pile) {
    if (!pile.isEmpty) {
      val top = pile.top!!
      if (state.faceDownSet.isFaceDown(top)) {
        state.faceDownSet.setFaceDown(top, false)
        score.addFlip()
      }
    }
  }

  private fun recordUndo(moves: List<CardMove>) {
    state.recordMove(moves)
    val snapshot = state.stock.cards.filter { state.faceDownSet.isFaceDown(it) } +
      state.waste.cards.filter { state.faceDownSet.isFaceDown(it) } +
      state.foundations.flatMap { it.cards.filter { c -> state.faceDownSet.isFaceDown(c) } } +
      state.tableau.flatMap { it.cards.filter { c -> state.faceDownSet.isFaceDown(c) } }
    undoStack.add(UndoEntry(moves, snapshot.toSet()))
  }

  private fun findHints(): List<Hint> {
    val hints = mutableListOf<Hint>()

    // 1. Waste → Foundation
    state.waste.top?.let { card ->
      if (!state.faceDownSet.isFaceDown(card)) {
        state.foundations.firstOrNull { SolitaireRules.canPlaceOn(card, it) }
          ?.let { hints.add(Hint(state.waste, state.waste.cards.size - 1, it)) }
      }
    }

    // 2. Tableau → Foundation
    for (col in state.tableau) {
      col.top?.let { card ->
        if (!state.faceDownSet.isFaceDown(card)) {
          state.foundations.firstOrNull { SolitaireRules.canPlaceOn(card, it) }
            ?.let { hints.add(Hint(col, col.cards.size - 1, it)) }
        }
      }
    }

    // 3. Tableau → Tableau
    for (from in state.tableau) {
      for (i in 0 until from.cards.size) {
        if (state.faceDownSet.isFaceDown(from.cards[i])) break
        if (!SolitaireRules.isValidRun(from, i)) continue
        for (to in state.tableau) {
          if (to === from) continue
          if (SolitaireRules.canPlaceOn(from.cards[i], to)) {
            hints.add(Hint(from, i, to))
          }
        }
      }
    }

    return hints
  }

  private fun executeHint(hint: Hint) {
    if (hint.to.type == PileType.FOUNDATION) {
      moveToFoundation(hint.from, hint.index)
    } else {
      move(hint.from, hint.index, hint.to)
    }
  }
}