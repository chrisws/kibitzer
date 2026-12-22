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

/**
 * Works out which of a defender's bugs the attacker is allowed to see.
 *
 * A bug is revealed once it has been destroyed: the attacker learns the exact
 * footprint of the bug they sank, so the board can draw the bug sprite
 * underneath the usual "destroyed" marker.
 */
object BugReveal {
  /**
   * Cells occupied by bugs in [fleet] that have been destroyed.
   *
   * Only cells that [grid] also reports as DESTROYED are returned, so a stale
   * fleet can never leak information the grid does not know about.
   */
  fun revealedCells(
    fleet: Fleet,
    grid: StateGrid,
  ): Set<Cell> {
    val cells = mutableSetOf<Cell>()
    for (ship in fleet.ships) {
      if (!ship.isDestroyed()) continue
      for (x in ship.left until ship.left + ship.width) {
        for (y in ship.top until ship.top + ship.height) {
          val cell = Cell(ship.sector, x, y)
          if (grid.getState(cell) == StateGrid.State.DESTROYED) {
            cells.add(cell)
          }
        }
      }
    }
    return cells
  }
}