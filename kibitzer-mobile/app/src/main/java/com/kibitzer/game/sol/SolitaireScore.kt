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

class SolitaireScore {
  var score: Int = 0
    private set

  fun addWasteToFoundation() {
    score += 10
  }

  fun addTableauToFoundation() {
    score += 10
  }

  fun addFoundationToTableau() {
    score -= 15
  }

  fun addFlip() {
    score += 5
  }

  fun addUndo() {
    score -= 1
  }

  fun reset() {
    score = 0
  }
}