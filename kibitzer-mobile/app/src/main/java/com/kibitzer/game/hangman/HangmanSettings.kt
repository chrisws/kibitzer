/*
 * kibitzer-mobile — a mobile client for the Kibitzer game server.
 * Copyright (C) 2026  Chris Warren-Smith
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
 * User-selected Hangman options. Chosen on the lobby setup screen and carried
 * through navigation into [HangmanScreen].
 *
 * Pure data with no Android dependencies so the plumbing can be unit tested.
 */
data class HangmanSettings(
  val category: WordCategory = WordCategory.MATH,
  val difficulty: HangmanDifficulty = HangmanDifficulty.EASY,
) {
  companion object {
    /** Options used when nothing has been chosen yet. */
    val DEFAULT = HangmanSettings()
    /**
     * Rebuild settings from navigation route strings. Unknown or missing names
     * fall back to [DEFAULT] field by field, so a bad route never crashes.
     */
    fun fromNames(categoryName: String?, difficultyName: String?): HangmanSettings {
      val category = categoryName?.let { name ->
        WordCategory.entries.find { it.name == name }
      }
      val difficulty = difficultyName?.let { name ->
        HangmanDifficulty.entries.find { it.name == name }
      }
      return HangmanSettings(
        category = category ?: DEFAULT.category,
        difficulty = difficulty ?: DEFAULT.difficulty,
      )
    }
  }
}