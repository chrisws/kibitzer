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
 * Pure scoring rules for hangman. Kept separate from the game controller so the
 * arithmetic can be unit-tested in isolation.
 *
 * Scoring:
 * - Correct letter: +10 points per occurrence revealed.
 * - Streak bonus: +5 × consecutive correct guesses so far (capped at 50).
 * - Wrong letter: −5 points.
 * - Hint used: −20 points.
 * - Win bonus: +100.
 * - Loss: no bonus (score already reflects penalties).
 */
object HangmanScoring {
  const val POINTS_PER_LETTER: Int = 10
  const val STREAK_BONUS_STEP: Int = 5
  const val STREAK_BONUS_CAP: Int = 50
  const val WRONG_GUESS_PENALTY: Int = 5
  const val HINT_PENALTY: Int = 20
  const val WIN_BONUS: Int = 100
  /** Points for revealing [occurrences] copies of a correct letter. */
  fun correctGuessPoints(occurrences: Int, currentStreak: Int): Int {
    if (occurrences <= 0) {
      return 0
    }
    val base = POINTS_PER_LETTER * occurrences
    val streak = (currentStreak * STREAK_BONUS_STEP).coerceAtMost(STREAK_BONUS_CAP)
    return base + streak
  }
  fun wrongGuessPoints(): Int = -WRONG_GUESS_PENALTY
  fun hintPoints(): Int = -HINT_PENALTY
  fun winBonus(): Int = WIN_BONUS
}