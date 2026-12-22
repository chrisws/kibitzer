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

package com.kibitzer.ui.bb

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.kibitzer.game.bb.Bug
import com.kibitzer.game.bb.Cell

/**
 * Slices a fleet's bug sprites into one bitmap per occupied grid cell, so the
 * board can render a bug with a plain map lookup instead of re-decoding art.
 *
 * Returns an empty map for any ship whose sprite resource is missing.
 */
fun buildBugCellImages(
  context: Context,
  ships: List<Bug>,
): Map<Cell, Bitmap> {
  val map = mutableMapOf<Cell, Bitmap>()
  for (ship in ships) {
    val full =
      BitmapFactory.decodeResource(
        context.resources,
        shipSpriteRes(context, ship.index, ship.setup / 4),
      ) ?: continue
    val cw = full.width / ship.width
    val ch = full.height / ship.height
    for (x in ship.left until ship.left + ship.width) {
      for (y in ship.top until ship.top + ship.height) {
        val cx = (x - ship.left) * cw
        val cy = (y - ship.top) * ch
        map[Cell(ship.sector, x, y)] = Bitmap.createBitmap(full, cx, cy, cw, ch)
      }
    }
  }
  return map
}