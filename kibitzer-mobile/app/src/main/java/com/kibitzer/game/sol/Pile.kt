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

enum class PileType {
  STOCK, WASTE, FOUNDATION, TABLEAU
}

class Pile(
  val type: PileType,
  val index: Int,
) {
  val cards = mutableListOf<Card>()

  val top: Card? get() = cards.lastOrNull()
  val isEmpty: Boolean get() = cards.isEmpty()
  val isNotEmpty: Boolean get() = cards.isNotEmpty()

  fun add(card: Card) {
    cards.add(card)
  }

  fun removeTop(): Card? = cards.removeLastOrNull()

  fun removeRange(from: Int): List<Card> {
    if (from < 0 || from >= cards.size) return emptyList()
    val result = cards.subList(from, cards.size).toList()
    cards.subList(from, cards.size).clear()
    return result
  }

  fun clear() {
    cards.clear()
  }
}