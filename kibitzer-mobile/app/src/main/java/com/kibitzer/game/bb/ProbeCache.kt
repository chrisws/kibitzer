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

class ProbeCache(
  private val maxProbes: Int = 3,
) {
  var count: Int = maxProbes
    private set
  private var nextSector: Int = 3

  fun loadProbe(): Boolean {
    if (count > 0) {
      count--
      return true
    }
    return false
  }

  fun nextSector(): Int {
    nextSector = if (nextSector == 3) 0 else nextSector + 1
    return nextSector
  }

  /**
   * Reset probe count and sector rotation.
   */
  fun reset() {
    count = maxProbes
    nextSector = 3
  }
}
