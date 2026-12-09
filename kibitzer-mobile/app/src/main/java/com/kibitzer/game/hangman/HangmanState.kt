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
/** Outcome of a single letter guess. */
enum class GuessOutcome {
  /** The letter occurs in the hidden word. */
  CORRECT,
  /** The letter is not in the word. */
  WRONG,
  /** The letter was already guessed. */
  REPEAT,
  /** The guess ended the game (win or loss) — no further guesses allowed. */
  GAME_OVER,
  ;
}
/** Game status. */
enum class HangmanStatus {
  IN_PROGRESS,
  WON,
  LOST,
}
/**
 * Immutable hangman state. All transitions return a new [HangmanState].
 * The hidden word is only ever exposed through [maskedWord] or [reveal] so the
 * UI cannot accidentally leak the answer.
 */
data class HangmanState(
  val word: String,
  val category: WordCategory,
  val difficulty: HangmanDifficulty,
  val guessed: Set<Char> = emptySet(),
  val wrongGuesses: Int = 0,
  val hintsUsed: Int = 0,
  val revealedIndices: Set<Int> = emptySet(),
) {
  val maxWrongGuesses: Int = difficulty.maxWrongGuesses
  val maxHints: Int = difficulty.maxHints
  val correctLetters: Set<Char>
    get() = guessed.intersect(word.toSet())
  val distinctCorrectCount: Int
    get() = correctLetters.size
  /** True when every non-revealed letter has been guessed. */
  val isWon: Boolean
    get() = word.indices.all { i ->
      val c = word[i]
      c in correctLetters || i in revealedIndices || !c.isLetter()
    } && distinctCorrectCount == word.toSet().count { it.isLetter() }
  val isLost: Boolean
    get() = wrongGuesses >= maxWrongGuesses && !isWon
  val status: HangmanStatus
    get() = when {
      isWon -> HangmanStatus.WON
      isLost -> HangmanStatus.LOST
      else -> HangmanStatus.IN_PROGRESS
    }
  val isOver: Boolean
    get() = status != HangmanStatus.IN_PROGRESS
  /** Word with un-guessed, un-revealed letters replaced by underscores. */
  fun maskedWord(): String = buildString {
    for (i in word.indices) {
      val c = word[i]
      when {
        c in correctLetters || i in revealedIndices -> append(c)
        c.isLetter() -> append('_')
        else -> append(c)
      }
    }
  }
  /** Progress fraction 0..1 of distinct letters revealed (0 for empty word). */
  val progress: Float
    get() {
      val letters = word.toSet().count { it.isLetter() }
      if (letters == 0) {
        return 0f
      }
      return distinctCorrectCount.toFloat() / letters.toFloat()
    }
  /** Apply a letter guess, returning the new state. Repeats return this unchanged. */
  fun guess(letter: Char): HangmanState {
    val upper = letter.uppercaseChar()
    if (upper in guessed || !upper.isLetter()) {
      return this
    }
    val newGuessed = guessed + upper
    val newWrong = if (upper in word) wrongGuesses else wrongGuesses + 1
    return copy(guessed = newGuessed, wrongGuesses = newWrong)
  }
  /** Reveal a single unrevealed, un-guessed letter index. Returns this if none left. */
  fun revealNextHint(): HangmanState {
    if (hintsUsed >= maxHints) {
      return this
    }
    val candidates = word.indices.filter { i ->
      val c = word[i]
      c.isLetter() && c !in correctLetters && i !in revealedIndices
    }
    val next = candidates.minOrNull() ?: return this
    return copy(
      guessed = guessed + word[next],
      hintsUsed = hintsUsed + 1,
      revealedIndices = revealedIndices + next,
    )
  }
}