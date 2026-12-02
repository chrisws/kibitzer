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

object ShipSpec {
  // Ship class 1: 3×3 (all rotations same)
  // Ship class 2: 2×3 or 3×2
  // Ship class 3: 1×3 or 3×1
  // Ship class 4: 2×2 (all rotations same)

  private val widths =
    intArrayOf(
      3,
      2,
      1,
      2, // class 1-4, rotation 0
      3,
      3,
      3,
      2, // class 1-4, rotation 1
      3,
      2,
      1,
      2, // class 1-4, rotation 2
      3,
      3,
      3,
      2, // class 1-4, rotation 3
    )

  private val heights =
    intArrayOf(
      3,
      3,
      3,
      2, // class 1-4, rotation 0
      3,
      2,
      1,
      2, // class 1-4, rotation 1
      3,
      3,
      3,
      2, // class 1-4, rotation 2
      3,
      2,
      1,
      2, // class 1-4, rotation 3
    )

  fun width(setup: Int): Int = widths[setup]

  fun height(setup: Int): Int = heights[setup]

  fun lives(setup: Int): Int = width(setup) * height(setup)
}
