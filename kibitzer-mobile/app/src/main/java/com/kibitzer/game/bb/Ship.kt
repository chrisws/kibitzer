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

package com.kibitzer.game.bb

data class Ship(
  val index: Int, // 0..3
  val sector: Int, // 0..2
  val left: Int, // top-left x
  val top: Int, // top-left y
  val setup: Int, // 0..15 (determines width/height)
  var lives: Int, // remaining hits before destroyed
) {
  val width: Int get() = ShipSpec.width(setup)
  val height: Int get() = ShipSpec.height(setup)

  fun contains(cell: Cell): Boolean =
    cell.sector == sector &&
      cell.x in left until left + width &&
      cell.y in top until top + height

  fun isDestroyed(): Boolean = lives == 0
}
