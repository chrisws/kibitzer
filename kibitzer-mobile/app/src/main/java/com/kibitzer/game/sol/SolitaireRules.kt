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

object SolitaireRules {

  fun isRed(card: Card): Boolean = card.suit == 'H' || card.suit == 'D'

  fun isBlack(card: Card): Boolean = card.suit == 'C' || card.suit == 'S'

  fun oppositeColor(a: Card, b: Card): Boolean = isRed(a) != isRed(b)

  /**
   * Solitaire sequence rank: Ace=1, 2=2, 3=3, ..., 10=10, J=11, Q=12, K=13.
   * This gives a clean 1..13 sequence for building foundations and tableau.
   */
  fun solRank(card: Card): Int = when (card.rank) {
    14 -> 1 // Ace
    else -> card.rank // 2..13 map to themselves
  }

  /**
   * Can [card] be placed on [pile]?
   * - Foundation: same suit, solRank = top.solRank + 1 (or Ace on empty)
   * - Tableau: opposite color, solRank = top.solRank - 1 (or King on empty)
   */
  fun canPlaceOn(card: Card, pile: Pile): Boolean {
    if (pile.isEmpty) {
      return when (pile.type) {
        PileType.FOUNDATION -> solRank(card) == 1 // Ace
        PileType.TABLEAU -> solRank(card) == 13 // King
        else -> false
      }
    }
    val top = pile.top!!
    return when (pile.type) {
      PileType.FOUNDATION ->
        card.suit == top.suit && solRank(card) == solRank(top) + 1
      PileType.TABLEAU ->
        oppositeColor(card, top) && solRank(card) == solRank(top) - 1
      else -> false
    }
  }

  /**
   * Can a run of cards starting at [pile][index] be moved?
   * Cards must be in descending solRank order, alternating colors.
   */
  fun isValidRun(pile: Pile, index: Int): Boolean {
    if (index < 0 || index >= pile.cards.size) return false
    for (i in index until pile.cards.size - 1) {
      val a = pile.cards[i]
      val b = pile.cards[i + 1]
      if (!oppositeColor(a, b) || solRank(a) != solRank(b) + 1) {
        return false
      }
    }
    return true
  }
}