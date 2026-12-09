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
import kotlin.random.Random
/** Result of a guess or hint action, for the UI to react to. */
data class HangmanAction(
  val state: HangmanState,
  val outcome: GuessOutcome,
  val pointsDelta: Int,
  val message: String,
)
/**
 * Mutable hangman controller. Holds the current state plus the running score
 * and streak. Pure state transitions live in [HangmanState]; this class layers
 * word selection, RNG and scoring on top.
 */
class HangmanGame(
  private val random: Random = Random.Default,
) {
  var state: HangmanState = HangmanState("", WordCategory.MATH, HangmanDifficulty.EASY)
    private set
  /** Running score for the current game. Never negative. */
  var score: Int = 0
    private set
  /** Consecutive correct guesses (resets on a wrong guess or hint). */
  private var streak: Int = 0
  /** Whether the most recent action ended the game. */
  val isOver: Boolean
    get() = state.isOver
  /** Start a new game with a random word from the category at the given difficulty. */
  fun newGame(category: WordCategory, difficulty: HangmanDifficulty) {
    val word = pickWord(category, difficulty)
    state = HangmanState(
      word = word,
      category = category,
      difficulty = difficulty,
    )
    score = 0
    streak = 0
  }
  /**
   * Pick a word matching the difficulty's length range. Falls back to the whole
   * category if no word matches (defensive).
   */
  private fun pickWord(category: WordCategory, difficulty: HangmanDifficulty): String {
    val inRange = category.words.filter {
      it.length in difficulty.minWordLength..difficulty.maxWordLength &&
        it.all { c -> c.isLetter() }
    }
    val pool = if (inRange.isNotEmpty()) inRange else category.words
    return pool[random.nextInt(pool.size)]
  }
  /** Guess a letter. Returns the action result; no-op if the game is over or a repeat. */
  fun guess(letter: Char): HangmanAction {
    if (state.isOver) {
      return HangmanAction(state, GuessOutcome.GAME_OVER, 0, "Game already over.")
    }
    val upper = letter.uppercaseChar()
    if (!upper.isLetter()) {
      return HangmanAction(state, GuessOutcome.REPEAT, 0, "Not a letter.")
    }
    if (upper in state.guessed) {
      return HangmanAction(state, GuessOutcome.REPEAT, 0, "Already guessed '$upper'.")
    }
    val occurrences = state.word.count { it == upper }
    val newState = state.guess(upper)
    state = newState
    if (occurrences > 0) {
      streak += 1
      val delta = HangmanScoring.correctGuessPoints(occurrences, streak - 1)
      score += delta
      return HangmanAction(newState, GuessOutcome.CORRECT, delta, "'$upper' is in the word!")
    }
    streak = 0
    score = (score + HangmanScoring.wrongGuessPoints()).coerceAtLeast(0)
    val msg = if (newState.isLost) {
      "'$upper' — no luck. The word was ${state.word}."
    } else {
      "'$upper' isn't in the word."
    }
    return HangmanAction(newState, GuessOutcome.WRONG, HangmanScoring.wrongGuessPoints(), msg)
  }
  /** Use a hint to reveal one letter. Costs points and breaks the streak. */
  fun useHint(): HangmanAction {
    if (state.isOver) {
      return HangmanAction(state, GuessOutcome.GAME_OVER, 0, "Game already over.")
    }
    if (state.hintsUsed >= state.maxHints) {
      return HangmanAction(state, GuessOutcome.REPEAT, 0, "No hints left.")
    }
    val newState = state.revealNextHint()
    if (newState == state) {
      return HangmanAction(state, GuessOutcome.REPEAT, 0, "No letters to reveal.")
    }
    state = newState
    streak = 0
    score = (score + HangmanScoring.hintPoints()).coerceAtLeast(0)
    val msg = if (newState.isWon) {
      "Hint used — and that solved it!"
    } else {
      "Hint revealed. −${-HangmanScoring.hintPoints()} points."
    }
    return HangmanAction(newState, GuessOutcome.CORRECT, HangmanScoring.hintPoints(), msg)
  }
  /** Finalize the game: award the win bonus if won. Call once the game ends. */
  fun finalizeIfOver(): Int {
    if (!state.isWon) {
      return 0
    }
    val bonus = HangmanScoring.winBonus()
    score += bonus
    return bonus
  }
}