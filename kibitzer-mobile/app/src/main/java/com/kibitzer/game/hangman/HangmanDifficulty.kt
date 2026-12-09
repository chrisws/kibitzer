/*
 * kibitzer-mobile — a mobile client for the Kibitzer game server.
 * Copyright (C) 2025  Christopher Wright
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
package com.kibitzer.game.hangman
/**
 * Hangman difficulty presets. Difficulty controls the word length range,
 * how many wrong guesses the player can afford, and how many hints they get.
 */
enum class HangmanDifficulty(
  val displayName: String,
  val minWordLength: Int,
  val maxWordLength: Int,
  val maxWrongGuesses: Int,
  val maxHints: Int,
) {
  EASY("Easy", 4, 6, 8, 3),
  MEDIUM("Medium", 5, 8, 6, 2),
  HARD("Hard", 6, 11, 5, 1),
  ;
  companion object {
    fun fromDisplayName(name: String): HangmanDifficulty? =
      entries.find { it.displayName.equals(name, ignoreCase = true) }
  }
}