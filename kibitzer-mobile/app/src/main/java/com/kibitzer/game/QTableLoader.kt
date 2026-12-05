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

package com.kibitzer.game

import android.content.Context
import android.util.Log

/**
 * Loads a pre-trained Q-table from app assets.
 *
 * Returns null if the asset file is not found, allowing
 * callers to fall back to a fresh (untrained) table.
 */
object QTableLoader {
  private const val ASSET_NAME = "qtable_president.txt"
  private const val TAG = "QTableLoader"

  fun load(context: Context): QTable? =
    try {
      val text =
        context.assets
          .open(ASSET_NAME)
          .bufferedReader()
          .use { it.readText() }
      QTable.fromJson(text)
    } catch (e: Exception) {
      Log.w(TAG, "Failed to load $ASSET_NAME, using empty table", e)
      null
    }
}
