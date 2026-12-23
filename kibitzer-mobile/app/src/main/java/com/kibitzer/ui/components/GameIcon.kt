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

import com.kibitzer.game.Game

/**
 * The icon each game is represented by in the picker and the rules menu.
 *
 * Pure Kotlin with no Android types, so the game-to-icon mapping is unit
 * testable. Resolving an icon to a drawable id lives in [GameIconDrawable].
 */
enum class GameIcon {
  CROWN,
  CARD,
  EIGHT,
  MASK,
  HOURGLASS,
  FISH,
  BUG,
  SPADE,
  KNOT,
  INTEGRAL,
  TARGET,
  ROCKET,
  ;
}

/** The icon that represents this game. Every [Game] entry maps to one. */
fun Game.icon(): GameIcon = when (this) {
  Game.PRESIDENT -> GameIcon.CROWN
  Game.FREE -> GameIcon.CARD
  Game.CRAZY_EIGHTS -> GameIcon.EIGHT
  Game.CHEAT -> GameIcon.MASK
  Game.OLD_MAID -> GameIcon.HOURGLASS
  Game.GO_FISH -> GameIcon.FISH
  Game.BATTLE_BUGS -> GameIcon.BUG
  Game.SOLITAIRE -> GameIcon.SPADE
  Game.HANGMAN -> GameIcon.KNOT
  Game.CALCULUS -> GameIcon.INTEGRAL
  Game.TILT -> GameIcon.TARGET
  Game.LUNAR_LANDER -> GameIcon.ROCKET
}