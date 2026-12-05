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

class SolitaireState {
  val stock = Pile(PileType.STOCK, -1)
  val waste = Pile(PileType.WASTE, -1)
  val foundations = List(4) { Pile(PileType.FOUNDATION, it) }
  val tableau = List(7) { Pile(PileType.TABLEAU, it) }
  val faceDownSet = FaceDownSet()

  var moves: Int = 0
    private set
  var undos: Int = 0
    private set
  var elapsedSeconds: Long = 0
    private set
  var isComplete: Boolean = false
    private set

  private val undoStack = mutableListOf<List<CardMove>>()

  fun recordMove(moves: List<CardMove>) {
    this.moves++
    undoStack.add(moves)
  }

  fun undo(): Boolean {
    if (undoStack.isEmpty()) return false
    val lastMoves = undoStack.removeLast()
    lastMoves.forEach { move ->
      move.to.cards.removeAll(move.cards)
      move.from.cards.addAll(move.cards)
    }
    undos++
    return true
  }

  fun incrementUndos() {
    undos++
  }

  fun tick() {
    if (!isComplete) {
      elapsedSeconds++
    }
  }

  fun checkComplete() {
    isComplete = foundations.all { it.cards.size == 13 }
  }

  fun reset() {
    stock.clear()
    waste.clear()
    foundations.forEach { it.clear() }
    tableau.forEach { it.clear() }
    faceDownSet.clear()
    moves = 0
    undos = 0
    elapsedSeconds = 0
    isComplete = false
    undoStack.clear()
  }
}