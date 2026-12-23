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
package com.kibitzer.ui.components

import androidx.annotation.DrawableRes
import com.kibitzer.R

/**
 * Resolves a [GameIcon] to the id of its vector drawable.
 *
 * Thin bridge over `R.drawable`, so it needs a device or Robolectric to test.
 * The mapping logic that matters lives in [Game.icon], which is pure Kotlin.
 */
@DrawableRes
fun GameIcon.toDrawable(): Int = when (this) {
  GameIcon.CROWN -> R.drawable.ic_game_president
  GameIcon.CARD -> R.drawable.ic_game_free
  GameIcon.EIGHT -> R.drawable.ic_game_crazy_eights
  GameIcon.MASK -> R.drawable.ic_game_cheat
  GameIcon.HOURGLASS -> R.drawable.ic_game_old_maid
  GameIcon.FISH -> R.drawable.ic_game_go_fish
  GameIcon.BUG -> R.drawable.ic_game_battle_bugs
  GameIcon.SPADE -> R.drawable.ic_game_solitaire
  GameIcon.KNOT -> R.drawable.ic_game_hangman
  GameIcon.INTEGRAL -> R.drawable.ic_game_calculus
  GameIcon.TARGET -> R.drawable.ic_game_tilt
  GameIcon.ROCKET -> R.drawable.ic_game_lunar_lander
}