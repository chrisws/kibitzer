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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class HangmanGameTest {
  private val rng = Random(42)
  private val game = HangmanGame(rng)
  @Test
  fun `new game resets score and streak`() {
    game.newGame(WordCategory.MATH, HangmanDifficulty.EASY)
    assertEquals(0, game.score)
    assertFalse(game.isOver)
    assertTrue(game.state.word.isNotEmpty())
  }
  @Test
  fun `correct guess adds points`() {
    game.newGame(WordCategory.MATH, HangmanDifficulty.EASY)
    val word = game.state.word
    val letter = word.first()
    val result = game.guess(letter)
    assertTrue(result.pointsDelta > 0)
    assertTrue(game.score > 0)
  }
  @Test
  fun `wrong guess subtracts points`() {
    game.newGame(WordCategory.MATH, HangmanDifficulty.EASY)
    // Find a letter not in the word
    val word = game.state.word
    val wrongLetter = ('A'..'Z').first { it !in word }
    val result = game.guess(wrongLetter)
    assertEquals(HangmanScoring.wrongGuessPoints(), result.pointsDelta)
  }
  @Test
  fun `duplicate guess is rejected without penalty`() {
    game.newGame(WordCategory.MATH, HangmanDifficulty.EASY)
    val letter = game.state.word.first()
    game.guess(letter)
    val scoreBefore = game.score
    val result = game.guess(letter)
    assertEquals(GuessOutcome.REPEAT, result.outcome)
    assertEquals(0, result.pointsDelta)
    assertEquals(scoreBefore, game.score)
  }
  @Test
  fun `hint costs points`() {
    game.newGame(WordCategory.MATH, HangmanDifficulty.EASY)
    val scoreBefore = game.score
    val result = game.useHint()
    assertEquals(HangmanScoring.hintPoints(), result.pointsDelta)
    assertTrue(game.score <= scoreBefore)
  }
  @Test
  fun `hint respects max hints`() {
    game.newGame(WordCategory.MATH, HangmanDifficulty.HARD) // 1 hint
    game.useHint()
    val result = game.useHint()
    assertEquals(GuessOutcome.REPEAT, result.outcome)
  }
  @Test
  fun `win awards bonus via finalizeIfOver`() {
    game.newGame(WordCategory.MATH, HangmanDifficulty.EASY)
    // Guess every letter in the word
    for (c in game.state.word.toSet()) {
      if (c.isLetter()) {
        game.guess(c)
      }
    }
    assertTrue(game.state.isWon)
    val bonus = game.finalizeIfOver()
    assertEquals(HangmanScoring.winBonus(), bonus)
  }
  @Test
  fun `loss does not award bonus`() {
    game.newGame(WordCategory.MATH, HangmanDifficulty.HARD) // 5 misses
    // Guess 5 wrong letters
    val word = game.state.word
    val wrongLetters = ('A'..'Z').filter { it !in word }.take(5)
    for (c in wrongLetters) {
      game.guess(c)
    }
    assertTrue(game.state.isLost)
    assertEquals(0, game.finalizeIfOver())
  }
  @Test
  fun `score never goes below zero`() {
    game.newGame(WordCategory.MATH, HangmanDifficulty.HARD)
    // Use all hints and make wrong guesses to drive score negative
    game.useHint()
    game.useHint()
    val word = game.state.word
    val wrongLetters = ('A'..'Z').filter { it !in word }.take(5)
    for (c in wrongLetters) {
      game.guess(c)
    }
    assertTrue(game.score >= 0)
  }
  @Test
  fun `guess after game over is rejected`() {
    game.newGame(WordCategory.MATH, HangmanDifficulty.HARD)
    val word = game.state.word
    val wrongLetters = ('A'..'Z').filter { it !in word }.take(5)
    for (c in wrongLetters) {
      game.guess(c)
    }
    assertTrue(game.isOver)
    val result = game.guess('A')
    assertEquals(GuessOutcome.GAME_OVER, result.outcome)
  }
}