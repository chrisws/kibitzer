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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class HangmanStateTest {
  private fun state(word: String, difficulty: HangmanDifficulty = HangmanDifficulty.EASY) =
    HangmanState(word = word, category = WordCategory.MATH, difficulty = difficulty)
  @Test
  fun `initial state has no guesses and is in progress`() {
    val s = state("HELLO")
    assertTrue(s.guessed.isEmpty())
    assertEquals(0, s.wrongGuesses)
    assertEquals(HangmanStatus.IN_PROGRESS, s.status)
    assertFalse(s.isOver)
  }
  @Test
  fun `masked word shows underscores for unguessed letters`() {
    val s = state("HELLO")
    assertEquals("_____", s.maskedWord())
  }
  @Test
  fun `correct guess reveals all occurrences`() {
    val s = state("HELLO").guess('L')
    assertEquals("__LL_", s.maskedWord())
    assertTrue(s.correctLetters.contains('L'))
  }
  @Test
  fun `wrong guess increments wrongGuesses`() {
    val s = state("HELLO").guess('Z')
    assertEquals(1, s.wrongGuesses)
    assertFalse(s.isLost)
  }
  @Test
  fun `duplicate guess returns same state`() {
    val s = state("HELLO")
    val s1 = s.guess('H')
    val s2 = s1.guess('H')
    assertEquals(s1, s2)
  }
  @Test
  fun `win when all distinct letters guessed`() {
    val s = state("CAT")
      .guess('C')
      .guess('A')
      .guess('T')
    assertTrue(s.isWon)
    assertEquals(HangmanStatus.WON, s.status)
    assertTrue(s.isOver)
  }
  @Test
  fun `loss when wrong guesses reach limit`() {
    val s = state("HELLO", HangmanDifficulty.EASY) // 8 misses
    var cur = s
    for (c in "ZQXWVU") {
      cur = cur.guess(c)
    }
    assertEquals(6, cur.wrongGuesses)
    assertFalse(cur.isLost)
    cur = cur.guess('Y')
    cur = cur.guess('J')
    assertTrue(cur.isLost)
    assertEquals(HangmanStatus.LOST, cur.status)
  }
  @Test
  fun `hint reveals one unrevealed letter`() {
    val s = state("HELLO")
    val s1 = s.revealNextHint()
    assertEquals(1, s1.hintsUsed)
    assertEquals(1, s1.revealedIndices.size)
    // The revealed letter should be in the word
    val idx = s1.revealedIndices.first()
    assertTrue(s1.word[idx] in s1.correctLetters)
  }
  @Test
  fun `hint respects max hints`() {
    val s = state("HELLO", HangmanDifficulty.HARD) // 1 hint
    val s1 = s.revealNextHint()
    val s2 = s1.revealNextHint()
    assertEquals(s1, s2) // no change
  }
  @Test
  fun `progress reflects fraction of distinct letters revealed`() {
    val s = state("HELLO") // distinct: H, E, L, O = 4
    assertEquals(0f, s.progress)
    val s1 = s.guess('H')
    assertEquals(0.25f, s1.progress, 0.001f)
    val s2 = s1.guess('E')
    assertEquals(0.5f, s2.progress, 0.001f)
  }
  @Test
  fun `non-letter characters are not masked`() {
    val s = state("A B")
    assertEquals("_ _", s.maskedWord())
  }
}